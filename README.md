# media organizer - OOP
### Team Members: Carmin Vuong (mgv3379), Calvin Pun (cp4295)


CLI-based program that organizes collections of media objects (songs, podcasts and audiobooks)

- keeps a library of media, which you can add to by hand or import from a CSV file

- able to make playlists from the library, then sort them (by title, creator or duration) and search them

- simulates "playing" the media (sequential, shuffle or repeat one), keeping track of progress
  - songs always start from the beginning, podcasts and audiobooks resume where you left off

- saves everything to `data/data.json` when you exit, and loads it again next time


## how to run

needs **Java 17+** and **Maven** (`brew install maven` on mac, or open the project in IntelliJ)

build it from the project folder:
```bash
mvn package
```

then run it:
```bash
java -jar target/media-organizer.jar
```

type `help` to see all the commands, and `exit` to save and quit. names with spaces go in quotes:
```text
> add-song "Bohemian Rhapsody" Queen 5:55
> create-playlist "Road Trip"
> add-to "Road Trip" 1
> play "Road Trip"
> exit
```

re-run `mvn package` after changing the code, otherwise the jar is still the old version.
