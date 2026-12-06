# Collect The Orbs

Android game (also runs on desktop for development) built with libGDX 1.14.2, Java 11 source level. Package `com.fabirydel.collecttheorbs`, Play Store app. Current version in `android/build.gradle` (`versionCode` / `versionName`).

## Modules
- `core/`: all game code (~12.5k lines), package `com.spaceship`:
  - `main/`: screens and flow (`Main`, `Splash`, `MainMenuScreen`, `PlayScreen`, `TutorialFlow`)
  - `objects/`: `GameObject`, `Spaceship`, `Ball` (the orbs)
  - `handlers/`: rendering/effects/UI helpers (`NeonBatch`, `Bloom`, `Fx`, `Starfield`, `Lightning`, `ShipPlume`, `EnergyBar`, `UpgradeBar`, `MechDoor`, ...), asset loading (`GameAssetManager`), tween accessors (`*Accessor`), `ActionResolver` (platform bridge to ads/billing/Play Games)
- `desktop/`: LWJGL3 launcher (`com.spaceship.main.desktop.DesktopLauncher`) plus SQLite `.db` files used on desktop
- `android/`: Android app (AdMob, Play Billing, Play Games v2), assets in `android/assets/` (audio, fonts, ui, `.db` files)
- `tools/`: Python generators for art (`tools/art`), music (`tools/music`), sound effects (`tools/sfx`) and the desktop test harness (`tools/dev/desktop.sh`)
- `store/`: Play Store listing material (icon, feature graphic, screenshots, achievements)
- `docs/index.html`: static web page
- `release-builds/`: signed `.aab` per release, named `collect-the-orbs-<versionName>-<versionCode>.aab`
- `_legacy/`: old code, ignore unless asked

## Build and run
```bash
tools/dev/desktop.sh start                                   # launch desktop build in a Pixel 8 Pro shaped window (448x997)
tools/dev/desktop.sh send "tap 224 400" "wait 1500" "shot menu"   # drive it; screenshots go to /tmp/cto_dev/NAME.png
tools/dev/desktop.sh stop
./gradlew :android:assembleDebug                             # debug APK, installs as "Orbs (dev)" (id suffix .debug)
./gradlew :android:assembleShrunk                            # debug + R8 shrinking, to check shrinking breaks nothing
./gradlew :android:bundleRelease                             # signed release .aab
```
The script uses `JAVA_HOME` if set, else `java` on PATH, else the macOS `java_home -v 17` or Homebrew `openjdk@17`, and runs `gradle :desktop:run` (or `./gradlew` when gradle is not installed). Prefer this harness plus screenshots to verify visual or UI changes instead of reasoning from code.

## Gotchas
- **Java sources are compiled as ISO-8859-1** (`compileJava.options.encoding` in root `build.gradle`). Do not introduce UTF-8 multi-byte characters in `.java` files.
- Sources live directly in `src/` of each module (not `src/main/java`).
- Debug builds use Google's **test** AdMob ids. Never put real ad ids in debug and never tap real ads while developing.
- Release signing reads `~/.collect-the-orbs-signing/keystore.properties`. Never read, print, copy or commit it or any keystore.
- The same set of SQLite `.db` files (`galaxies`, `ships`, `stats`, `upgrades`, `upgradesPrice`, `seleccionsAndNumbers`) exists in both `desktop/` and `android/assets/`. Check both when changing game data, and treat them as binary (inspect with `sqlite3`, never `cat`).
- `app-ads.txt` for AdMob is served from the photography site repo (`fabirydel.github.io`), not here.
- Releasing: bump `versionCode` and `versionName` in `android/build.gradle`, build the release bundle, copy it into `release-builds/` with the naming pattern above, and commit as `Version X.Y.Z (code)`.
- Commit style: one descriptive sentence about the visible change (e.g. "Catching an orb: ripples run around the shield, ...").
- Art, music and sfx are produced procedurally by the Python scripts in `tools/`; change the script and regenerate rather than editing outputs by hand.

## Working efficiently (keeps token use down)
- Never read: `build/`, `.gradle/`, `release-builds/`, `libs/`, `store/`, `_legacy/`, `*.db`, images, audio. Exclude them from searches.
- `PlayScreen.java` and `MainMenuScreen.java` are large. Grep for the symbol, then read only the relevant range.
- Verify with the desktop harness (screenshots) rather than reading whole files to guess at visual behaviour.
- Start a fresh session per feature or fix. Use a cheaper model for small tweaks and keep the top model for design-heavy or hard-debugging work.
