package app.morphe.extension.tiktok.followbridge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * Keeps the bridge process alive after the app leaves the foreground.
 *
 * <p>ColorOS caps how many apps can be "locked" in recents, and that cap is what used to decide
 * whether the bridge survived. A foreground service is not subject to it: the process stays
 * resident with a low-importance ongoing notification, so the localhost bridge answers while the
 * app is backgrounded or the screen is off. The service only starts the bridge; it holds no state
 * of its own.
 */
public final class BridgeService extends Service {
    private static final String CHANNEL_ID = "pr_bridge";
    private static final int NOTIFICATION_ID = 48912;

    /** Starts the service, or the bridge alone when the platform refuses the service. */
    public static void start(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent(context, BridgeService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Throwable ignored) {
            FollowBridge.install(context);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            startForegroundCompat(buildNotification());
        } catch (Throwable ignored) {}
        FollowBridge.install(getApplicationContext());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        FollowBridge.install(getApplicationContext());
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startForegroundCompat(Notification notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private Notification buildNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Bridge", NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            channel.setSound(null, null);
            manager.createNotificationChannel(channel);
        }

        int icon = getApplicationInfo().icon;
        if (icon == 0) icon = android.R.drawable.stat_notify_sync;

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder
                .setSmallIcon(icon)
                .setContentTitle("Bridge running")
                .setContentText("Local bridge is listening")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(Notification.PRIORITY_LOW)
                .build();
    }
}
