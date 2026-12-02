package com.divo.ukraineweather;

import java.net.*;
import java.io.*;
import org.json.*;

public class WeatherService {

    static JSONObject get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection)
                new URL(url).openConnection();

        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);

        try (InputStream in = c.getInputStream();
             ByteArrayOutputStream b = new ByteArrayOutputStream()) {

            byte[] buf = new byte[4096];
            int n;

            while ((n = in.read(buf)) != -1)
                b.write(buf, 0, n);

            return new JSONObject(b.toString("UTF-8"));

        } finally {
            c.disconnect();
        }
    }

    static JSONArray search(String q) throws Exception {
        return get(
            "https://geocoding-api.open-meteo.com/v1/search?name="
            + URLEncoder.encode(q, "UTF-8")
            + "&count=20&language=ru&countryCode=UA"
        ).optJSONArray("results");
    }

    static JSONObject forecast(double lat, double lon,
                               String model) throws Exception {
        return get(
            "https://api.open-meteo.com/v1/forecast?latitude="
            + lat + "&longitude=" + lon
            + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m,precipitation"
            + "&hourly=temperature_2m,precipitation_probability"
            + "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum"
            + "&timezone=auto&forecast_days=7"
            + (model.equals("best_match") ? "" : "&models=" + model)
        );
    }
}
