package com.junniejr.meds;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import androidx.core.app.NotificationCompat;

/**
 * Rings like a native alarm clock.
 * 1. Wakes the screen and shows the alarm notification straight away.
 * 2. Gives 5 short vibrations as advance notice (time to silence it quietly).
 * 3. Then loops the alarm tone on the alarm volume with continuous vibration.
 * It stops from the app, from the "Stop alarm" button, or after 5 minutes.
 */
public class AlarmService extends Service {
  static final String CHANNEL = "med_ring_v1";
  static final int NOTIF_ID = 4242;
  // 5 short pulses: 300 ms on, 500 ms off. Total 3.5 s, then the sound starts at 4 s.
  static final long[] PRE_ALERT = new long[] {0, 300, 500, 300, 500, 300, 500, 300, 500, 300};
  static final long PRE_ALERT_MS = 4000L;
  static volatile boolean on = false;
  static volatile String curTag = "";
  static volatile String curTitle = "";
  static volatile String curBody = "";

  private MediaPlayer player;
  private Vibrator vibrator;
  private PowerManager.WakeLock wake;
  private PowerManager.WakeLock screenWake;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Runnable timeout = new Runnable() {
    @Override
    public void run() {
      stopSelf();
    }
  };
  private final Runnable ringNow = new Runnable() {
    @Override
    public void run() {
      startSound();
      vibrate(new long[] {0, 800, 500, 800, 500}, 0);
    }
  };

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  @Override
  public int onStartCommand(Intent in, int flags, int startId) {
    if (in != null && "STOP".equals(in.getAction())) {
      stopSelf();
      return START_NOT_STICKY;
    }
    int id = in == null ? 0 : in.getIntExtra("id", 0);
    String title = in == null ? null : in.getStringExtra("title");
    String body = in == null ? null : in.getStringExtra("body");
    String tag = in == null ? null : in.getStringExtra("tag");
    curTitle = title == null ? "" : title;
    curBody = body == null ? "" : body;
    curTag = tag == null ? "" : tag;

    try {
      Notification n = buildNotification(curTitle, curBody);
      if (Build.VERSION.SDK_INT >= 29) {
        startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
      } else {
        startForeground(NOTIF_ID, n);
      }
    } catch (Exception e) {
      AlarmReceiver.postFallback(this, id, title, body);
      stopSelf();
      return START_NOT_STICKY;
    }

    on = true;
    acquireWake();
    wakeScreen();

    // Restart cleanly if another alarm arrives while one is already ringing.
    handler.removeCallbacks(ringNow);
    stopSound();
    cancelVibration();

    // Advance notice: 5 short vibrations, then the sound.
    vibrate(PRE_ALERT, -1);
    handler.postDelayed(ringNow, PRE_ALERT_MS);

    handler.removeCallbacks(timeout);
    handler.postDelayed(timeout, 5 * 60 * 1000L + PRE_ALERT_MS);
    return START_NOT_STICKY;
  }

  private Notification buildNotification(String title, String body) {
    NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel ch = new NotificationChannel(CHANNEL, "Alarm ringing", NotificationManager.IMPORTANCE_HIGH);
      ch.setDescription("Shown while an alarm is ringing");
      ch.setSound(null, null);
      ch.enableVibration(false);
      ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
      nm.createNotificationChannel(ch);
    }
    Intent open = new Intent(this, MainActivity.class);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    PendingIntent pi = PendingIntent.getActivity(this, 0, open,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Intent stop = new Intent(this, AlarmService.class);
    stop.setAction("STOP");
    PendingIntent sp = PendingIntent.getService(this, 1, stop,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    return new NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(title.isEmpty() ? "Alarm" : title)
        .setContentText(body.isEmpty() ? "Tap to open, or stop the alarm." : body)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setOngoing(true)
        .setFullScreenIntent(pi, true)
        .setContentIntent(pi)
        .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop alarm", sp)
        .build();
  }

  private void acquireWake() {
    try {
      if (wake == null) {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "meds:alarm");
      }
      if (!wake.isHeld()) wake.acquire(6 * 60 * 1000L);
    } catch (Exception ignored) {
    }
  }

  /** Turns the screen on (even when locked) so the notification is seen. */
  @SuppressWarnings("deprecation")
  private void wakeScreen() {
    try {
      PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
      if (screenWake == null) {
        screenWake = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE,
            "meds:screen");
      }
      if (screenWake.isHeld()) screenWake.release();
      screenWake.acquire(30 * 1000L);
    } catch (Exception ignored) {
    }
  }

  private void startSound() {
    stopSound();
    AudioAttributes aa = new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build();
    try {
      player = new MediaPlayer();
      player.setAudioAttributes(aa);
      int res = getResources().getIdentifier("cat_alert", "raw", getPackageName());
      if (res != 0) {
        AssetFileDescriptor afd = getResources().openRawResourceFd(res);
        player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
        afd.close();
      } else {
        player.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
      }
      player.setLooping(true);
      player.prepare();
      player.start();
    } catch (Exception e) {
      stopSound();
    }
  }

  private void stopSound() {
    if (player != null) {
      try {
        player.stop();
      } catch (Exception ignored) {
      }
      player.release();
      player = null;
    }
  }

  private void vibrate(long[] pattern, int repeat) {
    try {
      vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
      if (vibrator == null || !vibrator.hasVibrator()) return;
      if (Build.VERSION.SDK_INT >= 26) {
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, repeat),
            new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build());
      } else {
        vibrator.vibrate(pattern, repeat);
      }
    } catch (Exception ignored) {
    }
  }

  private void cancelVibration() {
    try {
      if (vibrator != null) vibrator.cancel();
    } catch (Exception ignored) {
    }
  }

  @Override
  public void onDestroy() {
    handler.removeCallbacks(timeout);
    handler.removeCallbacks(ringNow);
    stopSound();
    cancelVibration();
    try {
      if (wake != null && wake.isHeld()) wake.release();
    } catch (Exception ignored) {
    }
    try {
      if (screenWake != null && screenWake.isHeld()) screenWake.release();
    } catch (Exception ignored) {
    }
    on = false;
    stopForeground(true);
    super.onDestroy();
  }
}
