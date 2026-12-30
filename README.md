# Shopping list and Menu

Offline UK shopping list and daily menu manager built with Jetpack Compose, Material 3, and local Room storage. Supports **Food** and **COSHH** shopping lists with colourful category cards, automatic shopping list creation whenever you add a day's menu, and one-tap ingredient syncing. No internet permission, no sign-up, and no login required.

## Download the APK via GitHub Actions

1. Open the **Actions** tab in this repository.
2. Select the latest **Build BasketGrid APK** workflow run (or click **Run workflow**).
3. Scroll to **Artifacts** and download **`basketgrid-apk`**.
4. Unzip the downloaded file to get **`app-debug.apk`** and install it on your Android device.

## Build locally (Android Studio)

1. Open this folder in Android Studio and let Gradle sync.
2. In the terminal, create the debug keystore if it doesn't exist:
   ```bash
   keytool -genkeypair -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```
3. Run **Build → Generate App Bundles or APKs → Generate APKs** (or `./gradlew :app:assembleDebug`).
