package organizer.model;

/**
 * Media that remembers where you stopped (podcasts and audiobooks).
 * Listening time adds to the saved position; reaching the end resets it to 0.
 */
public abstract class ResumableMedia extends Media {
    private int savedPosition;

    protected ResumableMedia(String title, String creator, int duration) {
        super(title, creator, duration);
    }

    public int getSavedPosition() {
        return savedPosition;
    }

    @Override
    public int getStartPosition() {
        return savedPosition;
    }

    @Override
    public void recordListening(int elapsedSec) {
        if (elapsedSec <= 0) {
            return;
        }
        savedPosition += elapsedSec;
        if (savedPosition >= getDuration()) {
            savedPosition = 0;   // finished: next play starts over
        }
    }

    @Override
    protected String details() {
        return "at " + formatTime(savedPosition);
    }
}
