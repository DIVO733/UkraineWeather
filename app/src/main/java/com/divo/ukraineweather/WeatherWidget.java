package com.divo.ukraineweather;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class WeatherWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context,
                         AppWidgetManager manager,
                         int[] ids) {

        String summary = context
            .getSharedPreferences("weather", 0)
            .getString("summary", "Погода Украины");

        Intent intent = new Intent(
            context, MainActivity.class);

        PendingIntent pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT |
            PendingIntent.FLAG_IMMUTABLE);

        for (int id : ids) {

            RemoteViews views = new RemoteViews(
                context.getPackageName(),
                R.layout.widget_layout);

            views.setTextViewText(
                R.id.widget_text, summary);

            views.setOnClickPendingIntent(
                R.id.widget_text, pending);

            manager.updateAppWidget(id, views);
        }
    }
}
