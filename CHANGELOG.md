# Changelog

## 1.2.2
- All builds are now signed with the same key, so updates install over the previous version and keep your data. (Moving from an older build needs one uninstall, because older builds used a different key each time.)

## 1.2.1
- Alarm turns the screen on, even when locked, and shows the notification immediately with a Stop alarm button.
- Every alarm now starts with 5 short vibrations, about 4 seconds before the sound, so it can be silenced quietly. This is always on.
- Web version uses the same vibration notice before the tone.
- Backup fixed in the Android app: the file is now really saved to the Downloads folder, and the message tells you the file name. Previously it reported success without saving.

## 1.2.0
- Android alarm rebuilt as a ringing service: loops the Cat Alert tone on the alarm volume, vibrates, wakes the phone, shows over the lock screen, and keeps ringing until you respond.
- Opening the app no longer silences the alarm. The alarm screen now has to be answered.
- New Care tab for routines such as medicated shampoo, with weekly rotating days and no consecutive-day uses.
- Routine uses are logged in Records.
- Web version uses the same alert tone.
- Workflow can attach the APK to a release from a manual run.

## 1.1.0
- Android app with native alarms: fires when the app is closed or the phone is locked, rings on the alarm volume, opens over the lock screen, repeats reminders, and survives restarts.
- Setup card and test alarm inside the Android app.
- GitHub Actions workflow that builds the APK and attaches it to the release.

## 1.0.0
- First release.
- Search the FDA Philippines drug list (34,627 products) by generic or brand name, shown as a sortable table.
- Repeat reminders every 4, 6, 8, 12 or 24 hours, or a custom hours-and-minutes interval.
- Alarm with sound, vibration and notification. Meal check with a 30-minute postpone.
- Next dose is based on when the medicine was actually taken.
- Records calendar, and backup and restore as a JSON file.
- Installable web app (PWA) with offline support. Black and white theme.
- Known limit: alarms only ring while the app is open.
