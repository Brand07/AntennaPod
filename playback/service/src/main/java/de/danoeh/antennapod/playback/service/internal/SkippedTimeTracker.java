package de.danoeh.antennapod.playback.service.internal;

import java.util.ArrayList;
import java.util.List;

public class SkippedTimeTracker {
    private List<int[]> skippedRanges = new ArrayList<>();
    private int furthestPosition = 0;

    public void reset(int position) {
        skippedRanges.clear();
        furthestPosition = position;
    }

    public int onSeek(int from, int to) {
        int start = Math.max(from, furthestPosition);
        furthestPosition = Math.max(start, to);
        if (to <= start) {
            return 0;
        }
        skippedRanges.add(new int[] {start, to});
        return to - start;
    }

    public int onPlayed(int from, int to) {
        int noLongerSkipped = 0;
        List<int[]> remainingRanges = new ArrayList<>();
        for (int[] range : skippedRanges) {
            int overlapStart = Math.max(from, range[0]);
            int overlapEnd = Math.min(to, range[1]);
            if (overlapStart >= overlapEnd) {
                remainingRanges.add(range);
                continue;
            }
            noLongerSkipped += overlapEnd - overlapStart;
            if (range[0] < overlapStart) {
                remainingRanges.add(new int[] {range[0], overlapStart});
            }
            if (overlapEnd < range[1]) {
                remainingRanges.add(new int[] {overlapEnd, range[1]});
            }
        }
        skippedRanges = remainingRanges;
        furthestPosition = Math.max(furthestPosition, to);
        return noLongerSkipped;
    }
}
