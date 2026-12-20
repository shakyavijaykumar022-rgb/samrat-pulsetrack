package com.samrat.pulsetrack;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.ComponentContainer;

@DesignerComponent(
    version = 2,
    description = "Samrat foreground shield, boot receiver, and speed filter",
    category = ComponentCategory.EXTENSION,
    nonVisible = true
)
@SimpleObject(external = true)
@UsesPermissions(permissionNames =
    "android.permission.ACCESS_FINE_LOCATION," +
    "android.permission.ACCESS_COARSE_LOCATION," +
    "android.permission.FOREGROUND_SERVICE," +
    "android.permission.FOREGROUND_SERVICE_LOCATION," +
    "android.permission.RECEIVE_BOOT_COMPLETED," +
    "android.permission.POST_NOTIFICATIONS"
)
public class SamratPulseTrack extends AndroidNonvisibleComponent {
  private final Context context;
  private double lastValidSpeed = 0.0;

  public SamratPulseTrack(ComponentContainer container) {
    super(container.$form());
    this.context = container.$context();
  }

  @SimpleFunction(description = "Returns 0 if speed is below 1.0, otherwise filtered speed")
  public double NormalizeSpeed(double rawSpeed) {
    if (Double.isNaN(rawSpeed) || Double.isInfinite(rawSpeed) || rawSpeed < 1.0) {
      lastValidSpeed = 0.0;
      return 0.0;
    }
    lastValidSpeed = Math.round(rawSpeed * 10.0) / 10.0;
    return lastValidSpeed;
  }

  @SimpleFunction(description = "Returns last normalized speed")
  public double LastSpeed() {
    return lastValidSpeed;
  }

  @SimpleFunction(description = "Start Samrat foreground shield")
  public void StartShield(String title, String msg) {
    Intent intent = new Intent(context, ShieldSvc.class);
    intent.putExtra("title", title == null || title.isEmpty() ? "Samrat Safety Shield" : title);
    intent.putExtra("msg", msg == null || msg.isEmpty() ? "Live protection active" : msg);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.startForegroundService(intent);
    } else {
      context.startService(intent);
    }
  }

  public static class ShieldSvc extends Service {
    public static final String CHANNEL_ID = "samrat_shield_channel";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
      String title = intent != null && intent.getStringExtra("title") != null
          ? intent.getStringExtra("title") : "Samrat Safety Shield";
      String msg = intent != null && intent.getStringExtra("msg") != null
          ? intent.getStringExtra("msg") : "Live protection active";

      createChannel();
      Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
          .setContentTitle(title)
          .setContentText(msg)
          .setSmallIcon(android.R.drawable.ic_menu_mylocation)
          .setOngoing(true)
          .build();

      startForeground(1001, notification);
      return START_STICKY;
    }

    private void createChannel() {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
          NotificationChannel ch = new NotificationChannel(
              CHANNEL_ID, "Samrat Shield", NotificationManager.IMPORTANCE_LOW);
          nm.createNotificationChannel(ch);
        }
      }
    }

    @Override
    public IBinder onBind(Intent intent) {
      return null;
    }
  }

  public static class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
      if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
        Intent svc = new Intent(context, ShieldSvc.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          context.startForegroundService(svc);
        } else {
          context.startService(svc);
        }
      }
    }
  }
}
