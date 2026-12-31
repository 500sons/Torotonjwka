package android.opengl; public class GLES30 {
  public static final int GL_DEPTH_TEST=2929;
  public static final int GL_LEQUAL=515;
  public static final int GL_CULL_FACE=2884;
  public static final int GL_BACK=1029;
  public static final int GL_FRONT=1028;
  public static final int GL_COLOR_BUFFER_BIT=16384;
  public static final int GL_DEPTH_BUFFER_BIT=256;
  public static final int GL_BLEND=3042;
  public static final int GL_SRC_ALPHA=770;
  public static final int GL_ONE=1;
  public static final int GL_ONE_MINUS_SRC_ALPHA=771;
  public static final int GL_TRIANGLES=4;
  public static final int GL_TRIANGLE_STRIP=5;
  public static final int GL_FLOAT=5126;
  public static final int GL_UNSIGNED_INT=5125;
  public static final int GL_ARRAY_BUFFER=34962;
  public static final int GL_ELEMENT_ARRAY_BUFFER=34963;
  public static final int GL_STATIC_DRAW=35044;
  public static final int GL_DYNAMIC_DRAW=35048;
  public static final int GL_TEXTURE_2D=3553;
  public static final int GL_RGBA=6408;
  public static final int GL_UNSIGNED_BYTE=5121;
  public static final int GL_REPEAT=10497;
  public static final int GL_CLAMP_TO_EDGE=33071;
  public static final int GL_LINEAR=9729;
  public static final int GL_NEAREST=9728;
  public static final int GL_TEXTURE_WRAP_S=10242;
  public static final int GL_TEXTURE_WRAP_T=10243;
  public static final int GL_TEXTURE_MIN_FILTER=10241;
  public static final int GL_TEXTURE_MAG_FILTER=10240;
  public static final int GL_FRAMEBUFFER=36160;
  public static final int GL_RENDERBUFFER=36161;
  public static final int GL_DEPTH_COMPONENT24=33190;
  public static final int GL_DEPTH_COMPONENT=6402;
  public static final int GL_DEPTH_ATTACHMENT=36096;
  public static final int GL_COLOR_ATTACHMENT0=36064;
  public static final int GL_DEPTH_COMPONENT16=33189;
  public static final int GL_NONE=0;
  public static final int GL_VERTEX_SHADER=35633;
  public static final int GL_FRAGMENT_SHADER=35632;
  public static final int GL_COMPILE_STATUS=35713;
  public static final int GL_LINK_STATUS=35714;
  public static final int GL_TEXTURE0=33984;
  public static final int GL_SCISSOR_TEST=3089;
public static void glEnable(int c){} public static void glDisable(int c){}
public static void glDepthFunc(int f){} public static void glCullFace(int f){}
public static void glClearColor(float r,float g,float b,float a){} public static void glClear(int m){}
public static void glViewport(int x,int y,int w,int h){} public static void glScissor(int x,int y,int w,int h){}
public static void glBlendFunc(int s,int d){} public static void glDepthMask(boolean b){}
public static void glDrawElements(int mode,int count,int type,int off){}
public static void glDrawArrays(int mode,int first,int count){}
public static void glBindBuffer(int t,int b){} public static void glBufferData(int t,int sz,java.nio.Buffer d,int u){}
public static void glGenBuffers(int n,int[] ids,int off){} public static void glDeleteBuffers(int n,int[] ids,int off){}
public static void glEnableVertexAttribArray(int i){} public static void glDisableVertexAttribArray(int i){}
public static void glVertexAttribPointer(int i,int sz,int t,boolean n,int stride,int off){}
public static int glCreateShader(int t){return 1;} public static void glShaderSource(int s,String src){}
public static void glCompileShader(int s){} public static void glGetShaderiv(int s,int p,int[] o,int off){}
public static String glGetShaderInfoLog(int s){return "";} public static void glDeleteShader(int s){}
public static int glCreateProgram(){return 1;} public static void glAttachShader(int p,int s){}
public static void glLinkProgram(int p){} public static void glGetProgramiv(int p,int k,int[] o,int off){}
public static String glGetProgramInfoLog(int p){return "";} public static void glUseProgram(int p){}
public static int glGetUniformLocation(int p,String n){return 0;} public static int glGetAttribLocation(int p,String n){return 0;}
public static void glUniformMatrix4fv(int loc,int n,boolean t,float[] v,int off){}
public static void glUniform1i(int loc,int v){} public static void glUniform1f(int loc,float v){}
public static void glUniform2f(int loc,float a,float b){} public static void glUniform3f(int loc,float a,float b,float c){}
public static void glUniform3fv(int loc,int n,float[] v,int off){}
public static void glGenTextures(int n,int[] ids,int off){} public static void glDeleteTextures(int n,int[] ids,int off){}
public static void glBindTexture(int t,int tex){} public static void glTexImage2D(int t,int l,int ifmt,int w,int h,int b,int fmt,int type,java.nio.Buffer d){}
public static void glTexParameteri(int t,int p,int v){} public static void glActiveTexture(int t){}
public static void glGenFramebuffers(int n,int[] ids,int off){} public static void glDeleteFramebuffers(int n,int[] ids,int off){}
public static void glBindFramebuffer(int t,int f){}
public static void glFramebufferTexture2D(int t,int a,int tt,int tex,int l){}
public static void glGenRenderbuffers(int n,int[] ids,int off){} public static void glBindRenderbuffer(int t,int r){}
public static void glRenderbufferStorage(int t,int f,int w,int h){}
public static void glFramebufferRenderbuffer(int t,int a,int rt,int r){}
public static void glDrawBuffers(int n,int[] b,int off){} public static void glReadBuffer(int m){}

}
