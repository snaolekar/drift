# Drift: Dodge the Balls

A calm, simple Android game. Drag a glowing light around the field, collect gold stars and keep clear of slowly drifting balls. Every star makes the balls a little faster; a soft ring warns when a ball gets close; you have three lives.

- Two paces: **Gentle** and **Brisk**
- Several players on one phone, each with their own best score per pace
- Light and dark mode (follows the phone)
- Fully offline: **no permissions**, no internet, no ads, no accounts, no data collected

| | |
|---|---|
| Package name | `com.sohammedialabs.drift` |
| Current version | **versionCode 4**, **versionName 1.2.1** (closed testing on Google Play) |
| Min / target / compile SDK | 24 (Android 7.0) / 36 / 36 |
| Developer name on Play | Satyam Media Labs |

## Tech stack

There is no game engine. The game is a single HTML5 page drawn on a `<canvas>` with plain JavaScript, wrapped in a minimal native Android app:

- **Game:** `app/src/main/assets/index.html`, one self-contained file with HTML, CSS and JS. The Baloo 2 font is embedded as a base64 WOFF2 subset, so nothing loads from the network.
- **Android shell (Java, no AndroidX, no dependencies):**
  - `MainActivity.java` shows the page in a full-screen `WebView` with network loads blocked, web storage, file and content access off, and edge-to-edge insets handled. It pauses the game when the app goes to the background.
  - `ScoreStore.java` is an SQLite database (`drift.db`, app-private) for player names and best scores, exposed to the page as `window.DriftStore` through `@JavascriptInterface`. Backups are off (`allowBackup="false"`), so scores never leave the phone.
- **Build:** Gradle 9.9.4 (wrapper included) with Android Gradle Plugin 9.5.3. `android.builtInKotlin=false` stops AGP 9 adding the Kotlin standard library to this Java-only app.

The page also runs in any desktop or mobile browser. Without `window.DriftStore` it keeps players and scores in memory for that session only, which is handy for quick testing:

```bash
open app/src/main/assets/index.html      # macOS; or double-click it
```

## Folder structure

```
drift/
├── app/
│   ├── build.gradle.kts            # app id, versions, signing config
│   └── src/main/
│       ├── AndroidManifest.xml     # no <uses-permission> on purpose
│       ├── assets/index.html       # the whole game
│       ├── java/com/sohammedialabs/drift/
│       │   ├── MainActivity.java
│       │   └── ScoreStore.java
│       └── res/                    # launcher icons, light/dark themes
├── store/
│   ├── listing.md                  # Play Console text, settings, release history
│   ├── privacy-policy.html         # hosted at sohammedialabs.com/drift/privacy
│   └── graphics/                   # icon 512, feature graphic, screenshots
├── prototype/drift-web.html        # original browser prototype (not used by the app)
├── licenses/OFL-Baloo2.txt         # licence for the embedded font
├── keystore.properties.example     # template for release signing (copy, never commit)
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── gradlew, gradlew.bat, gradle/wrapper/
```

## Building

Needs JDK 17 or newer and the Android SDK (Android Studio installs both). Point Gradle at the SDK with `ANDROID_HOME`, or with a `local.properties` file containing `sdk.dir=/path/to/Android/sdk`. Android Studio creates that file for you, and it's git-ignored.

### Debug APK (install on your own phone)

```bash
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The debug build is signed with your machine's debug key, so Android won't install it over the Play version, or the reverse. Uninstall one before installing the other.

### Release AAB (for Google Play)

1. Set up release signing (next section).
2. In `app/build.gradle.kts`, raise `versionCode` (it must be higher than every upload so far: the next one is **5**) and update `versionName`.
3. Build:

   ```bash
   ./gradlew bundleRelease
   # → app/build/outputs/bundle/release/app-release.aab
   ```

4. Upload `app-release.aab` in Play Console, under **Test and release**, on the track you want.

If no key is configured, Gradle prints `Drift: no upload key configured…` and the AAB is unsigned. Play will reject an unsigned bundle.

## Release signing

The app uses **Play App Signing**: Google holds the app signing key, and you sign each upload with your **upload key**.

- **Keystore file:** `drift-upload-key.jks`
- **Key alias:** `upload`
- **Owner:** CN=Satyam, O=Satyam Media Labs, L=Bengaluru, C=IN
- **Certificate SHA-256:** `47:32:F7:3B:9C:D8:C3:1A:B6:09:B6:BE:E5:68:43:48:89:FC:55:73:6D:F3:73:89:2F:AD:AB:D5:A9:C7:B5:8B`

Neither the keystore nor its password is in this repo, and `.gitignore` blocks `*.jks`, `*.keystore`, `keystore.properties` and `key.properties`. `app/build.gradle.kts` reads the signing details from either of these sources, checking the first one first:

1. **`keystore.properties`** in the repo root (git-ignored):

   ```bash
   cp keystore.properties.example keystore.properties
   # then edit: storeFile, storePassword, keyAlias=upload, keyPassword
   ```

   `storeFile` is relative to the repo root, or an absolute path. Keep the `.jks` outside the repo folder, e.g. `../keys/drift-upload-key.jks`.

2. **Environment variables**, which suit CI or a one-off build:

   ```bash
   export DRIFT_STORE_FILE=/path/to/drift-upload-key.jks
   export DRIFT_STORE_PASSWORD='…'
   export DRIFT_KEY_ALIAS=upload            # optional, defaults to upload
   export DRIFT_KEY_PASSWORD='…'            # optional, defaults to the store password
   ./gradlew bundleRelease
   ```

If the upload key is ever lost or leaked, the account owner can ask for an upload key reset in Play Console (**Test and release → App integrity → App signing**). The app itself keeps working, because Google holds the app signing key.

## Store and policy notes

- The privacy policy must stay online at https://sohammedialabs.com/drift/privacy. If the app starts storing or sending anything new, update both the policy and the Data safety form.
- Keep the app permission-free and offline. Adding the `INTERNET` permission, analytics or ads changes the Data safety answers.
- Play listing text and settings are in `store/listing.md`.

## Credits

- Game, Android shell and store graphics: Satyam Media Labs.
- Font: Baloo 2 by Ek Type, SIL Open Font License 1.1 (`licenses/OFL-Baloo2.txt`).
