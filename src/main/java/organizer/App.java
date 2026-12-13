package organizer;

import java.util.Scanner;

public class App {
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        System.out.println("Media Playlist Organizer");

        while (true) {
            System.out.print("> ");
            if (!input.hasNextLine()) {
                break;
            }

            String command = input.nextLine().trim();
            if (command.isEmpty()) {
                continue;
            }
            if (command.equalsIgnoreCase("exit")) {
                break;
            }

            try {
                execute(command);
            } catch (OrganizerException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
        }
    }

    private static void execute(String command) {
        throw new OrganizerException("Unknown command '" + command + "'");
    }
}
