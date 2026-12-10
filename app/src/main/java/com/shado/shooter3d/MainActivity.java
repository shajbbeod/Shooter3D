package com.shado.shooter3d;
import android.app.*;import android.os.*;import android.view.*;import android.view.WindowManager;import android.opengl.*;import android.widget.*;import android.graphics.Canvas;import android.graphics.Paint;import android.graphics.Typeface;import android.graphics.Color;import android.content.*;import java.nio.*;import javax.microedition.khronos.egl.*;import javax.microedition.khronos.opengles.*;
public class MainActivity extends Activity{
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);FrameLayout f=new FrameLayout(this);f.addView(new Game(this));f.addView(new Hud(this));setContentView(f);}
 static class Hud extends View{Paint p=new Paint(3);Hud(Context c){super(c);setLayerType(1,null);}void box(Canvas c,float a,float b,float d,float e){p.setColor(0xcc081321);c.drawRoundRect(a,b,d,e,10,10,p);}void t(Canvas c,String s,float x,float y,int z,int color){p.setColor(color);p.setTextSize(z);p.setTypeface(Typeface.DEFAULT_BOLD);p.setShadowLayer(3,1,2,Color.BLACK);c.drawText(s,x,y,p);p.clearShadowLayer();}
 protected void onDraw(Canvas raw){float s=Math.min(getWidth()/900f,getHeight()/500f);raw.save();raw.scale(s,s);float w=getWidth()/s,h=getHeight()/s,cx=w/2,cy=h/2;
 box(raw,12,12,210,58);t(raw,"SHOOTER",26,44,27,-1);t(raw,"3D",148,44,27,Color.RED);
 box(raw,12,68,205,126);t(raw,"PUNTUACIÓN   0  |  0",24,94,15,-1);t(raw,"TIEMPO  10:00",24,117,15,-1);
 box(raw,330,12,570,54);t(raw,"OBJETIVO: DOMINA LA ZONA",346,39,16,-1);
 box(raw,w-150,12,w-12,116);p.setColor(0xff455563);raw.drawRect(w-140,22,w-22,106,p);p.setColor(0xff9aa8ad);p.setStrokeWidth(7);raw.drawLine(w-82,24,w-82,104,p);raw.drawLine(w-137,65,w-25,65,p);p.setColor(0xff22d5ff);raw.drawCircle(w-82,65,6,p);
 p.setColor(-1);p.setStrokeWidth(3);raw.drawLine(cx-18,cy,cx-6,cy,p);raw.drawLine(cx+6,cy,cx+18,cy,p);raw.drawLine(cx,cy-18,cx,cy-6,p);raw.drawLine(cx,cy+6,cx,cy+18,p);
 p.setColor(0x66000000);raw.drawCircle(112,h-105,74,p);p.setColor(0xaaeeeeee);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);raw.drawCircle(112,h-105,74,p);p.setStyle(Paint.Style.FILL);p.setColor(0x99ffffff);raw.drawCircle(112,h-105,32,p);
 p.setColor(0x99000000);raw.drawCircle(w-92,h-125,43,p);raw.drawCircle(w-92,h-225,34,p);p.setColor(-1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);raw.drawCircle(w-92,h-225,20,p);raw.drawLine(w-120,h-225,w-64,h-225,p);raw.drawLine(w-92,h-253,w-92,h-197,p);p.setStyle(Paint.Style.FILL);t(raw,"ACCION",w-119,h-118,12,-1);
 box(raw,cx-150,h-80,cx+95,h-20);t(raw,"EXPLORACIÓN",cx-132,h-43,16,-1);
 box(raw,cx-115,h-18,cx+145,h-3);p.setColor(0xff2cdb55);raw.drawRoundRect(cx-62,h-14,cx+112,h-7,4,4,p);t(raw,"HP 100",cx-108,h-5,12,-1);raw.restore();}}
 static class Game extends GLSurfaceView{R r;float sx,sy,lx,ly;boolean left,right;Game(Activity a){super(a);setEGLContextClientVersion(2);r=new R();setRenderer(r);setRenderMode(1);}public boolean onTouchEvent(MotionEvent e){int i=e.getActionIndex(),a=e.getActionMasked();float x=e.getX(i),y=e.getY(i);if(a==0||a==5){if(x<getWidth()*.48&&!left){left=true;sx=x;sy=y;}else{right=true;lx=x;ly=y;}}else if(a==2){for(int n=0;n<e.getPointerCount();n++){float xx=e.getX(n),yy=e.getY(n);if(left&&xx<getWidth()*.5)r.move((xx-sx)/90,(sy-yy)/90);else if(right){r.turn((xx-lx)*.14f,(yy-ly)*.1f);lx=xx;ly=yy;}}}else if(a==1||a==6||a==3){if(x<getWidth()*.5){left=false;r.move(0,0);}else right=false;}return true;}}
 static class R implements GLSurfaceView.Renderer{float[] pr=new float[16],v=new float[16],m=new float[16],q=new float[16];C c;volatile float mx,mz;float x=0,z=8,yaw=180,pitch=0;void move(float a,float b){mx=Math.max(-1,Math.min(1,a));mz=Math.max(-1,Math.min(1,b));}void turn(float a,float b){yaw-=a;pitch=Math.max(-45,Math.min(45,pitch-b));}
 public void onSurfaceCreated(GL10 g,javax.microedition.khronos.egl.EGLConfig e){GLES20.glClearColor(.4f,.65f,.86f,1);GLES20.glEnable(2929);c=new C();}public void onSurfaceChanged(GL10 g,int w,int h){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(pr,0,68,(float)w/Math.max(1,h),.1f,100);}
 void d(float a,float b,float cc,float sx,float sy,float sz,float red,float green,float blue){Matrix.setIdentityM(m,0);Matrix.translateM(m,0,a,b,cc);Matrix.scaleM(m,0,sx,sy,sz);Matrix.multiplyMM(q,0,v,0,m,0);Matrix.multiplyMM(q,0,pr,0,q,0);c.draw(q,red,green,blue);}
 public void onDrawFrame(GL10 g){GLES20.glClear(16640);float an=(float)Math.toRadians(yaw),fx=(float)Math.sin(an),fz=(float)Math.cos(an);x+=(fx*mz+(float)Math.cos(an)*mx)*.075f;z+=(fz*mz-(float)Math.sin(an)*mx)*.075f;x=Math.max(-16,Math.min(16,x));z=Math.max(-16,Math.min(16,z));float cp=(float)Math.cos(Math.toRadians(pitch)),sp=(float)Math.sin(Math.toRadians(pitch));Matrix.setLookAtM(v,0,x,1.65f,z,x+fx*cp,1.65f+sp,z+fz*cp,0,1,0);
 // ZONA URBANA: escenario compacto de calles y edificios.
 d(0,-.25f,-5,36,.35f,42,.22f,.24f,.26f); // suelo asfaltado
 d(0,-.02f,-5,9,.04f,40,.12f,.13f,.14f); // calzada central
 d(-7,.02f,-5,3,.12f,40,.48f,.47f,.42f); d(7,.02f,-5,3,.12f,40,.48f,.47f,.42f); // aceras
 // Líneas viales
 for(int i=0;i<8;i++){d(0,.015f,-22+i*4,.12f,.025f,1.5f,.88f,.78f,.35f);}
 // Fachadas del lado izquierdo
 d(-13,2.4f,-5,7,4.8f,9,.53f,.51f,.46f);
 d(-13,2.4f,-16,7,4.8f,8,.48f,.51f,.54f);
 d(-13,5.05f,-5,7.2f,.25f,9.2f,.28f,.3f,.31f);
 d(-13,5.05f,-16,7.2f,.25f,8.2f,.28f,.3f,.31f);
 // Ventanas y puertas izquierda
 for(int j=0;j<2;j++){float zz=-7-j*11;for(int i=0;i<3;i++){float xx=-15+i*2;d(xx,3.1f,zz,1.15f,1.15f,.12f,.12f,.22f,.29f);d(xx,3.1f,zz-.09f,1.28f,.09f,.08f,.68f,.69f,.64f);}}
 d(-13,1.15f,-.42f,1.7f,2.3f,.16f,.25f,.2f,.16f);
 // Edificios del lado derecho
 d(13,2.6f,-7,7,5.2f,10,.62f,.59f,.52f);
 d(13,2.4f,-18,7,4.8f,8,.48f,.49f,.5f);
 d(13,5.35f,-7,7.2f,.25f,10.2f,.3f,.31f,.32f);
 d(13,4.95f,-18,7.2f,.25f,8.2f,.3f,.31f,.32f);
 for(int j=0;j<2;j++){float zz=-8-j*10;for(int i=0;i<3;i++){float xx=11+i*2;d(xx,3.15f,zz,1.1f,1.25f,.12f,.1f,.2f,.27f);d(xx,3.15f,zz-.08f,1.22f,.08f,.08f,.7f,.68f,.61f);}}
 d(13,1.15f,-1.85f,1.8f,2.3f,.16f,.24f,.2f,.16f);
 // Edificio bajo al fondo, con escaparates
 d(0,2.1f,-24,12,4.2f,2,.56f,.54f,.49f);
 d(-3,1.35f,-22.88f,3.2f,2.5f,.12f,.12f,.24f,.29f);
 d(3,1.35f,-22.88f,3.2f,2.5f,.12f,.12f,.24f,.29f);
 // Contenedor rojo y cajas en una esquina
 d(-8,.85f,-5,3.3f,1.7f,5.8f,.55f,.12f,.09f);
 for(int i=0;i<5;i++){d(-9.55f+i*.65f,.85f,-8, .045f,1.55f,.05f,.72f,.3f,.2f);}
 d(-5.2f,.65f,-10,1.6f,1.3f,1.5f,.39f,.25f,.13f);
 d(-5.2f,1.35f,-10,1.5f,.08f,1.4f,.56f,.39f,.2f);
 // Vehículo estacionado, hecho con volúmenes simples
 d(8,.75f,-3,2.3f,1.05f,4.2f,.72f,.74f,.72f);
 d(8,1.45f,-3.1f,1.85f,.65f,2.25f,.23f,.34f,.4f);
 d(6.82f,.35f,-4.2f,.38f,.42f,.65f,.07f,.07f,.08f);d(9.18f,.35f,-4.2f,.38f,.42f,.65f,.07f,.07f,.08f);
 d(6.82f,.35f,-1.8f,.38f,.42f,.65f,.07f,.07f,.08f);d(9.18f,.35f,-1.8f,.38f,.42f,.65f,.07f,.07f,.08f);
 // Barreras y mobiliario urbano
 d(-2,.55f,-6,2.4f,1.1f,.45f,.58f,.57f,.52f);
 d(2,.55f,-15,2.4f,1.1f,.45f,.58f,.57f,.52f);
 d(9,.5f,-12,1.3f,1,.8f,.4f,.25f,.13f);
 // Farolas
 for(int i=0;i<3;i++){float zz=-4-i*8;d(-5,.0f,zz,.09f,3.4f,.09f,.16f,.17f,.18f);d(-4.5f,3.3f,zz,.75f,.1f,.12f,.95f,.82f,.48f);d(5,.0f,zz-3,.09f,3.4f,.09f,.16f,.17f,.18f);d(4.5f,3.3f,zz-3,.75f,.1f,.12f,.95f,.82f,.48f);}
 // Delimitación exterior de la zona
 d(0,1.5f,-26,36,3,.5f,.32f,.34f,.35f);d(-18,1.5f,-5,.5f,3,42,.32f,.34f,.35f);d(18,1.5f,-5,.5f,3,42,.32f,.34f,.35f);
 // Open training arena: movement and exploration only.
 }}
 static class C{FloatBuffer b;int p,a,u,col;static float[] V={-0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f};C(){ByteBuffer bb=ByteBuffer.allocateDirect(V.length*4).order(ByteOrder.nativeOrder());b=bb.asFloatBuffer();b.put(V).position(0);String vs="attribute vec4 a;uniform mat4 u;void main(){gl_Position=u*a;}";String fs="precision mediump float;uniform vec4 c;void main(){gl_FragColor=c;}";int s=sh(35633,vs),t=sh(35632,fs);p=GLES20.glCreateProgram();GLES20.glAttachShader(p,s);GLES20.glAttachShader(p,t);GLES20.glLinkProgram(p);a=GLES20.glGetAttribLocation(p,"a");u=GLES20.glGetUniformLocation(p,"u");col=GLES20.glGetUniformLocation(p,"c");}int sh(int t,String s){int n=GLES20.glCreateShader(t);GLES20.glShaderSource(n,s);GLES20.glCompileShader(n);return n;}void draw(float[] m,float r,float g,float bl){GLES20.glUseProgram(p);GLES20.glEnableVertexAttribArray(a);GLES20.glVertexAttribPointer(a,3, GLES20.GL_FLOAT,false,12,b);GLES20.glUniformMatrix4fv(u,1,false,m,0);GLES20.glUniform4f(col,r,g,bl,1);GLES20.glDrawArrays(4,0,V.length/3);GLES20.glDisableVertexAttribArray(a);}}
}