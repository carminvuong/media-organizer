package organizer;

import organizer.model.Media;
import organizer.model.Playlist;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds the library (every media item, by id), the playlists (by name) and the player.
 * All changes that involve more than one of these, like deleting an item, go through here.
 */
public class MediaOrganizer {
    private final Map<Integer, Media> media = new LinkedHashMap<>();
    private final Map<String, Playlist> playlists = new LinkedHashMap<>();  // key = lower-case name
    private final Player player = new Player();
    private int nextId;

    /** @param nextId the id the next added item will get (1 for a new library) */
    public MediaOrganizer(int nextId) {
        this.nextId = Math.max(1, nextId);
    }

    public Player getPlayer() { return player; }

    public int getNextId() { return nextId; }

    // ===================== library =====================

    /** Adds a new item, giving it the next id. Rejects same type + title + creator (any case). */
    public Media addMedia(Media item) {
        for (Media existing : media.values()) {
            if (existing.getClass() == item.getClass()
                    && existing.getTitle().equalsIgnoreCase(item.getTitle())
                    && existing.getCreator().equalsIgnoreCase(item.getCreator())) {
                throw new OrganizerException("Already in the library: " + existing);
            }
        }
        item.assignId(nextId++);
        media.put(item.getId(), item);
        return item;
    }

    /** Puts back an item loaded from the save file, keeping its saved id. */
    public void restoreMedia(Media item) {
        int id = item.getId();
        if (id <= 0 || media.containsKey(id)) {
            throw new OrganizerException("Saved data has a missing or repeated id: " + id);
        }
        media.put(id, item);
        nextId = Math.max(nextId, id + 1);
    }

    public Media getMedia(int id) {
        Media item = media.get(id);
        if (item == null) {
            throw new OrganizerException("No media with id " + id);
        }
        return item;
    }

    /** Removes an item from the library and from every playlist, stopping it first if it is playing. */
    public Media removeMedia(int id) {
        Media item = getMedia(id);
        player.stopIfPlaying(item);
        for (Playlist p : playlists.values()) {
            p.removeAll(item);
        }
        media.remove(id);
        return item;
    }

    public List<Media> listMedia() {
        return new ArrayList<>(media.values());
    }

    /** Items whose "title" or "creator" contains the query (case-insensitive). */
    public List<Media> search(String field, String query) {
        Media.checkSearchField(field);
        List<Media> result = new ArrayList<>();
        for (Media item : media.values()) {
            if (item.matches(field, query)) {
                result.add(item);
            }
        }
        return result;
    }

    // ===================== playlists =====================

    public Playlist createPlaylist(String name) {
        Playlist playlist = new Playlist(name);   // validates the name
        String key = key(playlist.getName());
        if (playlists.containsKey(key)) {
            throw new OrganizerException("Playlist '" + playlist.getName() + "' already exists");
        }
        playlists.put(key, playlist);
        return playlist;
    }

    public Playlist getPlaylist(String name) {
        Playlist playlist = playlists.get(key(name));
        if (playlist == null) {
            throw new OrganizerException("No playlist named '" + name + "'");
        }
        return playlist;
    }

    public void renamePlaylist(String oldName, String newName) {
        Playlist playlist = getPlaylist(oldName);
        String oldKey = key(playlist.getName());
        String newKey = key(newName);
        // changing only the capitalisation of its own name is allowed
        if (!newKey.equals(oldKey) && playlists.containsKey(newKey)) {
            throw new OrganizerException("Playlist '" + newName.trim() + "' already exists");
        }
        playlist.rename(newName);                 // validates before the map changes
        playlists.remove(oldKey);
        playlists.put(newKey, playlist);
    }

    public Playlist deletePlaylist(String name) {
        Playlist playlist = getPlaylist(name);
        playlists.remove(key(playlist.getName()));
        return playlist;
    }

    public List<Playlist> listPlaylists() {
        return new ArrayList<>(playlists.values());
    }

    /** Adds the library item with this id to the end of the playlist. */
    public Media addToPlaylist(String playlistName, int id) {
        Playlist playlist = getPlaylist(playlistName);
        Media item = getMedia(id);
        playlist.add(item);
        return item;
    }

    /** Removes the item at a 1-based position; the item stays in the library. */
    public Media removeFromPlaylist(String playlistName, int position) {
        return getPlaylist(playlistName).removeAt(position);
    }

    private static String key(String name) {
        return name == null ? "" : name.trim().toLowerCase();
    }
}
