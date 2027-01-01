<h1 align="center">CubiX Timer</h1>

<p align="center">
  <img src="docs/images/cubix-timer-banner.png" width="850" alt="CubiX Timer in Hazy Blues, showing the timer and solve graph" />
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.cubix.timer">
    <img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png" width="180" alt="Get CubiX Timer on Google Play" />
  </a>
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.cubix.timer">Google Play listing</a>
  · <a href="#features">Features</a>
  · <a href="#credits">Credits</a>
</p>

CubiX Timer is an open-source Android speedcubing timer for physical twisty puzzles. Time solves on your phone or with a compatible Bluetooth timer, keep a solve history, and track your progress across sessions.

CubiX Timer is a fork of [TwistyTimer 4.7.0](https://github.com/aricneto/TwistyTimer/tree/2fcd6f7d2697a0810f37245ac033f1da12448382) by Ariovaldo Neto and the [TwistyTimer community](https://github.com/aricneto/TwistyTimer).

## Features

- **Bluetooth timing** — Connect a compatible GAN or QiYi timer and save results automatically. Switch between phone and hardware timing while the timer stays connected.
- **Solve history** — Organize solves by puzzle, category, and session. Review scrambles, search comments, apply penalties, and archive sessions.
- **Statistics** — Track personal bests, rolling averages, and consistency. Compare your current session with your overall results.
- **Scrambles and practice** — Generate scrambles and diagrams for events including 3×3, Clock, and FTO. Use cross hints or practice OLL and PLL with selectable orientations.
- **Themes and backups** — Choose a theme, customize timer and puzzle colors, and export your solve history.

<p align="center">
  <a href="docs/images/bluetooth-timing.png"><img src="docs/images/bluetooth-timing.png" width="240" alt="Bluetooth timer support" /></a>
  <a href="docs/images/solve-statistics.png"><img src="docs/images/solve-statistics.png" width="240" alt="Solve graph and statistics" /></a>
  <a href="docs/images/app-themes.png"><img src="docs/images/app-themes.png" width="240" alt="Available CubiX Timer themes" /></a>
</p>

## Feedback

[Report a bug or suggest a feature](https://github.com/kaustabhws/cubix-timer/issues).

## Credits

- **TwistyTimer** by Ariovaldo Neto and the upstream [contributors](contributors.txt) and [translators](app/src/main/res/raw/translators).
- **TNoodle** provides scramble generation. [WCA TNoodle library](https://github.com/thewca/tnoodle-lib)
- **TiltingSheet Kotlin** provides the RecessedSheet preset used by the Android bottom sheets. [Source](https://github.com/kaustabhws/tilting-sheet-kotlin) · [MIT notice](app/src/main/res/raw/tilting_sheet_license.txt)
- **Hugeicons Free** provides icons adapted from [RikkaHub’s Compose port](https://github.com/rikkahub/hugeicons-compose/tree/18c1a6fe92a2b4e381397befd3eba9892f9e2686) into Android vector drawables.

TwistyTimer also credits Prisma Puzzle Timer, TNoodle, and PlusTimer as inspirations. See the [Prisma solver license](app/src/main/java/com/aricneto/twistytimer/solver/LICENSE), [data structure credits](app/src/main/java/com/aricneto/twistytimer/structures/README), and [third-party notices](app/src/main/res/raw/notices_app).

## License

TwistyTimer copyright © 2016 Ariovaldo Neto. CubiX Timer is distributed under the GNU General Public License, version 3 or later, without warranty. When distributing a build, provide its corresponding source and build scripts under the GPL. [Full license](LICENSE.txt)
