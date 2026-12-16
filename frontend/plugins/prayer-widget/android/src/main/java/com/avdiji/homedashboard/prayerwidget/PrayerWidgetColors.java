package com.avdiji.homedashboard.prayerwidget;

import android.content.Context;

/** The app's light or dark tokens, as the widget uses them. */
class PrayerWidgetColors {

    final int panel;
    final int tile;
    final int nextTile;
    final int ink;
    final int muted;
    final int accent;
    final int onAccent;

    PrayerWidgetColors(Context context, boolean dark) {
        panel = dark ? R.drawable.prayer_widget_dark_panel : R.drawable.prayer_widget_light_panel;
        tile = dark ? R.drawable.prayer_widget_dark_tile : R.drawable.prayer_widget_light_tile;
        nextTile = dark ? R.drawable.prayer_widget_dark_accent : R.drawable.prayer_widget_light_accent;
        ink = context.getColor(dark ? R.color.prayer_widget_dark_ink : R.color.prayer_widget_light_ink);
        muted = context.getColor(dark ? R.color.prayer_widget_dark_muted : R.color.prayer_widget_light_muted);
        accent = context.getColor(dark ? R.color.prayer_widget_dark_accent : R.color.prayer_widget_light_accent);
        onAccent = context.getColor(dark ? R.color.prayer_widget_dark_on_accent : R.color.prayer_widget_light_on_accent);
    }
}
