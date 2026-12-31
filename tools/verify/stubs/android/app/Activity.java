package android.app;
public class Activity extends android.content.Context {
  protected void onCreate(android.os.Bundle b){} protected void onPause(){} protected void onResume(){} protected void onDestroy(){}
  public void setContentView(android.view.View v){} public android.view.Window getWindow(){return new android.view.Window();}
  public void requestPermissions(String[] p,int req){} public void onRequestPermissionsResult(int req,String[] p,int[] g){}
  public boolean onKeyDown(int c,android.view.KeyEvent e){return false;} public boolean onKeyUp(int c,android.view.KeyEvent e){return false;}
  public boolean onGenericMotionEvent(android.view.MotionEvent e){return false;}
  public int checkSelfPermission(String p){return 0;} public void runOnUiThread(java.lang.Runnable r){}
}
