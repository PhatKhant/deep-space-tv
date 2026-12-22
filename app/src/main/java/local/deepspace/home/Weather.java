package local.deepspace.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Current conditions from Open-Meteo (no account or key). Only the position in local.properties is sent, never the TV's own location. */
final class Weather {
    static final String PLACE = BuildConfig.WEATHER_PLACE;
    private static final String URL_TEXT = url(BuildConfig.WEATHER_LATITUDE, BuildConfig.WEATHER_LONGITUDE);
    private static final long REFRESH_MS = 15 * 60_000, RETRY_MS = 2 * 60_000, TOO_OLD_MS = 3 * 3_600_000;

    final int temperature, max, min, wind, code;
    final String windFrom;
    final boolean day;

    private Weather(JSONObject json) throws JSONException {
        JSONObject now = json.getJSONObject("current"), daily = json.getJSONObject("daily");
        temperature = (int) Math.round(now.getDouble("temperature_2m"));
        wind = (int) Math.round(now.getDouble("wind_speed_10m"));
        windFrom = compass(now.getDouble("wind_direction_10m"));
        code = now.getInt("weather_code");
        day = now.getInt("is_day") == 1;
        // The forecast is a model value, so keep the range honest when the present is outside it.
        max = Math.max(temperature, (int) Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0)));
        min = Math.min(temperature, (int) Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0)));
    }

    /** Where to ask, or null when no position is set: the weather then stays hidden. */
    static String url(String latitude, String longitude) {
        if (latitude.isEmpty() || longitude.isEmpty()) return null;
        return "https://api.open-meteo.com/v1/forecast?latitude=" + Double.parseDouble(latitude)
                + "&longitude=" + Double.parseDouble(longitude)
                + "&current=temperature_2m,weather_code,is_day,wind_speed_10m,wind_direction_10m"
                + "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1";
    }

    static Weather parse(String json) throws JSONException {
        return new Weather(new JSONObject(json));
    }

    static String compass(double degrees) {
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return names[(int) Math.round((((degrees % 360) + 360) % 360) / 45) % 8];
    }

    /** WMO weather codes, as Open-Meteo documents them. */
    static String describe(int code, boolean day) {
        switch (code) {
            case 0: return day ? "Sunny" : "Clear";
            case 1: return day ? "Mostly sunny" : "Mostly clear";
            case 2: return "Partly cloudy";
            case 3: return "Cloudy";
            case 45: case 48: return "Fog";
            case 51: case 53: case 55: return "Drizzle";
            case 56: case 57: case 66: case 67: return "Freezing rain";
            case 61: return "Light rain";
            case 63: return "Rain";
            case 65: return "Heavy rain";
            case 71: case 73: case 75: case 77: return "Snow";
            case 80: case 81: return "Showers";
            case 82: return "Heavy showers";
            case 85: case 86: return "Snow showers";
            case 95: return "Thunderstorm";
            case 96: case 99: return "Storm, hail";
            default: return "";
        }
    }

    /** Keeps the weather current while something on screen is showing it. */
    static final class Feed {
        interface Listener { void onWeather(Weather weather); }

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final ExecutorService io = Executors.newSingleThreadExecutor();
        private final SharedPreferences saved;
        private final Listener listener;
        private final Runnable check = this::check;
        private boolean running;

        Feed(Context context, Listener listener) {
            saved = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
            this.listener = listener;
        }

        void start() {
            if (URL_TEXT == null) return;
            running = true;
            handler.removeCallbacks(check);
            check();
        }

        void stop() {
            running = false;
            handler.removeCallbacks(check);
        }

        void release() {
            stop();
            io.shutdownNow();
        }

        private void check() {
            long age = System.currentTimeMillis() - saved.getLong("time", 0);
            boolean usable = age >= 0 && age < TOO_OLD_MS;
            Weather known = null;
            try {
                if (usable) known = parse(saved.getString("json", ""));
            } catch (JSONException e) {
                usable = false;
            }
            listener.onWeather(known); // null once it is too old to be trusted
            if (usable && age < REFRESH_MS) {
                handler.postDelayed(check, REFRESH_MS - age + 1000);
                return;
            }
            io.execute(() -> {
                String json = null;
                try {
                    json = download();
                    parse(json);
                } catch (IOException | JSONException e) {
                    Log.w("DeepSpace", "no weather: " + e);
                    json = null;
                }
                if (json != null) {
                    saved.edit().putString("json", json).putLong("time", System.currentTimeMillis()).apply();
                }
                boolean fetched = json != null;
                handler.post(() -> {
                    if (!running) return;
                    if (fetched) check(); else handler.postDelayed(check, RETRY_MS);
                });
            });
        }

        private static String download() throws IOException {
            HttpURLConnection c = (HttpURLConnection) new URL(URL_TEXT).openConnection();
            c.setConnectTimeout(10_000);
            c.setReadTimeout(10_000);
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                for (int n; (n = in.read(buffer)) > 0 && out.size() < 65_536; ) out.write(buffer, 0, n);
                return out.toString("UTF-8");
            } finally {
                c.disconnect();
            }
        }
    }
}
