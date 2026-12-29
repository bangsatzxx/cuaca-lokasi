package com.bangsatzxx.cuacalokasi;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int REQUEST_LOCATION = 77;
    private static final int REQUEST_NOTIFICATION = 78;
    private static final int REQUEST_PHOTO = 79;
    private static final String PREFS = PrayerScheduler.PREFS;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Palet tema (diisi applyTheme sebelum buildUi)
    private boolean dark;
    private int colBg, colCard, colCardAlt, colBorder, colText, colSubText, colMuted;
    private int colAccent, colAccentSoft, colDivider, colGreenBg, colGreenText, colChipBg;

    private SkyHeaderView skyHeader;
    private TextView locationText;
    private TextView statusText;
    private EditText searchInput;
    private LinearLayout searchResults;

    private LinearLayout[] pages = new LinearLayout[4];
    private Button[] tabs = new Button[4];
    private int currentPage = 0;

    // Halaman Cuaca
    private TextView temperatureText;
    private TextView conditionText;
    private TextView feelsLikeText;
    private TextView humidityText;
    private TextView windText;
    private TextView rainChanceText;
    private TextView clearScoreText;
    private TextView clearScoreDetailText;
    private LinearLayout hourlyTable;
    private LinearLayout dailyTable;
    private WebView radarWebView;
    private TextView radarStatusText;
    private boolean radarLoaded = false;

    // Halaman Shalat
    private TextView prayerLocationText;
    private TextView prayerDateText;
    private TextView nextPrayerText;
    private TextView prayerStatusText;
    private LinearLayout prayerTable;
    private CheckBox adzanEnabledBox;
    private TextView adzanStatusText;
    private Button[] leadButtons = new Button[2];
    private CheckBox[] adzanPrayerBoxes = new CheckBox[5];

    // Halaman Langit
    private TextView moonText;
    private TextView skyEventText;
    private TextView calendarText;
    private TextView bacaAwanResultText;
    private final int[] bacaAwanChoice = {1, 0, 1, 1};
    private final List<Button[]> bacaAwanGroups = new ArrayList<>();

    // Halaman Lainnya
    private Button[] themeButtons = new Button[3];
    private TextView offlineStatusText;
    private EditText noteInput;
    private TextView notePhotoText;
    private LinearLayout notesList;
    private String pendingPhotoUri = "";

    private String currentName = "Jakarta";
    private String currentRegion = "DKI Jakarta";
    private double currentLatitude = -6.200;
    private double currentLongitude = 106.816;
    private String lastSunSummary = "";
    private int lastRainChance = -1;
    private String lastConditionLabel = "";
    private String lastTemperatureLabel = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadSavedLocation();
        applyTheme();
        buildUi();
        loadWeather();
        loadPrayerTimes();
        cachePrayerCalendar(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (skyHeader != null) skyHeader.startAnimation();
    }

    @Override
    protected void onPause() {
        if (skyHeader != null) skyHeader.stopAnimation();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void applyTheme() {
        int mode = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("theme_mode", 0);
        if (mode == 1) dark = false;
        else if (mode == 2) dark = true;
        else {
            int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            dark = night == Configuration.UI_MODE_NIGHT_YES;
        }
        if (dark) {
            colBg = Color.rgb(13, 22, 36);
            colCard = Color.rgb(24, 36, 54);
            colCardAlt = Color.rgb(31, 46, 68);
            colBorder = Color.rgb(46, 66, 92);
            colText = Color.rgb(236, 244, 252);
            colSubText = Color.rgb(178, 198, 218);
            colMuted = Color.rgb(140, 162, 184);
            colAccent = Color.rgb(66, 165, 245);
            colAccentSoft = Color.rgb(21, 52, 84);
            colDivider = Color.rgb(42, 60, 84);
            colGreenBg = Color.rgb(24, 56, 40);
            colGreenText = Color.rgb(165, 230, 184);
            colChipBg = Color.rgb(31, 46, 68);
        } else {
            colBg = Color.rgb(224, 242, 254);
            colCard = Color.WHITE;
            colCardAlt = Color.rgb(240, 248, 255);
            colBorder = Color.rgb(207, 230, 248);
            colText = Color.rgb(12, 47, 74);
            colSubText = Color.rgb(45, 73, 94);
            colMuted = Color.rgb(100, 125, 145);
            colAccent = Color.rgb(2, 119, 189);
            colAccentSoft = Color.rgb(224, 242, 254);
            colDivider = Color.rgb(226, 238, 248);
            colGreenBg = Color.rgb(232, 245, 233);
            colGreenText = Color.rgb(27, 94, 32);
            colChipBg = Color.rgb(240, 248, 255);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(colBg);
            getWindow().setNavigationBarColor(colCard);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = getWindow().getDecorView().getSystemUiVisibility();
            if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(colBg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        scrollView.addView(root);

        // Header ringkas
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(headerRow, matchWrap());
        LinearLayout headerText = new LinearLayout(this);
        headerText.setOrientation(LinearLayout.VERTICAL);
        headerRow.addView(headerText, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        headerText.addView(text("Cuaca Lokasi", 26, colText, true));
        TextView subtitle = text("Cuaca · shalat · langit, berdasarkan lokasi",
                13, colMuted, false);
        subtitle.setPadding(0, dp(2), 0, 0);
        headerText.addView(subtitle);
        Button themeButton = secondaryButton(dark ? "☾ Gelap" : "☀ Terang");
        themeButton.setMinHeight(dp(40));
        headerRow.addView(themeButton, new LinearLayout.LayoutParams(dp(104), dp(42)));
        themeButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putInt("theme_mode", dark ? 1 : 2).apply();
                recreate();
            }
        });

        // Navigasi 4 halaman
        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        navRow.setBackground(rounded(colCard, colBorder, 999));
        LinearLayout.LayoutParams navParams = matchWrap();
        navParams.setMargins(0, dp(14), 0, dp(12));
        root.addView(navRow, navParams);
        String[] tabLabels = {"Cuaca", "Shalat", "Langit", "Lainnya"};
        for (int i = 0; i < tabLabels.length; i++) {
            final int index = i;
            tabs[i] = secondaryButton(tabLabels[i]);
            tabs[i].setTextSize(14);
            tabs[i].setMinHeight(dp(42));
            navRow.addView(tabs[i], weightParams());
            tabs[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { showPage(index); }
            });
        }

        // Pemilih lokasi kompak
        LinearLayout locationCard = card();
        locationCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        root.addView(locationCard, matchWrap());

        LinearLayout locationRow = new LinearLayout(this);
        locationRow.setOrientation(LinearLayout.HORIZONTAL);
        locationRow.setGravity(Gravity.CENTER_VERTICAL);
        locationCard.addView(locationRow, matchWrap());
        LinearLayout locationLabels = new LinearLayout(this);
        locationLabels.setOrientation(LinearLayout.VERTICAL);
        locationRow.addView(locationLabels, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        locationText = text(currentName, 19, colText, true);
        locationLabels.addView(locationText);
        statusText = text("Memuat cuaca...", 13, colMuted, false);
        statusText.setPadding(0, dp(2), dp(8), 0);
        locationLabels.addView(statusText);
        Button gpsButton = primaryButton("◎ GPS");
        gpsButton.setMinHeight(dp(44));
        locationRow.addView(gpsButton, new LinearLayout.LayoutParams(dp(92), dp(46)));
        gpsButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { useGps(); }
        });

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setPadding(0, dp(10), 0, 0);
        locationCard.addView(searchRow, matchWrap());
        searchInput = new EditText(this);
        searchInput.setHint("Cari kota / kecamatan");
        searchInput.setHintTextColor(colMuted);
        searchInput.setTextColor(colText);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(15);
        searchInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        searchInput.setBackground(rounded(colCardAlt, colBorder, 12));
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, dp(46), 1f));
        Button searchButton = primaryButton("Cari");
        searchButton.setMinHeight(dp(46));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(dp(76), dp(46));
        searchParams.setMargins(dp(8), 0, 0, 0);
        searchRow.addView(searchButton, searchParams);
        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { searchLocation(); }
        });

        searchResults = new LinearLayout(this);
        searchResults.setOrientation(LinearLayout.VERTICAL);
        locationCard.addView(searchResults, matchWrap());

        for (int i = 0; i < pages.length; i++) {
            pages[i] = new LinearLayout(this);
            pages[i].setOrientation(LinearLayout.VERTICAL);
            root.addView(pages[i], matchWrap());
        }

        buildWeatherPage(pages[0]);
        buildPrayerPage(pages[1]);
        buildSkyPage(pages[2]);
        buildMorePage(pages[3]);

        setContentView(scrollView);
        showPage(0);
        updateLocationLabel();
        refreshAstronomy(null);
        refreshNotesList();
        updateOfflineStatus();
    }

    private void showPage(int index) {
        currentPage = index;
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            styleTab(tabs[i], i == index);
        }
        if (index == 0 && skyHeader != null) skyHeader.startAnimation();
        if (index == 1) loadPrayerTimes();
        if (index == 2) refreshAstronomy(lastSunSummary);
    }

    private void styleTab(Button button, boolean selected) {
        if (button == null) return;
        button.setTextColor(selected ? Color.WHITE : colText);
        button.setBackground(rounded(
                selected ? colAccent : colChipBg,
                selected ? colAccent : colBorder, 999));
    }

    private LinearLayout pageCard(LinearLayout page) {
        LinearLayout card = card();
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(12), 0, 0);
        page.addView(card, params);
        return card;
    }

    private void buildWeatherPage(LinearLayout page) {
        LinearLayout heroCard = pageCard(page);
        heroCard.setPadding(dp(10), dp(10), dp(10), dp(14));

        FrameLayout hero = new FrameLayout(this);
        heroCard.addView(hero, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(158)));
        skyHeader = new SkyHeaderView(this);
        skyHeader.setCondition(-1, true, dark);
        hero.addView(skyHeader, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout heroOverlay = new LinearLayout(this);
        heroOverlay.setOrientation(LinearLayout.VERTICAL);
        heroOverlay.setPadding(dp(14), dp(10), dp(14), dp(10));
        FrameLayout.LayoutParams overlayParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        overlayParams.gravity = Gravity.BOTTOM | Gravity.START;
        hero.addView(heroOverlay, overlayParams);
        temperatureText = text("--°C", 44, Color.WHITE, true);
        temperatureText.setShadowLayer(dp(4), 0, dp(2), Color.argb(140, 0, 0, 0));
        heroOverlay.addView(temperatureText);
        conditionText = text("Memuat kondisi...", 16, Color.WHITE, true);
        conditionText.setShadowLayer(dp(3), 0, dp(1), Color.argb(140, 0, 0, 0));
        heroOverlay.addView(conditionText);

        LinearLayout metricRowOne = new LinearLayout(this);
        metricRowOne.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams metricRowParams = matchWrap();
        metricRowParams.setMargins(0, dp(12), 0, dp(8));
        heroCard.addView(metricRowOne, metricRowParams);
        feelsLikeText = addMetric(metricRowOne, "Terasa seperti");
        humidityText = addMetric(metricRowOne, "Kelembapan");

        LinearLayout metricRowTwo = new LinearLayout(this);
        metricRowTwo.setOrientation(LinearLayout.HORIZONTAL);
        heroCard.addView(metricRowTwo, matchWrap());
        windText = addMetric(metricRowTwo, "Angin");
        rainChanceText = addMetric(metricRowTwo, "Peluang hujan 3 jam");

        Button refreshButton = primaryButton("Perbarui cuaca");
        LinearLayout.LayoutParams refreshParams = matchWrap();
        refreshParams.setMargins(0, dp(12), 0, 0);
        heroCard.addView(refreshButton, refreshParams);
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { loadWeather(); }
        });

        // Skor Langit Jernih
        LinearLayout clearCard = pageCard(page);
        clearCard.addView(text("Skor Langit Jernih", 19, colText, true));
        TextView clearSub = text("Peluang lihat gunung, bintang, dan Bulan dari awan, kelembapan, jarak pandang, AQI, dan cahaya Bulan.",
                13, colMuted, false);
        clearSub.setPadding(0, dp(4), 0, dp(10));
        clearSub.setLineSpacing(0, 1.3f);
        clearCard.addView(clearSub);
        clearScoreText = text("-- / 100", 28, colAccent, true);
        clearScoreText.setSingleLine(true);
        clearCard.addView(clearScoreText);
        clearScoreDetailText = text("Memuat data langit...", 14, colSubText, false);
        clearScoreDetailText.setPadding(0, dp(8), 0, 0);
        clearScoreDetailText.setLineSpacing(0, 1.4f);
        clearCard.addView(clearScoreDetailText);

        // Radar hujan
        LinearLayout radarCard = pageCard(page);
        radarCard.addView(text("Radar hujan", 19, colText, true));
        radarStatusText = text("Peta radar RainViewer di sekitar lokasi. Ketuk Muat radar untuk menampilkan.",
                13, colMuted, false);
        radarStatusText.setPadding(0, dp(4), 0, dp(10));
        radarStatusText.setLineSpacing(0, 1.3f);
        radarCard.addView(radarStatusText);
        radarWebView = new WebView(this);
        radarWebView.setVisibility(View.GONE);
        WebSettings settings = radarWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        radarWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    radarStatusText.setText("Radar gagal dimuat. Cek internet lalu coba lagi.");
                }
            }
        });
        radarCard.addView(radarWebView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(320)));
        Button radarButton = primaryButton("Muat radar");
        LinearLayout.LayoutParams radarParams = matchWrap();
        radarParams.setMargins(0, dp(10), 0, 0);
        radarCard.addView(radarButton, radarParams);
        radarButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { loadRadar(); }
        });

        LinearLayout hourlyCard = pageCard(page);
        hourlyCard.addView(text("12 jam ke depan", 19, colText, true));
        hourlyTable = new LinearLayout(this);
        hourlyTable.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams hourlyTableParams = matchWrap();
        hourlyTableParams.setMargins(0, dp(12), 0, 0);
        hourlyCard.addView(hourlyTable, hourlyTableParams);

        LinearLayout dailyCard = pageCard(page);
        dailyCard.addView(text("7 hari ke depan", 19, colText, true));
        dailyTable = new LinearLayout(this);
        dailyTable.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams dailyTableParams = matchWrap();
        dailyTableParams.setMargins(0, dp(12), 0, 0);
        dailyCard.addView(dailyTable, dailyTableParams);

        TextView source = text(
                "Data cuaca & AQI: Open-Meteo · Radar: RainViewer/OpenStreetMap. Prakiraan model, bukan peringatan resmi BMKG.",
                12, colMuted, false);
        source.setPadding(dp(8), dp(16), dp(8), 0);
        source.setGravity(Gravity.CENTER);
        source.setLineSpacing(0, 1.3f);
        page.addView(source, matchWrap());
    }

    private void loadRadar() {
        radarLoaded = true;
        radarWebView.setVisibility(View.VISIBLE);
        radarStatusText.setText("Memuat radar di sekitar " + currentName + "...");
        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'>"
                + "<style>html,body,#map{height:100%;margin:0;background:"
                + (dark ? "#10233c" : "#e8f4fc") + "}"
                + "#msg{font-family:sans-serif;padding:16px;color:" + (dark ? "#dbeafe" : "#334155") + "}</style></head>"
                + "<body><div id='map'></div><div id='msg' style='display:none'></div>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<script>"
                + "var lat=" + currentLatitude + ",lon=" + currentLongitude + ";"
                + "function fail(m){document.getElementById('map').style.display='none';"
                + "var el=document.getElementById('msg');el.style.display='block';el.textContent=m;}"
                + "try{"
                + "var map=L.map('map').setView([lat,lon],9);"
                + "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',"
                + "{attribution:'© OpenStreetMap'}).addTo(map);"
                + "L.marker([lat,lon]).addTo(map);"
                + "fetch('https://api.rainviewer.com/public/weather-maps.json')"
                + ".then(function(r){return r.json();})"
                + ".then(function(d){var past=d.radar&&d.radar.past;"
                + "if(!past||!past.length){fail('Data radar belum tersedia.');return;}"
                + "var last=past[past.length-1];"
                + "L.tileLayer(d.host+last.path+'/256/{z}/{x}/{y}/2/1_1.png',"
                + "{opacity:0.65,attribution:'RainViewer'}).addTo(map);})"
                + ".catch(function(){fail('Radar gagal dimuat. Cek koneksi internet.');});"
                + "}catch(e){fail('Radar gagal dimuat. Cek koneksi internet.');}"
                + "</script></body></html>";
        radarWebView.loadDataWithBaseURL("https://rainviewer.com/", html,
                "text/html", "UTF-8", null);
    }

    private void buildPrayerPage(LinearLayout page) {
        LinearLayout prayerCard = pageCard(page);
        prayerCard.addView(text("Jadwal Shalat", 22, colText, true));
        prayerLocationText = text(currentName, 15, colSubText, true);
        prayerLocationText.setPadding(0, dp(6), 0, 0);
        prayerCard.addView(prayerLocationText);
        prayerDateText = text("Memuat tanggal...", 14, colMuted, false);
        prayerDateText.setPadding(0, dp(3), 0, dp(12));
        prayerDateText.setLineSpacing(0, 1.35f);
        prayerCard.addView(prayerDateText);

        LinearLayout nextBox = new LinearLayout(this);
        nextBox.setOrientation(LinearLayout.VERTICAL);
        nextBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        nextBox.setBackground(rounded(colGreenBg, colBorder, 16));
        prayerCard.addView(nextBox, matchWrap());
        TextView nextLabel = text("SHALAT BERIKUTNYA", 11, colGreenText, true);
        nextLabel.setLetterSpacing(0.06f);
        nextBox.addView(nextLabel);
        nextPrayerText = text("Memuat...", 21, colGreenText, true);
        nextPrayerText.setPadding(0, dp(4), 0, 0);
        nextPrayerText.setLineSpacing(0, 1.25f);
        nextBox.addView(nextPrayerText);

        prayerTable = new LinearLayout(this);
        prayerTable.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams prayerTableParams = matchWrap();
        prayerTableParams.setMargins(0, dp(14), 0, 0);
        prayerCard.addView(prayerTable, prayerTableParams);

        prayerStatusText = text("Metode Kementerian Agama Republik Indonesia · data Aladhan",
                12, colMuted, false);
        prayerStatusText.setPadding(0, dp(12), 0, 0);
        prayerStatusText.setLineSpacing(0, 1.3f);
        prayerCard.addView(prayerStatusText);

        Button refreshPrayerButton = primaryButton("Perbarui jadwal shalat");
        LinearLayout.LayoutParams refreshPrayerParams = matchWrap();
        refreshPrayerParams.setMargins(0, dp(12), 0, 0);
        prayerCard.addView(refreshPrayerButton, refreshPrayerParams);
        refreshPrayerButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { loadPrayerTimes(); }
        });

        // Notifikasi adzan
        LinearLayout adzanCard = pageCard(page);
        adzanCard.addView(text("Notifikasi adzan", 19, colText, true));
        TextView adzanSub = text("Pengingat masuk waktu shalat untuk lokasi terpilih. Jadwal dipasang dari cache 30 hari dan dipasang ulang setelah HP restart.",
                13, colMuted, false);
        adzanSub.setPadding(0, dp(4), 0, dp(8));
        adzanSub.setLineSpacing(0, 1.3f);
        adzanCard.addView(adzanSub);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        adzanEnabledBox = checkBox("Aktifkan notifikasi adzan",
                prefs.getBoolean("adzan_enabled", false));
        adzanCard.addView(adzanEnabledBox, matchWrap());
        adzanEnabledBox.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { saveAdzanSettings(true); }
        });

        TextView leadLabel = text("Waktu pengingat", 14, colSubText, true);
        leadLabel.setPadding(0, dp(10), 0, dp(6));
        adzanCard.addView(leadLabel);
        LinearLayout leadRow = new LinearLayout(this);
        leadRow.setOrientation(LinearLayout.HORIZONTAL);
        adzanCard.addView(leadRow, matchWrap());
        String[] leadLabels = {"Tepat waktu", "10 menit sebelum"};
        for (int i = 0; i < leadLabels.length; i++) {
            final int lead = i == 0 ? 0 : 10;
            leadButtons[i] = secondaryButton(leadLabels[i]);
            leadButtons[i].setMinHeight(dp(44));
            LinearLayout.LayoutParams lp = weightParams();
            lp.setMargins(dp(3), 0, dp(3), 0);
            leadRow.addView(leadButtons[i], lp);
            leadButtons[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putInt("adzan_lead_minutes", lead).apply();
                    styleLeadButtons();
                    saveAdzanSettings(false);
                }
            });
        }
        styleLeadButtons();

        TextView perLabel = text("Waktu yang diingatkan", 14, colSubText, true);
        perLabel.setPadding(0, dp(12), 0, dp(4));
        adzanCard.addView(perLabel);
        for (int i = 0; i < PrayerScheduler.PRAYER_KEYS.length; i++) {
            final String key = PrayerScheduler.PRAYER_KEYS[i];
            adzanPrayerBoxes[i] = checkBox(PrayerScheduler.PRAYER_NAMES[i],
                    prefs.getBoolean("adzan_" + key, true));
            adzanCard.addView(adzanPrayerBoxes[i], matchWrap());
            adzanPrayerBoxes[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { saveAdzanSettings(false); }
            });
        }

        adzanStatusText = text("", 13, colMuted, false);
        adzanStatusText.setPadding(0, dp(10), 0, 0);
        adzanStatusText.setLineSpacing(0, 1.35f);
        adzanCard.addView(adzanStatusText);
        updateAdzanStatus();

        Button exactButton = secondaryButton("Atur izin alarm tepat waktu");
        LinearLayout.LayoutParams exactParams = matchWrap();
        exactParams.setMargins(0, dp(10), 0, 0);
        adzanCard.addView(exactButton, exactParams);
        exactButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                if (Build.VERSION.SDK_INT >= 31) {
                    try {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    } catch (Exception error) {
                        Toast.makeText(MainActivity.this,
                                "Pengaturan alarm tidak tersedia di HP ini.", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MainActivity.this,
                            "Di versi Android ini alarm tepat waktu tidak perlu izin khusus.",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private CheckBox checkBox(String label, boolean checked) {
        CheckBox box = new CheckBox(this);
        box.setText(label);
        box.setTextSize(15);
        box.setTextColor(colText);
        box.setChecked(checked);
        box.setPadding(dp(4), dp(6), dp(4), dp(6));
        return box;
    }

    private void styleLeadButtons() {
        int lead = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("adzan_lead_minutes", 0);
        for (int i = 0; i < leadButtons.length; i++) {
            if (leadButtons[i] == null) continue;
            boolean selected = (i == 0 && lead == 0) || (i == 1 && lead == 10);
            leadButtons[i].setTextColor(selected ? Color.WHITE : colText);
            leadButtons[i].setBackground(rounded(selected ? colAccent : colChipBg,
                    selected ? colAccent : colBorder, 999));
        }
    }

    private void saveAdzanSettings(boolean toggledMaster) {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        editor.putBoolean("adzan_enabled", adzanEnabledBox.isChecked());
        for (int i = 0; i < PrayerScheduler.PRAYER_KEYS.length; i++) {
            editor.putBoolean("adzan_" + PrayerScheduler.PRAYER_KEYS[i],
                    adzanPrayerBoxes[i].isChecked());
        }
        editor.apply();
        if (adzanEnabledBox.isChecked()) {
            requestNotificationPermissionIfNeeded();
            // Pastikan cache kalender ada untuk alarm beberapa hari ke depan.
            cachePrayerCalendar(false);
        }
        PrayerScheduler.scheduleAll(this);
        updateAdzanStatus();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATION);
        }
    }

    private void updateAdzanStatus() {
        if (adzanStatusText == null) return;
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!prefs.getBoolean("adzan_enabled", false)) {
            adzanStatusText.setText("Notifikasi adzan nonaktif.");
            return;
        }
        StringBuilder builder = new StringBuilder("Notifikasi adzan aktif");
        int lead = prefs.getInt("adzan_lead_minutes", 0);
        builder.append(lead == 0 ? " tepat waktu" : " 10 menit sebelum waktu");
        builder.append(" untuk ").append(currentName).append(".");
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            builder.append(" Izin notifikasi belum diberikan, jadi notifikasi belum bisa tampil.");
        } else if (Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager manager =
                    (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (manager != null && !manager.canScheduleExactAlarms()) {
                builder.append(" Alarm tepat waktu belum diizinkan; pengingat memakai alarm hemat baterai dan bisa bergeser beberapa menit.");
            }
        }
        adzanStatusText.setText(builder.toString());
    }

    private void buildSkyPage(LinearLayout page) {
        LinearLayout moonCard = pageCard(page);
        moonCard.addView(text("Bulan & gerhana", 19, colText, true));
        moonText = text("", 15, colSubText, false);
        moonText.setPadding(0, dp(10), 0, 0);
        moonText.setLineSpacing(0, 1.4f);
        moonCard.addView(moonText);
        skyEventText = text("", 15, colSubText, false);
        skyEventText.setPadding(0, dp(12), 0, 0);
        skyEventText.setLineSpacing(0, 1.4f);
        moonCard.addView(skyEventText);

        LinearLayout calendarCard = pageCard(page);
        calendarCard.addView(text("Kalender langit", 19, colText, true));
        TextView calendarSub = text("Event berikutnya: fase Bulan, puncak hujan meteor, dan gerhana.",
                13, colMuted, false);
        calendarSub.setPadding(0, dp(4), 0, dp(10));
        calendarCard.addView(calendarSub);
        calendarText = text("", 14, colSubText, false);
        calendarText.setLineSpacing(0, 1.4f);
        calendarCard.addView(calendarText);

        // Mode Baca Awan
        LinearLayout bacaCard = pageCard(page);
        bacaCard.addView(text("Mode Baca Awan", 19, colText, true));
        TextView bacaSub = text("Baca langit sendiri, lalu bandingkan skor hujanmu dengan model Open-Meteo.",
                13, colMuted, false);
        bacaSub.setPadding(0, dp(4), 0, dp(6));
        bacaSub.setLineSpacing(0, 1.3f);
        bacaCard.addView(bacaSub);

        String[][] groups = {
                {"Bentuk awan", "Langit bersih", "Cumulus kecil", "Cumulus membesar", "Cumulonimbus", "Nimbostratus", "Cirrus tipis"},
                {"Dasar awan", "Terang", "Mulai gelap", "Gelap"},
                {"Angin terasa", "Tenang", "Sedang", "Kencang", "Berubah & dingin"},
                {"Perubahan awan", "Menyusut", "Stabil", "Membesar", "Membesar cepat"}
        };
        for (int g = 0; g < groups.length; g++) {
            final int groupIndex = g;
            TextView label = text(groups[g][0], 14, colSubText, true);
            label.setPadding(0, dp(10), 0, dp(6));
            bacaCard.addView(label);
            Button[] buttons = new Button[groups[g].length - 1];
            LinearLayout row = null;
            for (int i = 1; i < groups[g].length; i++) {
                if ((i - 1) % 3 == 0) {
                    row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    LinearLayout.LayoutParams rowParams = matchWrap();
                    rowParams.setMargins(0, dp(4), 0, 0);
                    bacaCard.addView(row, rowParams);
                }
                final int choiceIndex = i - 1;
                Button chip = secondaryButton(groups[g][i]);
                chip.setTextSize(12);
                chip.setMinHeight(dp(42));
                chip.setPadding(dp(6), dp(4), dp(6), dp(4));
                LinearLayout.LayoutParams chipParams = weightParams();
                chipParams.setMargins(dp(3), 0, dp(3), 0);
                row.addView(chip, chipParams);
                buttons[choiceIndex] = chip;
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        bacaAwanChoice[groupIndex] = choiceIndex;
                        styleBacaAwanChips();
                    }
                });
            }
            bacaAwanGroups.add(buttons);
        }
        styleBacaAwanChips();

        Button scoreButton = primaryButton("Hitung skor hujan 1–3 jam");
        LinearLayout.LayoutParams scoreParams = matchWrap();
        scoreParams.setMargins(0, dp(14), 0, 0);
        bacaCard.addView(scoreButton, scoreParams);
        scoreButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { computeBacaAwan(); }
        });

        bacaAwanResultText = text("Pilih kondisi awan yang kamu lihat, lalu hitung skornya.",
                14, colSubText, false);
        bacaAwanResultText.setPadding(dp(12), dp(12), dp(12), dp(12));
        bacaAwanResultText.setLineSpacing(0, 1.4f);
        bacaAwanResultText.setBackground(rounded(colCardAlt, colBorder, 14));
        LinearLayout.LayoutParams resultParams = matchWrap();
        resultParams.setMargins(0, dp(12), 0, 0);
        bacaCard.addView(bacaAwanResultText, resultParams);
    }

    private void styleBacaAwanChips() {
        for (int g = 0; g < bacaAwanGroups.size(); g++) {
            Button[] buttons = bacaAwanGroups.get(g);
            for (int i = 0; i < buttons.length; i++) {
                boolean selected = bacaAwanChoice[g] == i;
                buttons[i].setTextColor(selected ? Color.WHITE : colText);
                buttons[i].setBackground(rounded(selected ? colAccent : colChipBg,
                        selected ? colAccent : colBorder, 999));
            }
        }
    }

    private void computeBacaAwan() {
        int[] cloudScores = {0, 8, 38, 78, 55, 5};
        int[] baseScores = {0, 12, 24};
        int[] windScores = {0, 5, 10, 18};
        int[] changeScores = {-12, 0, 14, 26};
        int score = cloudScores[bacaAwanChoice[0]]
                + baseScores[bacaAwanChoice[1]]
                + windScores[bacaAwanChoice[2]]
                + changeScores[bacaAwanChoice[3]];
        if (bacaAwanChoice[0] == 0) score = Math.min(score, 5);
        score = Math.max(0, Math.min(100, score));
        String verdict;
        if (score < 25) verdict = "Cenderung aman";
        else if (score < 50) verdict = "Ada potensi, pantau lagi";
        else if (score < 75) verdict = "Pantau ketat";
        else verdict = "Siap-siap hujan";

        StringBuilder builder = new StringBuilder();
        builder.append("Skor Baca Awan: ").append(score).append("/100 — ").append(verdict).append(".");
        if (lastRainChance >= 0) {
            builder.append("\nModel Open-Meteo: peluang hujan 3 jam ke depan ")
                    .append(lastRainChance).append("% di ").append(currentName).append(".");
            int diff = Math.abs(score - lastRainChance);
            if (diff <= 20) builder.append("\nBacaanmu sejalan dengan model.");
            else if (score > lastRainChance) builder.append("\nBacaanmu lebih waspada dari model. Awan lokal bisa tumbuh lebih cepat dari prakiraan area.");
            else builder.append("\nModel lebih waspada dari bacaanmu. Mungkin awan hujan belum terbentuk atau hujan datang dari arah lain.");
        } else {
            builder.append("\nData model belum termuat, jadi belum bisa dibandingkan.");
        }
        builder.append("\nCek lagi 30–60 menit: dasar awan makin gelap dan puncak makin tinggi adalah tanda terkuat.");
        bacaAwanResultText.setText(builder.toString());
    }

    private void buildMorePage(LinearLayout page) {
        LinearLayout themeCard = pageCard(page);
        themeCard.addView(text("Tampilan", 19, colText, true));
        TextView themeSub = text("Mode gelap untuk semua halaman.", 13, colMuted, false);
        themeSub.setPadding(0, dp(4), 0, dp(10));
        themeCard.addView(themeSub);
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeCard.addView(themeRow, matchWrap());
        String[] themeLabels = {"Ikuti sistem", "Terang", "Gelap"};
        int currentMode = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("theme_mode", 0);
        for (int i = 0; i < themeLabels.length; i++) {
            final int mode = i;
            themeButtons[i] = secondaryButton(themeLabels[i]);
            themeButtons[i].setMinHeight(dp(44));
            LinearLayout.LayoutParams lp = weightParams();
            lp.setMargins(dp(3), 0, dp(3), 0);
            themeRow.addView(themeButtons[i], lp);
            boolean selected = currentMode == mode;
            themeButtons[i].setTextColor(selected ? Color.WHITE : colText);
            themeButtons[i].setBackground(rounded(selected ? colAccent : colChipBg,
                    selected ? colAccent : colBorder, 999));
            themeButtons[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putInt("theme_mode", mode).apply();
                    recreate();
                }
            });
        }

        LinearLayout offlineCard = pageCard(page);
        offlineCard.addView(text("Mode offline", 19, colText, true));
        offlineStatusText = text("", 14, colSubText, false);
        offlineStatusText.setPadding(0, dp(8), 0, 0);
        offlineStatusText.setLineSpacing(0, 1.4f);
        offlineCard.addView(offlineStatusText);
        Button cacheButton = primaryButton("Simpan data offline sekarang");
        LinearLayout.LayoutParams cacheParams = matchWrap();
        cacheParams.setMargins(0, dp(12), 0, 0);
        offlineCard.addView(cacheButton, cacheParams);
        cacheButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                loadWeather();
                loadPrayerTimes();
                cachePrayerCalendar(true);
                Toast.makeText(MainActivity.this,
                        "Memperbarui dan menyimpan data offline...", Toast.LENGTH_SHORT).show();
            }
        });

        LinearLayout notesCard = pageCard(page);
        notesCard.addView(text("Catatan pengamatan", 19, colText, true));
        TextView notesSub = text("Simpan catatan langit beserta lokasi, waktu, kondisi saat itu, dan foto bila ada.",
                13, colMuted, false);
        notesSub.setPadding(0, dp(4), 0, dp(10));
        notesSub.setLineSpacing(0, 1.3f);
        notesCard.addView(notesSub);

        noteInput = new EditText(this);
        noteInput.setHint("Contoh: cumulus membesar di barat, dasar mulai gelap...");
        noteInput.setHintTextColor(colMuted);
        noteInput.setTextColor(colText);
        noteInput.setTextSize(15);
        noteInput.setMinLines(2);
        noteInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        noteInput.setBackground(rounded(colCardAlt, colBorder, 12));
        notesCard.addView(noteInput, matchWrap());

        notePhotoText = text("Belum ada foto terlampir.", 13, colMuted, false);
        notePhotoText.setPadding(0, dp(8), 0, 0);
        notesCard.addView(notePhotoText);

        LinearLayout noteButtons = new LinearLayout(this);
        noteButtons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams noteButtonsParams = matchWrap();
        noteButtonsParams.setMargins(0, dp(10), 0, 0);
        notesCard.addView(noteButtons, noteButtonsParams);
        Button photoButton = secondaryButton("Lampirkan foto");
        photoButton.setMinHeight(dp(46));
        LinearLayout.LayoutParams photoParams = weightParams();
        photoParams.setMargins(0, 0, dp(4), 0);
        noteButtons.addView(photoButton, photoParams);
        photoButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { pickPhoto(); }
        });
        Button saveNoteButton = primaryButton("Simpan catatan");
        saveNoteButton.setMinHeight(dp(46));
        LinearLayout.LayoutParams saveParams = weightParams();
        saveParams.setMargins(dp(4), 0, 0, 0);
        noteButtons.addView(saveNoteButton, saveParams);
        saveNoteButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { saveNote(); }
        });

        notesList = new LinearLayout(this);
        notesList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams notesListParams = matchWrap();
        notesListParams.setMargins(0, dp(12), 0, 0);
        notesCard.addView(notesList, notesListParams);

        LinearLayout aboutCard = pageCard(page);
        aboutCard.addView(text("Tentang data", 19, colText, true));
        TextView about = text("Cuaca, pencarian lokasi, dan AQI dari Open-Meteo. Jadwal shalat metode Kementerian Agama RI dari Aladhan. Radar dari RainViewer dengan peta OpenStreetMap. Fase Bulan, kalender langit, dan gerhana dihitung dari katalog di aplikasi. Prakiraan model bukan peringatan resmi BMKG.",
                13, colSubText, false);
        about.setPadding(0, dp(8), 0, 0);
        about.setLineSpacing(0, 1.4f);
        aboutCard.addView(about);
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
        if (radarLoaded) loadRadar();
        if (reload) {
            loadWeather();
            loadPrayerTimes();
            cachePrayerCalendar(false);
        }
    }

    private void loadSavedLocation() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        currentName = prefs.getString("name", currentName);
        currentRegion = prefs.getString("region", currentRegion);
        currentLatitude = prefs.getFloat("latitude", (float) currentLatitude);
        currentLongitude = prefs.getFloat("longitude", (float) currentLongitude);
    }

    private String locationKey() {
        return currentName + "|" + String.format(Locale.US, "%.3f,%.3f",
                currentLatitude, currentLongitude);
    }

    private void updateLocationLabel() {
        if (locationText == null) return;
        locationText.setText(currentName);
        statusText.setText(currentRegion.isEmpty()
                ? String.format(Locale.US, "%.3f, %.3f", currentLatitude, currentLongitude)
                : currentRegion + "  ·  " + String.format(Locale.US, "%.3f, %.3f",
                        currentLatitude, currentLongitude));
        if (prayerLocationText != null) prayerLocationText.setText(currentName);
    }

    // ---------- Cuaca + Skor Langit Jernih + cache offline ----------

    private void loadWeather() {
        if (statusText != null) statusText.setText("Memuat cuaca " + currentName + "...");
        final String keySnapshot = locationKey();
        final String nameSnapshot = currentName;
        final double latitudeSnapshot = currentLatitude;
        final double longitudeSnapshot = currentLongitude;

        executor.execute(new Runnable() {
            @Override
            public void run() {
                String weatherUrl = "https://api.open-meteo.com/v1/forecast"
                        + "?latitude=" + latitudeSnapshot
                        + "&longitude=" + longitudeSnapshot
                        + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m,wind_direction_10m,cloud_cover,is_day"
                        + "&hourly=temperature_2m,precipitation_probability,weather_code,cloud_cover,visibility,relative_humidity_2m"
                        + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset"
                        + "&forecast_days=7&timezone=auto";
                String aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality"
                        + "?latitude=" + latitudeSnapshot
                        + "&longitude=" + longitudeSnapshot
                        + "&current=us_aqi,pm2_5&timezone=auto";
                try {
                    String weatherJson = fetch(weatherUrl);
                    String aqiJson = "";
                    try {
                        aqiJson = fetch(aqiUrl);
                    } catch (Exception ignored) {
                    }
                    SharedPreferences.Editor editor =
                            getSharedPreferences(PREFS, MODE_PRIVATE).edit();
                    editor.putString("weather_cache_json", weatherJson);
                    editor.putString("weather_cache_key", keySnapshot);
                    editor.putLong("weather_cache_time", System.currentTimeMillis());
                    if (!aqiJson.isEmpty()) editor.putString("aqi_cache_json", aqiJson);
                    editor.apply();
                    showWeather(nameSnapshot, weatherJson, aqiJson, false, System.currentTimeMillis());
                } catch (Exception error) {
                    SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
                    String cache = prefs.getString("weather_cache_json", "");
                    String cacheKey = prefs.getString("weather_cache_key", "");
                    if (cache != null && !cache.isEmpty() && keySnapshot.equals(cacheKey)) {
                        showWeather(nameSnapshot, cache,
                                prefs.getString("aqi_cache_json", ""), true,
                                prefs.getLong("weather_cache_time", 0));
                    } else {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                statusText.setText("Gagal memuat cuaca dan belum ada cache untuk lokasi ini. Cek internet lalu perbarui.");
                                conditionText.setText("Data belum tersedia");
                                clearScoreText.setText("-- / 100");
                                clearScoreDetailText.setText("Skor Langit Jernih butuh data cuaca. Cek internet lalu perbarui.");
                            }
                        });
                    }
                }
            }
        });
    }

    private void showWeather(final String nameSnapshot, String weatherJson,
                             String aqiJson, final boolean fromCache, final long cacheTime) {
        try {
            JSONObject data = new JSONObject(weatherJson);
            final WeatherView weather = parseWeather(data);
            int aqi = -1;
            double pm25 = Double.NaN;
            if (aqiJson != null && !aqiJson.isEmpty()) {
                try {
                    JSONObject aqiCurrent = new JSONObject(aqiJson).optJSONObject("current");
                    if (aqiCurrent != null) {
                        aqi = aqiCurrent.optInt("us_aqi", -1);
                        pm25 = aqiCurrent.optDouble("pm2_5", Double.NaN);
                    }
                } catch (Exception ignored) {
                }
            }
            final ClearSky clearSky = computeClearSky(data, aqi, pm25);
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
                    lastRainChance = weather.rainChanceValue;
                    lastConditionLabel = weather.condition;
                    lastTemperatureLabel = weather.temperature;
                    if (skyHeader != null) {
                        skyHeader.setCondition(weather.weatherCode, weather.isDay, dark);
                    }
                    clearScoreText.setText(clearSky.score + " / 100 · " + clearSky.verdict);
                    clearScoreDetailText.setText(clearSky.detail);
                    renderTable(hourlyTable,
                            new String[]{"Jam", "Suhu", "Hujan", "Kondisi"},
                            weather.hourlyRows);
                    renderTable(dailyTable,
                            new String[]{"Hari", "Min–maks", "Hujan", "Kondisi"},
                            weather.dailyRows);
                    updateLocationLabel();
                    if (fromCache) {
                        statusText.setText("Offline: menampilkan cuaca tersimpan "
                                + formatCacheTime(cacheTime) + " · " + currentName);
                    }
                    refreshAstronomy(weather.sun);
                    updateWidgetCache();
                    updateOfflineStatus();
                }
            });
        } catch (Exception error) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    statusText.setText("Data cuaca tidak bisa dibaca. Coba perbarui.");
                }
            });
        }
    }

    private String formatCacheTime(long millis) {
        if (millis <= 0) return "";
        return new SimpleDateFormat("d MMM 'pukul' HH.mm", new Locale("id", "ID"))
                .format(new Date(millis));
    }

    private static class WeatherView {
        String temperature;
        String condition;
        String feelsLike;
        String humidity;
        String wind;
        String rainChance;
        int rainChanceValue = -1;
        int weatherCode = -1;
        boolean isDay = true;
        String sun;
        List<String[]> hourlyRows;
        List<String[]> dailyRows;
    }

    private WeatherView parseWeather(JSONObject data) throws Exception {
        JSONObject current = data.getJSONObject("current");
        JSONObject hourly = data.getJSONObject("hourly");
        JSONObject daily = data.getJSONObject("daily");

        WeatherView view = new WeatherView();
        view.temperature = formatNumber(current.optDouble("temperature_2m", Double.NaN), 1) + "°C";
        view.weatherCode = current.optInt("weather_code", -1);
        view.isDay = current.optInt("is_day", 1) == 1;
        view.condition = weatherLabel(view.weatherCode);
        int rainChance = maxRainChanceNextHours(current.optString("time", ""), hourly, 4);
        view.rainChanceValue = rainChance;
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

    private static class ClearSky {
        int score;
        String verdict;
        String detail;
    }

    private ClearSky computeClearSky(JSONObject data, int aqi, double pm25) {
        JSONObject current = data.optJSONObject("current");
        JSONObject hourly = data.optJSONObject("hourly");
        double cloudNow = current == null ? Double.NaN : current.optDouble("cloud_cover", Double.NaN);
        double humidityNow = current == null ? Double.NaN
                : current.optDouble("relative_humidity_2m", Double.NaN);

        // Rata-rata tutupan awan & jarak pandang malam ini (18.00–05.00).
        double nightCloud = Double.NaN;
        double visibilityKm = Double.NaN;
        if (hourly != null) {
            JSONArray times = hourly.optJSONArray("time");
            JSONArray clouds = hourly.optJSONArray("cloud_cover");
            JSONArray visibilities = hourly.optJSONArray("visibility");
            if (times != null && clouds != null) {
                String currentTime = current == null ? "" : current.optString("time", "");
                int start = findHourIndex(currentTime, times);
                double cloudSum = 0;
                int cloudCount = 0;
                double visSum = 0;
                int visCount = 0;
                for (int i = start; i < Math.min(times.length(), start + 24); i++) {
                    String time = times.optString(i, "");
                    if (time.length() < 16) continue;
                    int hour = Integer.parseInt(time.substring(11, 13));
                    boolean nightHour = hour >= 18 || hour <= 5;
                    if (i == start && visibilities != null && !visibilities.isNull(i)) {
                        visibilityKm = visibilities.optDouble(i, Double.NaN) / 1000.0;
                    }
                    if (!nightHour) continue;
                    if (!clouds.isNull(i)) {
                        cloudSum += clouds.optDouble(i, 0);
                        cloudCount++;
                    }
                    if (visibilities != null && !visibilities.isNull(i)) {
                        visSum += visibilities.optDouble(i, 0);
                        visCount++;
                    }
                }
                if (cloudCount > 0) nightCloud = cloudSum / cloudCount;
                if (visCount > 0 && Double.isNaN(visibilityKm)) {
                    visibilityKm = visSum / visCount / 1000.0;
                }
            }
        }
        if (Double.isNaN(nightCloud)) nightCloud = cloudNow;
        double moonLight = Astronomy.moonIlluminationPercent(System.currentTimeMillis());

        double cloudScore = Double.isNaN(nightCloud) ? 50 : clamp(100 - nightCloud, 0, 100);
        double humidityScore = Double.isNaN(humidityNow) ? 50
                : clamp(115 - humidityNow * 1.15, 0, 100);
        double visibilityScore = Double.isNaN(visibilityKm) ? 50
                : clamp(visibilityKm / 24.0 * 100, 0, 100);
        double aqiScore = aqi < 0 ? 55 : clamp(115 - aqi * 0.75, 0, 100);
        double moonScoreStars = clamp(100 - moonLight * 0.8, 0, 100);

        int mountain = (int) Math.round(cloudScore * 0.35 + visibilityScore * 0.35
                + aqiScore * 0.20 + humidityScore * 0.10);
        int stars = (int) Math.round(cloudScore * 0.45 + aqiScore * 0.20
                + humidityScore * 0.15 + moonScoreStars * 0.20);
        int moon = (int) Math.round(cloudScore * 0.70 + visibilityScore * 0.15
                + humidityScore * 0.15);
        int score = (int) Math.round((mountain + stars + moon) / 3.0);

        ClearSky result = new ClearSky();
        result.score = Math.max(0, Math.min(100, score));
        if (result.score >= 75) result.verdict = "Jernih banget";
        else if (result.score >= 55) result.verdict = "Cukup jernih";
        else if (result.score >= 35) result.verdict = "Sedang";
        else result.verdict = "Kurang jernih";

        StringBuilder detail = new StringBuilder();
        detail.append("Gunung ").append(mountain)
                .append(" · Bintang ").append(stars)
                .append(" · Bulan ").append(moon).append("\n");
        detail.append("Awan malam ini sekitar ")
                .append(Double.isNaN(nightCloud) ? "-" : Math.round(nightCloud) + "%")
                .append(" · kelembapan ")
                .append(Double.isNaN(humidityNow) ? "-" : Math.round(humidityNow) + "%")
                .append(" · jarak pandang ")
                .append(Double.isNaN(visibilityKm) ? "-"
                        : formatNumber(visibilityKm, 1) + " km")
                .append("\nAQI ").append(aqi < 0 ? "belum tersedia" : String.valueOf(aqi)
                        + " (" + aqiLabel(aqi) + ")")
                .append(Double.isNaN(pm25) ? "" : " · PM2.5 " + formatNumber(pm25, 1) + " µg/m³")
                .append(" · cahaya Bulan ").append(Math.round(moonLight)).append("%");
        if (result.score >= 55) {
            detail.append("\nWorth it buat lihat langit malam ini, apalagi jauh dari lampu kota.");
        } else if (result.score >= 35) {
            detail.append("\nMasih mungkin dapat momen jernih di sela awan, pantau lagi nanti.");
        } else {
            detail.append("\nLangit cenderung tertutup atau berkabut. Gunung dan bintang kemungkinan susah terlihat.");
        }
        result.detail = detail.toString();
        return result;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private String aqiLabel(int aqi) {
        if (aqi <= 50) return "baik";
        if (aqi <= 100) return "sedang";
        if (aqi <= 150) return "tidak sehat untuk kelompok sensitif";
        if (aqi <= 200) return "tidak sehat";
        if (aqi <= 300) return "sangat tidak sehat";
        return "berbahaya";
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
        if (moonText == null) return;
        long now = System.currentTimeMillis();
        moonText.setText(Astronomy.moonSummary(now));
        if (sunSummary != null && !sunSummary.isEmpty()) lastSunSummary = sunSummary;
        String event = Astronomy.skyEventSummary(now, currentLatitude, currentLongitude);
        if (lastSunSummary != null && !lastSunSummary.isEmpty()) {
            event = lastSunSummary + "\n\n" + event;
        }
        skyEventText.setText(event);
        if (calendarText != null) {
            calendarText.setText(Astronomy.calendarSummary(now, currentLatitude, currentLongitude));
        }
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
        if (times == null || maxTemperatures == null || minTemperatures == null) return rows;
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

    // ---------- Jadwal shalat + cache kalender 30 hari ----------

    private void loadPrayerTimes() {
        if (prayerTable == null) return;
        prayerLocationText.setText(currentName);
        final String nameSnapshot = currentName;
        final String keySnapshot = locationKey();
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
                            .putLong("prayer_cache_time", System.currentTimeMillis())
                            .apply();
                    showPrayerData(nameSnapshot, json, false);
                    PrayerScheduler.scheduleAll(MainActivity.this);
                } catch (Exception error) {
                    // Offline: coba dari cache kalender 30 hari, lalu cache hari ini.
                    String fromCalendar = prayerJsonFromCalendarCache(keySnapshot, dateKey);
                    if (fromCalendar != null) {
                        showPrayerData(nameSnapshot, fromCalendar, true);
                        return;
                    }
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
                                prayerStatusText.setText("Gagal memuat jadwal shalat dan belum ada cache untuk lokasi ini. Cek internet lalu perbarui.");
                            }
                        });
                    }
                }
            }
        });
    }

    /** Bungkus satu hari dari cache kalender menjadi format timings agar bisa ditampilkan. */
    private String prayerJsonFromCalendarCache(String keySnapshot, String dateKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!keySnapshot.equals(prefs.getString("prayer_calendar_key", ""))) return null;
        String json = prefs.getString("prayer_calendar_json", "");
        if (json == null || json.isEmpty()) return null;
        try {
            JSONArray days = new JSONArray(json);
            for (int i = 0; i < days.length(); i++) {
                JSONObject day = days.optJSONObject(i);
                if (day == null) continue;
                JSONObject gregorian = day.optJSONObject("date") == null ? null
                        : day.optJSONObject("date").optJSONObject("gregorian");
                if (gregorian != null && dateKey.equals(gregorian.optString("date", ""))) {
                    JSONObject wrapper = new JSONObject();
                    wrapper.put("data", day);
                    return wrapper.toString();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** Unduh kalender bulan ini + bulan depan (≥30 hari ke depan) untuk offline & alarm. */
    private void cachePrayerCalendar(final boolean announce) {
        final String keySnapshot = locationKey();
        final double latitudeSnapshot = currentLatitude;
        final double longitudeSnapshot = currentLongitude;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    Calendar calendar = Calendar.getInstance();
                    JSONArray merged = new JSONArray();
                    for (int offset = 0; offset < 2; offset++) {
                        int year = calendar.get(Calendar.YEAR);
                        int month = calendar.get(Calendar.MONTH) + 1 + offset;
                        if (month > 12) {
                            month -= 12;
                            year += 1;
                        }
                        String url = "https://api.aladhan.com/v1/calendar/" + year + "/" + month
                                + "?latitude=" + latitudeSnapshot
                                + "&longitude=" + longitudeSnapshot
                                + "&method=20";
                        JSONArray days = new JSONObject(fetch(url)).getJSONArray("data");
                        for (int i = 0; i < days.length(); i++) merged.put(days.get(i));
                    }
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putString("prayer_calendar_json", merged.toString())
                            .putString("prayer_calendar_key", keySnapshot)
                            .putLong("prayer_calendar_time", System.currentTimeMillis())
                            .apply();
                    PrayerScheduler.scheduleAll(MainActivity.this);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            updateOfflineStatus();
                            if (announce) {
                                Toast.makeText(MainActivity.this,
                                        "Jadwal shalat 30 hari ke depan tersimpan untuk offline.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (Exception error) {
                    if (announce) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this,
                                        "Gagal menyimpan jadwal offline. Cek internet.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            }
        });
    }

    private void showPrayerData(final String nameSnapshot, String json, final boolean fromCache) {
        try {
            JSONObject data = new JSONObject(json).getJSONObject("data");
            JSONObject timings = data.getJSONObject("timings");
            JSONObject hijri = data.getJSONObject("date").getJSONObject("hijri");
            JSONObject meta = data.optJSONObject("meta");
            final String timezone = meta == null ? TimeZone.getDefault().getID()
                    : meta.optString("timezone", TimeZone.getDefault().getID());
            final String hijriDate = hijri.optString("day", "") + " "
                    + hijri.getJSONObject("month").optString("en", "") + " "
                    + hijri.optString("year", "") + " H";
            final String gregorianDate = new SimpleDateFormat("EEEE, d MMMM yyyy",
                    new Locale("id", "ID")).format(new Date());

            String[][] definitions = {
                    {"Imsak", "Imsak"}, {"Subuh", "Fajr"}, {"Terbit", "Sunrise"},
                    {"Dzuhur", "Dhuhr"}, {"Ashar", "Asr"}, {"Maghrib", "Maghrib"},
                    {"Isya", "Isha"}
            };
            final List<String[]> rows = new ArrayList<>();
            for (String[] definition : definitions) {
                rows.add(new String[]{definition[0],
                        PrayerScheduler.cleanTime(timings.optString(definition[1], "-"))});
            }

            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    if (!nameSnapshot.equals(currentName)) return;
                    prayerLocationText.setText(currentName);
                    prayerDateText.setText(gregorianDate + "\n" + hijriDate + " · " + timezone);
                    renderPrayerTable(rows, timezone);
                    prayerStatusText.setText((fromCache
                            ? "Offline: menampilkan jadwal tersimpan. " : "")
                            + "Metode Kementerian Agama Republik Indonesia · data Aladhan. "
                            + "Jadwal masjid setempat bisa berbeda 1–2 menit karena ihtiyati.");
                    updateWidgetCache();
                    updateOfflineStatus();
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

    private String nextPrayerSummary = "";

    private void renderPrayerTable(List<String[]> rows, String timezone) {
        prayerTable.removeAllViews();
        prayerTable.setBackground(rounded(colCardAlt, colBorder, 16));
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
            nextPrayerSummary = rows.get(nextIndex)[0] + " " + rows.get(nextIndex)[1]
                    + " (" + formatRemaining(remaining) + " lagi)";
        } else {
            nextPrayerText.setText("Subuh besok\nJadwal hari ini sudah selesai");
            nextPrayerSummary = "Subuh besok";
        }

        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(colDivider);
                prayerTable.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(11), dp(12), dp(11));
            if (i == nextIndex) row.setBackgroundColor(colGreenBg);
            else if (i % 2 == 1) row.setBackgroundColor(colCard);
            TextView nameView = text(rows.get(i)[0], 16, colText, i == nextIndex);
            TextView timeView = text(rows.get(i)[1], 17, colAccent, true);
            timeView.setGravity(Gravity.END);
            row.addView(nameView, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(timeView, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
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

    private void updateWidgetCache() {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        editor.putString("widget_location", currentName);
        if (!lastTemperatureLabel.isEmpty()) {
            editor.putString("widget_temperature", lastTemperatureLabel);
        }
        if (!lastConditionLabel.isEmpty()) {
            editor.putString("widget_condition", lastConditionLabel);
        }
        if (lastRainChance >= 0) {
            editor.putString("widget_detail", "Peluang hujan 3 jam: " + lastRainChance + "%");
        }
        if (!nextPrayerSummary.isEmpty()) {
            editor.putString("widget_prayer", "Shalat berikutnya: " + nextPrayerSummary);
        }
        editor.apply();
        WeatherWidgetProvider.updateAll(this);
    }

    private void updateOfflineStatus() {
        if (offlineStatusText == null) return;
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        StringBuilder builder = new StringBuilder();
        long weatherTime = prefs.getLong("weather_cache_time", 0);
        if (weatherTime > 0 && locationKey().equals(prefs.getString("weather_cache_key", ""))) {
            builder.append("• Cuaca terakhir tersimpan ").append(formatCacheTime(weatherTime))
                    .append(" untuk ").append(currentName).append(".\n");
        } else {
            builder.append("• Belum ada cache cuaca untuk ").append(currentName).append(".\n");
        }
        long calendarTime = prefs.getLong("prayer_calendar_time", 0);
        if (calendarTime > 0 && locationKey().equals(prefs.getString("prayer_calendar_key", ""))) {
            builder.append("• Jadwal shalat bulan ini + bulan depan (≥30 hari ke depan) tersimpan ")
                    .append(formatCacheTime(calendarTime)).append(".\n");
        } else {
            builder.append("• Jadwal shalat offline 30 hari belum tersimpan untuk lokasi ini.\n");
        }
        builder.append("Saat offline, aplikasi menampilkan data tersimpan dengan label waktunya. "
                + "Fase Bulan, kalender langit, gerhana, dan catatan tetap bisa dibuka tanpa internet.");
        offlineStatusText.setText(builder.toString());
    }

    // ---------- Catatan pengamatan ----------

    private void pickPhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_PHOTO);
        } catch (Exception error) {
            Toast.makeText(this, "Pemilih foto tidak tersedia di HP ini.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PHOTO && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }
            pendingPhotoUri = uri.toString();
            notePhotoText.setText("Foto terlampir. Simpan catatan untuk menyimpannya.");
        }
    }

    private void saveNote() {
        String noteText = noteInput.getText().toString().trim();
        if (noteText.isEmpty() && pendingPhotoUri.isEmpty()) {
            Toast.makeText(this, "Tulis catatan atau lampirkan foto dulu.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            JSONArray notes = new JSONArray(prefs.getString("notes_json", "[]"));
            JSONObject note = new JSONObject();
            note.put("text", noteText);
            note.put("location", currentName);
            note.put("time", System.currentTimeMillis());
            String condition = lastConditionLabel.isEmpty() ? "Kondisi belum termuat"
                    : lastConditionLabel + (lastTemperatureLabel.isEmpty()
                            ? "" : " · " + lastTemperatureLabel)
                    + (lastRainChance >= 0 ? " · peluang hujan " + lastRainChance + "%" : "");
            note.put("condition", condition);
            note.put("photo", pendingPhotoUri);
            JSONArray updated = new JSONArray();
            updated.put(note);
            for (int i = 0; i < notes.length() && i < 99; i++) updated.put(notes.get(i));
            prefs.edit().putString("notes_json", updated.toString()).apply();
        } catch (Exception error) {
            Toast.makeText(this, "Catatan gagal disimpan.", Toast.LENGTH_SHORT).show();
            return;
        }
        noteInput.setText("");
        pendingPhotoUri = "";
        notePhotoText.setText("Belum ada foto terlampir.");
        refreshNotesList();
        Toast.makeText(this, "Catatan tersimpan.", Toast.LENGTH_SHORT).show();
    }

    private void refreshNotesList() {
        if (notesList == null) return;
        notesList.removeAllViews();
        JSONArray notes;
        try {
            notes = new JSONArray(getSharedPreferences(PREFS, MODE_PRIVATE)
                    .getString("notes_json", "[]"));
        } catch (Exception error) {
            notes = new JSONArray();
        }
        if (notes.length() == 0) {
            TextView empty = text("Belum ada catatan pengamatan.", 14, colMuted, false);
            empty.setPadding(0, dp(6), 0, 0);
            notesList.addView(empty);
            return;
        }
        for (int i = 0; i < notes.length(); i++) {
            final int index = i;
            JSONObject note = notes.optJSONObject(i);
            if (note == null) continue;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(12), dp(10), dp(12), dp(10));
            item.setBackground(rounded(colCardAlt, colBorder, 14));
            LinearLayout.LayoutParams itemParams = matchWrap();
            itemParams.setMargins(0, dp(8), 0, 0);
            notesList.addView(item, itemParams);

            String when = new SimpleDateFormat("EEEE, d MMM yyyy 'pukul' HH.mm",
                    new Locale("id", "ID")).format(new Date(note.optLong("time", 0)));
            TextView meta = text(when + "\n" + note.optString("location", "")
                    + " · " + note.optString("condition", ""), 12, colMuted, false);
            meta.setLineSpacing(0, 1.3f);
            item.addView(meta);

            String body = note.optString("text", "");
            if (!body.isEmpty()) {
                TextView bodyView = text(body, 15, colText, false);
                bodyView.setPadding(0, dp(6), 0, 0);
                bodyView.setLineSpacing(0, 1.35f);
                item.addView(bodyView);
            }

            String photo = note.optString("photo", "");
            if (!photo.isEmpty()) {
                ImageView image = new ImageView(this);
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                try {
                    image.setImageURI(Uri.parse(photo));
                } catch (Exception ignored) {
                }
                LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(180));
                imageParams.setMargins(0, dp(8), 0, 0);
                item.addView(image, imageParams);
            }

            Button deleteButton = secondaryButton("Hapus catatan");
            deleteButton.setMinHeight(dp(40));
            LinearLayout.LayoutParams deleteParams = matchWrap();
            deleteParams.setMargins(0, dp(8), 0, 0);
            item.addView(deleteButton, deleteParams);
            deleteButton.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { deleteNote(index); }
            });
        }
    }

    private void deleteNote(int index) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            JSONArray notes = new JSONArray(prefs.getString("notes_json", "[]"));
            JSONArray updated = new JSONArray();
            for (int i = 0; i < notes.length(); i++) {
                if (i != index) updated.put(notes.get(i));
            }
            prefs.edit().putString("notes_json", updated.toString()).apply();
        } catch (Exception ignored) {
        }
        refreshNotesList();
    }

    // ---------- Pencarian lokasi & GPS ----------

    private void searchLocation() {
        final String query = searchInput.getText().toString().trim();
        if (query.length() < 2) {
            Toast.makeText(this, "Tulis minimal dua huruf nama lokasi.",
                    Toast.LENGTH_SHORT).show();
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
                } catch (Exception error) {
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
        boolean first = true;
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

            if (!first) {
                View divider = new View(this);
                divider.setBackgroundColor(colDivider);
                searchResults.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
            }
            first = false;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(6), dp(9), dp(6), dp(9));
            row.setClickable(true);
            row.setFocusable(true);
            searchResults.addView(row, matchWrap());
            row.addView(text(name, 15, colText, true));
            if (!region.isEmpty()) {
                TextView regionView = text(region, 13, colMuted, false);
                regionView.setPadding(0, dp(1), 0, 0);
                row.addView(regionView);
            }
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    searchInput.setText(name);
                    setLocation(name, region, latitude, longitude, true);
                }
            });
        }
    }

    private void useGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQUEST_LOCATION);
            return;
        }
        requestGpsLocation();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION) {
            boolean granted = false;
            for (int result : grantResults) {
                if (result == PackageManager.PERMISSION_GRANTED) granted = true;
            }
            if (granted) requestGpsLocation();
            else Toast.makeText(this,
                    "Izin lokasi ditolak. Kamu tetap bisa cari lokasi manual.",
                    Toast.LENGTH_LONG).show();
        } else if (requestCode == REQUEST_NOTIFICATION) {
            updateAdzanStatus();
            PrayerScheduler.scheduleAll(this);
        }
    }

    private void requestGpsLocation() {
        final LocationManager manager =
                (LocationManager) getSystemService(Context.LOCATION_SERVICE);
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
                manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,
                        0, 0, listener, Looper.getMainLooper());
                requested = true;
            }
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                        0, 0, listener, Looper.getMainLooper());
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
                if (fallback != null) applyGpsLocation(fallback);
                else statusText.setText("GPS belum dapat posisi. Coba di luar ruangan atau cari manual.");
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
                    Geocoder geocoder = new Geocoder(MainActivity.this,
                            new Locale("id", "ID"));
                    List<Address> addresses = geocoder.getFromLocation(
                            location.getLatitude(), location.getLongitude(), 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        String locality = firstNonEmpty(address.getSubLocality(),
                                address.getLocality(), address.getSubAdminArea());
                        String admin = firstNonEmpty(address.getSubAdminArea(),
                                address.getAdminArea());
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

    // ---------- Helper ----------

    private String fetch(String urlText) throws Exception {
        HttpURLConnection connection =
                (HttpURLConnection) new URL(urlText).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept", "application/json");
        int code = connection.getResponseCode();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 300
                        ? connection.getInputStream() : connection.getErrorStream(),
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
        String[] labels = {"Utara", "Timur laut", "Timur", "Tenggara",
                "Selatan", "Barat daya", "Barat", "Barat laut"};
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
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setMinimumHeight(dp(92));
        box.setBackground(rounded(colCardAlt, colBorder, 14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(dp(4), 0, dp(4), 0);
        row.addView(box, params);

        TextView labelView = text(label.toUpperCase(Locale.ROOT), 11, colMuted, true);
        labelView.setLetterSpacing(0.06f);
        box.addView(labelView);

        TextView valueView = text("-", 16, colText, true);
        valueView.setPadding(0, dp(4), 0, 0);
        valueView.setLineSpacing(0, 1.2f);
        valueView.setMinLines(2);
        box.addView(valueView);
        return valueView;
    }

    private void renderTable(LinearLayout table, String[] headers, List<String[]> rows) {
        table.removeAllViews();
        table.setBackground(rounded(colCardAlt, colBorder, 14));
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

    private void addTableRow(LinearLayout table, String[] values, boolean header,
                             boolean alternate) {
        if (table.getChildCount() > 0) {
            View divider = new View(this);
            divider.setBackgroundColor(colDivider);
            table.addView(divider, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(9), dp(8), dp(9));
        if (header) row.setBackgroundColor(colAccentSoft);
        else if (alternate) row.setBackgroundColor(colCard);

        float[] weights = {1.15f, 0.95f, 0.75f, 1.55f};
        for (int i = 0; i < values.length; i++) {
            TextView cell = text(values[i], header ? 12 : 14,
                    header ? colMuted : colSubText, header || i == 1);
            cell.setGravity(i == 3 ? Gravity.START : Gravity.CENTER);
            cell.setPadding(dp(4), 0, dp(4), 0);
            cell.setLineSpacing(0, 1.15f);
            if (header) cell.setLetterSpacing(0.04f);
            row.addView(cell, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, weights[i]));
        }
        table.addView(row, matchWrap());
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(rounded(colCard, colBorder, 20));
        card.setElevation(dp(2));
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
        button.setTextSize(15);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        button.setTextColor(Color.WHITE);
        button.setBackground(rounded(colAccent, colAccent, 999));
        button.setMinHeight(dp(48));
        return button;
    }

    private Button secondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        button.setTextColor(colText);
        button.setBackground(rounded(colChipBg, colBorder, 999));
        button.setMinHeight(dp(44));
        return button;
    }

    private GradientDrawable rounded(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(Math.max(1, dp(1)), strokeColor);
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams weightParams() {
        return new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
