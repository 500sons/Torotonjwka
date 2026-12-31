package android.view;
public class View {
  public static final int VISIBLE=0, INVISIBLE=4, GONE=8;
  public interface OnTouchListener { boolean onTouch(View v, MotionEvent e); }
  public View(android.content.Context c){}
  public void setBackgroundColor(int c){} public void setBackground(android.graphics.drawable.GradientDrawable d){}
  public void setPadding(int l,int t,int r,int b){}
  public void setVisibility(int v){} public void invalidate(){}
  public void setLayoutParams(ViewGroup.LayoutParams p){} public void setOnTouchListener(OnTouchListener l){}
  public boolean onTouchEvent(MotionEvent e){return false;} protected void onDraw(android.graphics.Canvas c){}
  public int getWidth(){return 0;} public int getHeight(){return 0;} public android.content.Context getContext(){return null;}
}
