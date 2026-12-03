package fitting;

/** Immutable pair of image coordinates, ordered from left to right. */
public record Anchors(Point left, Point right) {
    public record Point(double x, double y) {
        public Point {
            if (!Double.isFinite(x) || !Double.isFinite(y))
                throw new IllegalArgumentException("POINTS: finite coordinates required");
        }
    }
    public Anchors {
        if (left == null || right == null) throw new IllegalArgumentException("POINTS: missing point");
        if (right.x() <= left.x() || Math.hypot(right.x()-left.x(), right.y()-left.y()) < 2)
            throw new IllegalArgumentException("SPAN: left-to-right distance must be at least 2 px");
    }
    public void validateBounds(int width, int height) {
        for (Point p : new Point[]{left, right}) {
            if (p.x()<0 || p.y()<0 || p.x()>=width || p.y()>=height)
                throw new IllegalArgumentException("BOUNDS: point outside image");
        }
    }
    public static Anchors parse(String value) {
        String[] parts=value.split(",", -1);
        if(parts.length!=4) throw new IllegalArgumentException("POINTS: expected x1,y1,x2,y2");
        return new Anchors(new Point(Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())),
                           new Point(Double.parseDouble(parts[2].trim()), Double.parseDouble(parts[3].trim())));
    }
}
