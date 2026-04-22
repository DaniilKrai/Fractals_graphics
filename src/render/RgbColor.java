package render;

public record RgbColor(double r, double g, double b) {
    public RgbColor averageWith(RgbColor other) {
        return new RgbColor((r + other.r) / 2.0, (g + other.g) / 2.0, (b + other.b) / 2.0);
    }
}
