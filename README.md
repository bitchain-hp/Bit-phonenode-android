# Bit PhoneNode (Android APK Starter)

Proyek awal APK native Android untuk **Bit (BIT)** (`bit...`, `BIT-PHONENODE-V1`) dengan parameter:
- Max Supply: `2,100,000 BIT`
- Halving Interval: `7,000` blok
- Block Reward Awal: `10 BIT`

Menggunakan **Android Nearby Connections API** (`ForegroundService`) tanpa browser, tanpa Termux, dan tanpa server Cloudflare.

## Cara Build APK
1. **GitHub Actions (tanpa PC berat):** push folder ini ke repo GitHub lalu jalankan workflow `Build Bit PhoneNode APK` dan unduh artifact `app-debug.apk`.
2. **Android Studio:** buka folder proyek, sync Gradle, lalu pilih `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
