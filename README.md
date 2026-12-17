# Minimalist Detox Launcher

An AMOLED-black Android minimalist launcher built with Kotlin and Jetpack Compose, featuring:
- **Home Screen**: Clock & date header, Daily Screen Time progress bar, Digital Detox Away Timer (tracks time spent away from the phone), 8-item vertical favorites list, and a right-edge Niagara-style A–Z app scrubber.
- **Tasks Screen**: `TODAY'S PLAN` and `INBOX` tabs, categorized task rows with completion toggles, floating `+ AddTask` pill button, and a persistent bottom navigation bar (`Tasks`, `Home`, `Calendar`, `Settings`).

## How to Build the APK on GitHub (No Android Studio Required)

1. Unzip `minimalist-detox-launcher.zip` on your computer.
2. Create a new repository on [GitHub](https://github.com/new) (e.g., `minimalist-detox-launcher`).
3. Upload all extracted files and folders (make sure the `.github/workflows/android-apk.yml` folder is included) to the `main` branch.
4. Go to the **Actions** tab in your GitHub repository.
5. Click on the **Build Android Debug APK** workflow (it runs automatically on push, or click **Run workflow**).
6. Once the build completes (usually 2–4 minutes), open the completed run and download **`minimalist-detox-launcher-debug-apk`** under **Artifacts**.
7. Unzip the downloaded artifact and install `app-debug.apk` on your Android device.

> **Note:** To enable live Daily Screen Time tracking, grant **Usage Access** permission when prompted in the app's Settings tab (`Settings -> Apps -> Special app access -> Usage access`).
