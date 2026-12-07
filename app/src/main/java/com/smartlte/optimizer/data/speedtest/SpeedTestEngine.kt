package com.smartlte.optimizer.data.speedtest

import com.smartlte.optimizer.domain.model.SpeedResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Random
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

enum class SpeedPhase { IDLE, PING, DOWNLOAD, UPLOAD }

/** downloadTemplate may contain {bytes}; uploadUrl null = upload not tested. */
data class SpeedServer(
    val id: String,
    val name: String,
    val downloadTemplate: String,
    val uploadUrl: String?,
    val pingUrl: String
) {
    fun downloadUrl(bytes: Long): String = downloadTemplate.replace("{bytes}", bytes.toString())
}

object SpeedServers {
    val cloudflare = SpeedServer(
        id = "cloudflare",
        name = "Cloudflare",
        downloadTemplate = "https://speed.cloudflare.com/__down?bytes={bytes}",
        uploadUrl = "https://speed.cloudflare.com/__up",
        pingUrl = "https://speed.cloudflare.com/__down?bytes=0"
    )

    fun custom(download: String, upload: String?, ping: String) =
        SpeedServer("custom", "سرور دلخواه", download, upload, ping)
}

class SpeedTestEngine(private val config: Config = Config()) {

    data class Config(
        val pingCount: Int = 10,
        val downloadMillis: Long = 8000,
        val uploadMillis: Long = 6000,
        val rampMillis: Long = 1000,
        val maxDownloadBytes: Long = 30_000_000,
        val maxUploadBytes: Long = 10_000_000,
        val downloadThreads: Int = 4,
        val uploadThreads: Int = 3,
        val timeoutMillis: Int = 5000
    ) {
        val maxTotalMb: Long get() = (maxDownloadBytes + maxUploadBytes) / 1_000_000
    }

    sealed interface Progress {
        data class PhaseStart(val phase: SpeedPhase) : Progress
        data class PingStep(val done: Int, val total: Int) : Progress
        data class Live(val mbps: Double) : Progress
    }

    val maxTotalMb: Long get() = config.maxTotalMb

    private class Shared {
        val bytes = AtomicLong(0)
        val stop = AtomicBoolean(false)
        val conns = ConcurrentLinkedQueue<HttpURLConnection>()
        @Volatile var error: String? = null
    }

    private data class Measured(val mbps: Double?, val bytes: Long, val error: String?)

    suspend fun run(server: SpeedServer, onProgress: (Progress) -> Unit): SpeedResult =
        withContext(Dispatchers.IO) {
            val errors = mutableListOf<String>()
            var bytes = 0L

            // ---- Ping / jitter / request failures (HTTP RTT on a reused connection)
            onProgress(Progress.PhaseStart(SpeedPhase.PING))
            try { request(server.pingUrl) } catch (_: IOException) { } // warm-up, discarded
            val rtts = ArrayList<Double>()
            var failed = 0
            for (i in 1..config.pingCount) {
                ensureActive()
                val t0 = System.nanoTime()
                try {
                    request(server.pingUrl)
                    rtts += (System.nanoTime() - t0) / 1e6
                } catch (_: IOException) {
                    failed++
                }
                onProgress(Progress.PingStep(i, config.pingCount))
            }
            val pingMs = SpeedMath.average(rtts)
            val jitter = SpeedMath.jitter(rtts)
            val fail = SpeedMath.failPercent(failed, config.pingCount)

            if (rtts.isEmpty()) {
                errors += "سرور پاسخ نمی‌دهد (Ping ناموفق). اتصال یا آدرس سرور را بررسی کنید."
                return@withContext SpeedResult(
                    System.currentTimeMillis(), server.name, null, null, null, null, fail, 0, errors
                )
            }

            // ---- Download
            onProgress(Progress.PhaseStart(SpeedPhase.DOWNLOAD))
            val dl = measure(
                config.downloadThreads, config.downloadMillis, config.maxDownloadBytes,
                { onProgress(Progress.Live(it)) }
            ) { sh -> downloadWorker(server, sh) }
            bytes += dl.bytes
            if (dl.mbps == null) errors += "تست دانلود ناموفق: ${dl.error ?: "داده‌ای دریافت نشد"}"

            // ---- Upload
            var ulMbps: Double? = null
            val upUrl = server.uploadUrl
            if (upUrl != null) {
                onProgress(Progress.PhaseStart(SpeedPhase.UPLOAD))
                val ul = measure(
                    config.uploadThreads, config.uploadMillis, config.maxUploadBytes,
                    { onProgress(Progress.Live(it)) }
                ) { sh -> uploadWorker(upUrl, sh) }
                bytes += ul.bytes
                ulMbps = ul.mbps
                if (ul.mbps == null) errors += "تست آپلود ناموفق: ${ul.error ?: "داده‌ای ارسال نشد"}"
            }

            SpeedResult(
                System.currentTimeMillis(), server.name, dl.mbps, ulMbps,
                pingMs, jitter, fail, bytes, errors
            )
        }

