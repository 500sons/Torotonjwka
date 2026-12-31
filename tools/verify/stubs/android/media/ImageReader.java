package android.media;
public class ImageReader {
  public static ImageReader newInstance(int w,int h,int f,int m){return new ImageReader();}
  public void setOnImageAvailableListener(OnImageAvailableListener l,android.os.Handler h){}
  public Image acquireLatestImage(){return null;} public android.view.Surface getSurface(){return null;} public void close(){}
  public interface OnImageAvailableListener { void onImageAvailable(ImageReader r); }
}
