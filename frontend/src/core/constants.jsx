// Centralized behavioral constants for the app. Magic strings/numbers that
// affect runtime behavior live here as named constants — timers, slice limits,
// time-math units, deep-link state keys, and the Open-Meteo API
// config. Seed/content data, CSS values, and already-extracted enums
// (nav_config paths, view_modes Symbols, frequency values, WMO weather codes,
// MS_DAY in date_utils) stay where they are.

// --- Timers ---------------------------------------------------------------
export const CLOCK_TICK_MS = 1000;
export const WEATHER_REFETCH_MS = 15 * 60 * 1000; // 15 min — Open-Meteo `current` cadence

// --- Display limits / slices ---------------------------------------------
export const UPCOMING_LIMIT = 3; // dashboard upcoming events shown
export const HOURLY_FORECAST_COUNT = 10; // hourly forecast entries extracted (scrollable strip)
export const RECENT_FILES_LIMIT = 4; // dashboard recently uploaded files shown
export const CHECKLIST_GLANCE_LIMIT = 6; // dashboard checklist glance cap
export const CHECKLIST_AUTO_HIDE_MS = 3000; // grace window to uncheck before a checked item auto-hides
export const CHECKLIST_AUTO_DELETE_MS = 3000; // grace window before an all-checked list auto-deletes
export const MONTH_CELL_MAX_EVENTS = 3; // event chips per month cell before "+N more"
export const MONTH_GRID_CELLS = 42; // 6 weeks × 7 days covers any month
export const DAYS_PER_WEEK = 7;

// --- Time-math units ------------------------------------------------------
export const SECONDS_PER_MINUTE = 60;
export const SECONDS_PER_HOUR = 3600;
export const SECONDS_PER_DAY = 86400;
export const MINUTES_PER_HOUR = 60;
export const HOURS_PER_DAY = 24;
export const MS_PER_MINUTE = 60000;

// --- Date windows / thresholds --------------------------------------------
export const UPCOMING_WINDOW_DAYS = 90; // forward window for expandAll (upcoming)
export const UPCOMING_LIVE_FRACTION = 0.15; // keep a started event "now"-tagged until this fraction of its duration has elapsed
export const TOMORROW_THRESHOLD_DAYS = 2; // < 2 days away → "tomorrow"
export const GREETING_AFTERNOON_HOUR = 12; // hour < 12 → "Good morning"
export const GREETING_EVENING_HOUR = 18; // hour < 18 → "Good afternoon"

// --- Recurrence safety guards --------------------------------------------
export const FAST_FORWARD_MONTH_GUARD = 12000; // max months jumped in fastForward
export const EXPAND_OCCURRENCE_GUARD = 1000; // max occurrences per event in expand

// --- Cross-feature deep-link state keys ----------------------------------
// Set by the dashboard on navigate(); read by the target feature's hook on
// mount, then cleared. See use_dashboard.goToEvent / goToFile.
export const STATE_KEY_EDIT_EVENT_ID = "editEventId";
export const STATE_KEY_EVENT_START = "eventStart";
export const STATE_KEY_PREVIEW_FILE_ID = "previewFileId";

// --- Open-Meteo API config ------------------------------------------------
// Open-Meteo is a third-party API (not the project backend); the URL + field
// lists are its contract, centralized here so the fetch is configurable.
export const OPEN_METEO_FORECAST_URL = "https://api.open-meteo.com/v1/forecast";
export const OPEN_METEO_CURRENT_FIELDS =
  "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day";
export const OPEN_METEO_HOURLY_FIELDS = "temperature_2m,weather_code,is_day";
export const OPEN_METEO_DAILY_FIELDS = "sunrise,sunset";
export const OPEN_METEO_FORECAST_DAYS = 2; // enough hours to cover late-night rollover
// Forward geocoding (place name → coords). Free, no key. Used by the dashboard
// weather picker so the user can set the location manually instead of relying
// on browser geolocation.
export const OPEN_METEO_GEOCODE_SEARCH_URL = "https://geocoding-api.open-meteo.com/v1/search";
// localStorage key for the user's chosen weather location
// ({ name, latitude, longitude, countryCode, admin1 }). Persists across reloads
// so the dashboard re-fetches weather for the same place without re-prompting.
export const WEATHER_LOCATION_STORAGE_KEY = "home_dashboard_weather_location";

// --- AlAdhan API config (prayer times) -------------------------------------
// AlAdhan is a third-party API (not the project backend), free, no key. The
// dashboard fetches today's prayer times for the weather location's coords;
// with no `method` param AlAdhan picks the calculation authority nearest to
// the coordinates. Path date is "DD-MM-YYYY".
export const ALADHAN_TIMINGS_URL = "https://api.aladhan.com/v1/timings";
// Timings shown on the dashboard, in day order. Sunrise isn't a prayer but
// marks the end of Fajr, so it's shown (muted) and never the "next" prayer.
export const PRAYER_KEYS = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"];
// Same calculation for a range of days: "<url>/<from>/to/<to>", both "DD-MM-YYYY".
export const ALADHAN_CALENDAR_URL = "https://api.aladhan.com/v1/calendar/from";
// Days handed to the Android widget — how long it stays right without the app being opened.
export const PRAYER_WIDGET_DAYS = 60;

// --- Theme ----------------------------------------------------------------
// The UI offers three modes: Light, Dark, Auto. Auto resolves light/dark from
// the dashboard's fetched sunrise/sunset (cached in localStorage so it applies
// app-wide, not just on the dashboard), falling back to prefers-color-scheme
// until weather data exists. The resolved theme is stamped on <html> as
// data-theme="light"|"dark" by core/theme.js before first render (no FOUC).
export const THEME_MODE_STORAGE_KEY = "home_dashboard_theme_mode";
export const THEME_SUN_STORAGE_KEY = "home_dashboard_theme_sun";
export const CHECKLIST_HIDDEN_ITEMS_STORAGE_KEY = "home_dashboard_checklist_hidden_items";
export const THEME_RESOLVE_INTERVAL_MS = 60 * 1000; // auto re-resolve cadence
export const THEME_MODES = ["light", "dark", "auto"]; // cycle order

// --- Backend API config ----------------------------------------------------
// URLs are origin-relative so they work from any host that serves the frontend
// (desktop localhost OR a phone on the LAN hitting the dev server). In dev the
// Vite proxy forwards /api + /ws to the Go backend on :8080; in prod the same
// paths are served by the reverse proxy. Override per-environment with Vite
// env vars (VITE_API_BASE / VITE_WS_URL) when the backend lives elsewhere.
export const API_BASE = import.meta.env?.VITE_API_BASE ?? "";
export const WS_URL =
  import.meta.env?.VITE_WS_URL ??
  `${window.location.protocol === "https:" ? "wss" : "ws"}://${window.location.host}/ws`;
export const API_ENDPOINTS = {
  persons: "/api/persons",
  events: "/api/events",
  checklists: "/api/checklists",
  folders: "/api/folders",
  files: "/api/files",
};