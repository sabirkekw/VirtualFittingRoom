package fitting;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Input contract: an already oriented, still PNG. JPEG/EXIF normalization is external. */
public final class PngImageLoader {
    private final long maxPixels;
    public PngImageLoader(long maxPixels) {
        if(maxPixels<4) throw new IllegalArgumentException("PIXELS: invalid limit");
        this.maxPixels=maxPixels;
    }
    public BufferedImage load(Path path, boolean garment) throws IOException {
        try(ImageInputStream stream=ImageIO.createImageInputStream(path.toFile())) {
            if(stream==null) throw new IOException("IMAGE: cannot open "+path);
            Iterator<ImageReader> readers=ImageIO.getImageReaders(stream);
            if(!readers.hasNext()) throw new IOException("IMAGE: unsupported or damaged image");
            ImageReader reader=readers.next();
            try {
                if(!reader.getFormatName().equalsIgnoreCase("PNG"))
                    throw new IllegalArgumentException("FORMAT: pre-oriented PNG required");
                // Detect APNG rather than silently decoding only its first frame.
                stream.seek(8);
                while(true) {
                    long length=Integer.toUnsignedLong(stream.readInt());
                    int type=stream.readInt();
                    if(type==0x6163544c) throw new IllegalArgumentException("FRAMES: animated PNG rejected");
                    if(type==0x49454e44) break;
                    if(length>Integer.MAX_VALUE) throw new IOException("IMAGE: invalid PNG chunk");
                    stream.seek(stream.getStreamPosition()+length+4);
                }
                stream.seek(0);
                reader.setInput(stream);
                int w=reader.getWidth(0), h=reader.getHeight(0);
                if(w<2 || h<2 || (long)w*h>maxPixels)
                    throw new IllegalArgumentException("PIXELS: image exceeds dimensions or limit");
                BufferedImage source=reader.read(0);
                BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
                boolean transparent=false, visible=false;
                for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
                    int argb=source.getRGB(x,y), alpha=argb>>>24;
                    transparent|=alpha<255; visible|=alpha>0;
                    if(!garment) {
                        int r=overWhite((argb>>>16)&255,alpha), g=overWhite((argb>>>8)&255,alpha);
                        int b=overWhite(argb&255,alpha);
                        argb=0xff000000|(r<<16)|(g<<8)|b;
                    }
                    result.setRGB(x,y,argb);
                }
                if(garment && (!transparent || !visible))
                    throw new IllegalArgumentException("ALPHA: visible garment and transparency required");
                return result;
            } finally {reader.dispose();}
        }
    }
    private static int overWhite(int color,int alpha) {return (color*alpha+255*(255-alpha)+127)/255;}
}
