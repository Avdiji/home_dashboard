// Feeds the Android prayer times widget (plugins/prayer-widget, a local
// Capacitor plugin). The dashboard is the widget's only source: it sends the
// next PRAYER_WIDGET_DAYS days for the picked location, already named and
// formatted like the dashboard card, plus the color mode (core/theme.js). The
// widget stores and draws them and never fetches anything itself. No-op outside the Android app (browser, kiosk).
import { Capacitor, registerPlugin } from "@capacitor/core";
import i18n from "./i18n";
import { ALADHAN_CALENDAR_URL, PRAYER_KEYS, PRAYER_WIDGET_DAYS } from "./constants";
import { getMode, subscribe } from "./theme";
import { PrayerTimesDTO } from "./dto/prayer_times.dto";
import { addDay, formatWallClockTime } from "./utils/date_utils";

const PrayerWidget = registerPlugin("PrayerWidget");

const isAndroidApp = () => Capacitor.getPlatform() === "android";

// The widget wears the app's color mode. The theme module also notifies on every
// weather refresh, so only real changes are passed on.
let sentMode = null;
const sendTheme = (mode) => {
  if (mode === sentMode) return;
  sentMode = mode;
  PrayerWidget.setTheme({ mode }).catch((e) => console.error("Prayer widget theme failed", e));
};
if (isAndroidApp()) {
  sendTheme(getMode());
  subscribe(sendTheme);
}

const apiDate = (isoDay) => isoDay.split("-").reverse().join("-");

const lastDay = (isoDay) => {
  const [y, m, d] = isoDay.split("-").map(Number);
  const end = addDay(new Date(y, m - 1, d), PRAYER_WIDGET_DAYS - 1);
  const pad = (n) => String(n).padStart(2, "0");
  return `${pad(end.getDate())}-${pad(end.getMonth() + 1)}-${end.getFullYear()}`;
};

const toWidgetDay = ({ date, timings, hijri }) => ({
  date,
  hijri: hijri ? i18n.t("dashboard.hijriDate", hijri) : "",
  entries: PRAYER_KEYS.filter((key) => timings[key]).map((key) => ({
    key,
    name: i18n.t(key === "Sunrise" ? "dashboard.prayerSunriseShort" : `dashboard.prayer${key}`),
    time: timings[key], // "HH:MM", the location's wall clock
    label: formatWallClockTime(`${date}T${timings[key]}`),
  })),
});

// Overlapping calls (quick location changes): only the newest may write.
let latestCall = 0;

// `today` is the location-local day, "YYYY-MM-DD".
export async function syncPrayerWidget(location, today) {
  if (!isAndroidApp()) return;
  const call = ++latestCall;
  if (!location) {
    await PrayerWidget.clear();
    return;
  }
  const url =
    `${ALADHAN_CALENDAR_URL}/${apiDate(today)}/to/${lastDay(today)}?latitude=${location.latitude}` +
    `&longitude=${location.longitude}` +
    (location.timezone ? `&timezonestring=${encodeURIComponent(location.timezone)}` : "");
  const res = await fetch(url).then((r) => r.json());
  if (call !== latestCall) return;
  if (!Array.isArray(res?.data)) throw new Error("unexpected AlAdhan calendar response");
  await PrayerWidget.update({
    place: location.name,
    timezone: location.timezone ?? "",
    days: res.data.map((d) =>
      toWidgetDay(new PrayerTimesDTO({ ...d, day: apiDate(d.date.gregorian.date) }).toModel()),
    ),
  });
}
