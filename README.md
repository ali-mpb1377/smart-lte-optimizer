<div dir="rtl">

# آنتن هوشمند | Smart LTE Optimizer

اپ اندروید (Kotlin + Jetpack Compose) برای **تشخیص وضعیت شبکه LTE/4G**، پیدا کردن مشکل اتصال و راهنمایی برای بهبود آن.
رابط کاملاً فارسی و راست‌چین است. **نیازی به Root ندارد** و برای Xiaomi / Redmi / POCO طراحی شده، ولی روی هر اندروید ۱۰ به بالا اجرا می‌شود.

> ⚠️ **صداقت درباره قابلیت‌ها:** بدون Root، اندروید به اپ اجازه نمی‌دهد باند یا دکل را قفل کند، APN را تغییر دهد یا حالت شبکه را عوض کند.
> این اپ «تشخیص + راهنمایی» است، نه تغییر مستقیم تنظیمات. هر مقداری که گوشی گزارش نکند `Unknown` نمایش داده می‌شود و هیچ داده‌ای ساخته نمی‌شود.

## تب‌ها

| تب | کار |
|---|---|
| 📡 شبکه | RSRP، RSRQ، SINR، RSSI، PCI، TAC، EARFCN، ECI، باند، اپراتور، نوع شبکه، وضعیت اینترنت/VPN/Mobile Data/صرفه‌جویی داده. دکمه **بهبود خودکار شبکه**: جمع‌آوری داده ← تشخیص مشکل ← پیشنهاد و باز کردن صفحه تنظیمات مربوط ← مقایسه قبل و بعد |
| 🗼 آنتن | آنتن فعلی، آنتن‌های اطراف، باندهای قابل مشاهده، Carrier Aggregation (در صورت گزارش مودم)، آمار آنتن‌هایی که به آن‌ها وصل بوده‌اید، لاگ تغییر Cell ID |
| ⚡ سرعت | Download، Upload، Ping، Jitter و درصد خطای درخواست‌ها؛ سرور Cloudflare یا سرور دلخواه (https)؛ نمایش مصرف اینترنت و گرفتن رضایت قبل از تست |
| 🏠 بهترین جا | پیدا کردن بهترین نقطه خانه برای آنتن با اندازه‌گیری در چند نقطه و امتیازدهی |
| 📈 تاریخچه | نمودار RSRP، SINR و سرعت، لیست تست‌ها، قبل/بعد بهینه‌سازی، پاک کردن تاریخچه |

## مشکل‌هایی که تشخیص داده می‌شود

سیگنال ضعیف، کیفیت پایین، تغییر مکرر آنتن، قطع و وصل اینترنت، نبود اینترنت، سرعت دانلود پایین، تأخیر زیاد (قطعی، بر اساس داده اندازه‌گیری‌شده)
و **تداخل رادیویی** و **شلوغی دکل** (فقط «احتمالی»، چون از روی داده‌های موجود نمی‌توان قطعی گفت).

## چه کارهایی ممکن نیست (و اپ ادعا نمی‌کند)

- قفل باند یا قفل آنتن
- خواندن یا تغییر APN
- تغییر خودکار Mobile Data، نوع شبکه، VPN یا صرفه‌جویی داده (فقط صفحه تنظیمات باز می‌شود)
- Packet Loss واقعی (ICMP). عدد نمایش‌داده‌شده «درصد درخواست‌های HTTP ناموفق Ping» است.
- ثبت اطلاعات در پس‌زمینه (عمداً حذف شده تا هیچ عملیات پنهانی انجام نشود)

## نصب

1. از صفحه **Releases** همین مخزن، فایل `...-release.apk` (یا اگر نبود `...-debug.apk`) را دانلود کنید.
2. روی گوشی «نصب از منابع ناشناس» را برای مرورگر/مدیر فایل مجاز کنید.
3. APK را نصب کنید. روی MIUI/HyperOS ممکن است هشدار امنیتی ببینید؛ این به‌خاطر نصب خارج از Google Play است.
4. اپ را باز کنید و در تب «شبکه» دکمه «اعطای مجوز» را بزنید ([توضیح مجوزها](docs/PERMISSIONS.md)).

حداقل اندروید: **۱۰ (API 29)**، هدف: اندروید ۱۵ (API 35).

## به‌روزرسانی

APK جدید را **روی همان اپ نصب کنید**؛ داده‌ها و تاریخچه حفظ می‌شود. این کار فقط وقتی جواب می‌دهد که:

- نسخه جدید با همان کلید امضا شده باشد (همه بیلدهای این مخزن با یک کلید ثابت امضا می‌شوند)،
- شماره نسخه بالاتر باشد (در هر بیلد GitHub Actions خودکار زیاد می‌شود؛ نسخه نصب‌شده بالای تب «شبکه» نوشته شده).

اگر بعداً کلید release (`docs/RELEASE.md`) را فعال کنید، APK های debug و release کلیدهای متفاوت دارند و روی هم نصب نمی‌شوند. یکی را انتخاب کنید و همان را ادامه دهید.

