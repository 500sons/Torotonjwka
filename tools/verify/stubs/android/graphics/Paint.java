package android.graphics;
public class Paint {
  public static final int ANTI_ALIAS_FLAG=1;
  public enum Style { FILL, STROKE }
  public enum Align { LEFT, CENTER, RIGHT }
  public Paint(){} public Paint(int f){}
  public void setStyle(Style s){} public void setColor(int c){} public void setStrokeWidth(float w){}
  public void setTextSize(float s){} public void setTextAlign(Align a){}
}
