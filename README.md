# قرآن — MVP آفلاین‌محور

پیاده‌سازی پایه‌ی اندروید با Kotlin، Jetpack Compose و Media3؛ معماری ساده‌ی MVVM/Clean در پکیج `com.tartil.quran`.

## ساختار

```text
app/src/main/
├── AndroidManifest.xml
├── assets/faqih.json             # تایمینگ‌ها؛ قابل جایگزینی با نسخه کامل
├── java/com/tartil/quran/
│   ├── data/TimingRepository.kt
│   ├── playback/QuranPlayerController.kt
│   ├── playback/QuranPlaybackService.kt
│   ├── data/PlaybackPreferences.kt
│   ├── ui/QuranApp.kt
│   └── ui/MainActivity.kt
└── res/values/styles.xml
```

## اجرا

پروژه‌ی Android Studio را باز و با Gradle Sync همگام کنید؛ سپس اپ را روی Android 8+ اجرا کنید. برای آماده‌سازی صوت سوره‌های ۱ و ۲، در محیطی با دسترسی به CDN و FFmpeg دارای `libopus` اجرا کنید: `python3 tools/prepare_faqih_audio.py`. خروجی `{SSS}.opus` تک‌کاناله با بیت‌ریت ۲۴ کیلوبیت‌برثانیه در `app/src/main/assets/audio/` قرار می‌گیرد. فایل‌های موقت MP3 پس از تبدیل حذف می‌شوند. داده کامل تایمینگ را جداگانه در `app/src/main/assets/faqih.json` قرار دهید؛ اسکریپت تایمینگ را از روی صوت حدس نمی‌زند. متن نمونه‌ی سوره‌ها در این MVP فقط نمایشی است و جایگزین داده معتبر قرآن نیست.

کنترل پخش به `MediaSessionService` متصل است، موقعیت پخش با Preferences DataStore ذخیره می‌شود و تایمینگ از فایل JSON خوانده می‌شود. قالب segment همان `[wordStartIndex, wordEndIndex, startMs, endMs]` است.