## نسخه‌های اندروید

| مورد | وضعیت |
|---|---|
| اندروید ۱۰ (API 29) | حداقل نسخه. باند از روی EARFCN محاسبه می‌شود |
| اندروید ۱۱ به بعد (API 30+) | اگر مودم گزارش کند، باند مستقیماً از مودم خوانده می‌شود |
| اندروید ۱۲ به بعد | موقعیت «تقریبی» ممکن است برای اطلاعات آنتن کافی نباشد؛ «دقیق» لازم است |
| اندروید ۱۶ و جدیدتر | با API های عمومی کار می‌کند، ولی من روی آن تست نکرده‌ام |

اندروید ممکن است مقدار آنتن‌ها را کش یا محدود کند؛ بنابراین به‌روزرسانی هر ۳ ثانیه تضمین‌شده نیست.

## حریم خصوصی

- همه داده‌ها فقط روی گوشی (Room) ذخیره می‌شوند و هیچ‌جا ارسال نمی‌شوند.
- تنها ارتباط شبکه‌ای، **تست سرعت** است که با رضایت شما به سرور انتخابی وصل می‌شود.
- موقعیت GPS خوانده و ذخیره نمی‌شود. نمونه‌های سیگنال بعد از ۳۰ روز حذف می‌شوند و از تب تاریخچه می‌توانید همه را پاک کنید.
- اپ هیچ اطلاعات شخصی (شماره، IMEI، مخاطبین، …) نمی‌خواند.

## ساخت از روی سورس

با GitHub Actions (پیشنهادی): هر Push به `main` تست و APK می‌سازد؛ APK در بخش Artifacts بیلد است.

به‌صورت محلی (JDK 17 و Gradle 8.9 یا Android Studio):

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
# خروجی: app/build/outputs/apk/debug/app-debug.apk
```

انتشار نسخه امضاشده و Release: [docs/RELEASE.md](docs/RELEASE.md)

## تست

- 57 تست واحد؛ نتیجه آن در هر بیلد GitHub Actions گزارش می‌شود.
- تست روی گوشی واقعی و چک‌لیست آن: [docs/TEST_REPORT.md](docs/TEST_REPORT.md) (این بخش را باید خودتان پر کنید).

## ساختار پروژه (MVVM)

```
UI (Compose) ← ViewModel ← Repository / DataSource ← TelephonyManager, ConnectivityManager, Room, HTTP
```

```
MainActivity.kt
data/
  connectivity/
    ConnectivityDataSource.kt
  local/
    AppDatabase.kt
    Entities.kt
    HistoryDao.kt
  repository/
    HistoryRepository.kt
    SampleLogger.kt
  speedtest/
    SpeedMath.kt
    SpeedStore.kt
    SpeedTestEngine.kt
  telephony/
    TelephonyDataSource.kt
domain/
  analyzer/
    CellHistory.kt
    CellKey.kt
    ProblemDetector.kt
    SignalAggregate.kt
    SignalQuality.kt
  model/
    CellSnapshot.kt
    HomeState.kt
    Problem.kt
    SpeedResult.kt
  optimizer/
    BestCellAdvisor.kt
    OptimizationEngine.kt
    SpotScorer.kt
ui/
  cells/
    CellsScreen.kt
    CellsViewModel.kt
    EngineerMenu.kt
  components/
    Common.kt
  history/
    HistoryScreen.kt
    HistoryViewModel.kt
  home/
    HomeScreen.kt
    HomeViewModel.kt
    ReportSection.kt
    SettingsLauncher.kt
  speedtest/
    SpeedTestScreen.kt
    SpeedTestViewModel.kt
  spot/
    SpotScreen.kt
    SpotViewModel.kt
  theme/
    Color.kt
    Theme.kt
    Type.kt
util/
  ChartMath.kt
  LteBands.kt
```

## فناوری‌ها

Kotlin، Jetpack Compose، Material 3، فونت وزیرمتن (مجوز OFL؛ [docs/FONTS.md](docs/FONTS.md))، MVVM، Coroutines و Flow، Room، Android Telephony/Connectivity API، Gradle Kotlin DSL، GitHub Actions.

## محدودیت‌های شناخته‌شده

- آنتن اطراف، SINR و اطلاعات CA به مودم و سازنده گوشی بستگی دارد و ممکن است Unknown باشد.
- جدول EARFCN فقط باندهای رایج را دارد.
- آستانه‌های کیفیت سیگنال و امتیاز نقاط، قراردادهای رایج/انتخاب نویسنده‌اند، نه استاندارد رسمی اندروید.
- تنظیمات سرور دلخواه بعد از بستن اپ ذخیره نمی‌شود.
- تاریخ‌ها میلادی نمایش داده می‌شوند.
- رابط فقط فارسی است؛ متن‌ها در کد ثابت‌اند (نه در `strings.xml`).
- آیکون اپ ساده و موقت است.
- بخش‌هایی از اپ (به‌ویژه خواندن مودم، تست سرعت و Migration دیتابیس) هنوز روی گوشی واقعی تأیید نشده‌اند.

</div>
