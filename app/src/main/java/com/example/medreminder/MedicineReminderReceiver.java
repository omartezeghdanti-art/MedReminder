
package com.example.medreminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MedicineReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "medicine_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {

        // Récupérer les informations du médicament
        String id = intent.getStringExtra("medicineId");
        String name = intent.getStringExtra("name");
        String dosage = intent.getStringExtra("dosage");
        String time = intent.getStringExtra("time");
        String endDate = intent.getStringExtra("endDate");

        if (id == null || name == null ||
                dosage == null || time == null || endDate == null) {
            return;
        }

        // Créer le canal de notification
        createNotificationChannel(context);

        // Ouvrir MainActivity quand l'utilisateur clique sur la notification
        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent openPendingIntent = PendingIntent.getActivity(
                context,
                id.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        // Construire la notification
        NotificationCompat.Builder notification =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle("Time to take your medicine 💊")
                        .setContentText(name + " - " + dosage)
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(
                                                "It's time to take " + name +
                                                        "\nDosage: " + dosage +
                                                        "\nScheduled time: " + time
                                        )
                        )
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(openPendingIntent);

        // Afficher la notification
        try {
            NotificationManagerCompat.from(context).notify(
                    id.hashCode(),
                    notification.build()
            );
        } catch (SecurityException e) {
            e.printStackTrace();
        }

        // Programmer le prochain rappel quotidien
        String today = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());

        if (today.compareTo(endDate) < 0) {

            ReminderScheduler.schedule(
                    context,
                    id,
                    name,
                    dosage,
                    time,
                    today,
                    endDate
            );
        }
    }

    // Créer le canal de notification pour Android 8+
    private void createNotificationChannel(Context context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Medicine reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription(
                    "Notifications for medicine schedules"
            );

            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
