package com.bangsatzxx.cuacalokasi;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int REQUEST_LOCATION = 77;
    private static final String PREFS = "cuaca_lokasi";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView locationText;
    private TextView statusText;
    private TextView temperatureText;
    private TextView conditionText;
    private TextView feelsLikeText;
    private TextView humidityText;
    private TextView windText;
    private TextView rainChanceText;
    private LinearLayout hourlyTable;
    private LinearLayout dailyTable;
    private TextView moonText;
    private TextView skyEventText;
    private TextView funFactText;
    private int funFactIndex;
    private String lastSunSummary = "";
    private EditText searchInput;
    private LinearLayout searchResults;
    private LinearLayout weatherPage;
    private LinearLayout prayerPage;
    private Button weatherTab;
    private Button prayerTab;
    private TextView prayerLocationText;
    private TextView prayerDateText;
    private TextView nextPrayerText;
    private TextView prayerStatusText;
    private LinearLayout prayerTable;
    private boolean prayerPageVisible;

    private String currentName = "Jakarta";
    private String currentRegion = "DKI Jakarta";
    private double currentLatitude = -6.200;
    private double currentLongitude = 106.816;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadSavedLocation();
        buildUi();
        loadWeather();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.rgb(224, 242, 254));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(28));
        scrollView.addView(root);

        TextView title = text("Cuaca Lokasi", 34, Color.rgb(12, 47, 74), true);
        root.addView(title);

        TextView subtitle = text(
                "Cuaca dan event langit berdasarkan GPS atau lokasi yang kamu cari.",
                16, Color.rgb(71, 98, 120), false);
        subtitle.setPadding(0, dp(10), 0, dp(20));
        subtitle.setLineSpacing(0, 1.25f);
        root.addView(subtitle);

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        navRow.setBackground(rounded(Color.WHITE, Color.rgb(207, 230, 248), 999));
        LinearLayout.LayoutParams navParams = matchWrap();
        navParams.setMargins(0, 0, 0, dp(18));
        root.addView(navRow, navParams);
        weatherTab = secondaryButton("Cuaca");
        prayerTab = secondaryButton("Jadwal Shalat");
        navRow.addView(weatherTab, weightParams());
        navRow.addView(prayerTab, weightParams());
        weatherTab.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { showPage(false); }
        });
        prayerTab.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { showPage(true); }
        });

        LinearLayout locationCard = card();
        root.addView(locationCard);

        locationText = text(currentName, 22, Color.rgb(12, 47, 74), true);
        locationCard.addView(locationText);

        statusText = text("Memuat cuaca...", 15, Color.rgb(71, 98, 120), false);
        statusText.setPadding(0, dp(4), 0, dp(16));
        locationCard.addView(statusText);

        Button gpsButton = primaryButton("◎  Pakai lokasi GPS saya");
        locationCard.addView(gpsButton, matchWrap());
        gpsButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { useGps(); }
        });

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setPadding(0, dp(14), 0, 0);
        locationCard.addView(searchRow);

        searchInput = new EditText(this);
        searchInput.setHint("Cari kota / kecamatan");
        searchInput.setSingleLine(true);
        searchInput.setTextSize(16);
        searchInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        searchInput.setBackground(rounded(Color.WHITE, Color.rgb(186, 214, 240), 14));
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, dp(52), 1f));

        Button searchButton = primaryButton("Cari");
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(dp(92), dp(52));
        searchParams.setMargins(dp(10), 0, 0, 0);
        searchRow.addView(searchButton, searchParams);
        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { searchLocation(); }
        });

        searchResults = new LinearLayout(this);
        searchResults.setOrientation(LinearLayout.VERTICAL);
        locationCard.addView(searchResults);

        weatherPage = new LinearLayout(this);
        weatherPage.setOrientation(LinearLayout.VERTICAL);
        root.addView(weatherPage, matchWrap());

        LinearLayout weatherCard = card();
        LinearLayout.LayoutParams weatherParams = matchWrap();
        weatherParams.setMargins(0, dp(18), 0, 0);
        weatherPage.addView(weatherCard, weatherParams);

        temperatureText = text("--°C", 64, Color.rgb(2, 119, 189), true);
        temperatureText.setGravity(Gravity.CENTER);
        weatherCard.addView(temperatureText);

        conditionText = text("Memuat kondisi...", 20, Color.rgb(12, 47, 74), true);
        conditionText.setGravity(Gravity.CENTER);
        weatherCard.addView(conditionText);

        LinearLayout metricRowOne = new LinearLayout(this);
        metricRowOne.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams metricRowParams = matchWrap();
        metricRowParams.setMargins(0, dp(18), 0, dp(10));
        weatherCard.addView(metricRowOne, metricRowParams);
        feelsLikeText = addMetric(metricRowOne, "Terasa seperti");
        humidityText = addMetric(metricRowOne, "Kelembapan");

        LinearLayout metricRowTwo = new LinearLayout(this);
        metricRowTwo.setOrientation(LinearLayout.HORIZONTAL);
        weatherCard.addView(metricRowTwo, matchWrap());
        windText = addMetric(metricRowTwo, "Angin");
        rainChanceText = addMetric(metricRowTwo, "Peluang hujan 3 jam");

        Button refreshButton = primaryButton("Perbarui cuaca");
        LinearLayout.LayoutParams refreshParams = matchWrap();
        refreshParams.setMargins(0, dp(16), 0, 0);
        weatherCard.addView(refreshButton, refreshParams);
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { loadWeather(); }
        });

        LinearLayout eventCard = card();
        LinearLayout.LayoutParams eventParams = matchWrap();
        eventParams.setMargins(0, dp(18), 0, 0);
        weatherPage.addView(eventCard, eventParams);
        eventCard.addView(text("Event langit di lokasi ini", 20, Color.rgb(12, 47, 74), true));

        moonText = text("", 16, Color.rgb(45, 73, 94), false);
        moonText.setPadding(0, dp(12), 0, 0);
        moonText.setLineSpacing(0, 1.4f);
        eventCard.addView(moonText);

        skyEventText = text("", 16, Color.rgb(45, 73, 94), false);
        skyEventText.setPadding(0, dp(14), 0, 0);
        skyEventText.setLineSpacing(0, 1.4f);
        eventCard.addView(skyEventText);

        funFactText = text("", 15, Color.rgb(71, 98, 120), false);
        funFactText.setPadding(dp(14), dp(14), dp(14), dp(14));
        funFactText.setLineSpacing(0, 1.35f);
        funFactText.setBackground(rounded(Color.rgb(255, 248, 225), Color.rgb(255, 224, 130), 16));
        LinearLayout.LayoutParams funFactParams = matchWrap();
        funFactParams.setMargins(0, dp(16), 0, 0);
        eventCard.addView(funFactText, funFactParams);

        Button funFactButton = secondaryButton("Fun fact lain");
        LinearLayout.LayoutParams funFactButtonParams = matchWrap();
        funFactButtonParams.setMargins(0, dp(12), 0, 0);
        eventCard.addView(funFactButton, funFactButtonParams);
        funFactButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                funFactIndex++;
                refreshAstronomy(lastSunSummary);
            }
        });

        LinearLayout hourlyCard = card();
        LinearLayout.LayoutParams hourlyParams = matchWrap();
        hourlyParams.setMargins(0, dp(18), 0, 0);
        weatherPage.addView(hourlyCard, hourlyParams);
        hourlyCard.addView(text("12 jam ke depan", 20, Color.rgb(12, 47, 74), true));
        hourlyTable = new LinearLayout(this);
        hourlyTable.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams hourlyTableParams = matchWrap();
        hourlyTableParams.setMargins(0, dp(14), 0, 0);
        hourlyCard.addView(hourlyTable, hourlyTableParams);

        LinearLayout dailyCard = card();
        LinearLayout.LayoutParams dailyParams = matchWrap();
        dailyParams.setMargins(0, dp(18), 0, 0);
        weatherPage.addView(dailyCard, dailyParams);
        dailyCard.addView(text("7 hari ke depan", 20, Color.rgb(12, 47, 74), true));
        dailyTable = new LinearLayout(this);
        dailyTable.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams dailyTableParams = matchWrap();
        dailyTableParams.setMargins(0, dp(14), 0, 0);
        dailyCard.addView(dailyTable, dailyTableParams);

        TextView source = text(
                "Data cuaca: Open-Meteo. Ini prakiraan model, bukan peringatan resmi BMKG.",
                13, Color.rgb(100, 125, 145), false);
        source.setPadding(0, dp(20), 0, 0);
        source.setGravity(Gravity.CENTER);
        weatherPage.addView(source);

        prayerPage = new LinearLayout(this);
        prayerPage.setOrientation(LinearLayout.VERTICAL);
        prayerPage.setVisibility(View.GONE);
        root.addView(prayerPage, matchWrap());

        LinearLayout prayerCard = card();
        LinearLayout.LayoutParams prayerCardParams = matchWrap();
        prayerCardParams.setMargins(0, dp(18), 0, 0);
        prayerPage.addView(prayerCard, prayerCardParams);
        prayerCard.addView(text("Jadwal Shalat", 24, Color.rgb(12, 47, 74), true));

        prayerLocationText = text(currentName, 16, Color.rgb(45, 73, 94), true);
        prayerLocationText.setPadding(0, dp(8), 0, 0);
        prayerCard.addView(prayerLocationText);

        prayerDateText = text("Memuat tanggal...", 15, Color.rgb(71, 98, 120), false);
        prayerDateText.setPadding(0, dp(4), 0, dp(16));
        prayerCard.addView(prayerDateText);

        LinearLayout nextBox = new LinearLayout(this);
        nextBox.setOrientation(LinearLayout.VERTICAL);
        nextBox.setPadding(dp(16), dp(14), dp(16), dp(14));
        nextBox.setBackground(rounded(Color.rgb(232, 245, 233), Color.rgb(165, 214, 167), 18));
        prayerCard.addView(nextBox, matchWrap());
        TextView nextLabel = text("SHALAT BERIKUTNYA", 11, Color.rgb(46, 125, 50), true);
        nextLabel.setLetterSpacing(0.06f);
        nextBox.addView(nextLabel);
        nextPrayerText = text("Memuat...", 22, Color.rgb(27, 94, 32), true);
        nextPrayerText.setPadding(0, dp(5), 0, 0);
        nextBox.addView(nextPrayerText);

        prayerTable = new LinearLayout(this);
        prayerTable.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams prayerTableParams = matchWrap();
        prayerTableParams.setMargins(0, dp(16), 0, 0);
        prayerCard.addView(prayerTable, prayerTableParams);

        prayerStatusText = text("Metode Kementerian Agama Republik Indonesia · data Aladhan", 13, Color.rgb(100, 125, 145), false);
        prayerStatusText.setPadding(0, dp(16), 0, 0);
        prayerStatusText.setLineSpacing(0, 1.3f);
        prayerCard.addView(prayerStatusText);

        Button refreshPrayerButton = primaryButton("Perbarui jadwal shalat");
        LinearLayout.LayoutParams refreshPrayerParams = matchWrap();
        refreshPrayerParams.setMargins(0, dp(16), 0, 0);
        prayerCard.addView(refreshPrayerButton, refreshPrayerParams);
        refreshPrayerButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { loadPrayerTimes(); }
        });

        setContentView(scrollView);
        showPage(false);
        updateLocationLabel();
    }

    private void setLocation(String name, String region, double latitude, double longitude, boolean reload) {
        currentName = name;
        currentRegion = region == null ? "" : region;
        currentLatitude = latitude;
        currentLongitude = longitude;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("name", currentName)
                .putString("region", currentRegion)
                .putFloat("latitude", (float) currentLatitude)
                .putFloat("longitude", (float) currentLongitude)
                .apply();
        updateLocationLabel();
        searchResults.removeAllViews();
        if (reload) {
            loadWeather();
            if (prayerPageVisible) loadPrayerTimes();
        }
    }

    private void loadSavedLocation() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        currentName = prefs.getString("name", currentName);
        currentRegion = prefs.getString("region", currentRegion);
        currentLatitude = prefs.getFloat("latitude", (float) currentLatitude);
        currentLongitude = prefs.getFloat("longitude", (float) currentLongitude);
    }

    private void updateLocationLabel() {
        locationText.setText(currentName);
        statusText.setText(currentRegion.isEmpty()
                ? String.format(Locale.US, "%.3f, %.3f", currentLatitude, currentLongitude)
                : currentRegion + "  ·  " + String.format(Locale.US, "%.3f, %.3f", currentLatitude, currentLongitude));
        refreshAstronomy(null);
    }

    private void showPage(boolean prayer) {
        prayerPageVisible = prayer;
        if (weatherPage != null) weatherPage.setVisibility(prayer ? View.GONE : View.VISIBLE);
        if (prayerPage != null) prayerPage.setVisibility(prayer ? View.VISIBLE : View.GONE);
        styleTab(weatherTab, !prayer);
        styleTab(prayerTab, prayer);
        if (prayer) loadPrayerTimes();
    }

    private void styleTab(Button button, boolean selected) {
        if (button == null) return;
        button.setTextColor(selected ? Color.WHITE : Color.rgb(12, 47, 74));
        button.setBackground(rounded(
                selected ? Color.rgb(2, 119, 189) : Color.rgb(240, 248, 255),
                selected ? Color.rgb(2, 119, 189) : Color.rgb(186, 214, 240),
                999));
    }

    private void loadPrayerTimes() {
        if (prayerTable == null) return;
        prayerLocationText.setText(currentName);
        prayerStatusText.setText("Memuat jadwal shalat untuk " + currentName + "...");
        final String nameSnapshot = currentName;
        final double latitudeSnapshot = currentLatitude;
        final double longitudeSnapshot = currentLongitude;
        final String dateKey = new SimpleDateFormat("dd-MM-yyyy", Locale.US).format(new Date());

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = "https://api.aladhan.com/v1/timings/" + dateKey
                            + "?latitude=" + latitudeSnapshot
                            + "&longitude=" + longitudeSnapshot
                            + "&method=20";
                    String json = fetch(url);
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putString("prayer_cache", json)
                            .putString("prayer_cache_key", nameSnapshot + "|" + dateKey)
                            .apply();
                    showPrayerData(nameSnapshot, json, false);
                } catch (final Exception error) {
                    SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
                    String cache = prefs.getString("prayer_cache", "");
                    String cacheKey = prefs.getString("prayer_cache_key", "");
                    if (cache != null && !cache.isEmpty()
                            && (nameSnapshot + "|" + dateKey).equals(cacheKey)) {
                        showPrayerData(nameSnapshot, cache, true);
                    } else {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                prayerDateText.setText("Jadwal belum tersedia");
                                nextPrayerText.setText("Cek koneksi internet");
                                prayerStatusText.setText("Gagal memuat jadwal shalat. Cek internet lalu perbarui.");
                            }
                        });
                    }
                }
            }
        });
    }

    private void showPrayerData(final String nameSnapshot, String json, final boolean fromCache) {
        try {
            JSONObject root = new JSONObject(json);
            JSONObject data = root.getJSONObject("data");
            JSONObject timings = data.getJSONObject("timings");
            JSONObject hijri = data.getJSONObject("date").getJSONObject("hijri");
            JSONObject meta = data.optJSONObject("meta");
            final String timezone = meta == null ? TimeZone.getDefault().getID() : meta.optString("timezone", TimeZone.getDefault().getID());
            final String hijriDate = hijri.optString("day", "") + " "
                    + hijri.getJSONObject("month").optString("en", "") + " "
                    + hijri.optString("year", "") + " H";
            final String gregorianDate = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID")).format(new Date());

            String[][] definitions = {
                    {"Imsak", "Imsak"},
                    {"Subuh", "Fajr"},
                    {"Terbit", "Sunrise"},
                    {"Dzuhur", "Dhuhr"},
                    {"Ashar", "Asr"},
                    {"Maghrib", "Maghrib"},
                    {"Isya", "Isha"}
            };
            final List<String[]> rows = new ArrayList<>();
            for (String[] definition : definitions) {
                rows.add(new String[]{definition[0], cleanPrayerTime(timings.optString(definition[1], "-"))});
            }

            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    if (!nameSnapshot.equals(currentName)) return;
                    prayerLocationText.setText(currentName);
                    prayerDateText.setText(gregorianDate + "\n" + hijriDate + " · " + timezone);
                    renderPrayerTable(rows, timezone);
                    prayerStatusText.setText((fromCache ? "Menampilkan jadwal tersimpan. " : "")
                            + "Metode Kementerian Agama Republik Indonesia · data Aladhan. "
                            + "Jadwal masjid setempat bisa berbeda 1–2 menit karena ihtiyati.");
                }
            });
        } catch (Exception error) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    prayerStatusText.setText("Data jadwal shalat tidak bisa dibaca.");
                }
            });
        }
    }

    private String cleanPrayerTime(String value) {
        if (value == null) return "-";
        String cleaned = value.trim();
        int space = cleaned.indexOf(' ');
        if (space > 0) cleaned = cleaned.substring(0, space);
        return cleaned.replace(':', '.');
    }

    private void renderPrayerTable(List<String[]> rows, String timezone) {
        prayerTable.removeAllViews();
        prayerTable.setBackground(rounded(Color.WHITE, Color.rgb(207, 230, 248), 16));
        prayerTable.setPadding(dp(6), dp(4), dp(6), dp(4));

        Calendar now = Calendar.getInstance(TimeZone.getTimeZone(timezone));
        int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int nextIndex = -1;
        int nextMinutes = -1;
        for (int i = 0; i < rows.size(); i++) {
            String name = rows.get(i)[0];
            if ("Imsak".equals(name) || "Terbit".equals(name)) continue;
            int minutes = parseClockMinutes(rows.get(i)[1]);
            if (minutes > nowMinutes) {
                nextIndex = i;
                nextMinutes = minutes;
                break;
            }
        }
        if (nextIndex >= 0) {
            int remaining = nextMinutes - nowMinutes;
            nextPrayerText.setText(rows.get(nextIndex)[0] + " pukul " + rows.get(nextIndex)[1]
                    + "\n" + formatRemaining(remaining) + " lagi");
        } else {
            nextPrayerText.setText("Subuh besok\nJadwal hari ini sudah selesai");
        }

        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(Color.rgb(226, 238, 248));
                prayerTable.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(12), dp(12), dp(12));
            if (i == nextIndex) {
                row.setBackgroundColor(Color.rgb(232, 245, 233));
            } else if (i % 2 == 1) {
                row.setBackgroundColor(Color.rgb(248, 252, 255));
            }
            TextView nameView = text(rows.get(i)[0], 16, Color.rgb(12, 47, 74), i == nextIndex);
            TextView timeView = text(rows.get(i)[1], 17, Color.rgb(2, 119, 189), true);
            timeView.setGravity(Gravity.END);
            row.addView(nameView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(timeView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            prayerTable.addView(row, matchWrap());
        }
    }

    private int parseClockMinutes(String value) {
        try {
            String[] parts = value.replace('.', ':').split(":");
            return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        } catch (Exception error) {
            return -1;
        }
    }

    private String formatRemaining(int minutes) {
        if (minutes < 60) return minutes + " menit";
        int hours = minutes / 60;
        int rest = minutes % 60;
        return rest == 0 ? hours + " jam" : hours + " jam " + rest + " menit";
    }

    private void loadWeather() {
        statusText.setText("Memuat cuaca " + currentName + "...");
        final String nameSnapshot = currentName;
        final double latitudeSnapshot = currentLatitude;
        final double longitudeSnapshot = currentLongitude;

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = "https://api.open-meteo.com/v1/forecast"
                            + "?latitude=" + latitudeSnapshot
                            + "&longitude=" + longitudeSnapshot
                            + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m,wind_direction_10m"
                            + "&hourly=temperature_2m,precipitation_probability,weather_code"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset"
                            + "&forecast_days=7&timezone=auto";
                    JSONObject data = new JSONObject(fetch(url));
                    final WeatherView weather = parseWeather(data);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!nameSnapshot.equals(currentName)) return;
                            temperatureText.setText(weather.temperature);
                            conditionText.setText(weather.condition);
                            feelsLikeText.setText(weather.feelsLike);
                            humidityText.setText(weather.humidity);
                            windText.setText(weather.wind);
                            rainChanceText.setText(weather.rainChance);
                            renderTable(hourlyTable,
                                    new String[]{"Jam", "Suhu", "Hujan", "Kondisi"},
                                    weather.hourlyRows);
                            renderTable(dailyTable,
                                    new String[]{"Hari", "Min–maks", "Hujan", "Kondisi"},
                                    weather.dailyRows);
                            updateLocationLabel();
                            refreshAstronomy(weather.sun);
                        }
                    });
                } catch (final Exception error) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            statusText.setText("Gagal memuat cuaca. Cek internet lalu perbarui.");
                            conditionText.setText("Data belum tersedia");
                            feelsLikeText.setText("-");
                            humidityText.setText("-");
                            windText.setText("-");
                            rainChanceText.setText("-");
                        }
                    });
                }
            }
        });
    }

    private WeatherView parseWeather(JSONObject data) throws Exception {
        JSONObject current = data.getJSONObject("current");
        JSONObject hourly = data.getJSONObject("hourly");
        JSONObject daily = data.getJSONObject("daily");

        WeatherView view = new WeatherView();
        double temperature = current.optDouble("temperature_2m", Double.NaN);
        view.temperature = formatNumber(temperature, 1) + "°C";
        view.condition = weatherLabel(current.optInt("weather_code", -1));

        int rainChance = maxRainChanceNextHours(current.optString("time", ""), hourly, 4);
        view.feelsLike = formatNumber(current.optDouble("apparent_temperature", Double.NaN), 1) + "°C";
        view.humidity = formatNumber(current.optDouble("relative_humidity_2m", Double.NaN), 0) + "%";
        view.wind = formatNumber(current.optDouble("wind_speed_10m", Double.NaN), 0) + " km/jam\n"
                + windDirection(current.optDouble("wind_direction_10m", Double.NaN)).toLowerCase(Locale.ROOT);
        view.rainChance = (rainChance < 0 ? "-" : rainChance + "%") + "\n"
                + formatNumber(current.optDouble("precipitation", 0), 1) + " mm sekarang";

        view.sun = buildSunSummary(daily);
        view.hourlyRows = buildHourlyRows(current.optString("time", ""), hourly);
        view.dailyRows = buildDailyRows(daily);
        return view;
    }

    private int maxRainChanceNextHours(String currentTime, JSONObject hourly, int count) {
        JSONArray times = hourly.optJSONArray("time");
        JSONArray probabilities = hourly.optJSONArray("precipitation_probability");
        if (times == null || probabilities == null) return -1;
        int start = findHourIndex(currentTime, times);
        int max = -1;
        for (int i = start; i < Math.min(times.length(), start + count); i++) {
            if (!probabilities.isNull(i)) max = Math.max(max, probabilities.optInt(i, -1));
        }
        return max;
    }

    private void refreshAstronomy(String sunSummary) {
        if (moonText == null || skyEventText == null || funFactText == null) return;
        long now = System.currentTimeMillis();
        moonText.setText(Astronomy.moonSummary(now));
        if (sunSummary != null && !sunSummary.isEmpty()) lastSunSummary = sunSummary;
        String event = Astronomy.skyEventSummary(now, currentLatitude, currentLongitude);
        if (sunSummary != null && !sunSummary.isEmpty()) {
            event = sunSummary + "\n\n" + event;
        }
        skyEventText.setText(event);
        int daySeed = (int) (now / 86400000L);
        funFactText.setText(Astronomy.funFact(daySeed + funFactIndex, currentLatitude, currentName));
    }

    private String buildSunSummary(JSONObject daily) {
        JSONArray sunrises = daily.optJSONArray("sunrise");
        JSONArray sunsets = daily.optJSONArray("sunset");
        if (sunrises == null || sunsets == null || sunrises.length() == 0 || sunsets.length() == 0) return "";
        String sunrise = sunrises.optString(0, "");
        String sunset = sunsets.optString(0, "");
        String sunriseTime = sunrise.length() >= 16 ? sunrise.substring(11, 16).replace(':', '.') : sunrise;
        String sunsetTime = sunset.length() >= 16 ? sunset.substring(11, 16).replace(':', '.') : sunset;
        return "Matahari terbit " + sunriseTime + " · terbenam " + sunsetTime + " waktu lokasi.";
    }

    private List<String[]> buildHourlyRows(String currentTime, JSONObject hourly) {
        JSONArray times = hourly.optJSONArray("time");
        JSONArray temperatures = hourly.optJSONArray("temperature_2m");
        JSONArray probabilities = hourly.optJSONArray("precipitation_probability");
        JSONArray codes = hourly.optJSONArray("weather_code");
        List<String[]> rows = new ArrayList<>();
        if (times == null || temperatures == null) return rows;

        int start = findHourIndex(currentTime, times);
        for (int i = start; i < Math.min(times.length(), start + 12); i++) {
            String time = times.optString(i, "");
            String hour = time.length() >= 16 ? time.substring(11, 16).replace(':', '.') : time;
            int probability = probabilities == null || probabilities.isNull(i) ? -1 : probabilities.optInt(i, -1);
            int code = codes == null ? -1 : codes.optInt(i, -1);
            rows.add(new String[]{
                    hour,
                    formatNumber(temperatures.optDouble(i, Double.NaN), 0) + "°C",
                    probability < 0 ? "-" : probability + "%",
                    weatherLabel(code)
            });
        }
        return rows;
    }

    private List<String[]> buildDailyRows(JSONObject daily) {
        JSONArray times = daily.optJSONArray("time");
        JSONArray codes = daily.optJSONArray("weather_code");
        JSONArray maxTemperatures = daily.optJSONArray("temperature_2m_max");
        JSONArray minTemperatures = daily.optJSONArray("temperature_2m_min");
        JSONArray probabilities = daily.optJSONArray("precipitation_probability_max");
        List<String[]> rows = new ArrayList<>();
        if (times == null || maxTemperatures == null || minTemperatures == null) {
            return rows;
        }

        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat outputFormat = new SimpleDateFormat("EEE, d MMM", new Locale("id", "ID"));
        for (int i = 0; i < times.length(); i++) {
            String rawDate = times.optString(i, "");
            String dateLabel = rawDate;
            try {
                Date date = inputFormat.parse(rawDate);
                if (date != null) dateLabel = outputFormat.format(date);
            } catch (Exception ignored) {
            }
            int probability = probabilities == null || probabilities.isNull(i) ? -1 : probabilities.optInt(i, -1);
            int code = codes == null ? -1 : codes.optInt(i, -1);
            rows.add(new String[]{
                    dateLabel,
                    formatNumber(minTemperatures.optDouble(i, Double.NaN), 0) + "–"
                            + formatNumber(maxTemperatures.optDouble(i, Double.NaN), 0) + "°C",
                    probability < 0 ? "-" : probability + "%",
                    weatherLabel(code)
            });
        }
        return rows;
    }

    private int findHourIndex(String currentTime, JSONArray times) {
        String prefix = currentTime.length() >= 13 ? currentTime.substring(0, 13) : currentTime;
        for (int i = 0; i < times.length(); i++) {
            if (times.optString(i, "").startsWith(prefix)) return i;
        }
        return 0;
    }

    private void searchLocation() {
        final String query = searchInput.getText().toString().trim();
        if (query.length() < 2) {
            Toast.makeText(this, "Tulis minimal dua huruf nama lokasi.", Toast.LENGTH_SHORT).show();
            return;
        }
        statusText.setText("Mencari " + query + "...");
        searchResults.removeAllViews();

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = "https://geocoding-api.open-meteo.com/v1/search?name="
                            + URLEncoder.encode(query, "UTF-8")
                            + "&count=6&language=id&format=json";
                    JSONObject data = new JSONObject(fetch(url));
                    final JSONArray results = data.optJSONArray("results");
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            showSearchResults(results);
                        }
                    });
                } catch (final Exception error) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            statusText.setText("Pencarian lokasi gagal. Cek internet lalu coba lagi.");
                        }
                    });
                }
            }
        });
    }

    private void showSearchResults(JSONArray results) {
        searchResults.removeAllViews();
        if (results == null || results.length() == 0) {
            statusText.setText("Lokasi tidak ketemu. Coba nama kota atau kecamatan lain.");
            return;
        }
        statusText.setText("Pilih lokasi yang paling tepat:");
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.optJSONObject(i);
            if (item == null) continue;
            final String name = item.optString("name", "Lokasi pilihan");
            String admin2 = item.optString("admin2", "");
            String admin1 = item.optString("admin1", "");
            String country = item.optString("country", "");
            final String region = joinNonEmpty(admin2, admin1, country);
            final double latitude = item.optDouble("latitude", Double.NaN);
            final double longitude = item.optDouble("longitude", Double.NaN);
            if (Double.isNaN(latitude) || Double.isNaN(longitude)) continue;

            Button button = secondaryButton(region.isEmpty() ? name : name + " — " + region);
            button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams params = matchWrap();
            params.setMargins(0, dp(8), 0, 0);
            searchResults.addView(button, params);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    searchInput.setText(name);
                    setLocation(name, region, latitude, longitude, true);
                }
            });
        }
    }

    private void useGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQUEST_LOCATION);
            return;
        }
        requestGpsLocation();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION) {
            boolean granted = false;
            for (int result : grantResults) {
                if (result == PackageManager.PERMISSION_GRANTED) granted = true;
            }
            if (granted) {
                requestGpsLocation();
            } else {
                Toast.makeText(this, "Izin lokasi ditolak. Kamu tetap bisa cari lokasi manual.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void requestGpsLocation() {
        final LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) {
            Toast.makeText(this, "Layanan lokasi tidak tersedia.", Toast.LENGTH_SHORT).show();
            return;
        }

        Location lastKnown = null;
        try {
            Location gps = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location network = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            lastKnown = newerLocation(gps, network);
        } catch (SecurityException ignored) {
        }

        statusText.setText("Mengambil lokasi GPS...");
        final Location fallback = lastKnown;
        final boolean[] delivered = {false};

        final LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (delivered[0]) return;
                delivered[0] = true;
                manager.removeUpdates(this);
                applyGpsLocation(location);
            }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
            @Override public void onProviderEnabled(String provider) { }
            @Override public void onProviderDisabled(String provider) { }
        };

        try {
            boolean requested = false;
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener, Looper.getMainLooper());
                requested = true;
            }
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, listener, Looper.getMainLooper());
                requested = true;
            }
            if (!requested) {
                if (fallback != null) applyGpsLocation(fallback);
                else statusText.setText("GPS mati. Nyalakan lokasi HP atau cari manual.");
                return;
            }
        } catch (SecurityException error) {
            statusText.setText("Izin lokasi belum diberikan.");
            return;
        }

        mainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (delivered[0]) return;
                delivered[0] = true;
                manager.removeUpdates(listener);
                if (fallback != null) {
                    applyGpsLocation(fallback);
                } else {
                    statusText.setText("GPS belum dapat posisi. Coba di luar ruangan atau cari manual.");
                }
            }
        }, 12000);
    }

    private Location newerLocation(Location first, Location second) {
        if (first == null) return second;
        if (second == null) return first;
        return first.getTime() >= second.getTime() ? first : second;
    }

    private void applyGpsLocation(final Location location) {
        statusText.setText("Mencari nama lokasi GPS...");
        executor.execute(new Runnable() {
            @Override
            public void run() {
                String name = "Lokasi GPS saya";
                String region = "Berdasarkan posisi perangkat";
                try {
                    Geocoder geocoder = new Geocoder(MainActivity.this, new Locale("id", "ID"));
                    List<Address> addresses = geocoder.getFromLocation(
                            location.getLatitude(), location.getLongitude(), 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        String locality = firstNonEmpty(address.getSubLocality(), address.getLocality(), address.getSubAdminArea());
                        String admin = firstNonEmpty(address.getSubAdminArea(), address.getAdminArea());
                        if (!locality.isEmpty()) name = locality;
                        region = joinNonEmpty(admin, address.getCountryName());
                        if (region.isEmpty()) region = "Berdasarkan posisi perangkat";
                    }
                } catch (Exception ignored) {
                }
                final String finalName = name;
                final String finalRegion = region;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        setLocation(finalName, finalRegion,
                                location.getLatitude(), location.getLongitude(), true);
                    }
                });
            }
        });
    }

    private String fetch(String urlText) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlText).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept", "application/json");
        int code = connection.getResponseCode();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream(),
                StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) builder.append(line);
        reader.close();
        connection.disconnect();
        if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
        return builder.toString();
    }

    private String weatherLabel(int code) {
        if (code == 0) return "Cerah";
        if (code == 1) return "Sebagian cerah";
        if (code == 2) return "Berawan sebagian";
        if (code == 3) return "Mendung";
        if (code == 45 || code == 48) return "Berkabut";
        if (code == 51 || code == 53 || code == 55) return "Gerimis";
        if (code == 56 || code == 57) return "Gerimis membeku";
        if (code == 61) return "Hujan ringan";
        if (code == 63) return "Hujan sedang";
        if (code == 65) return "Hujan lebat";
        if (code == 66 || code == 67) return "Hujan membeku";
        if (code == 71 || code == 73 || code == 75 || code == 77) return "Salju";
        if (code == 80) return "Hujan lokal ringan";
        if (code == 81) return "Hujan lokal sedang";
        if (code == 82) return "Hujan lokal lebat";
        if (code == 85 || code == 86) return "Hujan salju";
        if (code == 95) return "Hujan petir";
        if (code == 96 || code == 99) return "Hujan petir dan es";
        return "Kondisi tidak diketahui";
    }

    private String windDirection(double degrees) {
        if (Double.isNaN(degrees)) return "-";
        String[] labels = {"Utara", "Timur laut", "Timur", "Tenggara", "Selatan", "Barat daya", "Barat", "Barat laut"};
        int index = (int) Math.round((((degrees % 360) + 360) % 360) / 45.0) % 8;
        return labels[index];
    }

    private String formatNumber(double value, int digits) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "-";
        return String.format(Locale.US, "%." + digits + "f", value).replace('.', ',');
    }

    private String joinNonEmpty(String... values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) continue;
            if (builder.length() > 0) builder.append(", ");
            builder.append(value.trim());
        }
        return builder.toString();
    }

    private String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value.trim();
        }
        return "";
    }

    private TextView addMetric(LinearLayout row, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackground(rounded(Color.rgb(240, 248, 255), Color.rgb(207, 230, 248), 16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(dp(4), 0, dp(4), 0);
        row.addView(box, params);

        TextView labelView = text(label.toUpperCase(Locale.ROOT), 11, Color.rgb(100, 125, 145), true);
        labelView.setLetterSpacing(0.06f);
        box.addView(labelView);

        TextView valueView = text("-", 17, Color.rgb(12, 47, 74), true);
        valueView.setPadding(0, dp(5), 0, 0);
        valueView.setLineSpacing(0, 1.2f);
        box.addView(valueView);
        return valueView;
    }

    private void renderTable(LinearLayout table, String[] headers, List<String[]> rows) {
        table.removeAllViews();
        table.setBackground(rounded(Color.WHITE, Color.rgb(207, 230, 248), 16));
        table.setPadding(dp(6), dp(4), dp(6), dp(4));
        addTableRow(table, headers, true, false);
        if (rows == null || rows.isEmpty()) {
            addTableRow(table, new String[]{"-", "-", "-", "Data belum tersedia"}, false, true);
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            addTableRow(table, rows.get(i), false, i % 2 == 1);
        }
    }

    private void addTableRow(LinearLayout table, String[] values, boolean header, boolean alternate) {
        if (table.getChildCount() > 0) {
            View divider = new View(this);
            divider.setBackgroundColor(Color.rgb(226, 238, 248));
            table.addView(divider, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(10), dp(8), dp(10));
        if (header) {
            row.setBackgroundColor(Color.rgb(224, 242, 254));
        } else if (alternate) {
            row.setBackgroundColor(Color.rgb(248, 252, 255));
        }

        float[] weights = {1.15f, 0.95f, 0.75f, 1.55f};
        for (int i = 0; i < values.length; i++) {
            TextView cell = text(values[i], header ? 12 : 14,
                    header ? Color.rgb(71, 98, 120) : Color.rgb(45, 73, 94),
                    header || i == 1);
            cell.setGravity(i == 3 ? Gravity.START : Gravity.CENTER);
            cell.setPadding(dp(4), 0, dp(4), 0);
            cell.setLineSpacing(0, 1.15f);
            if (header) cell.setLetterSpacing(0.04f);
            row.addView(cell, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weights[i]));
        }
        table.addView(row, matchWrap());
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setBackground(rounded(Color.WHITE, Color.rgb(207, 230, 248), 24));
        card.setElevation(dp(3));
        return card;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif",
                bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setLetterSpacing(0.01f);
        return view;
    }

    private Button primaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        button.setTextColor(Color.WHITE);
        button.setBackground(rounded(Color.rgb(2, 119, 189), Color.rgb(2, 119, 189), 999));
        button.setMinHeight(dp(52));
        return button;
    }

    private Button secondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTextColor(Color.rgb(12, 47, 74));
        button.setBackground(rounded(Color.rgb(240, 248, 255), Color.rgb(186, 214, 240), 999));
        button.setMinHeight(dp(50));
        return button;
    }

    private Button smallButton(String label) {
        Button button = secondaryButton(label);
        button.setTextSize(14);
        button.setPadding(dp(4), 0, dp(4), 0);
        return button;
    }

    private GradientDrawable rounded(int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams weightParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(50), 1f);
        params.setMargins(dp(3), 0, dp(3), 0);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class WeatherView {
        String temperature;
        String condition;
        String feelsLike;
        String humidity;
        String wind;
        String rainChance;
        List<String[]> hourlyRows;
        List<String[]> dailyRows;
        String sun;
    }
}