    // ---------------------------------------------------------------- workers

    private fun downloadWorker(server: SpeedServer, sh: Shared) {
        val buf = ByteArray(65536)
        while (!sh.stop.get() && sh.bytes.get() < config.maxDownloadBytes) {
            val c = open(server.downloadUrl(DL_CHUNK))
            sh.conns.add(c)
            try {
                if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
                c.inputStream.use { ins ->
                    while (!sh.stop.get()) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        sh.bytes.addAndGet(n.toLong())
                    }
                }
            } finally {
                sh.conns.remove(c)
                c.disconnect()
            }
        }
    }

    private fun uploadWorker(url: String, sh: Shared) {
        val data = ByteArray(UP_CHUNK).also { Random(42).nextBytes(it) }
        while (!sh.stop.get() && sh.bytes.get() < config.maxUploadBytes) {
            val c = open(url)
            c.doOutput = true
            c.requestMethod = "POST"
            c.setFixedLengthStreamingMode(UP_CHUNK)
            c.setRequestProperty("Content-Type", "application/octet-stream")
            sh.conns.add(c)
            try {
                c.outputStream.use { out ->
                    var off = 0
                    while (off < UP_CHUNK && !sh.stop.get()) {
                        val n = minOf(65536, UP_CHUNK - off)
                        out.write(data, off, n)
                        off += n
                        sh.bytes.addAndGet(n.toLong())
                    }
                }
                if (!sh.stop.get()) {
                    if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
                    c.inputStream.use { it.readBytes() }
                }
            } finally {
                sh.conns.remove(c)
                c.disconnect()
            }
        }
    }

    // ---------------------------------------------------------------- measuring

    /** Runs workers in parallel; speed is computed after a ramp-up period. */
    private suspend fun measure(
        workers: Int,
        durationMs: Long,
        capBytes: Long,
        onLive: (Double) -> Unit,
        work: (Shared) -> Unit
    ): Measured = coroutineScope {
        val sh = Shared()
        val jobs = List(workers) {
            launch(Dispatchers.IO) {
                try {
                    work(sh)
                } catch (e: IOException) {
                    if (!sh.stop.get()) sh.error = e.message ?: "IO error"
                }
            }
        }

        val start = System.nanoTime()
        var rampBytes = -1L
        var rampTime = 0L
        var lastBytes = 0L
        var lastTime = start
        try {
            while (true) {
                delay(250)
                val now = System.nanoTime()
                val b = sh.bytes.get()
                lastBytes = b
                lastTime = now
                if (rampBytes < 0 && now - start >= config.rampMillis * 1_000_000L) {
                    rampBytes = b
                    rampTime = now
                }
                if (rampBytes >= 0 && now > rampTime) onLive(SpeedMath.mbps(b - rampBytes, now - rampTime))
                if (now - start >= durationMs * 1_000_000L || b >= capBytes || jobs.none { it.isActive }) break
            }
        } finally {
            sh.stop.set(true)
            sh.conns.forEach { it.disconnect() }
        }
        jobs.joinAll()

        val total = sh.bytes.get()
        val mbps = when {
            total == 0L -> null
            rampBytes >= 0 && lastTime > rampTime && lastBytes > rampBytes ->
                SpeedMath.mbps(lastBytes - rampBytes, lastTime - rampTime)
            else -> SpeedMath.mbps(lastBytes, lastTime - start)
        }
        Measured(mbps, total, sh.error)
    }

    // ---------------------------------------------------------------- http

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = config.timeoutMillis
            readTimeout = config.timeoutMillis
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "SmartLteOptimizer")
        }

    /** Full request/response without disconnect, so keep-alive connections are reused. */
    private fun request(url: String) {
        val c = open(url)
        if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
        c.inputStream.use { it.readBytes() }
    }

    private companion object {
        const val DL_CHUNK = 25_000_000L
        const val UP_CHUNK = 1_000_000
    }
}
