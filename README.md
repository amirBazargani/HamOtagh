# هم‌اتاق

برنامهٔ فارسی اندروید برای ثبت درخواست خوابگاه، دعوت از هم‌اتاقی‌ها و مشاهدهٔ پاسخ مستقل هر نفر. نسخهٔ ۱٫۰٫۰ با Kotlin، Jetpack Compose و Material 3 نوشته شده است. در حالت پیش‌فرض تمام داده‌ها در Room روی همان دستگاه می‌مانند. تخصیص اتاق یا تخت در محدودهٔ این برنامه نیست.

<p align="center">
  <img src="docs/screenshots/login.png" width="31%" alt="ورود با حساب آزمایشی">
  <img src="docs/screenshots/home.png" width="31%" alt="خانهٔ سارا">
  <img src="docs/screenshots/create.png" width="31%" alt="انتخاب هم‌اتاقی‌ها">
</p>
<p align="center">
  <img src="docs/screenshots/inbox.png" width="31%" alt="دعوت نیما">
  <img src="docs/screenshots/mine.png" width="31%" alt="درخواست‌های من">
  <img src="docs/screenshots/details.png" width="31%" alt="پاسخ نیما و رها">
</p>

تصویرها از اجرای برنامه روی شبیه‌ساز Android 11 گرفته شده‌اند.

## اجرای گام‌به‌گام در Android Studio

۱. اگر فایل ZIP دارید، آن را کاملاً استخراج کنید. در Android Studio نسخهٔ Meerkat 2024.3.1 یا نسخهٔ سازگار جدیدتر، **File → Open** را بزنید و پوشه‌ای را انتخاب کنید که `gradlew`، `settings.gradle.kts` و سه پوشهٔ `app`، `core` و `server` را کنار هم دارد.

۲. در **Tools → SDK Manager**، از بخش SDK Platforms گزینهٔ **Android 15 / API 35** و از SDK Tools موارد **Android SDK Build-Tools 35.0.0** و **Android SDK Platform-Tools** را نصب کنید. برای شبیه‌ساز، Android Emulator را هم نصب کنید.

۳. در **Settings → Build, Execution, Deployment → Build Tools → Gradle**، گزینهٔ Gradle JDK را روی **JDK 17** قرار دهید. اگر در فهرست نیست از **Download JDK** استفاده کنید. در macOS پنجرهٔ Settings زیر منوی Android Studio است.

۴. **File → Sync Project with Gradle Files** را اجرا کنید. بار اول به اینترنت برای دریافت Gradle 8.11.1 و وابستگی‌های Google Maven و Maven Central نیاز است. نسخه‌های ثبت‌شدهٔ پروژه AGP 8.9.2 و Kotlin 2.1.20 هستند. برای شروع محلی نیازی به کلید، ثبت‌نام یا اجرای سرور ندارید.

۵. در **Tools → Device Manager → Create Virtual Device** یک گوشی و یک تصویر **API 26 یا بالاتر** انتخاب و آن را روشن کنید. تصویر API 30 برای این پروژه آزمایش شده است. برای گوشی واقعی، Developer options و USB debugging را فعال کنید، گوشی را وصل کنید و دسترسی کامپیوتر را روی گوشی تأیید کنید.

۶. از نوار بالای Android Studio، پیکربندی **app** و دستگاه را انتخاب کنید و **Run ▶** را بزنید. باید صفحهٔ «ورود به هم‌اتاق» دیده شود. با لمس نام حساب شماره پر می‌شود و بعد باید «ورود» را بزنید.

