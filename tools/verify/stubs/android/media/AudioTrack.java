package android.media;
public class AudioTrack {
  public static final int MODE_STATIC=0;
  public AudioTrack(int stream,int sr,int ch,int enc,int size,int mode){}
  public void stop(){} public void release(){} public void setVolume(float v){}
  public int write(short[] b,int off,int size){return size;} public void play(){}
}
