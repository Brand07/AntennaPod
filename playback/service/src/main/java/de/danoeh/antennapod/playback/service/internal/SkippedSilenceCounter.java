package de.danoeh.antennapod.playback.service.internal;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.BaseAudioProcessor;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.audio.DefaultAudioSink;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicLong;

@OptIn(markerClass = UnstableApi.class)
public class SkippedSilenceCounter {
    private final AtomicLong skippedUs = new AtomicLong(0);

    public int getAndResetMs() {
        return (int) (skippedUs.getAndSet(0) / 1000);
    }

    void add(long frames, int sampleRate) {
        skippedUs.addAndGet(frames * C.MICROS_PER_SECOND / sampleRate);
    }

    DefaultAudioSink.DefaultAudioProcessorChain createAudioProcessorChain() {
        return new CountingAudioProcessorChain(new SampleRateReader());
    }

    private class CountingAudioProcessorChain extends DefaultAudioSink.DefaultAudioProcessorChain {
        private final SampleRateReader sampleRateReader;
        private long lastFrameCount = 0;

        CountingAudioProcessorChain(SampleRateReader sampleRateReader) {
            super(sampleRateReader);
            this.sampleRateReader = sampleRateReader;
        }

        @Override
        public long getSkippedOutputFrameCount() {
            long frameCount = super.getSkippedOutputFrameCount();
            long newFrames = frameCount >= lastFrameCount ? frameCount - lastFrameCount : frameCount;
            lastFrameCount = frameCount;
            if (newFrames > 0 && sampleRateReader.sampleRate > 0) {
                add(newFrames, sampleRateReader.sampleRate);
            }
            return frameCount;
        }
    }

    private static class SampleRateReader extends BaseAudioProcessor {
        private int sampleRate = 0;

        @NonNull
        @Override
        protected AudioProcessor.AudioFormat onConfigure(@NonNull AudioProcessor.AudioFormat inputAudioFormat) {
            sampleRate = inputAudioFormat.sampleRate;
            return AudioProcessor.AudioFormat.NOT_SET;
        }

        @Override
        public void queueInput(@NonNull ByteBuffer inputBuffer) {
            throw new IllegalStateException();
        }
    }
}
