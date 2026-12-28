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

    static String funFact(int index, double latitude, String locationName) {
        String[] facts = {
                "Bulan selalu menunjukkan sisi yang hampir sama ke Bumi karena periode rotasinya sama dengan periode orbitnya. Sisi jauhnya bukan selalu gelap, hanya tidak menghadap kita.",
                "Gerhana Matahari total bisa terjadi karena Matahari sekitar 400 kali lebih lebar dari Bulan, tetapi juga sekitar 400 kali lebih jauh. Kebetulan kosmik yang rapi banget.",
                "Petir bisa memanaskan udara di sekitarnya sampai sekitar 30.000 kelvin, kira-kira lima kali lebih panas dari permukaan Matahari.",
                "Bau tanah setelah hujan disebut petrichor. Salah satu sumbernya adalah geosmin, senyawa yang dibuat bakteri tanah dan terangkat bersama aerosol saat hujan turun.",
                "Awan cumulus yang kelihatan ringan bisa mengandung ratusan ton air. Ia tetap melayang karena tetesannya sangat kecil dan udara naik terus menopangnya.",
                "Bulan menjauh dari Bumi sekitar 3,8 cm per tahun. Dulu Bulan tampak lebih besar di langit, dan jauh di masa depan gerhana Matahari total akan makin langka.",
                "Saat gerhana Bulan total, Bulan bisa tampak merah karena atmosfer Bumi membelokkan cahaya Matahari berwarna merah ke permukaan Bulan.",
                "Hujan tidak selalu sampai ke tanah. Tirai hujan yang menguap di udara disebut virga, dan itu salah satu tanda yang bisa dibaca dari bentuk awan.",
                "Di dekat khatulistiwa, lama siang dan malam relatif seimbang sepanjang tahun dibanding daerah lintang tinggi.",
                "Pelangi sebenarnya lingkaran penuh. Dari permukaan tanah kita biasanya hanya melihat busurnya karena horizon memotong bagian bawah lingkaran.",
                "Fase Bulan yang sama terlihat dari seluruh Bumi pada malam yang sama, tetapi orientasi sabitnya bisa tampak berbeda antara belahan Bumi utara dan selatan.",
                "Satu siklus fase Bulan berlangsung sekitar 29,53 hari. Karena itu tanggal purnama bergeser sekitar 11 hari lebih awal setiap tahun kalender."
        };

        if (Math.abs(latitude) < 10 && index % 5 == 0) {
            return "Fun fact lokasi: " + locationName + " berada di lintang rendah, jadi Matahari bisa lewat hampir tepat di atas kepala pada waktu-waktu tertentu dan bayangan tengah hari jadi sangat pendek.";
        }
        return "Fun fact: " + facts[Math.abs(index) % facts.length];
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

    private static Eclipse nextEclipse(long nowMillis) {
        Eclipse[] eclipses = {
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
        for (Eclipse eclipse : eclipses) {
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
