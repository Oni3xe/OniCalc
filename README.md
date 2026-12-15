# OniCalc

A private, offline calculator for Android with a cyberpunk HUD look.

OniCalc is part of the **Oni suite**, a set of Android apps built on [ChromeKit](https://github.com/Oni3xe/ChromeKit), so it shares its look and themes with OniLauncher and the other Oni apps.

<p align="center"><img src="docs/screenshots/calculator.webp" alt="OniCalc main screen" width="260"></p>

## Features

- **Exact math**: numbers are decimals built from what you type, so `0.1+0.2` is `0.3`. Non-terminating division rounds to 34 significant digits.
- **Usual precedence** with parentheses, and implicit multiplication: `2(3+4)` is 14.
- **Live result** under the expression while you type. Tap it to keep it.
- **Percent like a desk calculator**: `50+10%` is 55, `200×10%` is 20, `10%` alone is 0.1.
- **`±`, `C`, `AC` and backspace**, and `=` closes any open parentheses for you.
- **Clear errors**: division by zero shows `!! DIV/0` instead of crashing.
- **History** of your last 20 results, in memory only. Tap one to continue from it.
- **Themes, glass and shadow** in Settings, or follow the theme of OniLauncher.

## Privacy

- No internet permission. No ads, analytics or crash reporting.
- Nothing you type is saved to disk or backed up. History is gone when the app closes.
- The only stored setting is your theme choice.

## Install

Download the latest APK from the [GitHub releases page](https://github.com/Oni3xe/OniCalc/releases/latest). F-Droid and Play Store releases are planned.

Runs on Android 8.0+ (minSdk 26).

## Build

Requirements: JDK 21 and Android SDK platform 37.

```bash
git clone --recurse-submodules https://github.com/Oni3xe/OniCalc.git
cd OniCalc
./gradlew assembleDebug         # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest     # unit tests
./gradlew lintDebug             # lint
```

Already cloned without submodules? Run `git submodule update --init`.

### ChromeKit

[ChromeKit](https://github.com/Oni3xe/ChromeKit) is a git submodule at `chromekit/`, pinned to v1.6.0. It provides the design tokens, themes, fonts and shared HUD components. The token files listed in [`chromekit.json`](chromekit.json) are generated, so don't edit them by hand:

```bash
python3 chromekit/tools/gen_tokens.py --config chromekit.json --root .            # regenerate
python3 chromekit/tools/gen_tokens.py --config chromekit.json --root . --check    # verify
python3 chromekit/tools/check_standard.py --config chromekit.json --root .        # design rules
```

## License

OniCalc is free software under the [GNU General Public License v3.0](LICENSE).

The Rajdhani and JetBrains Mono fonts come with ChromeKit under the SIL Open Font License 1.1 (see `chromekit/fonts/`).

The OniCalc name and logo are not covered by the licence. If you publish a fork, please give it a different name and icon.
