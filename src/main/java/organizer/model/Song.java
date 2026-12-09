package organizer.model;

/** A song always plays from the beginning and keeps no progress. The creator is the artist. */
public class Song extends Media {
    private String album;
    private String genre;

    public Song(String title, String artist, int duration, String album, String genre) {
        super(title, artist, duration);
        this.album = album == null ? "" : album.trim();
        this.genre = genre == null ? "" : genre.trim();
    }

    public String getAlbum() { return album; }
    public String getGenre() { return genre; }

    @Override
    public int getStartPosition() {
        return 0;
    }

    @Override
    public void recordListening(int elapsedSec) {
        // songs don't remember where you stopped
    }

    @Override
    protected String details() {
        return "album: " + (album.isEmpty() ? "-" : album)
                + ", genre: " + (genre.isEmpty() ? "-" : genre);
    }
}
