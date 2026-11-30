package interface_adapter.shared;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatting shared by presenters, so prices and dates look the same everywhere.
 *
 * @author Tony Lin
 */
public final class DisplayFormat {
    private static final int MINUTES_PER_HOUR = 60;
    private static final int HOURS_PER_DAY = 24;
    private static final int DAYS_PER_WEEK = 7;

    private DisplayFormat() {
    }

    /**
     * Formats a price, dropping ".00" for whole dollars.
     *
     * @param price the price
     * @return text such as "$25" or "$12.50", or "Free"
     */
    public static String price(double price) {
        final String result;
        if (price == 0) {
            result = "Free";
        }
        else if (price == Math.rint(price)) {
            result = String.format(Locale.CANADA, "$%,.0f", price);
        }
        else {
            result = String.format(Locale.CANADA, "$%,.2f", price);
        }
        return result;
    }

    /**
     * Joins the non-blank parts with a middle dot.
     *
     * @param parts the parts
     * @return the joined text
     */
    public static String joinDetails(String... parts) {
        final StringBuilder text = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                if (text.length() > 0) {
                    text.append("  \u00b7  ");
                }
                text.append(part.trim());
            }
        }
        return text.toString();
    }

    /**
     * Describes how long ago something happened.
     *
     * @param time the time
     * @param now the current time
     * @return text such as "2 hours ago" or "Mar 4"
     */
    public static String timeAgo(LocalDateTime time, LocalDateTime now) {
        if (time == null) {
            return "";
        }
        final long minutes = Math.max(0, Duration.between(time, now).toMinutes());
        final String result;
        if (minutes < 1) {
            result = "Just now";
        }
        else if (minutes < MINUTES_PER_HOUR) {
            result = plural(minutes, "minute") + " ago";
        }
        else if (minutes < MINUTES_PER_HOUR * HOURS_PER_DAY) {
            result = plural(minutes / MINUTES_PER_HOUR, "hour") + " ago";
        }
        else if (minutes < MINUTES_PER_HOUR * HOURS_PER_DAY * DAYS_PER_WEEK) {
            result = plural(minutes / (MINUTES_PER_HOUR * HOURS_PER_DAY), "day") + " ago";
        }
        else {
            result = time.format(DateTimeFormatter.ofPattern("MMM d", Locale.CANADA));
        }
        return result;
    }

    private static String plural(long count, String unit) {
        if (count == 1) {
            return "1 " + unit;
        }
        return count + " " + unit + "s";
    }

    /**
     * Formats when a chat message was sent: the time today, or the date and time otherwise.
     *
     * @param time when it was sent
     * @param now the current time
     * @return text such as "2:05 PM" or "Nov 28, 2:05 PM"
     */
    public static String messageTime(LocalDateTime time, LocalDateTime now) {
        if (time == null) {
            return "";
        }
        if (time.toLocalDate().equals(now.toLocalDate())) {
            return time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.CANADA));
        }
        return time.format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.CANADA));
    }
}
