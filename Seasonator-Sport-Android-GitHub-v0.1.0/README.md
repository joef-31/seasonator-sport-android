# MeTV Sport — independent Android build repository

Create a **new private repository** (suggested name `seasonator-sport-android`). Extract the standalone Android repository ZIP into a folder and upload its contents at the repository root, including the hidden `.github` directory. Do not use the GBMF repository. The app ID is permanently `com.seasonator.sport`; the Java namespace is independent of this ID. If you installed an earlier test APK with ID `uk.metv.sport`, this first release is a different app.

## One-time setup

1. In the new repository, go to Settings → Secrets and variables → Actions → Variables. Create repository variable `METV_ORIGIN`, set to the actual deployed Seasonator HTTPS origin (no `/app` or trailing path).
2. Create a dedicated signing key locally. With Java keytool installed, run this in PowerShell (choose a strong password when prompted):

   ```powershell
   keytool -genkeypair -v -keystore sport-release.p12 -storetype PKCS12 -alias sport -keyalg RSA -keysize 3072 -validity 10000
   ```

   Keep a secure offline backup of this file and password. Never upload the actual key to the repository. PKCS12 uses the same password for key and store.
3. Convert it to base64 on your own PC (copies to clipboard):

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path '.\sport-release.p12').Path)) | Set-Clipboard
   ```

4. In Settings → Secrets and variables → Actions → Secrets, add four repository secrets: `SPORT_KEYSTORE_BASE64` (paste clipboard), `SPORT_KEYSTORE_PASSWORD` (your password), `SPORT_KEY_ALIAS` (`sport`), `SPORT_KEY_PASSWORD` (same password). Clear the clipboard afterwards with `Set-Clipboard -Value ''`. Do not reuse GBMF credentials. Do not send passwords or base64 keys in chat.
5. Actions → Build MeTV Sport APK → Run workflow. On success, download `MeTV-Sport-signed-APK` from Artifacts. Extract the APK and install on your Android device. No Android Studio is needed. GitHub Actions builds with JDK 17, Gradle 8.9 and Android SDK 35.

## Publish to Seasonator

Copy both files from the extracted build artifact (APK and release.json) into `public/app/downloads/` in your full Seasonator deployment folder. Run `deploy.bat`. The existing `/app/install` page provides direct APK and PWA installation instructions. Keep both files when deploying subsequent website releases. Do not publish debug APKs. This uses existing static asset hosting, not R2; an R2 publication workflow can be added later.

## Rebrand later

Change Android label/icon, public web branding and notification branding, but keep application ID, signing key, website origin and web app storage keys stable. Increase versionCode on every native update; change versionName as appropriate. The workflow derives publication metadata from Gradle. The current display name and APK filename remain MeTV Sport until the future rebrand. No push notifications are implemented yet. GitHub compilation and device testing remain to be performed.
