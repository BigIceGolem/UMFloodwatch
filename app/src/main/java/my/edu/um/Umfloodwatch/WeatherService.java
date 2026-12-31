package my.edu.um.Umfloodwatch;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class WeatherService {

    private static final double UM_LAT = 3.1219;
    private static final double UM_LON = 101.6579;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public interface WeatherCallback {
        void onResult(double rainNext3HoursMm, boolean fromFallback);
    }

    public static void getNext3HoursRainMm(WeatherCallback callback){
        getNext3HoursRainMm(UM_LAT, UM_LON, callback);
    }

    public static void getNext3HoursRainMm(double lat, double lon, WeatherCallback callback){
        EXECUTOR.execute(() -> {
            double rainMm = 0.0;
            boolean fallback = false;
            HttpURLConnection con = null;

            try {
                String urlStr = "https://api.open-meteo.com/v1/forecast" + "?latitude=" + lat + "&longitude=" + lon + "&hourly=precipitation" + "&forecast_hours=3";

                URL url = new URL(urlStr);
                con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("GET");
                con.setConnectTimeout(6000);
                con.setReadTimeout(6000);

                if(con.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new Exception("HTTP " + con.getResponseCode());
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                JSONObject hourly = json.getJSONObject("hourly");
                JSONArray precip = hourly.getJSONArray("precipitation");

                int hoursToSum = Math.min(3, precip.length());
                for(int i = 0; i < hoursToSum; i++) {
                    rainMm += precip.optDouble(i,0.0);
                }
            } catch (Exception e) {
                rainMm = 0.0;
                fallback = true;
            } finally {
                if(con != null){
                    con.disconnect();
                }
            }

            final double resultMm = rainMm;
            final boolean isFallback = fallback;
            MAIN_HANDLER.post(()-> callback.onResult(resultMm, isFallback));
        });
    }
}
