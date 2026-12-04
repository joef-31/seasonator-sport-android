# MeTV Sport 0.1.1 — Android push pilot

Seasonator 0.8.8.1. Same Android package ID `com.seasonator.sport`, signing key and existing GitHub repository. Do not create a new key or repository. No country-data migration. PWA remains available but Web Push is not part of this pilot.

## One-time Firebase setup
1. Open https://console.firebase.google.com/ and create a separate project (e.g. Seasonator Sport). Analytics is optional; decline it if not needed.
2. Register an Android app with package name `com.seasonator.sport` (case sensitive). Download `google-services.json`. No SHA fingerprint is needed for basic FCM.
3. In the existing MeTV Sport GitHub repository, Settings > Secrets and variables > Actions > Secrets, create `FIREBASE_ANDROID_CONFIG` and paste the **entire contents** of `google-services.json`. Existing `METV_ORIGIN` variable and four `SPORT_*` signing secrets remain unchanged.
4. Firebase Project settings > Service accounts > Generate new private key. Save that separate JSON securely. It contains a private key: never upload it to GitHub or paste it into chat. Ensure Firebase Cloud Messaging API (v1) is enabled under Project settings > Cloud Messaging.
5. From the extracted FULL Seasonator folder, deploy with `deploy.bat`. Set the Worker secret in PowerShell (replace path with actual downloaded service account filename):

    Get-Content -Raw "$env:USERPROFILE\Downloads\YOUR-SERVICE-ACCOUNT.json" | npx.cmd wrangler secret put FCM_SERVICE_ACCOUNT

The secret command targets the Worker in the current `wrangler.toml`. Confirm the correct account and Worker. No secret is embedded in the ZIP.

## Android update
Extract the standalone Android ZIP to a fresh folder, upload its **contents** to the root of the existing `seasonator-sport-android` repository, including `.github/workflows/build-apk.yml`. Commit replacements on main. Do not upload the previous signing key. Run Actions > Build MeTV Sport APK > Run workflow. Download the signed APK artifact, unzip and install `MeTV-Sport-0.1.1.apk` over the old app. Retain the existing signing key and password. The APK can also be published with its generated release.json using the existing distribution instructions.

## Test
- On Android, open Settings in the app, enable notifications, grant Android permission and wait until the panel says connected. Favourite tomorrow's team, competition or individual fixture. Choose alert types.
- Sign into the Seasonator website administration as `platform`. Click **Send test notification**. This sends a data message to all opted-in Android installations, not just yours. Check the phone while the app is closed normally or the screen is locked. Do not Android force-stop the app; this can block FCM until opened again.
- Make sure tomorrow's fixture has a scheduled kickoff and is in auto mode (or already has imported result and timed events). The rollover currently creates fixtures in import/manual mode; set auto on the intended fixture if necessary, before kickoff.
- The existing one-minute Worker cron scans scheduled match timelines, sends kickoff, goals, red cards, half-time and full-time when due, and records sent IDs in R2. Android filters the public event topic locally against favourites and chosen event types, and suppresses duplicate IDs. It is not a per-device delivery backend yet. Test messages ignore favourites but respect opt-in. A five-minute catch-up window prevents replay of historical events. FCM topic delivery and Worker cron can be delayed; this is not a guaranteed real-time delivery system. Do not use force-stop as a test of ordinary background behaviour.
- Notification tap opens the match page (test opens Settings). Existing simulated results are not changed.

## Verification limits
Node tests validate timed event selection and the existing application tests. No real Firebase credentials are included; Android compilation, FCM delivery, production cron resource usage and device behaviour must be verified in the user's environments. The existing R2 country-document architecture and cron limits remain a scaling constraint. PWA push and individually scoped server-side subscriptions are deferred.
