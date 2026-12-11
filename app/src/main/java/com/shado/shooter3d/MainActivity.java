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
 static class Game extends GLSurfaceView{R r;float sx,sy,lx,ly;int leftId=-1,rightId=-1;Game(Activity a){super(a);setEGLContextClientVersion(2);r=new R();setRenderer(r);setRenderMode(1);}float clamp(float v){return Math.max(-1,Math.min(1,v));}public boolean onTouchEvent(MotionEvent e){int i=e.getActionIndex(),a=e.getActionMasked();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){float x=e.getX(i),y=e.getY(i);int id=e.getPointerId(i);if(x<getWidth()*.48f&&leftId==-1){leftId=id;sx=x;sy=y;}else if(rightId==-1){rightId=id;lx=x;ly=y;}}else if(a==MotionEvent.ACTION_MOVE){if(leftId!=-1){int k=e.findPointerIndex(leftId);if(k>=0){float dx=(e.getX(k)-sx)/72f,dy=(sy-e.getY(k))/72f;float len=(float)Math.sqrt(dx*dx+dy*dy);if(len>1){dx/=len;dy/=len;}r.move(clamp(dx),clamp(dy));}}if(rightId!=-1){int k=e.findPointerIndex(rightId);if(k>=0){float xx=e.getX(k),yy=e.getY(k);r.turn((xx-lx)*.14f,(yy-ly)*.1f);lx=xx;ly=yy;}}}else if(a==MotionEvent.ACTION_POINTER_UP||a==MotionEvent.ACTION_UP){int id=e.getPointerId(i);if(id==leftId){leftId=-1;r.move(0,0);}if(id==rightId)rightId=-1;}else if(a==MotionEvent.ACTION_CANCEL){leftId=-1;rightId=-1;r.move(0,0);}return true;}}
 static class R implements GLSurfaceView.Renderer{float[] pr=new float[16],v=new float[16],m=new float[16],q=new float[16];C c;volatile float mx,mz;float x=0,z=8,yaw=180,pitch=0;void move(float a,float b){mx=Math.max(-1,Math.min(1,a));mz=Math.max(-1,Math.min(1,b));}void turn(float a,float b){yaw-=a;pitch=Math.max(-45,Math.min(45,pitch-b));}
 public void onSurfaceCreated(GL10 g,javax.microedition.khronos.egl.EGLConfig e){GLES20.glClearColor(.4f,.65f,.86f,1);GLES20.glEnable(2929);c=new C();}public void onSurfaceChanged(GL10 g,int w,int h){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(pr,0,68,(float)w/Math.max(1,h),.1f,100);}
 void d(float a,float b,float cc,float sx,float sy,float sz,float red,float green,float blue){Matrix.setIdentityM(m,0);Matrix.translateM(m,0,a,b,cc);Matrix.scaleM(m,0,sx,sy,sz);Matrix.multiplyMM(q,0,v,0,m,0);Matrix.multiplyMM(q,0,pr,0,q,0);c.draw(q,red,green,blue);}
 public void onDrawFrame(GL10 g){GLES20.glClear(16640);float an=(float)Math.toRadians(yaw),fx=(float)Math.sin(an),fz=(float)Math.cos(an);x+=(fx*mz-(float)Math.cos(an)*mx)*.075f;z+=(fz*mz+(float)Math.sin(an)*mx)*.075f;x=Math.max(-21,Math.min(21,x));z=Math.max(-24,Math.min(17,z));float cp=(float)Math.cos(Math.toRadians(pitch)),sp=(float)Math.sin(Math.toRadians(pitch));Matrix.setLookAtM(v,0,x,1.65f,z,x+fx*cp,1.65f+sp,z+fz*cp,0,1,0);
 // CIUDAD MODERNA: plaza central, callejones y edificios de dos niveles.
 d(0,-.3f,-4,48,.5f,54,.35f,.36f,.38f); // base del escenario
 d(0,-.02f,-4,15,.05f,46,.18f,.19f,.21f); // avenida/plaza pavimentada
 d(-9,.02f,-4,4,.12f,46,.57f,.56f,.52f);d(9,.02f,-4,4,.12f,46,.57f,.56f,.52f);
 // juntas y marcas de pavimento
 for(int i=0;i<10;i++){d(-7+i*1.55f,.045f,-2,.035f,.012f,38,.42f,.43f,.44f);}
 // Edificio moderno izquierdo con balcones y ventanales
 d(-15,3.1f,-5,9,6.2f,15,.56f,.58f,.61f);
 d(-15,6.35f,-5,9.2f,.3f,15.2f,.25f,.27f,.3f);
 d(-15,1.5f,-5.02f,9.05f,.22f,15.1f,.34f,.36f,.39f);
 for(int j=0;j<3;j++){float zz=-10+j*5;d(-10.45f,3.5f,zz, .12f,2.2f,.18f,.12f,.2f,.27f);d(-15,3.5f,zz,2.5f,1.7f,.12f,.08f,.22f,.32f);}
 d(-15,5.1f,-5,8.8f,.12f, .18f,.2f,.22f,.24f);
 // Edificio de ladrillo a la derecha, con garaje
 d(15,3.2f,-7,9,6.4f,16,.55f,.23f,.17f);
 d(15,6.55f,-7,9.2f,.35f,16.2f,.25f,.17f,.15f);
 d(15,1.65f,-7,9.05f,.2f,16.1f,.35f,.19f,.15f);
 d(15,1.8f,-1.1f,.15f,2.5f,6,.12f,.16f,.2f);
 d(15,1.65f,-10,5.2f,2.8f,.16f,.24f,.27f,.29f);
 // Ventanas superiores
 for(int j=0;j<2;j++){float zz=-11+j*6;d(12.2f,4.6f,zz,1.55f,1.5f,.14f,.07f,.19f,.28f);d(16.8f,4.6f,zz,1.55f,1.5f,.14f,.07f,.19f,.28f);}
 // Edificios del fondo y callejones laterales
 d(-4,2.6f,-22,7,5.2f,3,.62f,.63f,.62f);d(4,2.6f,-22,7,5.2f,3,.62f,.63f,.62f);
 d(-4,4.9f,-22,7.1f,.25f,3.2f,.3f,.32f,.34f);d(4,4.9f,-22,7.1f,.25f,3.2f,.3f,.32f,.34f);
 d(-20,2.5f,-5,2,5,34,.4f,.42f,.44f);d(20,2.5f,-5,2,5,34,.4f,.42f,.44f);
 // Plaza central y jardin elevado
 d(0,.18f,-5,5.2f,.35f,5.2f,.48f,.49f,.43f);
 d(0,.42f,-5,4.5f,.18f,4.5f,.24f,.39f,.2f);
 d(0,1.65f,-5, .32f,2.5f,.32f,.32f,.19f,.1f);
 d(0,3.05f,-5,2.5f,1.2f,2.5f,.12f,.42f,.13f);
 d(-.9f,3.25f,-5,1.6f,.8f,1.6f,.16f,.5f,.16f);d(.9f,3.2f,-5,1.5f,.9f,1.5f,.1f,.36f,.12f);
 // Escaleras hacia una pasarela del edificio derecho
 for(int i=0;i<7;i++){d(7.2f+i*.45f,.18f+i*.32f,-13-i*.55f,2.4f,.35f,1.1f,.42f,.43f,.44f);}
 d(10.2f,2.45f,-17,4.2f,.3f,2.5f,.38f,.4f,.42f);
 // Pasarela y barandales
 d(10.5f,3.1f,-9,5,.18f,8,.34f,.36f,.39f);
 d(8.1f,3.65f,-9,.12f,1.1f,8,.18f,.2f,.22f);d(12.9f,3.65f,-9,.12f,1.1f,8,.18f,.2f,.22f);
 // Furgoneta al fondo a la izquierda
 d(-7,.85f,-13,2.4f,1.2f,4.4f,.76f,.78f,.78f);
 d(-7,1.65f,-13,2.1f,.75f,2.3f,.2f,.34f,.46f);
 d(-8.25f,.38f,-14.2f,.42f,.42f,.7f,.06f,.06f,.07f);d(-5.75f,.38f,-14.2f,.42f,.42f,.7f,.06f,.06f,.07f);
 d(-8.25f,.38f,-11.8f,.42f,.42f,.7f,.06f,.06f,.07f);d(-5.75f,.38f,-11.8f,.42f,.42f,.7f,.06f,.06f,.07f);
 // Cajas de madera y barreras
 d(-10,.8f,1,2.4f,1.6f,2.2f,.48f,.27f,.12f);d(-10,2.1f,1,2.3f,.08f,2.1f,.58f,.36f,.18f);
 d(-10,.8f,4,2.4f,1.6f,2.2f,.48f,.27f,.12f);d(11,.8f,-1,2.8f,1.6f,2.4f,.48f,.27f,.12f);
 d(0,.55f,3,4.8f,1.1f,.55f,.56f,.58f,.58f);
 d(0,1.15f,2.72f,4.8f,.18f,.08f,.95f,.68f,.12f);
 // Barril rojo y jardineras
 d(12,.7f,3,1.05f,1.4f,1.05f,.72f,.06f,.05f);
 d(-4,.45f,-1,2.2f,.9f,1.5f,.34f,.23f,.13f);d(-4,1.1f,-1,2.1f,.35f,1.4f,.12f,.38f,.13f);
 // Farolas urbanas
 for(int i=0;i<4;i++){float zz=5-i*8;d(-7,.0f,zz,.09f,3.3f,.09f,.15f,.16f,.18f);d(-6.5f,3.2f,zz,.8f,.1f,.15f,.95f,.83f,.5f);d(7,.0f,zz-2,.09f,3.3f,.09f,.15f,.16f,.18f);d(6.5f,3.2f,zz-2,.8f,.1f,.15f,.95f,.83f,.5f);}
 // DETALLE VISUAL ADICIONAL: marcos, cristales, letreros y mobiliario.
 // Ventanas con marcos metálicos en la fachada izquierda
 for(int row=0;row<2;row++){float yy=2.7f+row*2.35f;for(int col=0;col<3;col++){float zz=-10+col*5;d(-10.38f,yy,zz, .16f,1.05f,1.95f,.12f,.14f,.17f);d(-10.27f,yy,zz, .06f,.86f,1.72f,.08f,.27f,.38f);d(-10.22f,yy,zz,.05f,.06f,1.78f,.55f,.62f,.66f);}}
 // Marcos y balcones en el edificio rojo derecho
 for(int col=0;col<3;col++){float zz=-12+col*5;d(10.35f,4.55f,zz, .16f,1.2f,2.05f,.16f,.12f,.11f);d(10.23f,4.55f,zz,.06f,.94f,1.78f,.08f,.25f,.34f);d(10.15f,3.85f,zz,.45f,.1f,2.2f,.22f,.23f,.24f);}
 // Puertas, escaparate y rótulo comercial al frente
 d(15.1f,1.25f,-14.9f,.18f,2.1f,1.55f,.1f,.12f,.15f);
 d(15.0f,2.55f,-14.9f,.12f,.22f,2.2f,.92f,.65f,.18f);
 d(10.3f,2.1f,-15.1f,.12f,1.35f,3.1f,.08f,.28f,.4f);
 d(10.15f,3.05f,-15.1f,.2f,.18f,3.5f,.92f,.65f,.18f);
 // Revestimientos y líneas de fachada
 d(-15,2.15f,-12.55f,9.1f,.12f,.16f,.24f,.27f,.3f);
 d(15,2.15f,-15.05f,9.1f,.12f,.16f,.25f,.27f,.28f);
 d(-15,6.7f,-5,9.35f,.12f,.2f,.72f,.74f,.76f);
 d(15,6.9f,-7,9.35f,.12f,.2f,.78f,.42f,.31f);
 // Faroles con brazos y luminarias más visibles
 for(int i=0;i<3;i++){float zz=2-i*9;d(-6.7f,3.25f,zz,.08f,3.35f,.08f,.16f,.17f,.19f);d(-6.2f,4.85f,zz,.95f,.08f,.08f,.18f,.19f,.2f);d(-5.75f,4.72f,zz,.5f,.16f,.45f,.98f,.86f,.58f);d(6.7f,3.25f,zz-3,.08f,3.35f,.08f,.16f,.17f,.19f);d(6.2f,4.85f,zz-3,.95f,.08f,.08f,.18f,.19f,.2f);d(5.75f,4.72f,zz-3,.5f,.16f,.45f,.98f,.86f,.58f);}
 // Bancas de plaza
 d(-3.8f,.62f,5.8f,2.3f,.16f,.62f,.38f,.2f,.1f);d(-3.8f,.95f,5.8f,2.3f,.45f,.12f,.28f,.16f,.09f);
 d(3.8f,.62f,5.8f,2.3f,.16f,.62f,.38f,.2f,.1f);d(3.8f,.95f,5.8f,2.3f,.45f,.12f,.28f,.16f,.09f);
 // Jardineras, arbustos y árboles pequeños
 for(int i=0;i<4;i++){float zz=7-i*7;d(-8.4f,.35f,zz,1.3f,.7f,1.8f,.34f,.22f,.13f);d(-8.4f,1.25f,zz,1.15f,1.1f,1.55f,.12f,.35f,.16f);d(8.4f,.35f,zz-2,1.3f,.7f,1.8f,.34f,.22f,.13f);d(8.4f,1.25f,zz-2,1.15f,1.1f,1.55f,.14f,.39f,.18f);}
 // Bolardos y señales de tránsito
 for(int i=0;i<4;i++){float zz=5-i*2.2f;d(-5.5f,.55f,zz,.18f,.55f,.18f,.83f,.48f,.12f);d(5.5f,.55f,zz-1,.18f,.55f,.18f,.83f,.48f,.12f);}
 d(-6.1f,2.7f,-19,.12f,1.1f,.12f,.2f,.21f,.22f);d(-6.1f,3.45f,-19,.85f,.55f,.12f,.1f,.32f,.22f);
 // Paso peatonal y señalización de plaza
 for(int i=0;i<6;i++){d(-3.6f+i*1.35f,.055f,10, .78f,.018f,2.4f,.83f,.82f,.72f);}
 d(0,.06f,13,5.5f,.025f,.12f,.92f,.72f,.16f);
 // Tapas de alcantarilla y rejillas
 d(4.7f,.06f,7,.9f,.025f,1.15f,.3f,.31f,.32f);
 for(int i=0;i<5;i++)d(4.35f+i*.18f,.08f,7,.035f,.015f,.95f,.12f,.13f,.14f);
 // Limites exteriores
 d(0,2,-29,42,4,.5f,.32f,.34f,.36f);
 // Open training arena: movement and exploration only.
 }}
 static class C{FloatBuffer b;int p,a,u,col;static float[] V={-0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f};C(){ByteBuffer bb=ByteBuffer.allocateDirect(V.length*4).order(ByteOrder.nativeOrder());b=bb.asFloatBuffer();b.put(V).position(0);String vs="attribute vec4 a;uniform mat4 u;void main(){gl_Position=u*a;}";String fs="precision mediump float;uniform vec4 c;void main(){gl_FragColor=c;}";int s=sh(35633,vs),t=sh(35632,fs);p=GLES20.glCreateProgram();GLES20.glAttachShader(p,s);GLES20.glAttachShader(p,t);GLES20.glLinkProgram(p);a=GLES20.glGetAttribLocation(p,"a");u=GLES20.glGetUniformLocation(p,"u");col=GLES20.glGetUniformLocation(p,"c");}int sh(int t,String s){int n=GLES20.glCreateShader(t);GLES20.glShaderSource(n,s);GLES20.glCompileShader(n);return n;}void draw(float[] m,float r,float g,float bl){GLES20.glUseProgram(p);GLES20.glEnableVertexAttribArray(a);GLES20.glVertexAttribPointer(a,3, GLES20.GL_FLOAT,false,12,b);GLES20.glUniformMatrix4fv(u,1,false,m,0);GLES20.glUniform4f(col,r,g,bl,1);GLES20.glDrawArrays(4,0,V.length/3);GLES20.glDisableVertexAttribArray(a);}}
}