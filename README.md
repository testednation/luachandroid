<p align="left"><img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" alt="luachandroid icon"></p>

# Luach (Android)

Android Jewish calendar and archival planner application built with Kotlin, Jetpack Compose, and Gradle (`com.aistudio.luach.k7m2vx`, minSdk 24, targetSdk 36).

## Features (from app manifest and resources)

- Hebrew and Gregorian calendar views (`Today`, `Planner`, `Zmanim`, `Life`, `Sync`)
- Local Zmanim, weekly Parasha, and Shabbat candle lighting / Havdalah times (optional coarse location)
- Android Calendar read/write sync (`READ_CALENDAR` / `WRITE_CALENDAR`)
- Shabbat and holiday notifications (`POST_NOTIFICATIONS`) with post-reboot rescheduling (`RECEIVE_BOOT_COMPLETED`)
- Home-screen widget showing today's Hebrew date, weekly Parasha, and Shabbat times

## Build

Requires Android SDK (compileSdk 36) and Gradle wrapper (`./gradlew assembleDebug`).

**Mirrors:** [GitHub](https://github.com/testednation/luachandroid) · [GitLab](https://gitlab.com/ibay770/luachandroid) · [GitFlic](https://gitflic.ru/project/ibay770/luachandroid)
