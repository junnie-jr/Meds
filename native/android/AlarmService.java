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
 * Rings like a native alarm clock: loops the alarm tone on the alarm volume, vibrates,
 * holds the CPU awake and shows a full-screen alert, until it is stopped from the app,
 * from the "Stop" button, or after 5 minutes.
 */
public class AlarmService extends Service {
  static final String CHANNEL = "med_ring_v1";
  static final int NOTIF_ID = 4242;
  static volatile boolean on = false;
  static volatile String curTag = "";
  static volatile String curTitle = "";
  static volatile String curBody = "";

  private MediaPlayer player;
  private Vibrator vibrator;
  private PowerManager.WakeLock wake;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Runnable timeout = new Runnable() {
    @Override
    public void run() {
      stopSelf();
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
    startSound();
    startVibration();
    handler.removeCallbacks(timeout);
    handler.postDelayed(timeout, 5 * 60 * 1000L);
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
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setFullScreenIntent(pi, true)
        .setContentIntent(pi)
        .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", sp)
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

  private void startVibration() {
    try {
      vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
      if (vibrator == null || !vibrator.hasVibrator()) return;
      long[] pattern = new long[] {0, 800, 500, 800, 500};
      if (Build.VERSION.SDK_INT >= 26) {
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0),
            new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build());
      } else {
        vibrator.vibrate(pattern, 0);
      }
    } catch (Exception ignored) {
    }
  }

  @Override
  public void onDestroy() {
    handler.removeCallbacks(timeout);
    stopSound();
    try {
      if (vibrator != null) vibrator.cancel();
    } catch (Exception ignored) {
    }
    try {
      if (wake != null && wake.isHeld()) wake.release();
    } catch (Exception ignored) {
    }
    on = false;
    stopForeground(true);
    super.onDestroy();
  }
}
