# Have you taken your meds?

Version 1.0.0 · Live app: https://junnie-jr.github.io/Meds/

A medicine reminder and tracker built around the FDA Philippines drug list (34,627 products).
It runs entirely in the browser. Nothing is sent to a server, and your data stays on your device.

## Features
- Search by generic or brand name, shown as a sortable table (Generic, Brand, Strength, Form, Class, Manufacturer, Reg No., Expiry).
- Repeat every 4, 6, 8, 12 or 24 hours, or any custom hours and minutes.
- Alarm with sound, vibration and a notification. Medicines that need a meal ask "Have you eaten?" and postpone 30 minutes if not.
- Next dose is calculated from the time you actually took the medicine.
- Calendar of doses taken, plus backup and restore as a JSON file.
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
