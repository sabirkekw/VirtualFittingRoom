package fitting;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;

/** Orchestrates A1 and A2 without reading configuration or writing output files. */
public final class TryOnService {
    public static final String NOTICE="Визуальный эскиз. Размер, посадка и свойства ткани не определяются.";
    private final PngImageLoader loader;
    private final PreviewRenderer renderer;
    public record PreviewResult(BufferedImage image, SimilarityTransform transform) {}
    public TryOnService(PngImageLoader loader, PreviewRenderer renderer) {
        this.loader=Objects.requireNonNull(loader);this.renderer=Objects.requireNonNull(renderer);
    }
    public PreviewResult preview(TryOnRequest request) throws IOException {
        BufferedImage person=loader.load(request.person(),false);
        BufferedImage garment=loader.load(request.garment(),true);
        request.personAnchors().validateBounds(person.getWidth(),person.getHeight());
        request.garmentAnchors().validateBounds(garment.getWidth(),garment.getHeight());
        SimilarityTransform transform=SimilarityTransform.between(request.garmentAnchors(),request.personAnchors());
        return new PreviewResult(renderer.render(person,garment,transform),transform);
    }
}
