
package com.example.medreminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ReminderScheduler {

    public static void schedule(
            Context context,
            String medicineId,
            String name,
            String dosage,
            String time,
            String startDate,
            String endDate) {

        try {
            SimpleDateFormat dateFormat =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            dateFormat.setLenient(false);

            SimpleDateFormat timeFormat =
                    new SimpleDateFormat("HH:mm", Locale.US);
            timeFormat.setLenient(false);

            Date start = dateFormat.parse(startDate);
            Date end = dateFormat.parse(endDate);
            Date parsedTime = timeFormat.parse(time);

            if (start == null || end == null || parsedTime == null) return;
            if (end.before(start)) return;

            Calendar now = Calendar.getInstance();
            Calendar startCalendar = Calendar.getInstance();
            startCalendar.setTime(start);

            Calendar endCalendar = Calendar.getInstance();
            endCalendar.setTime(end);

            Calendar alarm = Calendar.getInstance();
            alarm.setTime(parsedTime);

            Calendar firstDay = Calendar.getInstance();
            firstDay.setTime(start);

            alarm.set(
                    firstDay.get(Calendar.YEAR),
                    firstDay.get(Calendar.MONTH),
                    firstDay.get(Calendar.DAY_OF_MONTH)
            );

            alarm.set(Calendar.SECOND, 0);
            alarm.set(Calendar.MILLISECOND, 0);

            while (alarm.before(now) && !isAfterDate(alarm, endCalendar)) {
                alarm.add(Calendar.DAY_OF_MONTH, 1);
            }

            if (isAfterDate(alarm, endCalendar)) return;

            Intent intent = new Intent(context, MedicineReminderReceiver.class);
            intent.putExtra("medicineId", medicineId);
            intent.putExtra("name", name);
            intent.putExtra("dosage", dosage);
            intent.putExtra("time", time);
            intent.putExtra("endDate", endDate);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    medicineId.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            AlarmManager alarmManager =
                    (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

            if (alarmManager != null) {
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarm.getTimeInMillis(),
                        pendingIntent
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void cancel(Context context, String medicineId) {
        Intent intent = new Intent(context, MedicineReminderReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                medicineId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        pendingIntent.cancel();
    }

    private static boolean isAfterDate(Calendar value, Calendar end) {
        Calendar a = (Calendar) value.clone();
        Calendar b = (Calendar) end.clone();

        a.set(Calendar.HOUR_OF_DAY, 0);
        a.set(Calendar.MINUTE, 0);
        a.set(Calendar.SECOND, 0);
        a.set(Calendar.MILLISECOND, 0);

        b.set(Calendar.HOUR_OF_DAY, 0);
        b.set(Calendar.MINUTE, 0);
        b.set(Calendar.SECOND, 0);
        b.set(Calendar.MILLISECOND, 0);

        return a.after(b);
    }
}
