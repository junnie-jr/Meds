package com.junniejr.meds;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/** Keeps the list of scheduled alarms so they can be restored after a reboot. */
public class AlarmStore {
  private static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("med_alarms", Context.MODE_PRIVATE);
  }

  static synchronized JSONArray all(Context c) {
    try {
      return new JSONArray(prefs(c).getString("list", "[]"));
    } catch (Exception e) {
      return new JSONArray();
    }
  }

  private static void write(Context c, JSONArray a) {
    prefs(c).edit().putString("list", a.toString()).apply();
  }

  static synchronized void add(Context c, int id, long at, String title, String body, String tag) {
    try {
      JSONArray out = new JSONArray();
      JSONArray cur = all(c);
      for (int i = 0; i < cur.length(); i++) {
        JSONObject o = cur.getJSONObject(i);
        if (o.getInt("id") != id) out.put(o);
      }
      JSONObject n = new JSONObject();
      n.put("id", id);
      n.put("at", at);
      n.put("title", title);
      n.put("body", body);
      n.put("tag", tag);
      out.put(n);
      write(c, out);
    } catch (Exception ignored) {
    }
    schedule(c, id, at, title, body, tag);
  }

  static synchronized void remove(Context c, int id) {
    try {
      JSONArray out = new JSONArray();
      JSONArray cur = all(c);
      for (int i = 0; i < cur.length(); i++) {
        JSONObject o = cur.getJSONObject(i);
        if (o.getInt("id") != id) out.put(o);
      }
      write(c, out);
    } catch (Exception ignored) {
    }
  }

  static synchronized void cancelAll(Context c) {
    JSONArray cur = all(c);
    for (int i = 0; i < cur.length(); i++) {
      try {
        cancel(c, cur.getJSONObject(i).getInt("id"));
      } catch (Exception ignored) {
      }
    }
    write(c, new JSONArray());
  }

  static synchronized void rescheduleAll(Context c) {
    JSONArray cur = all(c);
    long now = System.currentTimeMillis();
    for (int i = 0; i < cur.length(); i++) {
      try {
        JSONObject o = cur.getJSONObject(i);
        if (o.getLong("at") > now) {
          schedule(c, o.getInt("id"), o.getLong("at"), o.optString("title"), o.optString("body"), o.optString("tag"));
        }
      } catch (Exception ignored) {
      }
    }
  }

  private static void cancel(Context c, int id) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent pi = PendingIntent.getBroadcast(c, id, new Intent(c, AlarmReceiver.class),
        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
    if (pi != null) {
      am.cancel(pi);
      pi.cancel();
    }
  }

  private static void schedule(Context c, int id, long at, String title, String body, String tag) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    Intent i = new Intent(c, AlarmReceiver.class);
    i.putExtra("id", id);
    i.putExtra("title", title);
    i.putExtra("body", body);
    i.putExtra("tag", tag);
    PendingIntent pi = PendingIntent.getBroadcast(c, id, i,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    try {
      if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
      } else {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
      }
    } catch (SecurityException e) {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }
  }
}
