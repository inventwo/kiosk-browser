package de.iobroker.viskiosk;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class IobrokerSync {
    interface Listener {
        void onConfig(String url, int timeoutSec, String hint, String hintColor);
    }

    private static final String CHANNEL = "0_userdata.0.VIS-inventwo-Kiosk";
    private static final String LEGACY_CHANNEL = "0_userdata.0.VIS-Kiosk";
    private static final String STATE_URL = CHANNEL + ".url";
    private static final String STATE_TIMEOUT = CHANNEL + ".screensaverTimeout";
    private static final String STATE_HINT = CHANNEL + ".hint";
    private static final String STATE_HINT_COLOR = CHANNEL + ".hintColor";
    private static final long INTERVAL_MS = 5000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final WeakReference<Context> contextRef;
    private final Listener listener;
    private final Runnable pollRunnable = this::pollNow;
    private volatile boolean running;

    IobrokerSync(Context context, Listener listener) {
        this.contextRef = new WeakReference<>(context.getApplicationContext());
        this.listener = listener;
    }

    void start() {
        running = true;
        main.removeCallbacks(pollRunnable);
        main.post(pollRunnable);
    }

    void stop() {
        running = false;
        main.removeCallbacks(pollRunnable);
    }

    private void pollNow() {
        if (!running) {
            return;
        }
        new Thread(() -> {
            try {
                Config config = fetch();
                if (config != null && running) {
                    main.post(() -> listener.onConfig(config.url, config.timeoutSec, config.hint, config.hintColor));
                }
            } catch (Exception ignored) {
                // Nächster Versuch folgt automatisch.
            } finally {
                if (running) {
                    main.postDelayed(pollRunnable, INTERVAL_MS);
                }
            }
        }, "iobroker-sync").start();
    }

    private Config fetch() throws Exception {
        Context context = contextRef.get();
        if (context == null || !Prefs.hasHost(context)) {
            return null;
        }
        Config current = fetchChannel(context, CHANNEL);
        if (current != null && current.url != null && !current.url.isEmpty()) {
            return current;
        }
        Config legacy = fetchChannel(context, LEGACY_CHANNEL);
        return legacy != null ? legacy : current;
    }

    private Config fetchChannel(Context context, String channel) throws Exception {
        String urlId = channel + ".url";
        String timeoutId = channel + ".screensaverTimeout";
        String hintId = channel + ".hint";
        String hintColorId = channel + ".hintColor";
        String endpoint = "http://" + Prefs.host(context) + ":" + Prefs.apiPort(context)
                + "/getBulk/" + urlId + "," + timeoutId + "," + hintId + "," + hintColorId;
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setConnectTimeout(4000);
        connection.setReadTimeout(4000);
        connection.setRequestMethod("GET");
        try {
            int code = connection.getResponseCode();
            if (code != 200) {
                return null;
            }
            String body = read(connection.getInputStream());
            String url = valueOf(body, urlId, "");
            if (url == null || url.trim().isEmpty()) {
                return null;
            }
            int timeout = parseTimeout(valueOf(body, timeoutId, String.valueOf(Prefs.timeoutSec(context))));
            String hint = valueOf(body, hintId, Prefs.hint(context));
            String hintColor = valueOf(body, hintColorId, Prefs.hintColor(context));
            if (hintColor == null || hintColor.trim().isEmpty()) {
                hintColor = Prefs.DEFAULT_HINT_COLOR;
            }
            return new Config(url.trim(), timeout, hint == null ? "" : hint.trim(), hintColor.trim());
        } finally {
            connection.disconnect();
        }
    }

    private static String valueOf(String body, String id, String fallback) {
        try {
            String trimmed = body == null ? "" : body.trim();
            if (trimmed.startsWith("[")) {
                JSONArray json = new JSONArray(trimmed);
                for (int i = 0; i < json.length(); i++) {
                    JSONObject state = json.optJSONObject(i);
                    if (state == null || !id.equals(state.optString("id")) || state.isNull("val")) {
                        continue;
                    }
                    return String.valueOf(state.opt("val"));
                }
                return fallback;
            }
            JSONObject json = new JSONObject(trimmed);
            JSONObject state = json.optJSONObject(id);
            if (state == null || state.isNull("val")) {
                return fallback;
            }
            return String.valueOf(state.opt("val"));
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int parseTimeout(String raw) {
        try {
            int value = (int) Math.round(Double.parseDouble(raw));
            if (value < 10) {
                return 10;
            }
            if (value > 3600) {
                return 3600;
            }
            return value;
        } catch (Exception e) {
            return Prefs.DEFAULT_TIMEOUT_SEC;
        }
    }

    private static String read(InputStream stream) throws Exception {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    private static final class Config {
        final String url;
        final int timeoutSec;
        final String hint;
        final String hintColor;

        Config(String url, int timeoutSec, String hint, String hintColor) {
            this.url = url;
            this.timeoutSec = timeoutSec;
            this.hint = hint;
            this.hintColor = hintColor;
        }
    }
}
