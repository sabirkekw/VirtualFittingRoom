package fitting;
import java.awt.image.BufferedImage;

/** A replaceable rendering strategy. person must be opaque; inputs are not modified. */
public interface PreviewRenderer {
    BufferedImage render(BufferedImage person, BufferedImage garment, SimilarityTransform transform);
}
