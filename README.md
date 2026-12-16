# مالیار (Maliyar)

**مالیار** یک اپلیکیشن ساده، آفلاین و متن‌باز برای مدیریت امور مالی شخصی به زبان فارسی است؛
با رابط راست‌به‌چپ، تقویم هجری شمسی (جلالی)، اعداد فارسی و واحد پول تومان.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Persian](https://img.shields.io/badge/UI-Persian%20(RTL)-0E7C6B)
![License](https://img.shields.io/badge/License-MIT-green.svg)
[![CI](https://github.com/Amirem24/maliyar/actions/workflows/ci.yml/badge.svg)](https://github.com/Amirem24/maliyar/actions/workflows/ci.yml)

## امکانات

- **داشبورد**
  - کارت موجودی کل با گرادیان
  - خلاصه درآمد و هزینه ماه جاری
  - کارت کوچک هر حساب با موجودی همان حساب
  - نمودار حلقه‌ای (دونات) هزینه‌های ماه به تفکیک دسته‌بندی، همراه با درصد تغییر نسبت به ماه قبل
  - ۵ تراکنش آخر
- **تراکنش‌ها**
  - ثبت سریع درآمد و هزینه با صفحه‌کلید اختصاصی داخل برنامه
  - انتخاب دسته‌بندی، حساب، تاریخ (با تقویم جلالی) و توضیح اختیاری
  - ویرایش و حذف تراکنش (حذف با امکان بازگردانی از طریق Snackbar)
  - جستجو در توضیحات، دسته‌بندی، حساب و مبلغ (با ارقام فارسی یا انگلیسی) و فیلتر بر اساس نوع تراکنش (همه / هزینه / درآمد)
  - نمایش گروه‌بندی‌شده بر اساس روز
- **حساب‌های متعدد**
  - حساب‌های مختلف (نقدی، بانکی، کارت‌به‌کارت و ...) با رنگ و موجودی اولیه دلخواه
  - موجودی هر حساب به‌صورت خودکار از روی تراکنش‌ها محاسبه می‌شود
  - حذف حساب دارای تراکنش یا آخرین حساب مجاز نیست
  - در اولین اجرا حساب «نقدی» به‌صورت پیش‌فرض ساخته می‌شود
- **دسته‌بندی‌ها**
  - دسته‌بندی‌های پیش‌فرض هزینه (خوراک، خرید، حمل‌ونقل، خانه، سلامتی، سرگرمی، آموزش، قبوض، پوشاک، سفر، قهوه، سایر) و درآمد (حقوق، فروش، هدیه، سرمایه‌گذاری، سایر)
  - افزودن، ویرایش و حذف دسته‌بندی با انتخاب آیکون و رنگ
  - دسته‌بندی «سایر» قابل حذف نیست و تراکنش‌های دسته‌بندی حذف‌شده به آن منتقل می‌شوند
- **پشتیبان‌گیری و بازیابی**
  - پشتیبان کامل به قالب JSON از طریق انتخابگر فایل سیستم (SAF) — بدون نیاز به مجوز حافظه
  - بازیابی با اعتبارسنجی کامل و جایگزینی اتمیک همه داده‌ها
  - خروجی CSV از تراکنش‌ها (با BOM در ابتدای فایل برای نمایش صحیح فارسی در Excel)
- **ظاهر و تجربه کاربری**
  - تم روشن، تیره و هماهنگ با سیستم
  - فونت [وزیرمتن](https://github.com/rastikerdar/vazirmatn)
  - تاریخ شمسی، اعداد فارسی و قالب‌بندی قیمت به تومان
  - طراحی Material 3 با Jetpack Compose
- **حریم خصوصی**
  - کاملاً آفلاین؛ برنامه هیچ مجوزی (حتی اینترنت) درخواست نمی‌کند
  - `allowBackup=false`؛ پشتیبان‌گیری فقط به‌صورت دستی و با کنترل کاربر انجام می‌شود

## دریافت و نصب

- حداقل نسخه اندروید: **۸٫۰ (API 26)**
- فایل APK را می‌توانید از بخش [Releases](https://github.com/Amirem24/maliyar/releases) دریافت کنید.
- برای نصب، اجازه «نصب از منابع ناشناس» را برای مرورگر یا فایل‌منیجر خود فعال کنید.

## ساخت از سورس

### پیش‌نیازها

- **JDK 17**
- **Android SDK** با Platform `android-35` و Build-Tools `35.0.0` (یا Android Studio با همین تنظیمات)
- مسیر SDK را یا با متغیر محیطی `ANDROID_HOME` مشخص کنید یا در فایل `local.properties` (که نادیده گرفته می‌شود) بنویسید:

```properties
sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
```

### دستورها

در لینوکس/مک:

```bash
# ساخت APK دیباگ
./gradlew :app:assembleDebug

# اجرای تست‌های واحد و Lint
./gradlew :app:testDebugUnitTest :app:lintDebug
```

در ویندوز:

```powershell
.\gradlew.bat :app:assembleDebug
```

خروجی APK دیباگ در مسیر `app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود.

### ساخت نسخه Release با امضای دیجیتال (به‌صورت محلی)

برای ساخت نسخه Release (با فعال‌سازی R8 برای کوچک‌سازی و حذف کدهای بلااستفاده) این متغیرهای محیطی را تنظیم کنید:

| متغیر | توضیح |
| --- | --- |
| `KEYSTORE_FILE` | مسیر فایل کلید امضا (`.keystore` یا `.jks`) |
| `KEYSTORE_PASSWORD` | رمز انبار کلید |
| `KEY_ALIAS` | نام مستعار کلید |
| `KEY_PASSWORD` | رمز کلید |

```bash
./gradlew :app:assembleRelease
```

اگر این متغیرها تنظیم نشوند، خروجی Release بدون امضا خواهد بود و برای نصب قابل استفاده نیست.

## GitHub Actions (CI/CD)

مخزن شامل دو گردش‌کار در پوشه `.github/workflows` است:

### ۱. یکپارچه‌سازی مداوم — `ci.yml`

- **زمان اجرا:** هر `push` یا `pull request` روی شاخه `main` (و اجرای دستی)
- **مراحل:** نصب JDK 17، اجرای `testDebugUnitTest`، `lintDebug` و `assembleDebug`
- **خروجی‌ها (Artifacts):** گزارش تست‌ها، گزارش Lint و فایل `maliyar-debug-apk`

### ۲. انتشار نسخه — `release.yml`

- **زمان اجرا:** با push شدن تگ‌های `v*` (مثلاً `v1.0.0`)
- ابتدا تست‌های واحد اجرا می‌شوند.
- اگر Secretها تنظیم شده باشند، APK امضاشده Release ساخته و با نام `Maliyar-v1.0.0.apk` منتشر می‌شود.
- اگر Secretها تنظیم نشده باشند، به‌جای خطا، APK دیباگ با نام `Maliyar-v1.0.0-debug.apk` منتشر می‌شود تا گردش‌کار همیشه خروجی قابل نصب داشته باشد (در گزارش اجرا هشدار ثبت می‌شود).
- تگ‌های دارای خط تیره (مثل `v1.0.0-beta.1`) به‌صورت پیش‌انتشار (Pre-release) علامت‌گذاری می‌شوند.

برای انتشار یک نسخه جدید:

```bash
# ابتدا versionCode و versionName را در app/build.gradle.kts به‌روزرسانی کنید
git tag v1.0.0
git push origin v1.0.0
```

### تنظیم Secretهای امضای نسخه

در مخزن گیت‌هاب به مسیر **Settings → Secrets and variables → Actions** بروید و این چهار Secret را اضافه کنید:

| نام Secret | مقدار |
| --- | --- |
| `KEYSTORE_BASE64` | محتوای Base64 فایل کلید امضا |
| `KEYSTORE_PASSWORD` | رمز انبار کلید |
| `KEY_ALIAS` | نام مستعار کلید |
| `KEY_PASSWORD` | رمز کلید |

ساخت کلید امضا:

```bash
keytool -genkeypair -v -keystore release.keystore -alias maliyar -keyalg RSA -keysize 2048 -validity 10000
```

تبدیل فایل کلید به Base64:

```bash
# لینوکس
base64 -w0 release.keystore

# مک
base64 -i release.keystore

# ویندوز (PowerShell)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore"))
```

> **نکته امنیتی:** فایل کلید و رمزهای آن را هرگز در مخزن قرار ندهید. فایل‌های `*.keystore` و `*.jks` در `.gitignore` قرار دارند. کلید امضا را در جای امن نگه دارید؛ بدون آن نمی‌توانید نسخه‌های بعدی را با همان امضا به‌روزرسانی کنید.

## پشتیبان‌گیری و بازیابی

### قالب JSON

فایل پشتیبان یک شیء JSON با ساختار زیر است:

```json
{
  "app": "maliyar",
  "version": 1,
  "exportedAt": 1760000000000,
  "accounts": [
    { "id": 1, "name": "نقدی", "initialBalance": 0, "color": 0, "createdAt": 0 }
  ],
  "categories": [
    { "id": 1, "name": "خوراک", "type": "expense", "icon": "restaurant", "color": 0, "isFallback": false, "createdAt": 0 }
  ],
  "transactions": [
    { "id": 1, "type": "expense", "amount": 120000, "categoryId": 1, "accountId": 1, "note": "ناهار", "dateEpochDay": 20700, "createdAt": 0 }
  ]
}
```

- مبالغ به‌صورت عدد صحیح و بر حسب **تومان** ذخیره می‌شوند.
- تاریخ‌ها به‌صورت `dateEpochDay` (روزهای سپری‌شده از ۱۹۷۰-۰۱-۰۱ میلادی) ذخیره می‌شوند و در رابط کاربری به تاریخ جلالی نمایش داده می‌شوند.
- **بازیابی، همه داده‌های فعلی برنامه را با محتوای فایل پشتیبان جایگزین می‌کند** (به‌صورت یک تراکنش دیتابیسی). فایل‌های نامعتبر رد می‌شوند و ارجاع‌های تراکنش به حساب یا دسته‌بندی ناموجود اصلاح می‌شوند.

### خروجی CSV

فایل CSV با کدگذاری UTF-8 (همراه با BOM برای نمایش صحیح در Excel) و ستون‌های زیر ساخته می‌شود:

`تاریخ، نوع، دسته‌بندی، حساب، مبلغ (تومان)، توضیح`

## ساختار پروژه

```text
maliyar/
├── .github/
│   ├── workflows/ci.yml          # تست، Lint و ساخت APK دیباگ
│   ├── workflows/release.yml     # انتشار نسخه با تگ v*
│   └── dependabot.yml            # به‌روزرسانی خودکار وابستگی‌ها
├── app/src/main/java/com/maliyar/app/
│   ├── MainActivity.kt
│   ├── MaliyarApp.kt             # Application و راه‌اندازی DI دستی
│   ├── data/                     # Room (Entity, DAO, Database)، Repository، پشتیبان‌گیری
│   ├── di/                       # AppContainer
│   ├── ui/
│   │   ├── dashboard/            # داشبورد و نمودار حلقه‌ای
│   │   ├── transactions/         # فهرست، جستجو و فیلتر تراکنش‌ها
│   │   ├── editor/               # فرم ثبت/ویرایش تراکنش
│   │   ├── settings/             # تنظیمات، حساب‌ها، دسته‌بندی‌ها، پشتیبان‌گیری
│   │   ├── components/           # اجزای مشترک و تقویم جلالی
│   │   └── theme/                # رنگ‌ها، تایپوگرافی و تم Material 3
│   └── util/                     # جلالی، قالب‌بندی، محاسبات مالی، پیش‌فرض‌ها
├── app/src/test/                 # تست‌های واحد (JUnit 4)
├── gradle/libs.versions.toml     # کاتالوگ نسخه‌های وابستگی‌ها
└── LICENSE
```

## سفارشی‌سازی

- **نام برنامه:** فایل `app/src/main/res/values/strings.xml`
- **شناسه برنامه (applicationId):** مقدار `applicationId` در `app/build.gradle.kts` (و در صورت تمایل نام پکیج‌ها). اگر قصد انتشار در Google Play را دارید، شناسه‌ای یکتا با دامنه خودتان انتخاب کنید.
- **نسخه برنامه:** `versionCode` و `versionName` در `app/build.gradle.kts`
- **رنگ‌ها و تم:** `app/src/main/java/com/maliyar/app/ui/theme/Theme.kt`
- **دسته‌بندی‌های پیش‌فرض:** `app/src/main/java/com/maliyar/app/util/Presets.kt`

> در حال حاضر متن‌های فارسی رابط کاربری به‌صورت مستقیم در کد Compose نوشته شده‌اند و فقط نام برنامه در `strings.xml` قرار دارد. برای بومی‌سازی چندزبانه در آینده می‌توان آن‌ها را به منابع رشته‌ای منتقل کرد.

## مشارکت

از گزارش خطا (Issue) و ارسال Pull Request استقبال می‌شود. لطفاً پیش از ارسال تغییرات، تست‌ها و Lint را به‌صورت محلی اجرا کنید:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

## مجوز

این پروژه تحت مجوز [MIT](LICENSE) منتشر شده است.

فونت وزیرمتن استفاده‌شده در برنامه تحت مجوز [SIL Open Font License 1.1](https://openfontlicense.org) است.
