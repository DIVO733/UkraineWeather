package com.divo.ukraineweather;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {

    LinearLayout root;
    TextView output, status;
    EditText search;
    Spinner models;
    double lat, lon;
    String city;

    final ExecutorService worker =
        Executors.newSingleThreadExecutor();

    final String[] keys = {
        "best_match",
        "ecmwf_ifs025",
        "icon_global",
        "gfs_global"
    };

    int generation = 0;

    public void onCreate(Bundle b) {
        super.onCreate(b);

        SharedPreferences p =
            getSharedPreferences("weather", 0);

        city = p.getString("city", "Херсон");
        lat = Double.longBitsToDouble(
            p.getLong("lat", Double.doubleToLongBits(46.6354)));
        lon = Double.longBitsToDouble(
            p.getLong("lon", Double.doubleToLongBits(32.6169)));

        ScrollView s = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(24, 32, 24, 32);
        root.setBackgroundColor(0xff101923);

        s.addView(root);
        setContentView(s);

        TextView title = new TextView(this);
        title.setText("Погода Украины · v1.0");
        title.setTextSize(25);
        root.addView(title);

        search = new EditText(this);
        search.setSingleLine();
        search.setHint("Город Украины");
        root.addView(search);

        Button find = new Button(this);
        find.setText("Найти город");
        root.addView(find);
        find.setOnClickListener(v -> find());

        models = new Spinner(this);
        models.setAdapter(new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[]{
                "Автоматически", "ECMWF", "ICON", "GFS"
            }
        ));
        root.addView(models);

        Button refresh = new Button(this);
        refresh.setText("Обновить прогноз");
        root.addView(refresh);
        refresh.setOnClickListener(v -> load());

        status = new TextView(this);
        root.addView(status);

        output = new TextView(this);
        output.setTextSize(18);
        output.setText(p.getString("cached", ""));
        root.addView(output);

        load();
    }

    void find() {
        String q = search.getText().toString().trim();

        if (q.isEmpty()) return;

        status.setText("Поиск…");

        worker.execute(() -> {
            try {
                JSONArray a = WeatherService.search(q);

                if (a == null || a.length() == 0) {
                    runOnUiThread(() ->
                        status.setText("Город не найден"));
                    return;
                }

                String[] names = new String[a.length()];

                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    names[i] = o.optString("name")
                        + " — " + o.optString("admin1");
                }

                runOnUiThread(() ->
                    new AlertDialog.Builder(this)
                        .setTitle("Выберите город")
                        .setItems(names, (d, i) -> {
                            JSONObject o = a.optJSONObject(i);
                            city = o.optString("name");
                            lat = o.optDouble("latitude");
                            lon = o.optDouble("longitude");
                            load();
                        }).show()
                );

            } catch (Exception e) {
                runOnUiThread(() ->
                    status.setText("Ошибка поиска: "
                        + e.getMessage()));
            }
        });
    }

    void load() {
        final int g = ++generation;
        final String name = city;
        final String model =
            keys[models.getSelectedItemPosition()];
        final double x = lat, y = lon;

        status.setText("Загрузка: " + name);

        worker.execute(() -> {
            try {
                JSONObject j =
                    WeatherService.forecast(x, y, model);

                JSONObject c = j.getJSONObject("current");
                JSONObject d = j.getJSONObject("daily");
                JSONObject h = j.getJSONObject("hourly");

                String summary = name + "  "
                    + c.optString("temperature_2m") + " °C";

                StringBuilder t = new StringBuilder(
                    summary
                    + "\nОщущается: "
                    + c.optString("apparent_temperature") + " °C"
                    + "\nВлажность: "
                    + c.optString("relative_humidity_2m") + " %"
                    + "\nДавление: "
                    + c.optString("surface_pressure") + " гПа"
                    + "\nВетер: "
                    + c.optString("wind_speed_10m") + " км/ч, "
                    + c.optString("wind_direction_10m") + "°"
                    + "\nПорывы: "
                    + c.optString("wind_gusts_10m") + " км/ч"
                    + "\nОсадки: "
                    + c.optString("precipitation") + " мм"
                    + "\n\n7 ДНЕЙ\n"
                );

                JSONArray dates = d.getJSONArray("time");

                for (int i = 0; i < dates.length(); i++) {
                    t.append(dates.getString(i))
                     .append("  ")
                     .append(d.getJSONArray(
                         "temperature_2m_min").optString(i))
                     .append(" / ")
                     .append(d.getJSONArray(
                         "temperature_2m_max").optString(i))
                     .append(" °C  ·  ")
                     .append(d.getJSONArray(
                         "precipitation_sum").optString(i))
                     .append(" мм\n");
                }

                t.append("\n48 ЧАСОВ\n");

                JSONArray times = h.getJSONArray("time");
                String now = c.optString("time");

                int start = 0;

                while (start < times.length()
                    && times.optString(start).compareTo(now) < 0) {
                    start++;
                }

                for (int i = start;
                    i < Math.min(start + 48, times.length()); i++) {

                    t.append(times.optString(i).replace('T', ' '))
                     .append("  ")
                     .append(h.getJSONArray(
                         "temperature_2m").optString(i))
                     .append(" °C  ·  ")
                     .append(h.getJSONArray(
                         "precipitation_probability").optString(i))
                     .append(" %\n");
                }

                runOnUiThread(() -> {
                    if (g != generation) return;

                    output.setText(t);

                    status.setText("Open-Meteo · "
                        + model + " · " + now);

                    getSharedPreferences("weather", 0)
                        .edit()
                        .putString("city", name)
                        .putLong("lat", Double.doubleToLongBits(x))
                        .putLong("lon", Double.doubleToLongBits(y))
                        .putString("summary", summary)
                        .putString("cached", t.toString())
                        .apply();

                    AppWidgetManager m =
                        AppWidgetManager.getInstance(this);

                    new WeatherWidget().onUpdate(
                        this, m,
                        m.getAppWidgetIds(
                            new ComponentName(
                                this, WeatherWidget.class))
                    );
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (g == generation) {
                        status.setText(
                            "Ошибка загрузки. "
                            + "Последний сохранённый прогноз. "
                            + e.getMessage());
                    }
                });
            }
        });
    }
                      }
