package com.example.nutriplan.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Dates are saved as text "yyyy-MM-dd" (example: "2026-12-01").
 * This format is also the id of the Firestore documents, and it sorts well.
 */
public class DateUtils {

    private static final String PATTERN = "yyyy-MM-dd";

    public static String today() {
        return format(new Date());
    }

    public static String format(Date date) {
        return new SimpleDateFormat(PATTERN, Locale.US).format(date);
    }

    /** addDays("2026-12-01", -1) = "2026-11-30" */
    public static String addDays(String date, int days) {
        Calendar calendar = Calendar.getInstance();
        try {
            Date parsed = new SimpleDateFormat(PATTERN, Locale.US).parse(date);
            if (parsed != null) {
                calendar.setTime(parsed);
            }
        } catch (ParseException e) {
            // keep today
        }
        calendar.add(Calendar.DAY_OF_YEAR, days);
        return format(calendar.getTime());
    }

    /** "2026-12-01" -> "12-01" (short label for the chart). */
    public static String shortLabel(String date) {
        return date != null && date.length() == 10 ? date.substring(5) : date;
    }
}
