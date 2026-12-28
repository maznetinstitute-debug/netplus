# NetPulse

A simple Android connectivity and device-wide traffic-rate dashboard (Kotlin, Android 8+). This is not an antivirus or a security scanner. It does not inspect traffic contents, detect malware, block files, or run in the background. Rates use Android TrafficStats total device counters, which can include non-internet traffic. History is kept in memory only. Connectivity validation is Android's own network status, not a guarantee of internet reachability.

## Build APK with GitHub Actions
1. Extract the ZIP and create a GitHub repository. Upload the **contents** of this folder, including `.github/workflows/build.yml`, to the repository root.
2. Open Actions → Build Android APK → Run workflow (or push to main).
3. Open the completed run and download `NetPulse-debug-apk` under Artifacts. Extract the artifact to get `app-debug.apk`.
4. Install on an Android 8 or newer device. Android may ask permission to install from the source you use. This is a debug-signed development APK, not a production release.

Local build: JDK 17, Android SDK 35, Gradle 8.9; run `gradle :app:assembleDebug`.

No network content is collected or uploaded by the app. Build has not been run in this environment.
