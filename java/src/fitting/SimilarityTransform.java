package fitting;

/** T(x,y) = (a*x-b*y+tx, b*x+a*y+ty). No shear or reflection. */
public record SimilarityTransform(double a, double b, double tx, double ty) {
    public SimilarityTransform {
        double scale=Math.hypot(a,b);
        if (!Double.isFinite(tx) || !Double.isFinite(ty) || !Double.isFinite(scale)
            || scale<0.1 || scale>10)
            throw new IllegalArgumentException("SCALE: finite transform, scale 0.1..10 required");
    }
    public static SimilarityTransform between(Anchors source, Anchors target) {
        double ux=source.right().x()-source.left().x(), uy=source.right().y()-source.left().y();
        double vx=target.right().x()-target.left().x(), vy=target.right().y()-target.left().y();
        double den=ux*ux+uy*uy;
        double a=(ux*vx+uy*vy)/den, b=(ux*vy-uy*vx)/den;
        return new SimilarityTransform(a,b,
            target.left().x()-a*source.left().x()+b*source.left().y(),
            target.left().y()-b*source.left().x()-a*source.left().y());
    }
    public Anchors.Point apply(Anchors.Point p) {
        return new Anchors.Point(a*p.x()-b*p.y()+tx,b*p.x()+a*p.y()+ty);
    }
}
