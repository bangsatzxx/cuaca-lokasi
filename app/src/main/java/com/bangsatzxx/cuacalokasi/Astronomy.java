package com.bangsatzxx.cuacalokasi;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class Astronomy {
    private static final double SYNODIC_MONTH = 29.530588853;
    // Bulan baru yang diketahui: 6 Januari 2000 18:14 UTC.
    private static final long KNOWN_NEW_MOON_UTC = 947182440000L;

    private Astronomy() {
    }

    static String moonSummary(long nowMillis) {
        double age = moonAgeDays(nowMillis);
        double phaseFraction = age / SYNODIC_MONTH;
        double illumination = (1.0 - Math.cos(2.0 * Math.PI * phaseFraction)) / 2.0 * 100.0;
        String phaseName = phaseName(phaseFraction);
        String symbol = phaseSymbol(phaseFraction);

        double daysToFull = positiveModulo(SYNODIC_MONTH / 2.0 - age, SYNODIC_MONTH);
        double daysToNew = positiveModulo(SYNODIC_MONTH - age, SYNODIC_MONTH);
        String nextEvent;
        if (daysToFull < daysToNew) {
            nextEvent = "Purnama berikutnya sekitar " + formatDays(daysToFull)
                    + " lagi (" + formatDate(nowMillis + Math.round(daysToFull * 86400000.0)) + ").";
        } else {
            nextEvent = "Bulan baru berikutnya sekitar " + formatDays(daysToNew)
                    + " lagi (" + formatDate(nowMillis + Math.round(daysToNew * 86400000.0)) + ").";
        }

        return symbol + " " + phaseName
                + "\nCahaya Bulan yang terlihat sekitar " + Math.round(illumination) + "%"
                + "\nUmur Bulan sekitar " + String.format(Locale.US, "%.1f", age).replace('.', ',')
                + " hari sejak bulan baru."
                + "\n" + nextEvent;
    }

    static String skyEventSummary(long nowMillis, double latitude, double longitude) {
        StringBuilder builder = new StringBuilder();
        String seasonal = seasonalEvent(nowMillis);
        if (!seasonal.isEmpty()) {
            builder.append(seasonal).append("\n\n");
        }

        Eclipse next = nextEclipse(nowMillis);
        if (next == null) {
            builder.append("Katalog gerhana di aplikasi ini sudah lewat. Perbarui aplikasi untuk jadwal berikutnya.");
            return builder.toString();
        }

        long days = Math.max(0, (next.greatestUtcMillis - nowMillis + 86399999L) / 86400000L);
        builder.append("Gerhana terdekat: ").append(next.name)
                .append("\nPuncak global: ").append(formatDateTime(next.greatestUtcMillis))
                .append(" waktu perangkat")
                .append("\nSekitar ").append(days).append(" hari lagi.")
                .append("\nPeluang terlihat dari lokasi ini: ")
                .append(next.visibilityNote(latitude, longitude));

        if (next.solar) {
            builder.append("\nPenting: jangan lihat Matahari langsung. Pakai kacamata gerhana bersertifikat ISO 12312-2 atau metode proyeksi.");
        } else {
            builder.append("\nGerhana Bulan aman dilihat dengan mata telanjang, asal langit cerah.");
        }

        Eclipse nextVisible = nextPotentiallyVisibleEclipse(nowMillis);
        if (nextVisible != null && nextVisible != next) {
            builder.append("\n\nGerhana berikutnya yang berpeluang terlihat: ")
                    .append(nextVisible.name)
                    .append(", ").append(formatDateTime(nextVisible.greatestUtcMillis))
                    .append(" waktu perangkat. ")
                    .append(nextVisible.visibilityNote(latitude, longitude));
        }
        return builder.toString();
    }



    static double moonIlluminationPercent(long nowMillis) {
        double fraction = moonAgeDays(nowMillis) / SYNODIC_MONTH;
        return (1.0 - Math.cos(2.0 * Math.PI * fraction)) / 2.0 * 100.0;
    }

    /** Kalender langit: milestone Bulan, puncak hujan meteor tahunan, gerhana, event musim. */
    static String calendarSummary(long nowMillis, double latitude, double longitude) {
        java.util.List<long[]> times = new java.util.ArrayList<>();
        java.util.List<String> labels = new java.util.ArrayList<>();

        // Milestone fase Bulan berikutnya (perkiraan dari umur Bulan).
        double age = moonAgeDays(nowMillis);
        double[] milestoneAges = {0, SYNODIC_MONTH * 0.25, SYNODIC_MONTH * 0.5, SYNODIC_MONTH * 0.75};
        String[] milestoneNames = {"Bulan baru", "Kuartal pertama", "Purnama", "Kuartal terakhir"};
        for (int cycle = 0; cycle < 3; cycle++) {
            for (int i = 0; i < milestoneAges.length; i++) {
                double delta = positiveModulo(milestoneAges[i] - age, SYNODIC_MONTH) + cycle * SYNODIC_MONTH;
                if (delta < 0.5) continue;
                long when = nowMillis + Math.round(delta * 86400000.0);
                times.add(new long[]{when});
                labels.add(milestoneNames[i] + " (perkiraan)");
            }
        }

        // Puncak hujan meteor tahunan (tanggal katalog umum, bisa geser ±1 hari).
        Object[][] showers = {
                {"Quadrantid", 1, 3}, {"Lyrid", 4, 22}, {"Eta Aquariid", 5, 6},
                {"Delta Aquariid Selatan", 7, 30}, {"Perseid", 8, 12},
                {"Orionid", 10, 21}, {"Leonid", 11, 17}, {"Geminid", 12, 14},
                {"Ursid", 12, 22}
        };
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMillis);
        int year = cal.get(Calendar.YEAR);
        for (int y = year; y <= year + 1; y++) {
            for (Object[] shower : showers) {
                Calendar peak = Calendar.getInstance();
                peak.clear();
                peak.set(y, (Integer) shower[1] - 1, (Integer) shower[2], 2, 0, 0);
                long when = peak.getTimeInMillis();
                if (when < nowMillis - 86400000L) continue;
                times.add(new long[]{when});
                labels.add("Puncak hujan meteor " + shower[0]
                        + " (paling baik setelah tengah malam, jauh dari lampu kota)");
            }
        }

        for (Eclipse eclipse : allEclipses()) {
            if (eclipse.greatestUtcMillis < nowMillis - 12L * 3600000L) continue;
            times.add(new long[]{eclipse.greatestUtcMillis});
            labels.add(eclipse.name + " — " + eclipse.visibilityNote(latitude, longitude));
        }

        // Urutkan berdasarkan waktu (selection sort sederhana, daftar kecil).
        for (int i = 0; i < times.size(); i++) {
            int min = i;
            for (int j = i + 1; j < times.size(); j++) {
                if (times.get(j)[0] < times.get(min)[0]) min = j;
            }
            if (min != i) {
                long[] tmpT = times.get(i); times.set(i, times.get(min)); times.set(min, tmpT);
                String tmpL = labels.get(i); labels.set(i, labels.get(min)); labels.set(min, tmpL);
            }
        }

        StringBuilder builder = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < times.size() && shown < 9; i++) {
            long when = times.get(i)[0];
            long days = Math.max(0, (when - nowMillis + 86399999L) / 86400000L);
            if (shown > 0) builder.append("\n\n");
            builder.append("• ").append(labels.get(i))
                    .append("\n  ").append(formatDate(when))
                    .append(days == 0 ? " · hari ini" : " · sekitar " + days + " hari lagi");
            shown++;
        }
        if (shown == 0) builder.append("Belum ada event langit terdekat di katalog.");
        builder.append("\n\nCatatan: tanggal hujan meteor adalah puncak tahunan katalog dan bisa bergeser sekitar satu hari; konjungsi planet tidak ditampilkan karena butuh efemeris presisi.");
        return builder.toString();
    }

    private static double moonAgeDays(long nowMillis) {
        double daysSinceKnown = (nowMillis - KNOWN_NEW_MOON_UTC) / 86400000.0;
        return positiveModulo(daysSinceKnown, SYNODIC_MONTH);
    }

    private static double positiveModulo(double value, double modulo) {
        double result = value % modulo;
        return result < 0 ? result + modulo : result;
    }

    private static String phaseName(double fraction) {
        if (fraction < 0.033 || fraction > 0.967) return "Bulan baru";
        if (fraction < 0.217) return "Sabit awal";
        if (fraction < 0.283) return "Kuartal pertama";
        if (fraction < 0.467) return "Cembung awal";
        if (fraction < 0.533) return "Purnama";
        if (fraction < 0.717) return "Cembung akhir";
        if (fraction < 0.783) return "Kuartal terakhir";
        return "Sabit akhir";
    }

    private static String phaseSymbol(double fraction) {
        if (fraction < 0.033 || fraction > 0.967) return "🌑";
        if (fraction < 0.217) return "🌒";
        if (fraction < 0.283) return "🌓";
        if (fraction < 0.467) return "🌔";
        if (fraction < 0.533) return "🌕";
        if (fraction < 0.717) return "🌖";
        if (fraction < 0.783) return "🌗";
        return "🌘";
    }

    private static String seasonalEvent(long nowMillis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(nowMillis);
        int month = calendar.get(Calendar.MONTH) + 1;
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        if (month == 3 && day >= 19 && day <= 21) return "Event musim: sekitar ekuinoks Maret, siang dan malam hampir sama panjang.";
        if (month == 6 && day >= 20 && day <= 22) return "Event musim: sekitar solstis Juni. Di belahan Bumi utara ini awal musim panas astronomis, di selatan awal musim dingin.";
        if (month == 9 && day >= 22 && day <= 24) return "Event musim: sekitar ekuinoks September, siang dan malam hampir sama panjang.";
        if (month == 12 && day >= 20 && day <= 22) return "Event musim: sekitar solstis Desember. Di belahan Bumi selatan ini awal musim panas astronomis, di utara awal musim dingin.";
        return "";
    }

    private static Eclipse[] allEclipses() {
        return new Eclipse[]{
                new Eclipse("Gerhana Matahari cincin", utc(2027, 2, 6, 16, 0), true, 0),
                new Eclipse("Gerhana Bulan penumbra", utc(2027, 2, 20, 23, 13), false, 3),
                new Eclipse("Gerhana Bulan penumbra", utc(2027, 7, 18, 16, 3), false, 1),
                new Eclipse("Gerhana Matahari total", utc(2027, 8, 2, 10, 7), true, 2),
                new Eclipse("Gerhana Bulan penumbra", utc(2027, 8, 17, 7, 14), false, 0),
                new Eclipse("Gerhana Bulan sebagian", utc(2028, 1, 12, 4, 13), false, 0),
                new Eclipse("Gerhana Matahari cincin", utc(2028, 1, 26, 15, 8), true, 0),
                new Eclipse("Gerhana Bulan sebagian", utc(2028, 7, 6, 18, 20), false, 1),
                new Eclipse("Gerhana Matahari total", utc(2028, 7, 22, 2, 56), true, 4),
                new Eclipse("Gerhana Bulan total", utc(2028, 12, 31, 16, 52), false, 1)
        };
    }

    private static Eclipse nextEclipse(long nowMillis) {
        for (Eclipse eclipse : allEclipses()) {
            if (eclipse.greatestUtcMillis >= nowMillis - 12L * 3600000L) return eclipse;
        }
        return null;
    }

    private static Eclipse nextPotentiallyVisibleEclipse(long nowMillis) {
        Eclipse[] eclipses = {
                new Eclipse("Gerhana Bulan penumbra", utc(2027, 2, 20, 23, 13), false, 3),
                new Eclipse("Gerhana Bulan penumbra", utc(2027, 7, 18, 16, 3), false, 1),
                new Eclipse("Gerhana Matahari total", utc(2027, 8, 2, 10, 7), true, 2),
                new Eclipse("Gerhana Bulan sebagian", utc(2028, 7, 6, 18, 20), false, 1),
                new Eclipse("Gerhana Matahari total", utc(2028, 7, 22, 2, 56), true, 4),
                new Eclipse("Gerhana Bulan total", utc(2028, 12, 31, 16, 52), false, 1)
        };
        for (Eclipse eclipse : eclipses) {
            if (eclipse.greatestUtcMillis >= nowMillis - 12L * 3600000L) return eclipse;
        }
        return null;
    }

    private static long utc(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTimeInMillis();
    }

    private static String formatDays(double days) {
        if (days < 1) return "kurang dari 1 hari";
        return Math.round(days) + " hari";
    }

    private static String formatDate(long millis) {
        return new SimpleDateFormat("d MMM yyyy", new Locale("id", "ID")).format(new Date(millis));
    }

    private static String formatDateTime(long millis) {
        return new SimpleDateFormat("EEEE, d MMM yyyy 'pukul' HH.mm", new Locale("id", "ID"))
                .format(new Date(millis));
    }

    private static class Eclipse {
        final String name;
        final long greatestUtcMillis;
        final boolean solar;
        final int visibilityCode;

        Eclipse(String name, long greatestUtcMillis, boolean solar, int visibilityCode) {
            this.name = name;
            this.greatestUtcMillis = greatestUtcMillis;
            this.solar = solar;
            this.visibilityCode = visibilityCode;
        }

        String visibilityNote(double latitude, double longitude) {
            boolean indonesiaArea = latitude >= -11 && latitude <= 6 && longitude >= 95 && longitude <= 141;
            switch (visibilityCode) {
                case 1:
                    return indonesiaArea
                            ? "berpeluang terlihat dari Indonesia bila Bulan di atas horizon dan langit cerah."
                            : "wilayah visibilitasnya mencakup Asia/Australia; cek horizon Bulan di lokasi ini.";
                case 2:
                    return longitude <= 112
                            ? "di Indonesia barat hanya sebagian sangat tipis menjelang Matahari terbenam; jalur totalnya tidak melewati Indonesia."
                            : "jalur totalnya tidak melewati lokasi ini dan Matahari kemungkinan sudah terbenam.";
                case 3:
                    return longitude <= 112
                            ? "sebagian awalnya mungkin terlihat menjelang fajar sebelum Bulan terbenam, tetapi peredupannya sangat halus."
                            : "puncaknya terjadi saat pagi/siang di lokasi ini, jadi peluangnya kecil.";
                case 4:
                    return indonesiaArea
                            ? "berpeluang terlihat sebagai gerhana sebagian dari Indonesia; totalitasnya terutama di Australia dan Selandia Baru."
                            : "wilayah visibilitasnya Asia Tenggara, Australia, dan Selandia Baru.";
                default:
                    return indonesiaArea
                            ? "kemungkinan tidak terlihat dari Indonesia."
                            : "kemungkinan tidak terlihat dari lokasi ini.";
            }
        }
    }
}
