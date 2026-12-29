package com.bangsatzxx.cuacalokasi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    static final String CHANNEL_ID = "adzan";

    @Override
    public void onReceive(Context context, Intent intent) {
        String prayerName = intent.getStringExtra("prayer_name");
        String prayerTime = intent.getStringExtra("prayer_time");
        String locationName = intent.getStringExtra("location_name");
        int leadMinutes = intent.getIntExtra("lead_minutes", 0);
        if (prayerName == null) prayerName = "Shalat";
        if (prayerTime == null) prayerTime = "";
        if (locationName == null) locationName = "";

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID, "Pengingat adzan", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("Notifikasi saat masuk waktu shalat");
                manager.createNotificationChannel(channel);
            }
            Intent openIntent = new Intent(context, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent contentIntent = PendingIntent.getActivity(
                    context, prayerName.hashCode(), openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            String title = leadMinutes > 0
                    ? leadMinutes + " menit lagi " + prayerName
                    : "Sudah masuk waktu " + prayerName;
            String body = prayerName + " pukul " + prayerTime
                    + (locationName.isEmpty() ? "" : " · " + locationName);

            Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, CHANNEL_ID)
                    : new Notification.Builder(context);
            Notification notification = builder
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .build();
            manager.notify((prayerName + prayerTime).hashCode(), notification);
        }

        // Jadwalkan ulang supaya alarm berikutnya tetap terpasang.
        PrayerScheduler.scheduleAll(context);
        WeatherWidgetProvider.updateAll(context);
    }
}
