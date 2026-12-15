package organizer;

import organizer.model.Audiobook;
import organizer.model.Media;
import organizer.model.Playlist;
import organizer.model.Podcast;
import organizer.model.Song;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class App {
    private static final Pattern TOKEN = Pattern.compile("\"([^\"]*)\"|[^\\s\"]+|\"");
    private final MediaOrganizer organizer;
    private final Map<String, Command> commands = new LinkedHashMap<>();
    private boolean running = true;

    private interface Action {
        void run(List<String> args);
    }

    private record Command(String usage, int minArgs, int maxArgs, Action action) {}

    public static void main(String[] args) {
        Path file = Path.of("data", "data.json");
        try {
            MediaOrganizer organizer = Storage.load(file);
            new App(organizer).run();
            if (organizer.getPlayer().isPlaying()) {
                organizer.getPlayer().stop();
            }
            Storage.save(organizer, file);
        } catch (OrganizerException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private App(MediaOrganizer organizer) {
        this.organizer = organizer;
        register("help", 0, 0, args -> {
            System.out.println("Available commands (use double quotes around names with spaces):");
            for (Command command : commands.values()) {
                System.out.println("  " + command.usage());
            }
        });
        register("exit", 0, 0, args -> running = false);
        registerLibraryCommands();
        registerPlaylistCommands();
        registerPlaybackCommands();
    }

    private void registerLibraryCommands() {
        register("add-song <title> <artist> <duration> [album] [genre]", 3, 5, args -> {
            String album = args.size() >= 4 ? args.get(3) : "";
            String genre = args.size() == 5 ? args.get(4) : "";
            addMedia(new Song(args.get(0), args.get(1), Media.parseTime(args.get(2)), album, genre));
        });
        register("add-podcast <title> <host> <duration> <episode>", 4, 4, args ->
                addMedia(new Podcast(args.get(0), args.get(1), Media.parseTime(args.get(2)),
                        parseNumber(args.get(3), "episode number"))));
        register("add-audiobook <title> <author> <duration> <chapters>", 4, 4, args ->
                addMedia(new Audiobook(args.get(0), args.get(1), Media.parseTime(args.get(2)),
                        parseNumber(args.get(3), "chapter count"))));
        register("remove <id>", 1, 1, args -> {
            int id = parseNumber(args.get(0), "id");
            boolean wasPlaying = organizer.getPlayer().isPlaying();
            System.out.println("Removed " + organizer.removeMedia(id));
            if (wasPlaying && !organizer.getPlayer().isPlaying()) {
                System.out.println("Playback stopped (the removed item was playing).");
            }
        });
        register("import <file.csv>", 1, 1, args -> {
            try {
                System.out.println(Storage.importCsv(Path.of(args.get(0)), organizer));
            } catch (InvalidPathException e) {
                throw new OrganizerException("Invalid file path: " + args.get(0));
            }
        });
        register("list", 0, 0, args -> printMedia(organizer.listMedia()));
        register("search title|creator <query>", 2, 2, args ->
                printMedia(organizer.search(args.get(0), args.get(1))));
    }

    private void registerPlaylistCommands() {
        register("create-playlist <name>", 1, 1, args ->
                System.out.println("Created " + organizer.createPlaylist(args.get(0))));
        register("rename-playlist <old> <new>", 2, 2, args -> {
            organizer.renamePlaylist(args.get(0), args.get(1));
            System.out.println("Renamed playlist to " + args.get(1));
        });
        register("delete-playlist <name>", 1, 1, args ->
                System.out.println("Deleted " + organizer.deletePlaylist(args.get(0))));
        register("playlists", 0, 0, args -> {
            List<Playlist> playlists = organizer.listPlaylists();
            if (playlists.isEmpty()) {
                System.out.println("No playlists found.");
            }
            playlists.forEach(System.out::println);
        });
        register("view <name>", 1, 1, args -> {
            Playlist playlist = organizer.getPlaylist(args.get(0));
            System.out.println(playlist);
            int position = 1;
            for (Media item : playlist.getItems()) {
                System.out.println(position++ + ". " + item);
            }
        });
        register("add-to <playlist> <id>", 2, 2, args -> {
            int id = parseNumber(args.get(1), "id");
            Media item = organizer.addToPlaylist(args.get(0), id);
            System.out.println("Added " + item.getTitle() + " to " + args.get(0));
        });
        register("remove-from <playlist> <position>", 2, 2, args -> {
            int position = parseNumber(args.get(1), "position");
            Media item = organizer.removeFromPlaylist(args.get(0), position);
            System.out.println("Removed " + item.getTitle() + " from " + args.get(0));
        });
        register("sort <playlist> title|creator|duration", 2, 2, args -> {
            Playlist playlist = organizer.getPlaylist(args.get(0));
            playlist.sort(args.get(1));
            System.out.println("Sorted " + playlist.getName() + " by " + args.get(1));
        });
        register("search-in <playlist> title|creator <query>", 3, 3, args -> {
            Playlist playlist = organizer.getPlaylist(args.get(0));
            printMedia(playlist.search(args.get(1), args.get(2)));
        });
    }

    private void registerPlaybackCommands() {
        Player player = organizer.getPlayer();
        register("play <playlist> [sequential|shuffle|repeat-one]", 1, 2, args -> {
            Player.Mode mode = args.size() == 2 ? parseMode(args.get(1)) : Player.Mode.SEQUENTIAL;
            printNowPlaying(player.play(organizer.getPlaylist(args.get(0)), mode));
        });
        register("next", 0, 0, args -> printNowPlaying(player.next()));
        register("prev", 0, 0, args -> printNowPlaying(player.previous()));
        register("stop", 0, 0, args -> {
            player.stop();
            System.out.println("Stopped.");
        });
    }

    /** Prints the item that just started, or "End of playlist" when there is none. */
    private static void printNowPlaying(Media item) {
        if (item == null) {
            System.out.println("End of playlist.");
            return;
        }
        System.out.println("Now playing: [" + item.getClass().getSimpleName() + "] " + item.getTitle()
                + " — " + item.getCreator() + ", from " + Media.formatTime(item.getStartPosition())
                + " / " + Media.formatTime(item.getDuration()));
    }

    private static Player.Mode parseMode(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "sequential" -> Player.Mode.SEQUENTIAL;
            case "shuffle" -> Player.Mode.SHUFFLE;
            case "repeat-one" -> Player.Mode.REPEAT_ONE;
            default -> throw new OrganizerException(
                    "Unknown mode '" + value + "' (use sequential, shuffle or repeat-one)");
        };
    }

    private void addMedia(Media item) {
        System.out.println("Added " + organizer.addMedia(item));
    }

    private static void printMedia(List<Media> items) {
        if (items.isEmpty()) {
            System.out.println("No media found.");
        }
        items.forEach(System.out::println);
    }

    private static int parseNumber(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new OrganizerException("Invalid " + field + " '" + value + "'");
        }
    }

    private void register(String usage, int minArgs, int maxArgs, Action action) {
        String name = usage.split(" ", 2)[0];
        commands.put(name, new Command(usage, minArgs, maxArgs, action));
    }

    private void run() {
        Scanner input = new Scanner(System.in);
        System.out.println("Media Playlist Organizer. Type help for commands.");

        while (running) {
            System.out.print("> ");
            if (!input.hasNextLine()) {
                break;
            }

            try {
                execute(input.nextLine());
            } catch (OrganizerException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
        }

        // Reached on "exit" or end of input. Stop first so the last listening time is recorded.
        if (organizer.getPlayer().isPlaying()) {
            organizer.getPlayer().stop();
            System.out.println("Stopped playback.");
        }
        System.out.println("Goodbye.");
    }

    private void execute(String line) {
        List<String> tokens = tokenize(line);
        if (tokens.isEmpty()) {
            return;
        }

        String name = tokens.get(0);
        Command command = commands.get(name.toLowerCase(Locale.ROOT));
        if (command == null) {
            throw new OrganizerException("Unknown command '" + name + "'");
        }
        List<String> args = tokens.subList(1, tokens.size());
        if (args.size() < command.minArgs() || args.size() > command.maxArgs()) {
            throw new OrganizerException("Usage: " + command.usage());
        }
        command.action().run(args);
    }

    private static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(line);
        while (matcher.find()) {
            // A lone quote only matches when no closing quote was found.
            if (matcher.group().equals("\"")) {
                throw new OrganizerException("Missing closing quote");
            }
            tokens.add(matcher.group(1) == null ? matcher.group() : matcher.group(1));
        }
        return tokens;
    }
}
