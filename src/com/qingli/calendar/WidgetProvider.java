package com.qingli.calendar;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** 桌面组件：系统事件 + 每分钟走时 */
public class WidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        WidgetRenderer.updateAll(context);
        WidgetRenderer.refreshWeatherIfStale(context);
        WidgetRenderer.schedule(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager mgr,
                                          int appWidgetId, Bundle newOptions) {
        mgr.updateAppWidget(appWidgetId, WidgetRenderer.build(context, mgr, appWidgetId));
    }

    @Override
    public void onEnabled(Context context) {
        WidgetRenderer.schedule(context);
    }

    @Override
    public void onDisabled(Context context) {
        WidgetRenderer.cancel(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (action == null) return;
        if (WidgetRenderer.ACTION_TICK.equals(action)) {
            WidgetRenderer.tick(context);
            WidgetRenderer.schedule(context);
        } else if (WidgetRenderer.ACTION_REFRESH.equals(action)) {
            WidgetRenderer.updateAll(context);
            WidgetRenderer.schedule(context);
        } else if (Intent.ACTION_USER_PRESENT.equals(action)
                || Intent.ACTION_SCREEN_ON.equals(action)) {
            /* 解锁/亮屏时立刻走一次时：锁屏期间系统会限制后台闹钟，组件可能停在旧时间，
               这里不等下一个整点闹钟，马上刷新并重新排下一拍 */
            WidgetRenderer.tick(context);
            WidgetRenderer.schedule(context);
        } else if (Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            WidgetRenderer.updateAll(context);
            WidgetRenderer.refreshWeatherIfStale(context);
            WidgetRenderer.schedule(context);
        }
    }
}
