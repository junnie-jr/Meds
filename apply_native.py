"""Run after `npx cap add android`: copies the alarm code into the generated
Android project, adds the permissions/receivers, and sets the app version."""
import os, re, shutil

PKG_DIR = "android/app/src/main/java/com/junniejr/meds"
MANIFEST = "android/app/src/main/AndroidManifest.xml"
GRADLE = "android/app/build.gradle"

os.makedirs(PKG_DIR, exist_ok=True)
for f in os.listdir("native/android"):
    shutil.copy(os.path.join("native/android", f), os.path.join(PKG_DIR, f))

RAW_DIR = "android/app/src/main/res/raw"
os.makedirs(RAW_DIR, exist_ok=True)
for f in os.listdir("native/res/raw"):
    shutil.copy(os.path.join("native/res/raw", f), os.path.join(RAW_DIR, f))

m = open(MANIFEST, encoding="utf-8").read()
if "MedAlarm" not in m:
    perms = """    <!-- MedAlarm -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.USE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
"""
    recv = """        <service android:name="com.junniejr.meds.AlarmService" android:exported="false" android:foregroundServiceType="mediaPlayback" />
        <receiver android:name="com.junniejr.meds.AlarmReceiver" android:exported="false" />
        <receiver android:name="com.junniejr.meds.BootReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
            </intent-filter>
        </receiver>
"""
    assert "<application" in m and "</application>" in m, "unexpected manifest"
    m = m.replace("<application", perms + "\n    <application", 1)
    m = m.replace("</application>", recv + "    </application>", 1)
    open(MANIFEST, "w", encoding="utf-8").write(m)

# Sign every build with the same key, so a new APK installs over the previous one.
shutil.copy("native/debug.keystore", "android/app/debug.keystore")
g0 = open(GRADLE, encoding="utf-8").read()
if "signingConfigs" not in g0:
    block = """android {
    signingConfigs {
        debug {
            storeFile file("debug.keystore")
            storePassword "android"
            keyAlias "androiddebugkey"
            keyPassword "android"
        }
    }
"""
    g0, n = re.subn(r"(?m)^android\s*\{\s*\n", lambda m: block, g0, count=1)
    assert n == 1, "could not find the android block in build.gradle"
    open(GRADLE, "w", encoding="utf-8").write(g0)

name, code = os.environ.get("VERSION_NAME"), os.environ.get("VERSION_CODE")
if name and code and os.path.exists(GRADLE):
    g = open(GRADLE, encoding="utf-8").read()
    g = re.sub(r"versionCode \d+", "versionCode " + code, g)
    g = re.sub(r'versionName "[^"]*"', 'versionName "' + name + '"', g)
    open(GRADLE, "w", encoding="utf-8").write(g)
print("Native alarm code applied.")
