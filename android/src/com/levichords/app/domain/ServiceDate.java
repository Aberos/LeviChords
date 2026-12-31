package com.levichords.app.domain;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;

public final class ServiceDate implements Comparable<ServiceDate> {
    private static final Locale BRAZIL = new Locale("pt", "BR");
    private static final String ISO_FORMAT = "yyyy-MM-dd";

    private final Date date;

    private ServiceDate(Date date) {
        this.date = date;
    }

    public static ServiceDate parse(String isoText) {
        try {
            return new ServiceDate(formatter(ISO_FORMAT, Locale.US).parse(isoText));
        } catch (ParseException exception) {
            throw new IllegalArgumentException(isoText, exception);
        }
    }

    public static ServiceDate of(int year, int monthFromZero, int day) {
        return new ServiceDate(new GregorianCalendar(year, monthFromZero, day).getTime());
    }

    public static ServiceDate today() {
        Calendar now = Calendar.getInstance();
        return of(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
    }

    public Calendar calendar() {
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(date);
        return calendar;
    }

    public String iso() {
        return formatter(ISO_FORMAT, Locale.US).format(date);
    }

    public String day() {
        return format("dd");
    }

    public String monthAndYear() {
        return format("MMM/yy").replace(".", "");
    }

    public String weekday() {
        String name = format("EEEE");
        return name.substring(0, 1).toUpperCase(BRAZIL) + name.substring(1);
    }

    public String numeric() {
        return format("dd/MM/yyyy");
    }

    @Override
    public int compareTo(ServiceDate other) {
        return date.compareTo(other.date);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ServiceDate && date.equals(((ServiceDate) other).date);
    }

    @Override
    public int hashCode() {
        return date.hashCode();
    }

    private String format(String pattern) {
        return formatter(pattern, BRAZIL).format(date);
    }

    private static SimpleDateFormat formatter(String pattern, Locale locale) {
        return new SimpleDateFormat(pattern, locale);
    }
}
