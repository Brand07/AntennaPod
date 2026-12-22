package de.danoeh.antennapod.playback.service.internal;

import androidx.media3.common.C;
import androidx.media3.common.audio.AudioProcessingPipeline;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import com.google.common.collect.ImmutableList;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class SkippedSilenceCounterTest {
    private static final int SAMPLE_RATE = 44100;
    private final SkippedSilenceCounter counter = new SkippedSilenceCounter();
    private DefaultAudioSink.DefaultAudioProcessorChain chain;
    private AudioProcessingPipeline pipeline;

    @Before
    public void setUp() throws Exception {
        chain = counter.createAudioProcessorChain();
        pipeline = new AudioProcessingPipeline(ImmutableList.copyOf(chain.getAudioProcessors()));
    }

    @Test
    public void testSilenceIsCounted() throws Exception {
        start(true);
        play(1, 10000);
        play(10, 0);
        play(1, 10000);
        int skipped = counter.getAndResetMs();
        assertTrue("Skipped " + skipped, skipped > 7000 && skipped < 10000);
        assertEquals(0, counter.getAndResetMs());
    }

    @Test
    public void testCountContinuesAfterFlush() throws Exception {
        start(true);
        play(10, 0);
        play(1, 10000);
        final int skippedBefore = counter.getAndResetMs();
        start(true);
        play(10, 0);
        play(1, 10000);
        assertEquals(skippedBefore, counter.getAndResetMs(), 1);
    }

    @Test
    public void testNothingCountedWhenDisabled() throws Exception {
        start(false);
        play(10, 0);
        play(1, 10000);
        assertEquals(0, counter.getAndResetMs());
    }

    private void start(boolean skipSilence) throws Exception {
        chain.applySkipSilenceEnabled(skipSilence);
        pipeline.configure(new AudioProcessor.AudioFormat(SAMPLE_RATE, 1, C.ENCODING_PCM_16BIT));
        pipeline.flush();
        chain.getSkippedOutputFrameCount();
    }

    private void play(int seconds, int amplitude) {
        ByteBuffer buffer = ByteBuffer.allocateDirect(seconds * SAMPLE_RATE * 2).order(ByteOrder.nativeOrder());
        for (int i = 0; i < seconds * SAMPLE_RATE; i++) {
            buffer.putShort((short) (i % 2 == 0 ? amplitude : -amplitude));
        }
        buffer.flip();
        while (pipeline.isOperational() && buffer.hasRemaining()) {
            pipeline.queueInput(buffer);
            ByteBuffer output = pipeline.getOutput();
            output.position(output.limit());
            chain.getSkippedOutputFrameCount();
        }
    }
}
