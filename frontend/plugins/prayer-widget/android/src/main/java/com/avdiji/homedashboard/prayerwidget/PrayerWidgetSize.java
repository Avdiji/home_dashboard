package com.avdiji.homedashboard.prayerwidget;

/**
 * Picks what a widget of a given size (dp) shows. Cells differ by phone and launcher, so this goes
 * by the real size, not by a cell count. Larger system text counts as less room.
 */
class PrayerWidgetSize {

    /** MICRO: 1 column, or very low. SMALL: 2-3 columns. WIDE: 4 columns and more. */
    enum Frame { MICRO, SMALL, WIDE }

    /** How the day's times are laid out beside the next prayer. */
    enum Times { NONE, ROW, TWO_ROWS, LIST, STACK }

    private static final int SMALL_MIN_WIDTH = 120;
    private static final int WIDE_MIN_WIDTH = 265;

    final Frame frame;
    final Times times;
    final boolean showCountdown;
    final boolean showMeta;
    final boolean largeTimes;

    PrayerWidgetSize(float width, float height, float fontScale) {
        float w = width / Math.max(1f, fontScale);
        float h = height / Math.max(1f, fontScale);
        if (w >= WIDE_MIN_WIDTH) {
            frame = Frame.WIDE;
            times = h >= 300 ? Times.LIST : h >= 220 ? Times.TWO_ROWS : h >= 95 ? Times.ROW : Times.NONE;
            showCountdown = true;
            // The place and Hijri line needs room of its own, over the tiles or without them.
            showMeta = h >= 130 || (times == Times.NONE && h >= 70);
        } else if (w >= SMALL_MIN_WIDTH && h >= 85) {
            frame = Frame.SMALL;
            times = h >= 210 ? Times.LIST : Times.NONE;
            showCountdown = true;
            showMeta = false;
        } else {
            frame = Frame.MICRO;
            times = w < SMALL_MIN_WIDTH && h >= 260 ? Times.STACK : Times.NONE;
            showCountdown = h >= 55;
            showMeta = false;
        }
        largeTimes = times == Times.TWO_ROWS || (times == Times.LIST && h >= 290);
    }
}
