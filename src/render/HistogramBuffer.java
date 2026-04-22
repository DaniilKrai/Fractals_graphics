package render;

import java.awt.image.BufferedImage;

public final class HistogramBuffer {
    private final int width;
    private final int height;
    private final double[] sumR;
    private final double[] sumG;
    private final double[] sumB;
    private final int[] hitCount;

    public HistogramBuffer(int width, int height) {
        this.width = width;
        this.height = height;
        int size = Math.multiplyExact(width, height);
        this.sumR = new double[size];
        this.sumG = new double[size];
        this.sumB = new double[size];
        this.hitCount = new int[size];
    }

    public void addHit(int x, int y, RgbColor color) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            return;
        }
        int index = y * width + x;
        sumR[index] += color.r();
        sumG[index] += color.g();
        sumB[index] += color.b();
        hitCount[index]++;
    }

    public void mergeFrom(HistogramBuffer other) {
        if (width != other.width || height != other.height) {
            throw new RenderException("Cannot merge histogram buffers with different sizes");
        }
        for (int index = 0; index < hitCount.length; index++) {
            sumR[index] += other.sumR[index];
            sumG[index] += other.sumG[index];
            sumB[index] += other.sumB[index];
            hitCount[index] += other.hitCount[index];
        }
    }

    public BufferedImage toImage() {
        double[] scaledR = new double[hitCount.length];
        double[] scaledG = new double[hitCount.length];
        double[] scaledB = new double[hitCount.length];
        double maxChannel = 0.0;

        for (int index = 0; index < hitCount.length; index++) {
            int hits = hitCount[index];
            if (hits == 0) {
                continue;
            }
            double brightnessFactor = Math.log(hits + 1.0);
            scaledR[index] = (sumR[index] / hits) * brightnessFactor;
            scaledG[index] = (sumG[index] / hits) * brightnessFactor;
            scaledB[index] = (sumB[index] / hits) * brightnessFactor;
            maxChannel = Math.max(maxChannel, Math.max(scaledR[index], Math.max(scaledG[index], scaledB[index])));
        }

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        if (maxChannel == 0.0) {
            return image;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                int red = toByte(scaledR[index] / maxChannel);
                int green = toByte(scaledG[index] / maxChannel);
                int blue = toByte(scaledB[index] / maxChannel);
                image.setRGB(x, y, (red << 16) | (green << 8) | blue);
            }
        }
        return image;
    }

    public int totalHits() {
        int total = 0;
        for (int hits : hitCount) {
            total += hits;
        }
        return total;
    }

    public int nonBlackPixelCount() {
        int total = 0;
        for (int hits : hitCount) {
            if (hits > 0) {
                total++;
            }
        }
        return total;
    }

    private static int toByte(double value) {
        double clamped = Math.max(0.0, Math.min(1.0, value));
        return (int) Math.round(clamped * 255.0);
    }
}
