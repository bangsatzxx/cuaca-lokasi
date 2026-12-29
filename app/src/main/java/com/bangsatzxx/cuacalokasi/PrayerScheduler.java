package com.bangsatzxx.cuacalokasi;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Menjadwalkan notifikasi adzan dari cache jadwal shalat (kalender Aladhan
 * beberapa minggu ke depan, atau jadwal hari ini). Exact alarm dipakai bila
 * diizinkan; bila tidak, fallback alarm inexact yang tetap bangun dari doze.
 */
final class PrayerScheduler {
    static final String PREFS = "cuaca_lokasi";
    static final String[] PRAYER_KEYS = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
    static final String[] PRAYER_NAMES = {"Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya"};

    private PrayerScheduler() {
    }

    static void scheduleAll(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        cancelPrevious(context, alarmManager, prefs);

        if (!prefs.getBoolean("adzan_enabled", false)) {
            prefs.edit().remove("adzan_codes").apply();
            return;
        }
        int leadMinutes = prefs.getInt("adzan_lead_minutes", 0);
        String locationName = prefs.getString("name", "Lokasi saya");
        long now = System.currentTimeMillis();
        long horizon = now + 30L * 86400000L;
        JSONArray codes = new JSONArray();

        JSONArray days = readCalendarDays(prefs);
        if (days != null) {
            for (int d = 0; d < days.length(); d++) {
                JSONObject day = days.optJSONObject(d);
                if (day == null) continue;
                JSONObject timings = day.optJSONObject("timings");
                JSONObject gregorian = day.optJSONObject("date") == null
                        ? null : day.optJSONObject("date").optJSONObject("gregorian");
                JSONObject meta = day.optJSONObject("meta");
                String timezone = meta == null ? TimeZone.getDefault().getID()
                        : meta.optString("timezone", TimeZone.getDefault().getID());
                String dateText = gregorian == null ? "" : gregorian.optString("date", "");
                if (timings == null || dateText.isEmpty()) continue;
                scheduleDay(context, alarmManager, prefs, codes, dateText, timings,
                        timezone, leadMinutes, locationName, now, horizon);
            }
        } else {
            // Fallback: jadwal hari ini dari cache timings.
            String cache = prefs.getString("prayer_cache", "");
            if (cache != null && !cache.isEmpty()) {
                try {
                    JSONObject data = new JSONObject(cache).getJSONObject("data");
                    JSONObject timings = data.getJSONObject("timings");
                    JSONObject meta = data.optJSONObject("meta");
                    String timezone = meta == null ? TimeZone.getDefault().getID()
                            : meta.optString("timezone", TimeZone.getDefault().getID());
                    String today = new SimpleDateFormat("dd-MM-yyyy", Locale.US)
                            .format(new java.util.Date());
                    scheduleDay(context, alarmManager, prefs, codes, today, timings,
                            timezone, leadMinutes, locationName, now, horizon);
                } catch (Exception ignored) {
                }
            }
        }
        prefs.edit().putString("adzan_codes", codes.toString()).apply();
    }

    private static JSONArray readCalendarDays(SharedPreferences prefs) {
        String json = prefs.getString("prayer_calendar_json", "");
        if (json == null || json.isEmpty()) return null;
        try {
            JSONArray days = new JSONArray(json);
            return days.length() == 0 ? null : days;
        } catch (Exception error) {
            return null;
        }
    }

    private static void scheduleDay(Context context, AlarmManager alarmManager,
                                    SharedPreferences prefs, JSONArray codes,
                                    String dateText, JSONObject timings, String timezone,
                                    int leadMinutes, String locationName,
                                    long now, long horizon) {
        for (int i = 0; i < PRAYER_KEYS.length; i++) {
            if (!prefs.getBoolean("adzan_" + PRAYER_KEYS[i], true)) continue;
            String rawTime = timings.optString(PRAYER_KEYS[i], "");
            long prayerMillis = parseDateTime(dateText, rawTime, timezone);
            if (prayerMillis < 0) continue;
            long trigger = prayerMillis - leadMinutes * 60000L;
            if (trigger <= now || trigger > horizon) continue;

            int requestCode = (dateText + "|" + PRAYER_KEYS[i]).hashCode() & 0x3fffffff;
            Intent intent = new Intent(context, PrayerAlarmReceiver.class);
            intent.putExtra("prayer_name", PRAYER_NAMES[i]);
            intent.putExtra("prayer_time", cleanTime(rawTime));
            intent.putExtra("location_name", locationName);
            intent.putExtra("lead_minutes", leadMinutes);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context, requestCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            setAlarm(alarmManager, trigger, pendingIntent);
            codes.put(requestCode);
        }
    }

    private static void setAlarm(AlarmManager alarmManager, long trigger, PendingIntent pendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent);
            } else if (Build.VERSION.SDK_INT >= 23) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent);
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, trigger, pendingIntent);
            }
        } catch (SecurityException error) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent);
            } catch (Exception ignored) {
            }
        }
    }

    private static void cancelPrevious(Context context, AlarmManager alarmManager,
                                       SharedPreferences prefs) {
        String json = prefs.getString("adzan_codes", "");
        if (json == null || json.isEmpty()) return;
        try {
            JSONArray codes = new JSONArray(json);
            for (int i = 0; i < codes.length(); i++) {
                Intent intent = new Intent(context, PrayerAlarmReceiver.class);
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        context, codes.optInt(i), intent,
                        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent);
                    pendingIntent.cancel();
                }
            }
        } catch (Exception ignored) {
        }
    }

    static long parseDateTime(String dateText, String rawTime, String timezone) {
        try {
            String time = cleanTime(rawTime).replace('.', ':');
            String[] dateParts = dateText.split("-");
            String[] timeParts = time.split(":");
            Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone(timezone));
            calendar.clear();
            calendar.set(Integer.parseInt(dateParts[2]),
                    Integer.parseInt(dateParts[1]) - 1,
                    Integer.parseInt(dateParts[0]),
                    Integer.parseInt(timeParts[0]),
                    Integer.parseInt(timeParts[1]), 0);
            return calendar.getTimeInMillis();
        } catch (Exception error) {
            return -1;
        }
    }

    static String cleanTime(String value) {
        if (value == null) return "-";
        String cleaned = value.trim();
        int space = cleaned.indexOf(' ');
        if (space > 0) cleaned = cleaned.substring(0, space);
        return cleaned.replace(':', '.');
    }
}
