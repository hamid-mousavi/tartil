# راهنمای بیلد و انتشار نسخه Release (ترتیل)

این سند مراحل خروجی گرفتن محلی، امضای نهایی (Signing)، بهینه‌سازی حجم با **R8** و انتشار خودکار از طریق **GitHub Actions** را توضیح می‌دهد.

---

## ۱. بهینه‌سازی‌های فعال‌شده در نسخه Release

در فایل `app/build.gradle.kts` و `app/proguard-rules.pro` موارد زیر فعال هستند:

- **R8 Code Shrinking (`isMinifyEnabled = true`)**: حذف کدهای بلااستفاده Kotlin/AndroidX/Media3 و بهینه‌سازی بایت‌کد.
- **Resource Shrinking (`isShrinkResources = true`)**: حذف منابع و drawableهای بلااستفاده.
- **فیلتر زبان‌ها (`localeFilters += listOf("fa", "ar", "en")`)**: حذف ترجمه‌های اضافی کتابخانه‌ها.
- **عدم فشرده‌سازی مجدد فایل‌های صوتی (`noCompress += listOf("opus")`)**: جلوگیری از فشار اضافی روی فایل‌های Opus و بهبود سرعت جست‌وجو (Seek) هنگام پخش آفلاین.
- **پاک‌سازی فونت‌ها و وابستگی‌های بلااستفاده**: فقط فونت کامل **Scheherazade New** (دارای تمام حروف و اعراب قرآن) و **Vazirmatn** (کامل فارسی) در پروژه نگهداری شده‌اند.

---

## ۲. خروجی گرفتن محلی (Local Build)

> پیش‌نیاز: نصب **JDK 17** و **Android SDK**.

۱. اجرای تست‌های واحد و هم‌ترازی کلمه‌به‌کلمه (۶٬۲۳۶ آیه برای هر سه قاری):
```bash
./gradlew :app:testDebugUnitTest
```

۲. ساخت نسخه **APK** (برای نصب مستقیم روی گوشی):
```bash
./gradlew :app:assembleRelease
```
مسیر خروجی:
```text
app/build/outputs/apk/release/app-release.apk
```

۳. ساخت نسخه **AAB** (برای انتشار در گوگل‌پلی):
```bash
./gradlew :app:bundleRelease
```
مسیر خروجی:
```text
app/build/outputs/bundle/release/app-release.aab
```

> فایل خروجی بیلد اخیر نیز با نام `tartil-release.apk` در ریشه پروژه کپی می‌شود.

---

## ۳. ساخت کلید امضای انتشار (Release Keystore)

برای انتشار عمومی در گوگل‌پلی یا کافه‌بازار/مایکت یک کلید اختصاصی بسازید (**این فایل را در گیت کامیت نکنید**):

```bash
keytool -genkeypair -v \
  -keystore tartil-release.jks \
  -alias tartil \
  -keyalg RSA -keysize 2048 -validity 10000
```

تبدیل کلید به Base64 جهت قرار دادن در Secrets گیت‌هاب:

```bash
# Linux / macOS
base64 -w 0 tartil-release.jks

# macOS (در صورت نبود -w)
base64 -i tartil-release.jks | tr -d '\n'
```

---

## ۴. تنظیم Secrets در GitHub Actions

در ریپازیتوری گیت‌هاب به مسیر زیر بروید:

**Settings → Secrets and variables → Actions → New repository secret**

و این ۴ مقدار را تعریف کنید:

| نام Secret | توضیح |
| :--- | :--- |
| `KEYSTORE_BASE64` | خروجی Base64 فایل `tartil-release.jks` |
| `KEYSTORE_PASSWORD` | رمز Keystore |
| `KEY_ALIAS` | نام Alias (مثلاً `tartil`) |
| `KEY_PASSWORD` | رمز کلید (در صورت یکی بودن، همان `KEYSTORE_PASSWORD`) |

> اگر این ۴ Secret تنظیم نشده باشند، ورکفلو همچنان فایل‌های APK و AAB را با امضای پیش‌فرض می‌سازد تا بیلد CI متوقف نشود.

---

## ۵. انتشار نسخه جدید با GitHub Actions

فایل ورکفلو در مسیر `.github/workflows/release.yml` قرار دارد و به دو روش اجرا می‌شود:

### روش اول: پوش کردن تگ نسخه (پیشنهادی)
```bash
git tag v1.0.0
git push origin v1.0.0
```
با این کار به‌صورت خودکار:
1. تست‌های واحد (`testDebugUnitTest`) اجرا می‌شوند.
2. فایل‌های `tartil-release.apk` و `tartil-release.aab` با R8 ساخته و امضا می‌شوند.
3. یک **GitHub Release** جدید ساخته شده و هر دو فایل به آن پیوست می‌شوند.

### روش دوم: اجرای دستی
از تب **Actions → Release Build → Run workflow** روی گیت‌هاب می‌توانید بیلد دستی بگیرید (با وارد کردن `release_tag` مانند `v1.0.0`، انتشار نیز ساخته می‌شود).

---

## ۶. افزودن باقی فایل‌های صوتی آفلاین (شیخ محمد الفقیه)

فایل‌های Opus مونو (24 kbps) را با نام‌گذاری سه‌رقمی (`001.opus` تا `114.opus`) داخل مسیر زیر قرار دهید:

```text
app/src/main/assets/audio/
```

برنامه به‌صورت خودکار هر سوره‌ای را که داخل این پوشه باشد از روی حافظه داخلی پخش می‌کند و برای آن دکمه دانلود نشان نمی‌دهد.

**نکته درباره گوگل‌پلی:**
سقف حجم ماژول پایه در Google Play برابر **۲۰۰ مگابایت** است. در حال حاضر ۴۶ سوره داخل اپ قرار دارد (حدود ۳۸ مگابایت). هنگام اضافه شدن کامل ۱۱۴ سوره (حدود ۲۲۷ مگابایت با 24 kbps)، برای انتشار روی پلی‌استور یا از **Play Asset Delivery** استفاده کنید یا بیت‌ریت را به **16 kbps** (حدود ۱۵۲ مگابایت) کاهش دهید. برای انتشار مستقیم APK یا بازار/مایکت مشکلی از نظر سقف ۲۰۰ مگابایتی وجود ندارد.
