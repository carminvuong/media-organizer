package organizer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.opencsv.CSVParser;
import organizer.model.Audiobook;
import organizer.model.Media;
import organizer.model.Playlist;
import organizer.model.Podcast;
import organizer.model.Song;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Storage {
    private static final Gson GSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT).setPrettyPrinting().create();
    private static final String HEADER = "type,title,creator,duration,album,genre,episode,chapters";

    private Storage() {}

    // Store each item once. Playlists keep only the ordered IDs, including duplicates.
    private record SavedPlaylist(String name, List<Integer> itemIds) {}
    private record Data(int nextId, List<Song> songs, List<Podcast> podcasts,
                        List<Audiobook> audiobooks, List<SavedPlaylist> playlists) {}

    public static void save(MediaOrganizer organizer, Path file) {
        List<Song> songs = new ArrayList<>();
        List<Podcast> podcasts = new ArrayList<>();
        List<Audiobook> books = new ArrayList<>();
        for (Media item : organizer.listMedia()) {
            if (item instanceof Song song) {
                songs.add(song);
            } else if (item instanceof Podcast podcast) {
                podcasts.add(podcast);
            } else if (item instanceof Audiobook book) {
                books.add(book);
            } else {
                throw new OrganizerException("Unsupported media type: " + item.getClass().getName());
            }
        }
        List<SavedPlaylist> playlists = new ArrayList<>();
        for (Playlist playlist : organizer.listPlaylists()) {
            List<Integer> ids = playlist.getItems().stream().map(Media::getId).toList();
            playlists.add(new SavedPlaylist(playlist.getName(), ids));
        }
        Data data = new Data(organizer.getNextId(), songs, podcasts, books, playlists);

        // Finish writing before replacing the previous save.
        try {
            Path directory = file.toAbsolutePath().getParent();
            Files.createDirectories(directory);
            Path temp = Files.createTempFile(directory, "library-", ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(data));
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException | RuntimeException e) {
            throw new OrganizerException("Cannot save " + file + ": " + e.getMessage());
        }
    }

    public static MediaOrganizer load(Path file) {
        if (Files.notExists(file)) {
            return new MediaOrganizer(1);
        }
        try {
            Data data = GSON.fromJson(Files.readString(file), Data.class);
            if (data == null || data.nextId() < 1 || data.songs() == null
                    || data.podcasts() == null || data.audiobooks() == null || data.playlists() == null) {
                throw new OrganizerException("Incomplete library data");
            }

            MediaOrganizer organizer = new MediaOrganizer(data.nextId());
            List<Media> items = new ArrayList<>(data.songs());
            items.addAll(data.podcasts());
            items.addAll(data.audiobooks());
            items.sort(Comparator.comparingInt(Media::getId));
            Map<Integer, Media> byId = new HashMap<>();
            for (Media item : items) {
                validate(item);
                organizer.restoreMedia(item);
                byId.put(item.getId(), item);
            }
            for (SavedPlaylist saved : data.playlists()) {
                Playlist playlist = organizer.createPlaylist(saved.name());
                for (int id : saved.itemIds()) {
                    Media item = byId.get(id);
                    if (item != null) {
                        playlist.add(item);
                    }
                }
            }
            return organizer;
        } catch (IOException | RuntimeException e) {
            throw new OrganizerException("Cannot load " + file + ": " + e.getMessage());
        }
    }

    // Gson can populate private fields without calling the model constructors.
    private static void validate(Media item) {
        if (item.getTitle() == null || item.getTitle().isBlank()
                || item.getCreator() == null || item.getCreator().isBlank()
                || item.getDuration() <= 0 || item.getStartPosition() < 0
                || item.getStartPosition() >= item.getDuration()
                || item.getLastStartedAt() < 0 || item.getId() == Integer.MAX_VALUE
                || (item instanceof Song s && (s.getAlbum() == null || s.getGenre() == null))
                || (item instanceof Podcast p && p.getEpisodeNumber() < 1)
                || (item instanceof Audiobook b && b.getChapterCount() < 1)) {
            throw new OrganizerException("Invalid saved media #" + item.getId());
        }
        Instant.ofEpochSecond(item.getLastStartedAt()).atZone(ZoneId.systemDefault());
    }

    public static String importCsv(Path file, MediaOrganizer organizer) {
        CSVParser parser = new CSVParser();
        int imported = 0;
        List<String> errors = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String header = reader.readLine();
            if (header != null && header.startsWith("\uFEFF")) {
                header = header.substring(1);
            }
            if (header == null || !Arrays.equals(parser.parseLine(header), HEADER.split(","))) {
                throw new OrganizerException("Expected CSV header: " + HEADER);
            }
            // Parse one line at a time so an unclosed quote cannot swallow later rows.
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    organizer.addMedia(parseRow(parser.parseLine(line)));
                    imported++;
                } catch (IOException | OrganizerException e) {
                    errors.add("Line " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new OrganizerException("Cannot read " + file + " (" + imported + " imported): " + e.getMessage());
        }
        String summary = "Imported " + imported + ", skipped " + errors.size();
        return errors.isEmpty() ? summary : summary + "\n" + String.join("\n", errors);
    }

    private static Media parseRow(String[] fields) {
        if (fields.length != 8) {
            throw new OrganizerException("Expected 8 columns, found " + fields.length);
        }
        int duration = Media.parseTime(fields[3]);
        return switch (fields[0].trim().toLowerCase(Locale.ROOT)) {
            case "song" -> new Song(fields[1], fields[2], duration, fields[4], fields[5]);
            case "podcast" -> new Podcast(fields[1], fields[2], duration, number(fields[6], "episode"));
            case "audiobook" -> new Audiobook(fields[1], fields[2], duration, number(fields[7], "chapters"));
            default -> throw new OrganizerException("Unknown media type '" + fields[0] + "'");
        };
    }

    private static int number(String value, String field) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new OrganizerException("Invalid " + field + " '" + value + "'");
        }
    }
}
