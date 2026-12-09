package organizer.model;

import organizer.OrganizerException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Something in the library that can be played: a song, podcast or audiobook.
 * All times are whole seconds.
 */
public abstract class Media {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private int id;              // 0 until the organizer assigns one
    private String title;
    private String creator;
    private int duration;
    private long lastStartedAt;  // epoch seconds, 0 = never played

    protected Media(String title, String creator, int duration) {
        this.title = requireText(title, "Title");
        this.creator = requireText(creator, "Creator");
        if (duration <= 0) {
            throw new OrganizerException("Duration must be greater than 0");
        }
        this.duration = duration;
    }

    // ---- playback behaviour (polymorphic) ----

    /** Where playback begins, in seconds from the start of the item. */
    public abstract int getStartPosition();

    /** Called when playback of this item stops after {@code elapsedSec} seconds. */
    public abstract void recordListening(int elapsedSec);

    // ---- getters / setters ----

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getCreator() { return creator; }
    public int getDuration() { return duration; }
    public long getLastStartedAt() { return lastStartedAt; }

    /** Called once by the organizer when the item is added to the library. */
    public void assignId(int id) {
        if (this.id != 0) {
            throw new IllegalStateException("Media already has id " + this.id);
        }
        this.id = id;
    }

    /** Records the moment this item started playing (epoch seconds). */
    public void markStarted(long epochSeconds) {
        this.lastStartedAt = epochSeconds;
    }

    // ---- search ----

    /** Case-insensitive substring match on "title" or "creator". */
    public boolean matches(String field, String query) {
        String text = checkSearchField(field).equals("title") ? title : creator;
        return text.toLowerCase().contains(query.toLowerCase());
    }

    /**
     * Returns the field in lower case, or throws if it isn't "title" or "creator".
     * Searches call this first so a bad field is reported even when there is nothing to search.
     */
    public static String checkSearchField(String field) {
        String f = field.toLowerCase();
        if (!f.equals("title") && !f.equals("creator")) {
            throw new OrganizerException("Unknown search field '" + field + "' (use title or creator)");
        }
        return f;
    }

    // ---- display ----

    /** e.g. {@code #3 [Podcast] Hello World — Some Host (52:00) | episode 12, at 14:03 | last played: never} */
    @Override
    public String toString() {
        String lastPlayed = lastStartedAt == 0
                ? "never"
                : DATE_FORMAT.format(Instant.ofEpochSecond(lastStartedAt));
        return String.format("#%d [%s] %s — %s (%s) | %s | last played: %s",
                id, getClass().getSimpleName(), title, creator,
                formatTime(duration), details(), lastPlayed);
    }

    /** Type-specific part of {@link #toString()}, e.g. album and genre for a song. */
    protected abstract String details();

    // ---- helpers ----

    /** Parses "h:mm:ss", "mm:ss" or plain seconds into seconds. */
    public static int parseTime(String text) {
        String[] parts = text.trim().split(":", -1);
        if (parts.length > 3) {
            throw invalidTime(text);
        }
        int total = 0;
        for (int i = 0; i < parts.length; i++) {
            int value;
            try {
                value = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                throw invalidTime(text);
            }
            // every part after the first (minutes/seconds) must be 0-59
            if (value < 0 || (i > 0 && value > 59)) {
                throw invalidTime(text);
            }
            total = total * 60 + value;
        }
        return total;
    }

    private static OrganizerException invalidTime(String text) {
        return new OrganizerException(
                "Invalid time '" + text + "' (use h:mm:ss, mm:ss or seconds)");
    }

    /** Formats seconds as "m:ss", or "h:mm:ss" when an hour or longer. */
    public static String formatTime(int seconds) {
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s)
                     : String.format("%d:%02d", m, s);
    }

    /** Trims {@code value} and rejects null/blank, naming the field in the error. */
    static String requireText(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new OrganizerException(what + " cannot be empty");
        }
        return value.trim();
    }
}
