# ساخت نسخه Release با امضا

بدون امضا، فقط APK نوع **debug** ساخته می‌شود. این APK با کلید ثابتی که در مخزن است (`app/debug.keystore`) امضا می‌شود،
بنابراین هر نسخه جدید روی نسخه قبلی نصب (آپدیت) می‌شود. چون این کلید عمومی است، برای استفاده شخصی مناسب است، نه انتشار عمومی.
برای APK امضاشده یک بار کلید بسازید:

## ۱. ساخت کلید (روی سرور یا کامپیوتر خودتان)

```bash
sudo apt install -y default-jre-headless
keytool -genkeypair -v -keystore release.jks -alias smartlte \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks > release.jks.b64
```

> **فایل `release.jks` و رمزهایش را جای امن نگه دارید.** اگر گم شود، نسخه‌های بعدی روی نصب قبلی آپدیت نمی‌شوند.
> این فایل را هرگز در Git نگذارید (در `.gitignore` هست).

## ۲. ثبت Secret ها در GitHub

مسیر: Repository ← Settings ← Secrets and variables ← Actions ← New repository secret

| نام | مقدار |
|---|---|
| `KEYSTORE_BASE64` | محتوای فایل `release.jks.b64` |
| `KEYSTORE_PASSWORD` | رمز keystore |
| `KEY_ALIAS` | `smartlte` |
| `KEY_PASSWORD` | رمز کلید |

## ۳. انتشار

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions تست می‌گیرد، APK امضاشده (`...-release.apk`) و debug و `TEST_REPORT.md` را در صفحه Releases می‌گذارد.
اگر Secret ها تنظیم نباشند، فقط فایل debug منتشر می‌شود.
