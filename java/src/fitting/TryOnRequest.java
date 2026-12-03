package fitting;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Validated input; paths are relative to the properties file. */
public record TryOnRequest(String attemptId, String productId, String assetId,
        Path person, Path garment, Anchors personAnchors, Anchors garmentAnchors) {
    public TryOnRequest {
        for (String id:new String[]{attemptId,productId,assetId})
            if(id==null || !id.matches("[A-Za-z0-9_-]{1,80}"))
                throw new IllegalArgumentException("ID: use 1..80 Latin letters, digits, _ or -");
        if(person==null || garment==null || personAnchors==null || garmentAnchors==null)
            throw new IllegalArgumentException("INPUT: missing required data");
    }
    public static TryOnRequest read(Path path) throws IOException {
        Properties properties=new Properties();
        try(Reader reader=Files.newBufferedReader(path, StandardCharsets.UTF_8)) {properties.load(reader);}
        Path root=path.toAbsolutePath().getParent();
        return new TryOnRequest(required(properties,"attempt_id"),required(properties,"product_id"),
            required(properties,"asset_id"),root.resolve(required(properties,"person")),
            root.resolve(required(properties,"garment")),
            Anchors.parse(required(properties,"person_anchors")),
            Anchors.parse(required(properties,"garment_anchors")));
    }
    private static String required(Properties properties,String key) {
        String value=properties.getProperty(key);
        if(value==null || value.isBlank()) throw new IllegalArgumentException("CONFIG: missing "+key);
        return value.trim();
    }
}
