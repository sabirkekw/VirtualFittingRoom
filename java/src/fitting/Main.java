package fitting;
import java.io.IOException;
import java.nio.file.Path;

/** Java 21 command-line adapter. All components can also be used without the CLI. */
public final class Main {
    private Main() {}
    public static void main(String[] args) {
        if(args.length!=2) {System.err.println("Usage: fitting.Main config.properties NEW_output_directory");System.exit(2);}
        try {
            TryOnRequest request=TryOnRequest.read(Path.of(args[0]));
            TryOnService service=new TryOnService(new PngImageLoader(12_000_000),new BilinearRenderer());
            TryOnService.PreviewResult result=service.preview(request);
            new ResultWriter().write(Path.of(args[1]),request,result);
            System.out.println("SUCCESS: "+result.image().getWidth()+"x"+result.image().getHeight()+" "+result.transform());
        } catch(IOException | IllegalArgumentException ex) {
            System.err.println("ERROR: "+ex.getMessage());System.exit(2);
        }
    }
}