۷. برای ساخت APK از Terminal اندروید استودیو فرمان `./gradlew :app:assembleDebug` را اجرا کنید. در PowerShell از `.\gradlew.bat :app:assembleDebug` استفاده کنید. فایل در `app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود. کلید امضای دیباگ در مخزن قرار ندارد. اگر نسخهٔ آماده را نصب کرده‌اید و ساخت محلی به علت تفاوت امضا نصب نمی‌شود، برای حفظ داده‌های قبلی یک شبیه‌ساز دیگر انتخاب کنید. حذف اپ داده‌های Room را پاک می‌کند.

## حساب‌ها و ارائهٔ سریع

| نام | سارا | نیما | رها | پارسا | بهار | آوا |
|---|---|---|---|---|---|---|
| شماره | `1001` | `1002` | `1003` | `1004` | `1005` | `0106` |

- با سارا وارد شوید. در «درخواست جدید» ابتدا `1002` را وارد کنید. «افزودن هم‌اتاقی» را بزنید. برای مشاهدهٔ خطای تکرار، در ردیف دوم `۱۰۰۲` بزنید. سپس آن را به `1003` تغییر دهید. نام‌ها را بازبینی و ثبت نهایی کنید.
- شناسهٔ نمایش‌داده‌شده را یادداشت کنید. در ابتدا هر دو دعوت منتظرند. به خانه برگردید و خارج شوید.
- نیما در «دعوت‌های من» همان دعوت را تأیید کند. خارج شوید و با رها دعوت را رد کنید.
- دوباره با سارا وارد «درخواست‌های من» شوید. همان کارت را باز کنید. دو پاسخ، یک تأیید و خلاصهٔ «دارای پاسخ منفی» دیده می‌شود. بعد از بستن برنامه و ورود دوباره هم نتیجه باقی می‌ماند.

در حالت محلی همهٔ این کارها روی یک نصب انجام می‌شود. شمارهٔ دانشجویی به‌تنهایی فقط برای نمایش با حساب‌های ساختگی مناسب است. [راهنمای چنددستگاهی](docs/ONLINE.md) روش اتصال به سرویس دانشگاه، HTTPS و آزمون آنلاین را شرح می‌دهد.

## ساخت و تست

```sh
./gradlew :app:assembleDebug :app:lintDebug
./gradlew testDebugUnitTest :server:test
./gradlew connectedDebugAndroidTest
```

فرمان آخر به دستگاه متصل نیاز دارد. تست‌های رابط در حالت محلی اجرا می‌شوند. برای تست‌های متصل از شبیه‌ساز آزمایشی استفاده کنید، چون ابزار تست ممکن است اپ را در پایان حذف کند. گزارش‌ها زیر `app/build/reports` و `server/build/reports` تولید می‌شوند. جزئیات نتیجهٔ هر معیار در [گزارش پذیرش](docs/TESTS.md) آمده است.

## راهنمای تغییر

| اگر می‌خواهید این بخش را تغییر دهید | از اینجا شروع کنید |
|---|---|
| اعتبار شماره، اندازهٔ گروه، خلاصه و تصمیم مجاز | [GroupRules.kt](core/src/main/kotlin/ir/dormitory/app/domain/GroupRules.kt) و آزمون‌های GroupRulesTest |
| مدل‌ها و قرارداد نشست | [domain](core/src/main/kotlin/ir/dormitory/app/domain) |
| فهرست نمونه، سه جدول، شاخص‌ها و SQL | [data/local](app/src/main/java/ir/dormitory/app/data/local) |
| تراکنش، ثبت یک‌باره، مجوز و پاسخ | [LocalAccounts.kt](app/src/main/java/ir/dormitory/app/data/repository/LocalAccounts.kt) و [Database.kt](server/src/main/kotlin/ir/dormitory/server/Database.kt) |
| متن، رنگ و اندازه | [strings.xml](app/src/main/res/values/strings.xml) و [Theme.kt](app/src/main/java/ir/dormitory/app/ui/Theme.kt) |
| صفحه‌ها، مؤلفه‌ها و وضعیت | [ui](app/src/main/java/ir/dormitory/app/ui) و [navigation](app/src/main/java/ir/dormitory/app/navigation) |
| ارتباط آنلاین | [کلاینت](core/src/main/kotlin/ir/dormitory/app/data/remote/RemoteAccounts.kt) و [سرویس](server/src/main/kotlin/ir/dormitory/server/Main.kt) |

جریان داده از رویداد UI به ViewModel و سپس مخزن می‌رود. هر ورود مخزن مستقلی برای همان کاربر می‌سازد. با خروج، جریان‌ها قطع می‌شوند و تاریخچهٔ پیمایش آن حساب کنار می‌رود. در نسخهٔ محلی، Room فهرست‌ها را بعد از درج یا پاسخ به‌روز می‌کند. در نسخهٔ آنلاین برای مشاهدهٔ تغییرات سایر دستگاه‌ها از تازه‌سازی استفاده کنید.

درخواست باید حداقل یک مهمان داشته باشد. سقف از تعداد حساب‌های دیگر به دست می‌آید. رد شدن یک دعوت حق پاسخ دیگران را از بین نمی‌برد. نخستین پاسخ قطعی است. هنگام تغییر این قانون، شرط SQL در هر دو مخزن و تست هم‌زمانی را هماهنگ کنید. برای تغییر جدول‌ها نسخهٔ Room را بالا ببرید و Migration اضافه کنید. طرح نسخهٔ اول در `app/schemas` ثبت شده است.

[سند مبنا](Dormitory-Project.md) شامل مثال‌های تغییر برای آینده است. [مجوز فونت وزیرمتن](FONT-LICENSE.txt) همراه فونت‌ها آمده است.
