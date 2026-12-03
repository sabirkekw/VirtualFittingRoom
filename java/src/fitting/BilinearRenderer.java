package fitting;
import java.awt.image.BufferedImage;

/** Inverse mapping and bilinear interpolation of premultiplied RGBA. */
public final class BilinearRenderer implements PreviewRenderer {
    @Override public BufferedImage render(BufferedImage person, BufferedImage garment, SimilarityTransform t) {
        BufferedImage result=new BufferedImage(person.getWidth(),person.getHeight(),BufferedImage.TYPE_INT_RGB);
        double det=t.a()*t.a()+t.b()*t.b();
        boolean visible=false;
        for(int y=0;y<person.getHeight();y++) for(int x=0;x<person.getWidth();x++) {
            double dx=x+0.5-t.tx(), dy=y+0.5-t.ty();
            double gx=(t.a()*dx+t.b()*dy)/det, gy=(-t.b()*dx+t.a()*dy)/det;
            int base=person.getRGB(x,y);
            if(gx<0 || gy<0 || gx>=garment.getWidth() || gy>=garment.getHeight()) {
                result.setRGB(x,y,base);continue;
            }
            double sx=gx-0.5, sy=gy-0.5;
            int ix=(int)Math.floor(sx), iy=(int)Math.floor(sy);
            double fx=sx-ix, fy=sy-iy, alpha=0, red=0, green=0, blue=0;
            for(int j=0;j<2;j++) for(int i=0;i<2;i++) {
                int px=Math.max(0,Math.min(garment.getWidth()-1,ix+i));
                int py=Math.max(0,Math.min(garment.getHeight()-1,iy+j));
                int c=garment.getRGB(px,py);
                double weight=(i==0?1-fx:fx)*(j==0?1-fy:fy);
                double aw=(c>>>24)/255.0*weight;
                alpha+=aw; red+=((c>>>16)&255)*aw; green+=((c>>>8)&255)*aw;blue+=(c&255)*aw;
            }
            visible|=alpha>0;
            int r=channel(red+((base>>>16)&255)*(1-alpha));
            int g=channel(green+((base>>>8)&255)*(1-alpha));
            int b=channel(blue+(base&255)*(1-alpha));
            result.setRGB(x,y,(r<<16)|(g<<8)|b);
        }
        if(!visible) throw new IllegalArgumentException("EMPTY: garment outside the frame");
        return result;
    }
    private static int channel(double value) {return Math.max(0,Math.min(255,(int)Math.round(value)));}
}
