package com.avdiji.homedashboard.prayerwidget;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The schedule the dashboard handed over, with wall-clock times resolved to instants in the
 * dashboard location's timezone. Payload shape: see src/core/prayer_widget.js.
 */
class PrayerSchedule {

    private static final String SUNRISE = "Sunrise"; // shown, but not a prayer
    private static final String MAGHRIB = "Maghrib"; // begins at sunset

    static class Entry {

        final String key;
        final String name;
        final String time;
        final long at;
        final boolean isPrayer;

        Entry(String key, String name, String time, long at) {
            this.key = key;
            this.name = name;
            this.time = time;
            this.at = at;
            this.isPrayer = !SUNRISE.equals(key);
        }
    }

    static class Day {

        final String hijri;
        final List<Entry> entries = new ArrayList<>();

        Day(String hijri) {
            this.hijri = hijri;
        }
    }

    final String place;
    final List<Day> days = new ArrayList<>();

    PrayerSchedule(String json) throws JSONException {
        JSONObject data = new JSONObject(json);
        place = data.optString("place", "");
        String zoneId = data.optString("timezone", "");
        TimeZone zone = zoneId.isEmpty() ? TimeZone.getDefault() : TimeZone.getTimeZone(zoneId);
        JSONArray dayList = data.getJSONArray("days");
        for (int i = 0; i < dayList.length(); i++) {
            JSONObject dayData = dayList.getJSONObject(i);
            Day day = new Day(dayData.optString("hijri", ""));
            JSONArray entries = dayData.getJSONArray("entries");
            for (int j = 0; j < entries.length(); j++) {
                JSONObject e = entries.getJSONObject(j);
                day.entries.add(
                    new Entry(
                        e.getString("key"),
                        e.getString("name"),
                        e.getString("label"),
                        instant(dayData.getString("date"), e.getString("time"), zone)
                    )
                );
            }
            days.add(day);
        }
    }

    /** The day holding the next prayer: today, or tomorrow once Isha has begun. Null when the schedule ran out. */
    Day currentDay(long now) {
        for (Day day : days) if (nextPrayer(day, now) != null) return day;
        return null;
    }

    static Entry nextPrayer(Day day, long now) {
        for (Entry e : day.entries) if (e.isPrayer && e.at > now) return e;
        return null;
    }

    /** When the picture changes next (sunrise included, it dims). -1 when the schedule ran out. */
    long nextChange(long now) {
        for (Day day : days) for (Entry e : day.entries) if (e.at > now) return e.at;
        return -1;
    }

    /** Whether the sun is down: the app's Auto theme is dark from sunset to sunrise. */
    boolean isNight(long now) {
        boolean night = true; // the schedule starts at Fajr
        for (Day day : days) {
            for (Entry e : day.entries) {
                if (e.at > now) return night;
                if (SUNRISE.equals(e.key)) night = false;
                else if (MAGHRIB.equals(e.key)) night = true;
            }
        }
        return night;
    }

    /** "YYYY-MM-DD" + "HH:MM" wall clock in `zone` to epoch ms. */
    private static long instant(String date, String time, TimeZone zone) {
        String[] d = date.split("-");
        String[] t = time.split(":");
        Calendar c = Calendar.getInstance(zone);
        c.clear();
        c.set(
            Integer.parseInt(d[0]),
            Integer.parseInt(d[1]) - 1,
            Integer.parseInt(d[2]),
            Integer.parseInt(t[0]),
            Integer.parseInt(t[1])
        );
        return c.getTimeInMillis();
    }
}
