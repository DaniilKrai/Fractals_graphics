package render;

record Bounds(double minX, double maxX, double minY, double maxY) {
    double width() {
        return maxX - minX;
    }

    double height() {
        return maxY - minY;
    }
}
