package dev.pixovoid.voicechatinteraction.util;

public final class SoundAnalyzer {

    private static final double MAX_PCM_VALUE = 32768.0;
    private static final double SILENCE_DBFS = -127.0;

    private SoundAnalyzer() {
    }

    public static double computeDecibelLevel(short[] pcmSamples) {
        if (pcmSamples == null || pcmSamples.length == 0) {
            return SILENCE_DBFS;
        }

        double sumSquares = 0.0;
        for (short sample : pcmSamples) {
            double normalized = sample / MAX_PCM_VALUE;
            sumSquares += normalized * normalized;
        }

        double meanSquare = sumSquares / pcmSamples.length;
        if (meanSquare <= 0.0) {
            return SILENCE_DBFS;
        }

        double decibels = 10.0 * Math.log10(meanSquare);
        return Math.max(SILENCE_DBFS, Math.min(0.0, decibels));
    }
}
