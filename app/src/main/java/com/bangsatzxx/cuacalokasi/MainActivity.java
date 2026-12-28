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
import java.util.List;
import java.util.Locale;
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
    private TextView detailText;
    private TextView hourlyText;
    private TextView dailyText;
    private TextView moonText;
    private TextView skyEventText;
    private TextView funFactText;
    private int funFactIndex;
    private String lastSunSummary = "";
    private EditText searchInput;
    private LinearLayout searchResults;

    private String currentName = "Bakti Jaya, Setu";
    private String currentRegion = "Tangerang Selatan, Banten";
    private double currentLatitude = -6.424;
    private double currentLongitude = 106.682;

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

        TextView title = text("Cuaca Lokasi", 38, Color.rgb(12, 47, 74), true);
        root.addView(title);

        TextView subtitle = text(
                "Cuaca sekarang, per jam, dan 7 hari ke depan berdasarkan lokasi pilihan atau GPS HP kamu.",
                16, Color.rgb(71, 98, 120), false);
        subtitle.setPadding(0, dp(10), 0, dp(20));
        subtitle.setLineSpacing(0, 1.25f);
        root.addView(subtitle);

        LinearLayout locationCard = card();
        root.addView(locationCard);

        locationText = text(currentName, 22, Color.rgb(12, 47, 74), true);
        locationCard.addView(locationText);

        statusText = text("Memuat cuaca...", 15, Color.rgb(71, 98, 120), false);
        statusText.setPadding(0, dp(4), 0, dp(16));
        locationCard.addView(statusText);

        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        locationCard.addView(quickRow);

        Button gpsButton = smallButton("GPS saya");
        Button baktiButton = smallButton("Bakti Jaya");
        Button susukanButton = smallButton("Susukan");
        quickRow.addView(gpsButton, weightParams());
        quickRow.addView(baktiButton, weightParams());
        quickRow.addView(susukanButton, weightParams());

        gpsButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { useGps(); }
        });
        baktiButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                setLocation("Bakti Jaya, Setu", "Tangerang Selatan, Banten", -6.424, 106.682, true);
            }
        });
        susukanButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                setLocation("Susukan, Banjarnegara", "Jawa Tengah", -7.472, 109.416, true);
            }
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

        LinearLayout weatherCard = card();
        LinearLayout.LayoutParams weatherParams = matchWrap();
        weatherParams.setMargins(0, dp(18), 0, 0);
        root.addView(weatherCard, weatherParams);

        temperatureText = text("--°C", 64, Color.rgb(2, 119, 189), true);
        temperatureText.setGravity(Gravity.CENTER);
        weatherCard.addView(temperatureText);

        conditionText = text("Memuat kondisi...", 20, Color.rgb(12, 47, 74), true);
        conditionText.setGravity(Gravity.CENTER);
        weatherCard.addView(conditionText);

        detailText = text("", 16, Color.rgb(71, 98, 120), false);
        detailText.setGravity(Gravity.CENTER);
        detailText.setPadding(0, dp(14), 0, dp(4));
        detailText.setLineSpacing(0, 1.35f);
        weatherCard.addView(detailText);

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
        root.addView(eventCard, eventParams);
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
        root.addView(hourlyCard, hourlyParams);
        hourlyCard.addView(text("12 jam ke depan", 20, Color.rgb(12, 47, 74), true));
        hourlyText = text("Memuat...", 16, Color.rgb(45, 73, 94), false);
        hourlyText.setPadding(0, dp(12), 0, 0);
        hourlyText.setLineSpacing(0, 1.45f);
        hourlyCard.addView(hourlyText);

        LinearLayout dailyCard = card();
        LinearLayout.LayoutParams dailyParams = matchWrap();
        dailyParams.setMargins(0, dp(18), 0, 0);
        root.addView(dailyCard, dailyParams);
        dailyCard.addView(text("7 hari ke depan", 20, Color.rgb(12, 47, 74), true));
        dailyText = text("Memuat...", 16, Color.rgb(45, 73, 94), false);
        dailyText.setPadding(0, dp(12), 0, 0);
        dailyText.setLineSpacing(0, 1.45f);
        dailyCard.addView(dailyText);

        TextView source = text(
                "Data cuaca: Open-Meteo. Ini prakiraan model, bukan peringatan resmi BMKG.",
                13, Color.rgb(100, 125, 145), false);
        source.setPadding(0, dp(20), 0, 0);
        source.setGravity(Gravity.CENTER);
        root.addView(source);

        setContentView(scrollView);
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
        if (reload) loadWeather();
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
                            detailText.setText(weather.details);
                            hourlyText.setText(weather.hourly);
                            dailyText.setText(weather.daily);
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
                            detailText.setText(error.getClass().getSimpleName());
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
        view.details = "Terasa seperti " + formatNumber(current.optDouble("apparent_temperature", Double.NaN), 1) + "°C"
                + "\nKelembapan " + formatNumber(current.optDouble("relative_humidity_2m", Double.NaN), 0) + "%"
                + "  ·  Angin " + formatNumber(current.optDouble("wind_speed_10m", Double.NaN), 0)
                + " km/jam dari " + windDirection(current.optDouble("wind_direction_10m", Double.NaN)).toLowerCase(Locale.ROOT)
                + "\nPeluang hujan maks. 3 jam: " + (rainChance < 0 ? "-" : rainChance + "%")
                + "  ·  Hujan sekarang " + formatNumber(current.optDouble("precipitation", 0), 1) + " mm";

        view.sun = buildSunSummary(daily);
        view.hourly = buildHourly(current.optString("time", ""), hourly);
        view.daily = buildDaily(daily);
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

    private String buildHourly(String currentTime, JSONObject hourly) {
        JSONArray times = hourly.optJSONArray("time");
        JSONArray temperatures = hourly.optJSONArray("temperature_2m");
        JSONArray probabilities = hourly.optJSONArray("precipitation_probability");
        JSONArray codes = hourly.optJSONArray("weather_code");
        if (times == null || temperatures == null) return "Data per jam tidak tersedia.";

        int start = findHourIndex(currentTime, times);
        StringBuilder builder = new StringBuilder();
        for (int i = start; i < Math.min(times.length(), start + 12); i++) {
            String time = times.optString(i, "");
            String hour = time.length() >= 16 ? time.substring(11, 16).replace(':', '.') : time;
            int probability = probabilities == null || probabilities.isNull(i) ? -1 : probabilities.optInt(i, -1);
            int code = codes == null ? -1 : codes.optInt(i, -1);
            if (builder.length() > 0) builder.append('\n');
            builder.append(hour)
                    .append("  ·  ")
                    .append(formatNumber(temperatures.optDouble(i, Double.NaN), 0)).append("°C")
                    .append("  ·  hujan ").append(probability < 0 ? "-" : probability + "%")
                    .append("  ·  ").append(weatherLabel(code));
        }
        return builder.toString();
    }

    private String buildDaily(JSONObject daily) {
        JSONArray times = daily.optJSONArray("time");
        JSONArray codes = daily.optJSONArray("weather_code");
        JSONArray maxTemperatures = daily.optJSONArray("temperature_2m_max");
        JSONArray minTemperatures = daily.optJSONArray("temperature_2m_min");
        JSONArray probabilities = daily.optJSONArray("precipitation_probability_max");
        if (times == null || maxTemperatures == null || minTemperatures == null) {
            return "Data harian tidak tersedia.";
        }

        StringBuilder builder = new StringBuilder();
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
            if (builder.length() > 0) builder.append('\n');
            builder.append(dateLabel)
                    .append("  ·  ")
                    .append(formatNumber(minTemperatures.optDouble(i, Double.NaN), 0)).append("–")
                    .append(formatNumber(maxTemperatures.optDouble(i, Double.NaN), 0)).append("°C")
                    .append("  ·  hujan ").append(probability < 0 ? "-" : probability + "%")
                    .append("  ·  ").append(weatherLabel(code));
        }
        return builder.toString();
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
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button primaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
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
        String details;
        String hourly;
        String daily;
        String sun;
    }
}
