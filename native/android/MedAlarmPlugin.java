package com.junniejr.meds;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import androidx.core.app.NotificationManagerCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

@CapacitorPlugin(
    name = "MedAlarm",
    permissions = {@Permission(strings = {Manifest.permission.POST_NOTIFICATIONS}, alias = "notifications")})
public class MedAlarmPlugin extends Plugin {

  /** Replace every scheduled alarm with the given list: {alarms:[{id, at, title, body}]}. */
  @PluginMethod
  public void replaceAll(PluginCall call) {
    Context c = getContext();
    AlarmStore.cancelAll(c);
    JSArray arr = call.getArray("alarms");
    if (arr != null) {
      for (int i = 0; i < arr.length(); i++) {
        try {
          JSONObject o = arr.getJSONObject(i);
          AlarmStore.add(c, o.getInt("id"), o.getLong("at"), o.optString("title"), o.optString("body"), o.optString("tag"));
        } catch (Exception ignored) {
        }
      }
    }
    call.resolve();
  }

  /** Add one alarm without touching the others. */
  @PluginMethod
  public void schedule(PluginCall call) {
    Integer id = call.getInt("id");
    Long at = call.getLong("at");
    if (id == null || at == null) {
      call.reject("id and at are required");
      return;
    }
    AlarmStore.add(getContext(), id, at, call.getString("title", ""), call.getString("body", ""), call.getString("tag", ""));
    call.resolve();
  }

  /** Stop the ringing alarm (sound, vibration) and clear alarm notifications. */
  @PluginMethod
  public void dismissAll(PluginCall call) {
    Context c = getContext();
    c.stopService(new Intent(c, AlarmService.class));
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    nm.cancelAll();
    call.resolve();
  }

  /** Is an alarm ringing right now, and which one? */
  @PluginMethod
  public void ringing(PluginCall call) {
    JSObject r = new JSObject();
    r.put("ringing", AlarmService.on);
    r.put("tag", AlarmService.curTag);
    r.put("title", AlarmService.curTitle);
    r.put("body", AlarmService.curBody);
    call.resolve(r);
  }

  @PluginMethod
  public void status(PluginCall call) {
    Context c = getContext();
    JSObject r = new JSObject();
    r.put("notifications", NotificationManagerCompat.from(c).areNotificationsEnabled());
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    r.put("fullScreen", Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent());
    PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
    r.put("battery", pm.isIgnoringBatteryOptimizations(c.getPackageName()));
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    r.put("exact", Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms());
    call.resolve(r);
  }

  /** Saves a text file (the backup) into the phone's Downloads folder. */
  @PluginMethod
  public void saveFile(PluginCall call) {
    String name = call.getString("filename", "meds-backup.json");
    String data = call.getString("data", "");
    Context c = getContext();
    try {
      byte[] bytes = data.getBytes(StandardCharsets.UTF_8);
      String where;
      if (Build.VERSION.SDK_INT >= 29) {
        ContentResolver r = c.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri uri = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
        if (uri == null) throw new IOException("could not create the file");
        try (OutputStream os = r.openOutputStream(uri)) {
          if (os == null) throw new IOException("could not open the file");
          os.write(bytes);
        }
        where = "Downloads/" + name;
      } else {
        File dir = c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null) throw new IOException("no storage available");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, name);
        try (FileOutputStream os = new FileOutputStream(f)) {
          os.write(bytes);
        }
        where = f.getAbsolutePath();
      }
      JSObject res = new JSObject();
      res.put("where", where);
      call.resolve(res);
    } catch (Exception e) {
      call.reject("Could not save: " + e.getMessage());
    }
  }

  @PluginMethod
  public void requestNotifications(PluginCall call) {
    if (Build.VERSION.SDK_INT >= 33 && getPermissionState("notifications") != PermissionState.GRANTED) {
      requestPermissionForAlias("notifications", call, "notifCallback");
    } else {
      call.resolve();
    }
  }

  @PermissionCallback
  private void notifCallback(PluginCall call) {
    call.resolve();
  }

  /** type: "fs" (full-screen alarms) or "bat" (battery optimization). Anything else opens app settings. */
  @PluginMethod
  public void openSettings(PluginCall call) {
    String type = call.getString("type", "");
    Uri pkg = Uri.parse("package:" + getContext().getPackageName());
    Intent i;
    if (type.equals("fs") && Build.VERSION.SDK_INT >= 34) {
      i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg);
    } else if (type.equals("bat")) {
      i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg);
    } else {
      i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg);
    }
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try {
      getContext().startActivity(i);
    } catch (Exception e) {
      Intent f = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg);
      f.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      getContext().startActivity(f);
    }
    call.resolve();
  }
}
