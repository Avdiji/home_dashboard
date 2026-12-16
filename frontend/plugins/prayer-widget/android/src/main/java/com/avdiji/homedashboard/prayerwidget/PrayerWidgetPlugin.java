package com.avdiji.homedashboard.prayerwidget;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Bridge from the dashboard (src/core/prayer_widget.js) to the home screen widget. */
@CapacitorPlugin(name = "PrayerWidget")
public class PrayerWidgetPlugin extends Plugin {

    /** Replaces the stored schedule with the one the dashboard sent. */
    @PluginMethod
    public void update(PluginCall call) {
        PrayerWidgetProvider.save(getContext(), call.getData().toString());
        call.resolve();
    }

    /** Follows the app's color mode: "light", "dark" or "auto". */
    @PluginMethod
    public void setTheme(PluginCall call) {
        PrayerWidgetProvider.saveTheme(getContext(), call.getString("mode", "auto"));
        call.resolve();
    }

    /** Empties the widget (the dashboard has no location). */
    @PluginMethod
    public void clear(PluginCall call) {
        PrayerWidgetProvider.save(getContext(), null);
        call.resolve();
    }
}
