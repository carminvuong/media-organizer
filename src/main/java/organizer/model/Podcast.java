package organizer.model;

import organizer.OrganizerException;

/** A podcast episode. The creator is the host. */
public class Podcast extends ResumableMedia {
    private int episodeNumber;

    public Podcast(String title, String host, int duration, int episodeNumber) {
        super(title, host, duration);
        if (episodeNumber < 1) {
            throw new OrganizerException("Episode number must be at least 1");
        }
        this.episodeNumber = episodeNumber;
    }

    public int getEpisodeNumber() { return episodeNumber; }

    @Override
    protected String details() {
        return "episode " + episodeNumber + ", " + super.details();
    }
}
