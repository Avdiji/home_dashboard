package com.avdiji.homedashboard.prayerwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONException;

/**
 * Draws the schedule the dashboard stored. It never computes or fetches prayer times itself.
 * The countdown ticks in the launcher; an alarm redraws the widget when a prayer begins.
 */
public class PrayerWidgetProvider extends AppWidgetProvider {

    private static final String TAG = "PrayerWidget";
    private static final String ACTION_REFRESH = "com.avdiji.homedashboard.prayerwidget.REFRESH";
    private static final String PREFS = "prayer_widget";
    private static final String KEY_SCHEDULE = "schedule";
    private static final String KEY_THEME = "theme";

    private static final int TILES_PER_ROW = 3; // in the two-row layout
    private static final float LARGE_ROW_SP = 15;
    private static final float LARGE_NAME_SP = 12;
    private static final float LARGE_TIME_SP = 18;

    // Size (dp) assumed when the launcher reports none: 4x2 cells.
    private static final float DEFAULT_WIDTH = 276;
    private static final float DEFAULT_HEIGHT = 130;

    /** Stores the dashboard's schedule (null empties it) and redraws all widgets. */
    static void save(Context context, String json) {
        prefs(context).edit().putString(KEY_SCHEDULE, json).apply();
        refresh(context);
    }

    /** Stores the app's color mode (light, dark or auto) and redraws all widgets. */
    static void saveTheme(Context context, String mode) {
        prefs(context).edit().putString(KEY_THEME, mode).apply();
        refresh(context);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // Same rule as core/theme.js: Auto is dark while the sun is down at the dashboard's place, and
    // follows the phone as long as there is no data.
    private static boolean isDark(Context context, PrayerSchedule schedule, long now) {
        String mode = prefs(context).getString(KEY_THEME, "auto");
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        if (schedule != null && schedule.currentDay(now) != null) return schedule.isNight(now);
        int night = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (
            ACTION_REFRESH.equals(action) ||
            Intent.ACTION_TIME_CHANGED.equals(action) ||
            Intent.ACTION_TIMEZONE_CHANGED.equals(action)
        ) {
            refresh(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    // Also runs after a reboot and after an app update, which both drop the alarm.
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        refresh(context);
    }

    @Override
    public void onDisabled(Context context) {
        alarms(context).cancel(refreshIntent(context));
    }

    private static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, PrayerWidgetProvider.class));
        if (ids.length == 0) return;

        PrayerSchedule schedule = load(context);
        long now = System.currentTimeMillis();
        for (int id : ids) {
            manager.updateAppWidget(id, render(context, schedule, now, manager.getAppWidgetOptions(id)));
        }
        scheduleRefresh(context, schedule == null ? -1 : schedule.nextChange(now));
    }

    private static PrayerSchedule load(Context context) {
        String json = prefs(context).getString(KEY_SCHEDULE, null);
        if (json == null) return null;
        try {
            return new PrayerSchedule(json);
        } catch (JSONException | RuntimeException e) {
            Log.e(TAG, "unreadable schedule", e);
            return null;
        }
    }

