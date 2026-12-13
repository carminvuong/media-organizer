package organizer;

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
    private final Map<String, Command> commands = new LinkedHashMap<>();
    private boolean running = true;

    private interface Action {
        void run(List<String> args);
    }

    private record Command(String usage, int minArgs, int maxArgs, Action action) {}

    public static void main(String[] args) {
        new App().run();
    }

    private App() {
        register("help", 0, 0, args -> {
            System.out.println("Available commands (use double quotes around names with spaces):");
            for (Command command : commands.values()) {
                System.out.println("  " + command.usage());
            }
        });
        register("exit", 0, 0, args -> running = false);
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
