# CubiX Timer

CubiX Timer is an open-source Android speedcubing timer forked from [TwistyTimer](https://github.com/aricneto/TwistyTimer), created by Ariovaldo Neto and maintained by the TwistyTimer community. CubiX Timer builds on [TwistyTimer 4.7.0](https://github.com/aricneto/TwistyTimer/tree/2fcd6f7d2697a0810f37245ac033f1da12448382).

## Changes on 2026-12-29

- Restored the upstream debug build using AndroidX Preference, AppCompat and a repository mirror scoped to Vintage Chroma. The local tag `twistytimer-working-debug` marks that baseline.
- CubiX Timer uses the application ID `com.cubix.timer`. Debug builds append `.debug`. Each installation has its own solves, preferences and file provider.
- Revised About and license notices, archived the original contributor credits, and removed the original feedback, rating, translation recruitment and donation actions.

## Android dependency migration

- Gradle 9.9.4, Android Gradle Plugin 9.5.3, Java 17 language level and Android API 37. The minimum SDK increased from 16 to 24 for current AndroidX libraries.
- Scrambles use the [WCA TNoodle library](https://github.com/thewca/tnoodle-lib) 0.20.2. Unit tests generate scrambles and SVG diagrams for all eleven existing puzzle types.
- MPAndroidChart 4 uses the MPChartLib module. The app now uses AndroidX for navigation, dialogs and fragment paging. View lookups replace Butter Knife. RGB controls replace the archived color picker.
- The Gradle 9 build still relies on Jetifier and final resource IDs for legacy views and Java switches. Migrate these before adopting Gradle 10.

## Build and test

Use JDK 21 and set ANDROID_HOME to an Android SDK containing Platform 37 and Build Tools 37.0.0. Android 7.0 (API 24) or newer is required on the device. Run the Gradle wrapper from this checkout in PowerShell:

    .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleRelease

The APK is written to app/build/outputs/apk/debug/app-debug.apk.

## Source and credits

The Android Views bottom sheets use the RecessedSheet preset from [TiltingSheet Kotlin](https://github.com/kaustabhws/tilting-sheet-kotlin). The [original MIT notice](app/src/main/res/raw/tilting_sheet_license.txt) is included.

When distributing an APK, make its matching source, build scripts and modifications available under the GPL. The upstream link covers the original version only. This checkout contains the CubiX Timer changes.

- [TwistyTimer contributors](contributors.txt) and [original translators](app/src/main/res/raw/translators)
- [Prisma Puzzle Timer solver license](app/src/main/java/com/aricneto/twistytimer/solver/LICENSE) and [data structure credits](app/src/main/java/com/aricneto/twistytimer/structures/README)
- [Third-party notices](app/src/main/res/raw/notices_app) and [app dependencies](app/build.gradle)

TwistyTimer credits Prisma Puzzle Timer, TNoodle and PlusTimer as inspirations. The inherited code uses TNoodle for scrambles.

# License (GNU GPL v3)

    Copyright (C) 2016  Ariovaldo Neto

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <http://www.gnu.org/licenses/>.

### Interface icons

The app uses [Hugeicons Free](https://hugeicons.com/) paths from [RikkaHub's Compose port](https://github.com/rikkahub/hugeicons-compose/tree/18c1a6fe92a2b4e381397befd3eba9892f9e2686). We converted them to Android vector drawables, increased stroke weights and adapted the selected navigation states and puzzle diagrams.
