package net.sevenstars.middleearth.common.weather;

// The Shire Reckoning (Appendix D): twelve months of 30 days, 2 Yule opening the year and 1 Yule closing it, three Lithe
// days at midsummer with Mid-year's Day between them, and Overlithe after it in leap years (every fourth year, save the
// last of a century). Mid-year's Day and Overlithe have no weekday, so every year begins on a Sterday.
// T.A. = S.R. + 1600. One Minecraft day is one day; the world starts on 1 Astron, S.R. 1392 (T.A. 2992), while Balin
// still holds Moria and Saruman works in secret beneath a still-green Isengard.
public final class ShireCalendar {
    public static final int START_YEAR = 1392;
    /** day of the year (0-based) the world begins on: 2 Yule + Afteryule, Solmath, Rethe -> 1 Astron */
    public static final int START_DAY = 1 + 90;
    public static final String[] MONTHS = {"Afteryule", "Solmath", "Rethe", "Astron", "Thrimidge", "Forelithe",
            "Afterlithe", "Wedmath", "Halimath", "Winterfilth", "Blotmath", "Foreyule"};
    public static final String[] WEEKDAYS = {"Sterday", "Sunday", "Monday", "Trewsday", "Hevensday", "Mersday", "Highday"};

    /** a date: month 1..12 and day 1..30, or month 0 with a named day (2 Yule, 1 Lithe, Mid-year's Day, Overlithe, 2 Lithe, 1 Yule) */
    public record Date(int year, int dayOfYear, int month, int day, String special, String weekday) {
        public String text() {
            String d = month > 0 ? day + " " + MONTHS[month - 1] : special;
            return (weekday != null ? weekday + ", " : "") + d + ", S.R. " + year;
        }
    }

    private ShireCalendar() {}

    public static boolean leap(int year) {
        return year % 4 == 0 && year % 100 != 0;
    }

    public static int length(int year) {
        return leap(year) ? 366 : 365;
    }

    /** the date on world day n (n = world time / 24000) */
    public static Date date(long n) {
        int year = START_YEAR;
        long d = n + START_DAY;
        while (d >= length(year)) d -= length(year++);
        return of(year, (int) d);
    }

    /** how far through its year world day n is, 0..1 from 2 Yule */
    public static float yearShare(long n) {
        Date dt = date(n);
        return (dt.dayOfYear + 0.5f) / length(dt.year);
    }

    static Date of(int year, int doy) {
        boolean leap = leap(year);
        int d = doy;
        if (d == 0) return new Date(year, doy, 0, 0, "2 Yule", WEEKDAYS[0]);
        d -= 1;
        if (d < 180) return new Date(year, doy, d / 30 + 1, d % 30 + 1, null, weekday(doy));
        d -= 180;
        String[] lithe = leap ? new String[]{"1 Lithe", "Mid-year's Day", "Overlithe", "2 Lithe"} : new String[]{"1 Lithe", "Mid-year's Day", "2 Lithe"};
        if (d < lithe.length) {
            boolean none = lithe[d].equals("Mid-year's Day") || lithe[d].equals("Overlithe");
            return new Date(year, doy, 0, 0, lithe[d], none ? null : weekday(doy - (d >= 2 ? (leap ? 2 : 1) : 0)));
        }
        d -= lithe.length;
        int blank = leap ? 2 : 1;
        if (d < 180) return new Date(year, doy, d / 30 + 7, d % 30 + 1, null, weekday(doy - blank));
        return new Date(year, doy, 0, 0, "1 Yule", weekday(doy - blank));
    }

    // weekdays count from 2 Yule, a Sterday, skipping the days that have none
    private static String weekday(int countedDay) {
        return WEEKDAYS[Math.floorMod(countedDay, 7)];
    }
}
