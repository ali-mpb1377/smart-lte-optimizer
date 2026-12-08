package com.smartlte.optimizer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert suspend fun insertSample(e: SignalSampleEntity)
    @Insert suspend fun insertSpeed(e: SpeedTestEntity): Long
    @Insert suspend fun insertRun(e: OptimizationRunEntity): Long
    @Update suspend fun updateRun(e: OptimizationRunEntity)

    @Query("SELECT * FROM optimization_runs WHERE id = :id")
    suspend fun getRun(id: Long): OptimizationRunEntity?

    @Query("SELECT * FROM signal_samples ORDER BY timestampMs DESC LIMIT :limit")
    fun recentSamples(limit: Int): Flow<List<SignalSampleEntity>>

    @Query("SELECT * FROM speed_tests ORDER BY timestampMs DESC LIMIT :limit")
    fun recentSpeedTests(limit: Int): Flow<List<SpeedTestEntity>>

    @Query("SELECT * FROM optimization_runs ORDER BY timestampMs DESC LIMIT :limit")
    fun recentRuns(limit: Int): Flow<List<OptimizationRunEntity>>

    @Query("DELETE FROM signal_samples WHERE timestampMs < :before")
    suspend fun deleteSamplesBefore(before: Long)

    @Query("DELETE FROM signal_samples") suspend fun clearSamples()
    @Query("DELETE FROM speed_tests") suspend fun clearSpeedTests()
    @Query("DELETE FROM optimization_runs") suspend fun clearRuns()

    @Insert suspend fun insertSpot(e: SpotMeasurementEntity): Long

    @Query("SELECT * FROM spot_measurements ORDER BY timestampMs DESC LIMIT :limit")
    fun recentSpots(limit: Int): Flow<List<SpotMeasurementEntity>>

    @Query("DELETE FROM spot_measurements WHERE id = :id") suspend fun deleteSpot(id: Long)
    @Query("DELETE FROM spot_measurements") suspend fun clearSpots()
}
