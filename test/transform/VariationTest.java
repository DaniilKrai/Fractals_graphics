package transform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class VariationTest {
    private static final double EPS = 1e-12;

    @Test
    void sinusoidalTransformsCoordinates() {
        Point actual = Variation.SINUSOIDAL.apply(new Point(0.5, -0.25));

        assertEquals(Math.sin(0.5), actual.x(), EPS);
        assertEquals(Math.sin(-0.25), actual.y(), EPS);
    }

    @Test
    void sphericalTransformsCoordinates() {
        Point actual = Variation.SPHERICAL.apply(new Point(2.0, 1.0));

        assertEquals(0.4, actual.x(), EPS);
        assertEquals(0.2, actual.y(), EPS);
    }

    @Test
    void swirlTransformsCoordinates() {
        Point point = new Point(1.0, 2.0);
        Point actual = Variation.SWIRL.apply(point);

        assertEquals(point.x() * Math.sin(5.0) - point.y() * Math.cos(5.0), actual.x(), EPS);
        assertEquals(point.x() * Math.cos(5.0) + point.y() * Math.sin(5.0), actual.y(), EPS);
    }

    @Test
    void horseshoeTransformsCoordinates() {
        Point actual = Variation.HORSESHOE.apply(new Point(3.0, 4.0));

        assertEquals(-1.4, actual.x(), EPS);
        assertEquals(4.8, actual.y(), EPS);
    }

    @Test
    void polarTransformsCoordinates() {
        Point actual = Variation.POLAR.apply(new Point(0.0, 1.0));

        assertEquals(0.5, actual.x(), EPS);
        assertEquals(0.0, actual.y(), EPS);
    }
}
