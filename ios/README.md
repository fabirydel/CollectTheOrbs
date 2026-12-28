# iPhone version

RoboVM compiles the same Java game (`core/`) to a native iPhone app. This folder has the iOS launcher and services:

- `IOSLauncher`: starts the game, share sheet, audio file mapping
- `IOSDatabaseManager` / `SQLite`: saves, on the SQLite that comes with iOS
- `GameCenter`: leaderboard and achievements
- `robovm.properties`: bundle id, version (`app.version`) and build number (`app.build`)
- `data/`: icon, launch screen, privacy manifest, converted audio

## Build
Use JDK 17 (`export JAVA_HOME=/opt/homebrew/opt/openjdk@17`) and Xcode.

```bash
./gradlew :ios:launchIPhoneSimulator -Probovm.arch=arm64-simulator   # build and run in the simulator
./gradlew :ios:robovmInstall -PsimApp                               # only build the simulator app, into ios/build/simulator/
./gradlew :ios:launchIOSDevice                                       # run on a connected iPhone (needs signing)
./gradlew :ios:createIPA                                             # App Store file (needs signing)
```

After changing art or audio: `tools/ios/audio.sh` (sounds) and `python3 tools/ios/icon.py` (icon).

To see the iPhone layout without a simulator (no exit buttons or ads, menus below the Dynamic Island), run the desktop harness with
`CTO_IOS=1 tools/dev/desktop.sh start`.

## TestFlight
1. Raise `app.build` in `robovm.properties`: Apple takes each number only once.
2. `./gradlew :ios:robovmInstall -Probovm.arch=arm64` leaves the signed app in `build/robovm-build/robovm`. Wait until Gradle has finished: the
   signature comes last.
3. Copy that folder to `Products/Applications/CollectTheOrbs.app` inside an `.xcarchive`, and give the archive an `Info.plist` with
   `ApplicationProperties` (path, bundle id, version, build, team `TZG7E9NQ6A`).
4. `xcodebuild -exportArchive -allowProvisioningUpdates` with the export options `method` = `app-store-connect`, `signingStyle` = `automatic`,
   `teamID` = `TZG7E9NQ6A` and `destination` = `upload` signs it for the App Store and uploads it (`export` only makes the `.ipa`).

## libGDX version
iOS uses a fixed 1.14.3 **snapshot** (see `build.gradle`): apps built with the iOS 27 SDK need the UIScene life cycle, which 1.14.2 does
not have. Snapshots get deleted from the server, so move to the 1.14.3 release as soon as it is out.

## Before the App Store

Needs the Apple account:
- [x] Add the Apple ID in Xcode > Settings > Accounts and create an Apple Development certificate
- [x] Apple Distribution certificate: Xcode manages it in the cloud, so there is no key to keep on the Mac
- [x] Register the bundle id `com.fabirydel.collecttheorbs` with the Game Center capability
- [x] Create the app record in App Store Connect: "Collect The Orbs: Neon Arcade", app id 6852847180
- [x] Development provisioning profile
- [x] App Store provisioning profile (made by Xcode)
- [x] Game Center: leaderboard `high_score` and the 26 achievements, from `store/ios/listing.md` and `store/ios/achievements/`, in English and Spanish (Mexico and Spain).
  They still have to be added to the version that goes to review
- [ ] Paste the listing and answers from `store/ios/listing.md`: App Privacy, age rating, category, price, support and privacy policy links

In the project:
- [ ] App Store link in the shared message (`IOSLauncher.storeUrl`) once the app has a page
- [x] iPhone screenshots: `store/ios/screenshots/` (6.9", 1320 x 2868). `python3 tools/ios/screenshots.py` takes new ones to choose from
- [x] Licence check of the galaxy art: its source was unknown, so all ten galaxies are drawn by `tools/art/galaxies.py`
- [ ] Ads and the "Remove ads" purchase (left out for now, see `hasAds`): there are no current RoboVM bindings for AdMob
- [x] The trophy and leaderboard buttons open Game Center (iPhone SE)
- [x] Sound on a real iPhone (iPhone SE). The game is silent when the iPhone's mute switch is on
- [ ] Finish a run and check that the score and an achievement reach Game Center
- [ ] On a real iPhone: vibration (short pulses, and the rumble that builds before each speed-up)
- [x] First test on a real iPhone (iPhone SE, iOS 17.7.1)
- [x] First build uploaded to TestFlight: 1.0.0 (1)
- [ ] Play the TestFlight build on an iPhone, then App Review
