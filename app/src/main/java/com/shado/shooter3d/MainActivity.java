package com.shado.shooter3d;
import android.app.*;import android.os.*;import android.view.*;import android.view.WindowManager;import android.opengl.*;import android.widget.*;import android.graphics.Canvas;import android.graphics.Paint;import android.graphics.Typeface;import android.graphics.Color;import android.content.*;import java.nio.*;import javax.microedition.khronos.egl.*;import javax.microedition.khronos.opengles.*;
public class MainActivity extends Activity{
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);FrameLayout f=new FrameLayout(this);Game game=new Game(this);Hud hud=new Hud(this);Selection menu=new Selection(this,game,hud);game.setVisibility(View.GONE);hud.setVisibility(View.GONE);f.addView(game);f.addView(hud);f.addView(menu);setContentView(f);}
 static String primaryWeapon="RIFLE";static String secondaryWeapon="PISTOLA";
 static class Selection extends View{
  Paint p=new Paint(3);Game game;Hud hud;int primary=0,secondary=0;String[] prim={"RIFLE DE ASALTO","SUBFUSIL","ESCOPETA"};String[] sec={"PISTOLA","REVÓLVER","P. AUTOMÁTICA"};
  Selection(Context c,Game g,Hud h){super(c);game=g;hud=h;setLayerType(1,null);android.content.SharedPreferences sp=c.getSharedPreferences("loadout",0);primary=sp.getInt("primary",0);secondary=sp.getInt("secondary",0);}
  void rect(Canvas c,float l,float t,float r,float b,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(l,t,r,b,12,12,p);}
  void txt(Canvas c,String s,float x,float y,int size,int color){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setStyle(Paint.Style.FILL);c.drawText(s,x,y,p);}
  void line(Canvas c,float x1,float y1,float x2,float y2,int color,float sw){p.setColor(color);p.setStrokeWidth(sw);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x1,y1,x2,y2,p);}
  void weapon(Canvas c,float x,float y,int type,int color,float scale){
   c.save();c.translate(x,y);c.scale(scale,scale);p.setColor(color);p.setStyle(Paint.Style.FILL);
   // Silueta ilustrada original del equipamiento, sin marcas reales.
   c.drawRoundRect(0,12,122,24,4,4,p);c.drawRect(23,7,78,13,p);c.drawRoundRect(37,22,52,47,3,3,p);c.drawRect(85,14,132,19,p);
   c.drawRect(6,8,20,15,p);c.drawRect(57,3,67,8,p);
   if(type==0){c.drawRect(77,9,102,13,p);c.drawRect(93,5,110,9,p);c.drawRect(14,22,26,28,p);}
   else if(type==1){c.drawRect(76,5,98,10,p);c.drawRect(96,9,117,13,p);c.drawRect(16,24,29,31,p);}
   else if(type==2){c.drawRect(0,9,30,13,p);c.drawRect(2,5,39,9,p);c.drawRect(42,24,57,42,p);}
   else {c.drawRoundRect(14,9,83,23,4,4,p);c.drawRect(35,22,48,39,p);c.drawRect(82,13,105,18,p);}
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(0xff6e8492);c.drawRoundRect(0,12,122,24,4,4,p);p.setStyle(Paint.Style.FILL);c.restore();
  }
  void soldier(Canvas c){
   // Personaje ilustrado de estilo táctico, dibujado con formas vectoriales.
   p.setColor(0xff172633);c.drawOval(55,165,211,405,p);
   p.setColor(0xffb6a18a);c.drawCircle(133,126,34,p);
   p.setColor(0xff263b49);c.drawArc(97,88,169,150,180,180,true,p);c.drawRoundRect(95,105,171,127,12,12,p);
   p.setColor(0xff354c58);c.drawRoundRect(83,160,183,316,25,25,p);
   p.setColor(0xff1c2d39);c.drawRoundRect(94,180,173,294,12,12,p);
   p.setColor(0xff566b70);c.drawRoundRect(105,186,161,205,5,5,p);c.drawRect(110,218,156,224,p);c.drawRect(110,238,156,244,p);
   p.setColor(0xff263b49);c.drawRoundRect(64,175,104,278,17,17,p);c.drawRoundRect(162,174,199,271,17,17,p);
   p.setColor(0xffb6a18a);c.drawCircle(83,277,13,p);c.drawCircle(183,269,13,p);
   p.setColor(0xff253744);c.drawRoundRect(92,300,130,412,13,13,p);c.drawRoundRect(137,300,174,412,13,13,p);
   p.setColor(0xff111d27);c.drawRoundRect(87,397,132,421,7,7,p);c.drawRoundRect(135,397,181,421,7,7,p);
   line(c,68,235,185,199,0xffb6a18a,13);line(c,185,199,206,205,0xffb6a18a,12);
   weapon(c,91,209,0,0xff26313a,.88f);
  }
  protected void onDraw(Canvas raw){
   float sc=Math.min(getWidth()/900f,getHeight()/500f);raw.save();raw.scale(sc,sc);float w=getWidth()/sc,h=getHeight()/sc;
   // Cielo y patio industrial, en una composición original inspirada en la referencia.
   p.setShader(new android.graphics.LinearGradient(0,0,0,330,0xff4e83b8,0xffc1d3df,android.graphics.Shader.TileMode.CLAMP));raw.drawRect(0,0,w,330,p);p.setShader(null);
   p.setColor(0xff647782);raw.drawRect(0,290,w,500,p);
   p.setColor(0xff82919a);raw.drawRect(0,210,255,330,p);raw.drawRect(640,185,900,330,p);
   p.setColor(0xff354956);raw.drawRect(0,195,255,213,p);raw.drawRect(640,168,900,188,p);
   p.setColor(0xff293d4c);raw.drawRect(690,80,820,190,p);raw.drawRect(720,45,790,80,p);
   p.setColor(0xffa8b6bf);for(int i=0;i<5;i++){raw.drawRect(20+i*48,230,48+i*48,275,p);raw.drawRect(670+i*43,210,696+i*43,252,p);}
   for(int i=0;i<8;i++){p.setColor(i%2==0?0xff74858d:0xff7d8c94);raw.drawRect(i*125,330+i*2,(i+1)*125,500,p);}
   // Franja superior.
   rect(raw,0,0,405,58,0xf00b111c);txt(raw,"‹",24,46,46,Color.WHITE);txt(raw,"Selección de Armas",102,42,29,Color.WHITE);
   // Panel del operador y personaje.
   rect(raw,16,68,245,488,0x33101825);soldier(raw);
   // Paneles de armas estilo referencia.
   rect(raw,250,92,885,234,0xe90b111c);rect(raw,250,260,885,402,0xe90b111c);
   rect(raw,250,80,470,111,0xff171c2b);txt(raw,"Arma Principal",270,105,20,Color.WHITE);
   rect(raw,250,248,480,279,0xff171c2b);txt(raw,"Arma Secundaria",270,273,20,Color.WHITE);
   String[] desc={"Rifle de Asalto","Subfusil","Escopeta"};
   for(int i=0;i<3;i++){float x=265+i*205;rect(raw,x,116,x+194,224,primary==i?0xff514b39:0xff252b3a);if(primary==i){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setColor(0xffffd51e);raw.drawRoundRect(x+2,118,x+192,222,5,5,p);p.setStyle(Paint.Style.FILL);rect(raw,x+160,122,x+185,147,0xffffd51e);txt(raw,"✓",x+165,141,19,0xff20202a);}weapon(raw,x+31,143,i,0xffd8dde0,.95f);txt(raw,desc[i],x+12,213,15,Color.WHITE);}
   for(int i=0;i<3;i++){float x=265+i*205;rect(raw,x,286,x+194,392,secondary==i?0xff514b39:0xff252b3a);if(secondary==i){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setColor(0xffffd51e);raw.drawRoundRect(x+2,288,x+192,390,5,5,p);p.setStyle(Paint.Style.FILL);rect(raw,x+160,292,x+185,317,0xffffd51e);txt(raw,"✓",x+165,311,19,0xff20202a);}weapon(raw,x+38,315,i+3,0xffd8dde0,.72f);txt(raw,sec[i],x+10,379,14,Color.WHITE);}
   // Estadísticas y botón principal.
   rect(raw,18,412,268,490,0xf0121723);txt(raw,"⊕  Daño",30,436,15,Color.WHITE);txt(raw,"◈  Precisión",30,460,15,Color.WHITE);txt(raw,"➤  Velocidad",30,483,15,Color.WHITE);
   for(int j=0;j<3;j++){rect(raw,140,426+j*24,250,434+j*24,0xff3d414b);rect(raw,140,426+j*24,140+(j==0?68:j==1?52:62),434+j*24,0xffffd21c);}
   rect(raw,420,420,760,485,0xfff5c900);txt(raw,"Iniciar Partida   ▶",465,466,29,0xff10121a);
   raw.restore();
  }
  public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP)return true;float sc=Math.min(getWidth()/900f,getHeight()/500f);float x=e.getX()/sc,y=e.getY()/sc;float w=getWidth()/sc,h=getHeight()/sc;
   if(y>=116&&y<=224&&x>=265&&x<265+3*205){primary=Math.max(0,Math.min(2,(int)((x-265)/205)));invalidate();return true;}
   if(y>=286&&y<=392&&x>=265&&x<265+3*205){secondary=Math.max(0,Math.min(2,(int)((x-265)/205)));invalidate();return true;}
   if(x>=420&&x<=760&&y>=420&&y<=490){primaryWeapon=prim[primary];secondaryWeapon=sec[secondary];getContext().getSharedPreferences("loadout",0).edit().putInt("primary",primary).putInt("secondary",secondary).apply();game.setVisibility(View.VISIBLE);hud.setVisibility(View.VISIBLE);setVisibility(View.GONE);}
   return true;
  }
 }
 static class Hud extends View{Paint p=new Paint(3);Hud(Context c){super(c);setLayerType(1,null);}void box(Canvas c,float a,float b,float d,float e){p.setColor(0xcc081321);c.drawRoundRect(a,b,d,e,10,10,p);}void t(Canvas c,String s,float x,float y,int z,int color){p.setColor(color);p.setTextSize(z);p.setTypeface(Typeface.DEFAULT_BOLD);p.setShadowLayer(3,1,2,Color.BLACK);c.drawText(s,x,y,p);p.clearShadowLayer();}
 protected void onDraw(Canvas raw){float s=Math.min(getWidth()/900f,getHeight()/500f);raw.save();raw.scale(s,s);float w=getWidth()/s,h=getHeight()/s,cx=w/2,cy=h/2;
 box(raw,12,12,210,58);t(raw,"SHOOTER",26,44,27,-1);t(raw,"3D",148,44,27,Color.RED);t(raw,primaryWeapon+" / "+secondaryWeapon,235,42,13,-1);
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
 public void onDrawFrame(GL10 g){GLES20.glClear(16640);float an=(float)Math.toRadians(yaw),fx=(float)Math.sin(an),fz=(float)Math.cos(an);x+=(fx*mz-(float)Math.cos(an)*mx)*.075f;z+=(fz*mz+(float)Math.sin(an)*mx)*.075f;x=Math.max(-17,Math.min(17,x));z=Math.max(-26,Math.min(14,z));float floorY=0f;
 // Altura de jugador al subir escaleras dentro del almacén izquierdo.
 if(x>-14.2f&&x<-11.8f&&z<-4.2f&&z>-11.5f)floorY=2.25f*(float)Math.max(0,Math.min(1,(-z-4.2f)/7.3f));
 else if(x>-16.2f&&x<-9.8f&&z<=-11.5f&&z>-12.8f)floorY=2.25f;
 // Escalera del edificio derecho.
 if(x>14.2f&&x<16.2f&&z<-3.0f&&z>-8.9f)floorY=2.3f*(float)Math.max(0,Math.min(1,(-z-3.0f)/5.9f));
 else if(x>12&&x<17&&z<=-9f&&z>-15.8f)floorY=2.3f;
 float cp=(float)Math.cos(Math.toRadians(pitch)),sp=(float)Math.sin(Math.toRadians(pitch));Matrix.setLookAtM(v,0,x,1.65f+floorY,z,x+fx*cp,1.65f+floorY+sp,z+fz*cp,0,1,0);
 // BASE COSTERA INDUSTRIAL: patio de baldosas, almacenes y acantilados.
 // Terreno y patio central
 d(0,-.35f,-4,48,.55f,58,.34f,.35f,.34f);
 d(0,-.02f,-4,30,.08f,40,.48f,.45f,.39f);
 // Baldosas cuadradas del patio
 for(int ix=0;ix<12;ix++){for(int iz=0;iz<15;iz++){float xx=-13.2f+ix*2.4f,zz=-22+iz*2.45f;d(xx,.035f,zz,2.32f,.025f,2.36f,(ix+iz)%2==0?.58f:.51f,(ix+iz)%2==0?.55f:.48f,(ix+iz)%2==0?.47f:.42f);}}
 // Caminos de metal incrustados en el suelo
 d(-7,.075f,-4,.12f,.025f,37,.34f,.36f,.35f);d(7,.075f,-4,.12f,.025f,37,.34f,.36f,.35f);
 d(0,.075f,-14,28,.025f,.14f,.34f,.36f,.35f);d(0,.075f,6,28,.025f,.14f,.34f,.36f,.35f);
 // Almacén de ladrillo a la izquierda, techo plano y zócalos
 // Almacén izquierdo hueco: paredes perimetrales con entrada frontal.
 d(-13,2.1f,-13,8,4.2f,.35f,.48f,.31f,.24f); // pared trasera
 d(-17,2.1f,-5, .35f,4.2f,16,.48f,.31f,.24f);d(-9,2.1f,-5,.35f,4.2f,16,.48f,.31f,.24f);
 d(-15.65f,2.1f,3,2.7f,4.2f,.35f,.48f,.31f,.24f);d(-10.35f,2.1f,3,2.7f,4.2f,.35f,.48f,.31f,.24f); // vano de entrada
 d(-13,4.28f,-5,8.35f,.22f,16.35f,.55f,.56f,.52f);
 d(-13,.12f,-5,7.7f,.18f,15.7f,.39f,.36f,.31f); // suelo interior
 // Segundo piso interior y techo alto
 d(-13,2.28f,-8.5f,7.55f,.18f,8.5f,.42f,.4f,.35f);
 d(-13,4.28f,-5,8.35f,.22f,16.35f,.55f,.56f,.52f);
 // Bandas de ladrillo y marcos de ventanas
 for(int k=0;k<5;k++){float yy=.85f+k*.72f;d(-17.18f,yy,-5,.08f,.055f,16.08f,.39f,.23f,.19f);}
 for(int j=0;j<3;j++){float zz=-10+j*5;d(-8.92f,2.35f,zz,.12f,1.2f,1.65f,.18f,.19f,.17f);d(-8.83f,2.35f,zz,.05f,.94f,1.35f,.19f,.29f,.31f);}
 // Puerta metálica del almacén
 d(-8.88f,1.25f,-1.2f,.14f,2.35f,2.5f,.22f,.25f,.24f);d(-8.78f,1.25f,-1.2f,.05f,2.05f,2.15f,.31f,.36f,.35f);
 // Almacén blanco de chapa al fondo
 d(-1.8f,1.8f,-22,10,3.6f,5,.62f,.62f,.56f);
 d(-1.8f,3.68f,-22,10.3f,.18f,5.3f,.48f,.51f,.49f);
 for(int j=0;j<8;j++)d(-6.3f+j*1.28f,1.8f,-19.42f,.035f,1.6f,.04f,.46f,.47f,.43f);
 d(-1.8f,1.15f,-19.35f,2.2f,2.2f,.12f,.19f,.22f,.21f);
 // Edificio alto de ladrillo a la derecha
 // Almacén derecho de dos niveles, con interior accesible.
 d(13,2.6f,-16,9,5.2f,.35f,.46f,.29f,.23f); // pared posterior
 d(8.5f,2.6f,-9,.35f,5.2f,14,.46f,.29f,.23f);d(17.5f,2.6f,-9,.35f,5.2f,14,.46f,.29f,.23f);
 d(10.6f,2.6f,-2,4.2f,5.2f,.35f,.46f,.29f,.23f);d(16.2f,2.6f,-2,2.6f,5.2f,.35f,.46f,.29f,.23f); // entrada amplia
 d(13,5.28f,-9,9.3f,.24f,14.3f,.57f,.55f,.49f);
 d(13,.12f,-9,8.7f,.18f,13.7f,.38f,.34f,.3f);
 d(13,2.75f,-12.1f,8.5f,.18f,7.5f,.43f,.4f,.35f); // planta alta
 for(int k=0;k<6;k++)d(8.68f,.9f+k*.78f,-9,.08f,.045f,14.08f,.38f,.22f,.18f);
 // Interior del almacén izquierdo: mostrador, cajas y estanterías.
 d(-13,.7f,-1.5f,3.2f,1.2f,.5f,.35f,.24f,.15f);
 d(-15.6f,1.1f,-8,1.4f,2.0f,.5f,.29f,.22f,.15f);
 d(-10.4f,1.1f,-8,1.4f,2.0f,.5f,.29f,.22f,.15f);
 d(-13,1.25f,-11.5f,3.5f,2.5f,.25f,.34f,.25f,.16f);
 // Escalera interior en el almacén izquierdo, sube hacia la planta alta.
 for(int st=0;st<8;st++){float zz=-4.6f-st*.82f,yy=.22f+st*.29f;d(-13,yy,zz,2.2f,.42f,.88f,.42f,.4f,.35f);}
 d(-13,2.45f,-11.3f,3.1f,.18f,3.2f,.44f,.42f,.36f);
 // Barandales de la escalera
 d(-14.05f,1.35f,-7.5f,.09f,2.1f,6.2f,.2f,.22f,.21f);d(-11.95f,1.35f,-7.5f,.09f,2.1f,6.2f,.2f,.22f,.21f);
 // Ventanas interiores y lámparas del primer y segundo piso
 for(int j=0;j<3;j++){float zz=-11+j*4.5f;d(-16.78f,2.4f,zz,.08f,1.1f,1.5f,.12f,.26f,.3f);d(-16.76f,3.6f,zz,.08f,.08f,1.5f,.7f,.67f,.52f);}
 d(-13,3.95f,-6,.7f,.08f,.7f,.95f,.82f,.58f);
 // Interior del edificio derecho: sala, estantes y cajas.
 d(13,.62f,-4.8f,3.2f,1.0f,.55f,.32f,.25f,.18f);
 d(10.3f,1.1f,-11.5f,.6f,2.0f,2.6f,.3f,.25f,.18f);
 d(15.7f,1.1f,-11.5f,.6f,2.0f,2.6f,.3f,.25f,.18f);
 d(13,1.45f,-15.55f,3.2f,2.7f,.18f,.34f,.25f,.17f);
 // Escalera de servicio del edificio derecho y rellano superior
 for(int st=0;st<7;st++){float zz=-3.4f-st*.78f,yy=.22f+st*.34f;d(15.2f,yy,zz,1.7f,.42f,.82f,.4f,.38f,.33f);}
 d(15.2f,2.55f,-9.1f,2.6f,.18f,3.0f,.43f,.4f,.34f);
 // Ventanas y puerta del edificio derecho
 for(int j=0;j<3;j++){float zz=-14+j*4.5f;d(8.38f,3.0f,zz,.12f,1.35f,1.7f,.14f,.16f,.15f);d(8.3f,3.0f,zz,.05f,1.08f,1.42f,.2f,.3f,.34f);}
 d(8.35f,1.35f,-4,.14f,2.5f,1.7f,.18f,.2f,.18f);
 // Edificio bajo al centro con pasillo de conexión
 d(2.5f,1.65f,-11,7,3.3f,5,.55f,.34f,.27f);
 d(2.5f,3.38f,-11,7.3f,.18f,5.3f,.59f,.59f,.53f);
 d(2.5f,1.7f,-8.38f,2.2f,2.1f,.12f,.2f,.25f,.25f);
 // Tejados de chapa corrugada simulados con franjas
 for(int j=0;j<12;j++){float xx=-17.8f+j*.72f;d(xx,4.42f,-5,.035f,.035f,15.7f,.43f,.48f,.46f);}
 for(int j=0;j<12;j++){float xx=8.2f+j*.72f;d(xx,5.42f,-9,.035f,.035f,13.7f,.43f,.47f,.44f);}
 // Muros bajos, pasarelas y barandales del patio
 d(0,1.0f,-17,5.2f,2,1,.45f,.33f,.27f);
 d(0,2.08f,-17,5.3f,.12f,1.1f,.58f,.55f,.48f);
 d(6,.7f,-3,.18f,1.4f,10,.31f,.34f,.33f);d(10,.7f,-3,.18f,1.4f,10,.31f,.34f,.33f);
 d(8,1.42f,-3,4,.12f,10,.43f,.42f,.37f);
 for(int j=0;j<8;j++){float zz=-7+j*1.15f;d(6,1.65f,zz,.08f,.5f,.08f,.25f,.28f,.27f);d(10,1.65f,zz,.08f,.5f,.08f,.25f,.28f,.27f);}
 // Coberturas de hormigón y cajas de suministros
 d(-4,.7f,1,3.5f,1.4f,1.1f,.47f,.46f,.41f);d(4,.6f,5,2.6f,1.2f,1.2f,.42f,.43f,.4f);
 d(-10,.65f,-13,2.1f,1.3f,1.6f,.38f,.29f,.2f);d(-10,1.35f,-13,2.15f,.12f,1.65f,.52f,.39f,.26f);
 d(11,.55f,3,2.4f,1.1f,1.5f,.36f,.4f,.37f);
 // Palés y bidones
 d(-5,.28f,7,2.2f,.5f,1.2f,.4f,.25f,.13f);d(-5,.58f,7,2.1f,.08f,1.1f,.54f,.36f,.2f);
 d(12,.65f,-17,.65f,1.3f,.65f,.25f,.39f,.25f);d(14,.65f,-17,.65f,1.3f,.65f,.64f,.32f,.12f);
 // Grandes rocas costeras a los lados y detrás: bloques escalonados
 d(-20,2.0f,-18,5,4,8,.52f,.53f,.51f);d(-21,4.4f,-20,4,3.4f,5,.59f,.59f,.56f);d(-17,3.4f,-23,5,3,5,.55f,.56f,.53f);
 d(20,2.0f,-18,5,4,8,.52f,.53f,.51f);d(21,4.4f,-20,4,3.4f,5,.59f,.59f,.56f);d(17,3.4f,-23,5,3,5,.55f,.56f,.53f);
 d(-20,1.6f,3,5,3.2f,7,.49f,.5f,.48f);d(20,1.6f,3,5,3.2f,7,.49f,.5f,.48f);
 // Rocas adicionales formando el perímetro natural
 for(int j=0;j<5;j++){float zz=-24+j*5;d(-22,2.1f,zz,3.5f,3.8f,4.5f,.54f,.55f,.52f);d(22,2.1f,zz,3.5f,3.8f,4.5f,.54f,.55f,.52f);}
 // Mar al fondo, franja azul en el horizonte
 d(0,-.2f,-31,80,.25f,3,.12f,.28f,.39f);
 d(0,1.2f,-32,80,2,.25f,.16f,.35f,.47f);
 // Faros industriales y postes de luz
 for(int j=0;j<3;j++){float zz=-16+j*10;d(-6,.0f,zz,.1f,4.2f,.1f,.18f,.19f,.18f);d(-5.3f,4.0f,zz,.9f,.1f,.1f,.91f,.83f,.59f);d(6,.0f,zz-3,.1f,4.2f,.1f,.18f,.19f,.18f);d(5.3f,4.0f,zz-3,.9f,.1f,.1f,.91f,.83f,.59f);}
 // Límites exteriores y acantilados
 d(0,1.7f,-30,46,3.4f,.7f,.42f,.44f,.42f);
 // Open training arena: movement and exploration only.
 }}
 static class C{FloatBuffer b;int p,a,u,col;static float[] V={-0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,0.5f,-0.5f,-0.5f,-0.5f,-0.5f,-0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,-0.5f,0.5f,0.5f,0.5f,-0.5f,0.5f,0.5f};C(){ByteBuffer bb=ByteBuffer.allocateDirect(V.length*4).order(ByteOrder.nativeOrder());b=bb.asFloatBuffer();b.put(V).position(0);String vs="attribute vec4 a;uniform mat4 u;void main(){gl_Position=u*a;}";String fs="precision mediump float;uniform vec4 c;void main(){gl_FragColor=c;}";int s=sh(35633,vs),t=sh(35632,fs);p=GLES20.glCreateProgram();GLES20.glAttachShader(p,s);GLES20.glAttachShader(p,t);GLES20.glLinkProgram(p);a=GLES20.glGetAttribLocation(p,"a");u=GLES20.glGetUniformLocation(p,"u");col=GLES20.glGetUniformLocation(p,"c");}int sh(int t,String s){int n=GLES20.glCreateShader(t);GLES20.glShaderSource(n,s);GLES20.glCompileShader(n);return n;}void draw(float[] m,float r,float g,float bl){GLES20.glUseProgram(p);GLES20.glEnableVertexAttribArray(a);GLES20.glVertexAttribPointer(a,3, GLES20.GL_FLOAT,false,12,b);GLES20.glUniformMatrix4fv(u,1,false,m,0);GLES20.glUniform4f(col,r,g,bl,1);GLES20.glDrawArrays(4,0,V.length/3);GLES20.glDisableVertexAttribArray(a);}}
}