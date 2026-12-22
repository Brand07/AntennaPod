package de.danoeh.antennapod.playback.service.internal;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SkippedTimeTrackerTest {
    private SkippedTimeTracker tracker;

    @Before
    public void setUp() {
        tracker = new SkippedTimeTracker();
        tracker.reset(0);
    }

    @Test
    public void testForwardSeekIsSkipped() {
        assertEquals(0, tracker.onPlayed(0, 10));
        assertEquals(30, tracker.onSeek(10, 40));
        assertEquals(0, tracker.onPlayed(40, 50));
        assertEquals(30, tracker.onSeek(50, 80));
    }

    @Test
    public void testSeekingBackToWherePlaybackWasIsNotSkipped() {
        tracker.onPlayed(0, 100);
        assertEquals(0, tracker.onSeek(100, 20));
        assertEquals(0, tracker.onSeek(20, 100));
        assertEquals(10, tracker.onSeek(100, 110));
    }

    @Test
    public void testOvershootingIsCorrectedWhenPlayed() {
        tracker.onPlayed(0, 10);
        assertEquals(30, tracker.onSeek(10, 40));
        assertEquals(0, tracker.onSeek(40, 30));
        assertEquals(10, tracker.onPlayed(30, 50));
        assertEquals(0, tracker.onPlayed(50, 60));
    }

    @Test
    public void testPlayingMiddleOfSkippedSection() {
        assertEquals(100, tracker.onSeek(0, 100));
        assertEquals(20, tracker.onPlayed(40, 60));
        assertEquals(0, tracker.onPlayed(40, 60));
        assertEquals(80, tracker.onPlayed(0, 100));
    }

    @Test
    public void testResumingMidEpisode() {
        tracker.reset(500);
        assertEquals(0, tracker.onSeek(500, 100));
        assertEquals(50, tracker.onSeek(100, 550));
    }
}
