# Have you taken your meds?

Version 1.2.2 · Live app: https://junnie-jr.github.io/Meds/

A medicine reminder and tracker built around the FDA Philippines drug list (34,627 products).
It runs entirely in the browser. Nothing is sent to a server, and your data stays on your device.

## Features
- Search by generic or brand name, shown as a sortable table (Generic, Brand, Strength, Form, Class, Manufacturer, Reg No., Expiry).
- Repeat every 4, 6, 8, 12 or 24 hours, or any custom hours and minutes.
- Alarm with sound, vibration and a notification. Medicines that need a meal ask "Have you eaten?" and postpone 30 minutes if not.
- Next dose is calculated from the time you actually took the medicine.
- Calendar of doses taken, plus backup and restore as a JSON file. In the Android app the backup is saved to your Downloads folder.
- **Care tab:** reminders for routines such as medicated shampoo, with days that rotate each week so you never use it two days in a row.
- Installable on a phone and works offline.

## Files
| File | Purpose |
|---|---|
| `index.html` | The whole app, including the drug data |
| `manifest.webmanifest` | Lets phones install it as an app |
| `sw.js` | Offline cache (change `CACHE` when you release an update) |
| `icons/` | App icons |
| `.nojekyll` | Tells GitHub Pages to serve the files as they are |
| `tools/update_data.py` | Refreshes the drug list from a newer FDA CSV |

## Publish on GitHub Pages
1. Sign in at github.com and choose **New repository**. Name it, for example, `Meds`, set it to **Public**, and create it.
2. Choose **Add file, Upload files**, drag in everything from this folder (including the `icons` and `tools` folders and `.nojekyll`), and select **Commit changes**.
3. Open **Settings, Pages**. Under **Build and deployment**, set Source to **Deploy from a branch**, Branch to `main` and folder `/ (root)`, then **Save**.
4. Wait one or two minutes. Your app will be at `https://junnie-jr.github.io/Meds/`.

Using git instead:
```
git init
git add .
git commit -m "Initial version"
git branch -M main
git remote add origin https://github.com/junnie-jr/Meds.git
git push -u origin main
```

## Install on your phone
- **Android (Chrome):** open the link, then menu, **Install app** or **Add to Home screen**.
- **iPhone (Safari):** open the link, tap Share, then **Add to Home Screen**.

## Update the drug list
```
python tools/update_data.py path/to/ALL_DrugProducts.csv
```
Commit the changed `index.html`, and bump `CACHE` in `sw.js` (for example `meds-v2`) so phones pick up the new version.

## Important limits
- Alarms only ring while the app is open. A web app cannot schedule native phone alarms when it is closed or the phone is locked. Do not rely on it alone for critical medicines.
- Data is stored in the browser on each device. Use Backup in the Records tab regularly. Clearing browser data erases it.
- The "take with a meal" setting is general guidance matched by generic name, not an official rule. Follow your doctor's or the label's instructions.
- Drug data comes from the FDA Philippines product list. Check the FDA's terms before redistributing it.
- This app is not medical advice.

## Android app (alarms when the phone is locked)
The same app is also packaged as an Android app using Capacitor, with native alarms:
- A real alarm-clock alarm is scheduled for every dose, so it fires when the app is closed and the phone is locked.
- The alarm wakes the screen and shows the notification with a **Stop alarm** button. It first gives 5 short vibrations as advance notice, then plays the `cat_alert.mp3` tone in a loop on the alarm volume with continuous vibration, and opens the app over the lock screen. It keeps ringing until you respond, tap Stop on the notification, or 5 minutes pass.
- Replace `native/res/raw/cat_alert.mp3` (and `cat_alert.mp3` for the web version) to change the tone.
- If you do not confirm, reminders repeat after 3, 6, 10 and 15 minutes.
- Alarms are restored after the phone restarts.

### Get the APK from GitHub (no Android Studio needed)
1. Upload all files to the repository, including the `.github/workflows/android.yml` file.
2. Create a release with a new tag, for example `v1.1.0`. This starts the build.
3. Open the **Actions** tab and wait for "Build Android APK" to finish (about 5 to 10 minutes).
4. The file `Meds-1.1.0.apk` is attached to the release. You can also run the workflow by hand from the Actions tab and download the APK from the run's Artifacts.

### Install on your phone
1. Open the release page on your phone and download `Meds-1.1.0.apk`.
2. Open the file and allow "Install unknown apps" for your browser when asked.
3. Open the app and follow the "Phone alarms" card: allow notifications, allow alarms over the lock screen, and turn off battery limits.
4. Tap "Test alarm in 10 seconds", then lock your phone to check it rings.

The Android app keeps its own data. To move records from the web version, use Backup in the web app and Restore in the Android app.

### Build on your own computer
Needs Node 22 and Android Studio (with JDK 21).
```
npm install
npm run www
npx cap add android
python3 native/apply_native.py
npx cap sync android
npx cap open android
```
In Android Studio choose **Build, Build APK(s)**.

### Notes
- Every build is signed with the same key (`native/debug.keystore`), so a new APK installs over the previous one and keeps your data. Because that key is in the repository, it is only suitable for a personal app. Do not publish this app on Google Play with it.
- The APK is a debug build signed with a debug key. It is fine for personal use. Publishing on Google Play needs a signed release build and Google's review of the alarm permissions.
- Some phones (Samsung, Xiaomi, Oppo, Huawei and others) also have their own battery manager. Set the app to "Unrestricted" or "Never sleeping" there.

## Care tab (routines such as medicated shampoo)
1. Open **Care** and fill in the name (for example "Ketoconazole shampoo"), an optional note, the days for the first week, and the reminder time.
2. Choose **Shift one day later each week** to rotate. Mon and Wed this week becomes Tue and Thu next week, then Wed and Fri, and so on.
3. Two uses are never on consecutive days, including across weeks. When a shifted day would touch another use (for example Sunday then Monday), it moves one day later.
4. You can choose 1 to 3 days a week. Each reminder rings like a medicine alarm. Choose Done to log it in Records, Remind me in 30 minutes, or Skip.
