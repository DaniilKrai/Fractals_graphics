package transform;

import config.ValidationException;

import java.util.Arrays;
import java.util.Locale;

public enum Variation {
    SINUSOIDAL("sinusoidal") {
        @Override
        public Point apply(Point point) {
            return new Point(Math.sin(point.x()), Math.sin(point.y()));
        }
    },
    SPHERICAL("spherical") {
        @Override
        public Point apply(Point point) {
            double radiusSquared = radiusSquared(point);
            if (radiusSquared < EPSILON) {
                return new Point(0.0, 0.0);
            }
            return new Point(point.x() / radiusSquared, point.y() / radiusSquared);
        }
    },
    SWIRL("swirl") {
        @Override
        public Point apply(Point point) {
            double radiusSquared = radiusSquared(point);
            double sin = Math.sin(radiusSquared);
            double cos = Math.cos(radiusSquared);
            return new Point(point.x() * sin - point.y() * cos, point.x() * cos + point.y() * sin);
        }
    },
    HORSESHOE("horseshoe") {
        @Override
        public Point apply(Point point) {
            double radius = Math.hypot(point.x(), point.y());
            if (radius < EPSILON) {
                return new Point(0.0, 0.0);
            }
            return new Point(
                (point.x() - point.y()) * (point.x() + point.y()) / radius,
                2.0 * point.x() * point.y() / radius
            );
        }
    },
    POLAR("polar") {
        @Override
        public Point apply(Point point) {
            double theta = Math.atan2(point.y(), point.x());
            double radius = Math.hypot(point.x(), point.y());
            return new Point(theta / Math.PI, radius - 1.0);
        }
    };

    private static final double EPSILON = 1e-12;
    private final String configName;

    Variation(String configName) {
        this.configName = configName;
    }

    public abstract Point apply(Point point);

    public String configName() {
        return configName;
    }

    public static Variation fromName(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
            .filter(variation -> variation.configName.equals(normalized))
            .findFirst()
            .orElseThrow(() -> new ValidationException("functions." + name, "unknown transformation function"));
    }

    private static double radiusSquared(Point point) {
        return point.x() * point.x() + point.y() * point.y();
    }
}
