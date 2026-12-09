package organizer.model;

import organizer.OrganizerException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * An ordered list of library items. Holds the same Media objects as the library,
 * and the same item may appear more than once.
 */
public class Playlist {
    private String name;
    private final List<Media> items = new ArrayList<>();

    public Playlist(String name) {
        this.name = Media.requireText(name, "Playlist name");
    }

    public String getName() { return name; }

    /** Read-only view of the items, in order. */
    public List<Media> getItems() {
        return Collections.unmodifiableList(items);
    }

    public int size() { return items.size(); }

    public boolean isEmpty() { return items.isEmpty(); }

    public void rename(String newName) {
        this.name = Media.requireText(newName, "Playlist name");
    }

    public void add(Media media) {
        if (media == null) {
            throw new IllegalArgumentException("media is null");
        }
        items.add(media);
    }

    /** Removes and returns the item at a 1-based position. */
    public Media removeAt(int position) {
        if (position < 1 || position > items.size()) {
            throw new OrganizerException("Position " + position + " is out of range (playlist '"
                    + name + "' has " + items.size() + " items)");
        }
        return items.remove(position - 1);
    }

    /** Removes every occurrence of this exact item (used when it is deleted from the library). */
    public void removeAll(Media media) {
        items.removeIf(m -> m == media);
    }

    /** Total length in seconds. */
    public int getTotalDuration() {
        int total = 0;
        for (Media m : items) {
            total += m.getDuration();
        }
        return total;
    }

    /** Permanently reorders the items by "title", "creator" or "duration"; ties are broken by title. */
    public void sort(String by) {
        Comparator<Media> byTitle = Comparator.comparing(Media::getTitle, String.CASE_INSENSITIVE_ORDER);
        Comparator<Media> comparator = switch (by.toLowerCase()) {
            case "title" -> byTitle;
            case "creator" -> Comparator.comparing(Media::getCreator, String.CASE_INSENSITIVE_ORDER)
                                        .thenComparing(byTitle);
            case "duration" -> Comparator.comparingInt(Media::getDuration).thenComparing(byTitle);
            default -> throw new OrganizerException(
                    "Unknown sort key '" + by + "' (use title, creator or duration)");
        };
        items.sort(comparator);   // List.sort is stable
    }

    /** Items whose "title" or "creator" contains the query (case-insensitive). */
    public List<Media> search(String field, String query) {
        Media.checkSearchField(field);
        List<Media> result = new ArrayList<>();
        for (Media m : items) {
            if (m.matches(field, query)) {
                result.add(m);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return name + " (" + items.size() + " items, " + Media.formatTime(getTotalDuration()) + ")";
    }
}
