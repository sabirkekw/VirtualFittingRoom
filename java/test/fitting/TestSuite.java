package fitting;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Small dependency-free regression suite with independent expected values. */
public final class TestSuite {
    @FunctionalInterface interface Check {void run() throws Exception;}
    private static final List<String> passed=new ArrayList<>();
    private static Path temp;
    private static void test(String name,Check check) throws Exception {
        check.run(); passed.add(name); System.out.println("PASS "+name);
    }
    private static void require(boolean value,String message) {
        if(!value) throw new AssertionError(message);
    }
    private static void close(double actual,double expected) {
        require(Math.abs(actual-expected)<1e-9,actual+" != "+expected);
    }
    private static void fails(String code,Check check) throws Exception {
        try {check.run();} catch(java.io.IOException | IllegalArgumentException e) {
            require(e.getMessage().contains(code),"Unexpected error: "+e); return;
        }
        throw new AssertionError("Expected "+code);
    }
    private static BufferedImage solid(int w,int h,int argb) {
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)image.setRGB(x,y,argb);
        return image;
    }
    private static Path save(String name,BufferedImage image) throws Exception {
        Path path=temp.resolve(name);ImageIO.write(image,"PNG",path.toFile());return path;
    }
    public static void main(String[] args) throws Exception {
        temp=Files.createTempDirectory("tryon-tests-");
        try {
            Anchors source=Anchors.parse("50,30,150,30");
            SimilarityTransform identity=new SimilarityTransform(1,0,0,0);
            test("identity",()->{var t=SimilarityTransform.between(source,source);close(t.a(),1);close(t.b(),0);close(t.tx(),0);close(t.ty(),0);});
            test("known_transform",()->{var t=SimilarityTransform.between(source,Anchors.parse("130,160,270,160"));close(t.a(),1.4);close(t.b(),0);close(t.tx(),60);close(t.ty(),118);});
            test("tilted_anchor_mapping",()->{
                var target=Anchors.parse("120,175,275,145");var t=SimilarityTransform.between(source,target);
                close(t.a(),1.55);close(t.b(),-0.3);close(t.tx(),33.5);close(t.ty(),143.5);
                close(t.apply(source.left()).x(),120);close(t.apply(source.left()).y(),175);
                close(t.apply(source.right()).x(),275);close(t.apply(source.right()).y(),145);
            });
            test("coincident",()->fails("SPAN",()->Anchors.parse("1,1,1,1")));
            test("reversed",()->fails("SPAN",()->Anchors.parse("8,1,1,1")));
            test("nonfinite",()->fails("POINTS",()->Anchors.parse("NaN,1,10,1")));
            test("bounds",()->fails("BOUNDS",()->Anchors.parse("0,0,10,0").validateBounds(10,10)));
            test("scale_limits",()->{fails("SCALE",()->new SimilarityTransform(11,0,0,0));fails("SCALE",()->new SimilarityTransform(0.09,0,0,0));});
            test("alpha_and_unchanged_inputs",()->{
                var p=solid(4,4,0xffffffff);var g=solid(4,4,0);g.setRGB(1,1,0x80ff0000);
                var result=new BilinearRenderer().render(p,g,identity);
                require((result.getRGB(1,1)&0xffffff)==0xff7f7f,"alpha mixing");
                require((result.getRGB(0,0)&0xffffff)==0xffffff,"transparent background");
                require(p.getRGB(1,1)==0xffffffff && g.getRGB(1,1)==0x80ff0000,"input mutated");
            });
            test("empty_layer",()->fails("EMPTY",()->new BilinearRenderer().render(solid(4,4,0xffffffff),solid(4,4,0x80ff0000),new SimilarityTransform(1,0,100,100))));
            test("bad_image",()->{var path=temp.resolve("bad.png");Files.writeString(path,"not a PNG");fails("IMAGE",()->new PngImageLoader(100).load(path,false));});
            test("pixel_limit_before_decode",()->{var path=save("big.png",solid(11,10,0xffffffff));fails("PIXELS",()->new PngImageLoader(100).load(path,false));});
            test("garment_alpha",()->{
                var loader=new PngImageLoader(100);
                fails("ALPHA",()->loader.load(save("opaque.png",solid(4,4,0xffffffff)),true));
                fails("ALPHA",()->loader.load(save("empty.png",solid(4,4,0)),true));
            });
            test("person_white_background",()->{var image=new PngImageLoader(100).load(save("transparent.png",solid(4,4,0)),false);require(image.getRGB(0,0)==0xffffffff,"white required");});
            test("jpeg_rejected",()->{
                var path=temp.resolve("photo.jpg");ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"JPEG",path.toFile());
                fails("FORMAT",()->new PngImageLoader(100).load(path,false));
            });
            test("missing_config",()->{var path=temp.resolve("missing.properties");Files.writeString(path,"person=x\n");fails("CONFIG",()->TryOnRequest.read(path));});
            test("invalid_identifier",()->fails("ID",()->new TryOnRequest("bad\"id","p","a",Path.of("p"),Path.of("g"),source,source)));
            test("renderer_injection",()->{
                var request=TryOnRequest.read(Path.of("examples/straight.properties"));
                final boolean[] called={false};
                PreviewRenderer fake=(p,g,t)->{called[0]=true;close(t.a(),1.4);return p;};
                var result=new TryOnService(new PngImageLoader(12_000_000),fake).preview(request);
                require(called[0] && result.image().getWidth()==400,"service must invoke injected renderer");
            });
            test("end_to_end_and_no_overwrite",()->{
                var request=TryOnRequest.read(Path.of("examples/straight.properties"));
                var result=new TryOnService(new PngImageLoader(12_000_000),new BilinearRenderer()).preview(request);
                require(result.image().getWidth()==400 && result.image().getHeight()==600,"dimensions");
                require((result.image().getRGB(200,240)&0xffffff)==0x24669c,"shirt color");
                var output=temp.resolve("result");new ResultWriter().write(output,request,result);
                require(Files.readString(output.resolve("result.json")).contains("\"status\": \"success\""),"metadata");
                byte[] original=Files.readAllBytes(output.resolve("preview.png"));
                fails("OUTPUT",()->new ResultWriter().write(output,request,result));
                require(java.util.Arrays.equals(original,Files.readAllBytes(output.resolve("preview.png"))),"existing image modified");
            });
            test("invalid_attempt_no_output",()->{
                Path output=temp.resolve("invalid");
                fails("SPAN",()->{
                    var request=TryOnRequest.read(Path.of("examples/invalid.properties"));
                    var result=new TryOnService(new PngImageLoader(12_000_000),new BilinearRenderer()).preview(request);
                    new ResultWriter().write(output,request,result);
                });
                require(!Files.exists(output),"invalid output exists");
            });
            System.out.println("RESULT: "+passed.size()+"/20 passed");
        } finally {
            try(var paths=Files.walk(temp)) {
                for(Path p:paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
            }
        }
    }
}
