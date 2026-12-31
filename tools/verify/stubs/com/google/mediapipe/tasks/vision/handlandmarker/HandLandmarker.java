package com.google.mediapipe.tasks.vision.handlandmarker;
import com.google.mediapipe.tasks.core.BaseOptions; import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.framework.image.MPImage; import android.content.Context; import java.io.IOException;
public class HandLandmarker {
  public interface ResultListener<T,U> { void onResult(T r,U u); }
  public interface ErrorListener { void onError(RuntimeException e); }
  public static class HandLandmarkerOptions {
    public static Builder builder(){return new Builder();}
    public static class Builder {
      public Builder setBaseOptions(BaseOptions b){return this;}
      public Builder setRunningMode(RunningMode m){return this;}
      public Builder setNumHands(int n){return this;}
      public Builder setMinHandDetectionConfidence(float f){return this;}
      public Builder setMinHandPresenceConfidence(float f){return this;}
      public Builder setMinTrackingConfidence(float f){return this;}
      public Builder setResultListener(ResultListener<HandLandmarkerResult,MPImage> l){return this;}
      public Builder setErrorListener(ErrorListener l){return this;}
      public HandLandmarkerOptions build(){return new HandLandmarkerOptions();}
    }
  }
  public static HandLandmarker createFromOptions(Context c,HandLandmarkerOptions o) throws IOException {return new HandLandmarker();}
  public void detectAsync(MPImage img,long ts){}
  public void close(){}
}
