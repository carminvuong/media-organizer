package organizer;

import organizer.model.Media;
import organizer.model.Playlist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Simulates playback, recording elapsed time when the user changes or stops an item. */
public class Player {
    public enum Mode { SEQUENTIAL, SHUFFLE, REPEAT_ONE }

    private List<Media> queue;
    private int index;
    private Mode mode;
    private long startedAt;
    private int startPosition;

    public boolean isPlaying() {
        return queue != null;
    }

    public Media play(Playlist playlist, Mode mode) {
        if (playlist == null || playlist.isEmpty()) {
            throw new OrganizerException("Choose a non-empty playlist to play");
        }
        if (mode == null) {
            throw new OrganizerException("Choose a playback mode");
        }
        if (isPlaying()) {
            stop();
        }

        // Copy the order, but share the media objects so progress stays in the library.
        queue = new ArrayList<>(playlist.getItems());
        this.mode = mode;
        if (mode == Mode.SHUFFLE) {
            Collections.shuffle(queue);
        }
        index = 0;
        return startCurrent();
    }

    /** Returns null when the playlist ends. */
    public Media next() {
        stopCurrent();
        if (mode != Mode.REPEAT_ONE) {
            index++;
        }
        if (index == queue.size()) {
            queue = null;
            return null;
        }
        return startCurrent();
    }

    public Media previous() {
        stopCurrent();
        if (mode != Mode.REPEAT_ONE && index > 0) {
            index--;
        }
        return startCurrent();
    }

    public void stop() {
        stopCurrent();
        queue = null;
    }

    /** On library deletion, stop the current item or remove all queued copies. */
    public void stopIfPlaying(Media media) {
        if (!isPlaying()) {
            return;
        }
        if (queue.get(index) == media) {
            stop();
            return;
        }

        // Each removal before the current item shifts its position one slot left.
        for (int i = index - 1; i >= 0; i--) {
            if (queue.get(i) == media) {
                index--;
            }
        }
        queue.removeIf(item -> item == media);
    }

    private Media startCurrent() {
        Media current = queue.get(index);
        startPosition = current.getStartPosition();
        startedAt = now();
        current.markStarted(startedAt);
        return current;
    }

    private void stopCurrent() {
        if (!isPlaying()) {
            throw new OrganizerException("Nothing is playing");
        }
        Media current = queue.get(index);
        int remaining = current.getDuration() - startPosition;
        long elapsed = Math.max(0, now() - startedAt);
        current.recordListening((int) Math.min(elapsed, remaining));
    }

    private long now() {
        return System.currentTimeMillis() / 1000;
    }
}
