package fitting;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Publishes a new result directory only after both output files are written. */
public final class ResultWriter {
    public void write(Path destination, TryOnRequest request, TryOnService.PreviewResult result) throws IOException {
        Path target=destination.toAbsolutePath();
        if(Files.exists(target)) throw new IOException("OUTPUT: use a new result directory");
        Files.createDirectories(target.getParent());
        Path temporary=Files.createTempDirectory(target.getParent(),".tryon-");
        try {
            if(!ImageIO.write(result.image(),"PNG",temporary.resolve("preview.png").toFile()))
                throw new IOException("OUTPUT: PNG encoder unavailable");
            SimilarityTransform t=result.transform();
            String json="{\n  \"attempt_id\": \""+request.attemptId()+"\",\n"
                +"  \"product_id\": \""+request.productId()+"\",\n  \"asset_id\": \""+request.assetId()+"\",\n"
                +"  \"width\": "+result.image().getWidth()+", \"height\": "+result.image().getHeight()+",\n"
                +"  \"person_anchors\": "+points(request.personAnchors())+",\n"
                +"  \"garment_anchors\": "+points(request.garmentAnchors())+",\n"
                +"  \"transform\": {\"a\": "+t.a()+", \"b\": "+t.b()+", \"tx\": "+t.tx()+", \"ty\": "+t.ty()+"},\n"
                +"  \"preview\": \"preview.png\", \"status\": \"success\",\n  \"notice\": \""+TryOnService.NOTICE+"\"\n}\n";
            Files.writeString(temporary.resolve("result.json"),json,StandardCharsets.UTF_8);
            Files.move(temporary,target);
        } finally {
            Files.deleteIfExists(temporary.resolve("preview.png"));
            Files.deleteIfExists(temporary.resolve("result.json"));
            Files.deleteIfExists(temporary);
        }
    }
    private static String points(Anchors anchors) {
        return "[["+anchors.left().x()+","+anchors.left().y()+"],["+anchors.right().x()+","+anchors.right().y()+"]]";
    }
}