    // Android 12+ lists every size the widget is shown at (portrait, landscape, lock screen) and
    // picks the matching view itself. Older versions report only the portrait cell.
    private static RemoteViews render(Context context, PrayerSchedule schedule, long now, Bundle options) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            List<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if (sizes != null && !sizes.isEmpty()) {
                Map<SizeF, RemoteViews> views = new HashMap<>();
                for (SizeF size : sizes) views.put(size, render(context, schedule, now, size.getWidth(), size.getHeight()));
                return new RemoteViews(views);
            }
        }
        float width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        float height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        return render(context, schedule, now, width > 0 ? width : DEFAULT_WIDTH, height > 0 ? height : DEFAULT_HEIGHT);
    }

    private static RemoteViews render(Context context, PrayerSchedule schedule, long now, float width, float height) {
        String pkg = context.getPackageName();
        PrayerWidgetColors colors = new PrayerWidgetColors(context, isDark(context, schedule, now));
        PrayerSchedule.Day day = schedule == null ? null : schedule.currentDay(now);
        if (day == null) {
            RemoteViews empty = new RemoteViews(pkg, R.layout.prayer_widget_empty);
            setBackground(empty, android.R.id.background, colors.panel);
            empty.setTextColor(R.id.prayer_empty, colors.muted);
            openAppOnTap(context, empty);
            return empty;
        }

        PrayerWidgetSize size = new PrayerWidgetSize(width, height, context.getResources().getConfiguration().fontScale);
        PrayerSchedule.Entry next = PrayerSchedule.nextPrayer(day, now);
        RemoteViews views = new RemoteViews(pkg, frameLayout(size.frame));
        setBackground(views, android.R.id.background, colors.panel);
        views.setTextColor(R.id.prayer_name, size.frame == PrayerWidgetSize.Frame.WIDE ? colors.ink : colors.muted);
        views.setTextColor(R.id.prayer_time, colors.ink);
        views.setTextColor(R.id.prayer_countdown, colors.accent);
        views.setTextViewText(R.id.prayer_name, next.name);
        views.setTextViewText(R.id.prayer_time, next.time);
        views.setViewVisibility(R.id.prayer_countdown, size.showCountdown ? View.VISIBLE : View.GONE);
        views.setChronometerCountDown(R.id.prayer_countdown, true);
        views.setChronometer(
            R.id.prayer_countdown,
            SystemClock.elapsedRealtime() + (next.at - now),
            size.frame == PrayerWidgetSize.Frame.MICRO ? null : context.getString(R.string.prayer_widget_countdown),
            true
        );
        if (size.frame == PrayerWidgetSize.Frame.WIDE) {
            String meta = schedule.place;
            if (!day.hijri.isEmpty()) meta = meta.isEmpty() ? day.hijri : meta + " · " + day.hijri;
            views.setTextColor(R.id.prayer_meta, colors.muted);
            views.setTextViewText(R.id.prayer_meta, meta);
            views.setViewVisibility(R.id.prayer_meta, size.showMeta ? View.VISIBLE : View.GONE);
        }
        addTimes(views, pkg, size, colors, day, next, now);
        openAppOnTap(context, views);
        return views;
    }

    private static int frameLayout(PrayerWidgetSize.Frame frame) {
        switch (frame) {
            case MICRO:
                return R.layout.prayer_widget_micro;
            case SMALL:
                return R.layout.prayer_widget_small;
            default:
                return R.layout.prayer_widget_wide;
        }
    }

    // The day's times in day order: next highlighted, passed ones and sunrise muted.
    private static void addTimes(
        RemoteViews views,
        String pkg,
        PrayerWidgetSize size,
        PrayerWidgetColors colors,
        PrayerSchedule.Day day,
        PrayerSchedule.Entry next,
        long now
    ) {
        // The launcher reapplies onto the views it already shows, so clear the last picture first.
        // Ids that a frame lacks are ignored.
        for (int container : new int[] { R.id.prayer_tiles, R.id.prayer_tiles_second, R.id.prayer_list }) {
            views.removeAllViews(container);
            views.setViewVisibility(container, View.GONE);
        }
        views.setViewVisibility(R.id.prayer_hero, size.times == PrayerWidgetSize.Times.STACK ? View.GONE : View.VISIBLE);
        if (size.times == PrayerWidgetSize.Times.NONE) return;

        // In a stack the highlighted tile stands for the hidden hero.
        boolean list = size.times == PrayerWidgetSize.Times.LIST;
        boolean stack = size.times == PrayerWidgetSize.Times.STACK;
        boolean twoRows = size.times == PrayerWidgetSize.Times.TWO_ROWS;
        views.setViewVisibility(list || stack ? R.id.prayer_list : R.id.prayer_tiles, View.VISIBLE);
        if (twoRows) views.setViewVisibility(R.id.prayer_tiles_second, View.VISIBLE);

        for (int i = 0; i < day.entries.size(); i++) {
            PrayerSchedule.Entry e = day.entries.get(i);
            boolean muted = e.at <= now || !e.isPrayer;
            RemoteViews time = new RemoteViews(pkg, list ? R.layout.prayer_widget_row : R.layout.prayer_widget_tile);
            if (e == next) setBackground(time, R.id.tile, colors.nextTile);
            else if (!list) setBackground(time, R.id.tile, colors.tile);
            int nameColor = muted || !list ? colors.muted : colors.ink;
            time.setTextColor(R.id.tile_name, e == next ? colors.onAccent : nameColor);
            time.setTextColor(R.id.tile_time, e == next ? colors.onAccent : muted ? colors.muted : colors.ink);
            if (size.largeTimes) {
                time.setTextViewTextSize(R.id.tile_name, TypedValue.COMPLEX_UNIT_SP, list ? LARGE_ROW_SP : LARGE_NAME_SP);
                time.setTextViewTextSize(R.id.tile_time, TypedValue.COMPLEX_UNIT_SP, list ? LARGE_ROW_SP : LARGE_TIME_SP);
            }
            time.setTextViewText(R.id.tile_name, e.name);
            time.setTextViewText(R.id.tile_time, e.time);
            if (stack) {
                RemoteViews slot = new RemoteViews(pkg, R.layout.prayer_widget_slot);
                slot.addView(R.id.prayer_slot, time);
                views.addView(R.id.prayer_list, slot);
            } else if (list) {
                views.addView(R.id.prayer_list, time);
            } else {
                views.addView(twoRows && i >= TILES_PER_ROW ? R.id.prayer_tiles_second : R.id.prayer_tiles, time);
            }
        }
    }

    private static void setBackground(RemoteViews views, int id, int drawable) {
        views.setInt(id, "setBackgroundResource", drawable);
    }

    private static void openAppOnTap(Context context, RemoteViews views) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (launch == null) return;
        views.setOnClickPendingIntent(
            android.R.id.background,
            PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)
        );
    }

    private static void scheduleRefresh(Context context, long at) {
        AlarmManager alarms = alarms(context);
        PendingIntent intent = refreshIntent(context);
        if (at < 0) {
            alarms.cancel(intent);
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
        }
    }

    private static AlarmManager alarms(Context context) {
        return (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent intent = new Intent(context, PrayerWidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
