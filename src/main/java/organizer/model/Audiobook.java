package organizer.model;

import organizer.OrganizerException;

/** An audiobook. The creator is the author. Chapters are assumed equal length. */
public class Audiobook extends ResumableMedia {
    private int chapterCount;

    public Audiobook(String title, String author, int duration, int chapterCount) {
        super(title, author, duration);
        if (chapterCount < 1) {
            throw new OrganizerException("Chapter count must be at least 1");
        }
        this.chapterCount = chapterCount;
    }

    public int getChapterCount() { return chapterCount; }

    /** 1-based chapter the saved position falls in. */
    public int getCurrentChapter() {
        // savedPosition < duration always, so this never exceeds chapterCount
        return (int) ((long) getSavedPosition() * chapterCount / getDuration()) + 1;
    }

    @Override
    protected String details() {
        return "chapter " + getCurrentChapter() + "/" + chapterCount + ", " + super.details();
    }
}
