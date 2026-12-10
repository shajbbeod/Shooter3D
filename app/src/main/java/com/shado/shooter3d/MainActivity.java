package com.shado.shooter3d;

import android.app.Activity;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.opengl.GLSurfaceView;
import android.opengl.GLES20;
import android.opengl.Matrix;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.view.Gravity;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        GameView game = new GameView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(game);
        TextView title = new TextView(this);
        title.setText("SHOOTER3D  •  CAMPO DE PRUEBAS");
        title.setTextColor(Color.WHITE);
        title.setTextSize(14);
        title.setShadowLayer(4, 1, 1, Color.BLACK);
        FrameLayout.LayoutParams top = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        top.topMargin = 18;
        root.addView(title, top);
        TextView help = new TextView(this);
        help.setText("IZQUIERDA: MOVER     •     DERECHA: MIRAR");
        help.setTextColor(Color.WHITE);
        help.setTextSize(11);
        help.setShadowLayer(4, 1, 1, Color.BLACK);
        FrameLayout.LayoutParams bottom = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bottom.bottomMargin = 16;
        root.addView(help, bottom);
        setContentView(root);
    }

    static class GameView extends GLSurfaceView {
        final ArenaRenderer renderer;
        float leftX, leftY, rightX, rightY;
        boolean leftActive, rightActive;
        float lastRightX, lastRightY;
        GameView(Activity context) {
            super(context);
            setEGLContextClientVersion(2);
            renderer = new ArenaRenderer();
            setRenderer(renderer);
            setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            int index = e.getActionIndex();
            float x = e.getX(index), y = e.getY(index);
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                if (x < getWidth() * 0.5f && !leftActive) {
                    leftActive = true; leftX = x; leftY = y;
                } else {
                    rightActive = true; lastRightX = x; lastRightY = y;
                }
            } else if (action == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    float px = e.getX(i), py = e.getY(i);
                    if (px < getWidth() * 0.52f && leftActive) {
                        renderer.setMove((px-leftX)/Math.max(1f,getWidth()*0.12f), (leftY-py)/Math.max(1f,getHeight()*0.13f));
                    } else if (rightActive) {
                        float dx = px-lastRightX, dy = py-lastRightY;
                        renderer.look(dx * 0.16f, dy * 0.12f);
                        lastRightX = px; lastRightY = py;
                    }
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
                if (x < getWidth()*0.55f) { leftActive=false; renderer.setMove(0,0); }
                else rightActive=false;
            }
            return true;
        }
    }

    static class ArenaRenderer implements GLSurfaceView.Renderer {
        private final float[] projection = new float[16], view = new float[16], model = new float[16], mvp = new float[16];
        private Cube cube;
        private volatile float moveX, moveZ;
        private float px=0, py=1.65f, pz=7.5f, yaw=180f, pitch=0f;
        void setMove(float x, float z) { moveX=Math.max(-1,Math.min(1,x)); moveZ=Math.max(-1,Math.min(1,z)); }
        void look(float dx,float dy) { yaw += dx; pitch=Math.max(-55,Math.min(55,pitch+dy)); }
        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            GLES20.glClearColor(0.34f,0.49f,0.59f,1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            cube = new Cube();
        }
        @Override public void onSurfaceChanged(GL10 gl,int w,int h) {
            GLES20.glViewport(0,0,w,h);
            Matrix.perspectiveM(projection,0,68f,(float)w/Math.max(1,h),0.1f,100f);
        }
        @Override public void onDrawFrame(GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            float a=(float)Math.toRadians(yaw);
            float forwardX=(float)Math.sin(a), forwardZ=(float)Math.cos(a);
            float rightX=(float)Math.cos(a), rightZ=-(float)Math.sin(a);
            px += (forwardX*moveZ + rightX*moveX)*0.085f;
            pz += (forwardZ*moveZ + rightZ*moveX)*0.085f;
            px=Math.max(-13,Math.min(13,px)); pz=Math.max(-13,Math.min(13,pz));
            float lookYaw=(float)Math.toRadians(yaw), lookPitch=(float)Math.toRadians(pitch);
            float lx=(float)Math.sin(lookYaw)*(float)Math.cos(lookPitch);
            float ly=(float)Math.sin(lookPitch);
            float lz=(float)Math.cos(lookYaw)*(float)Math.cos(lookPitch);
            Matrix.setLookAtM(view,0,px,py,pz,px+lx,py+ly,pz+lz,0,1,0);
            draw(0,-0.2f,0,30,0.3f,30,0.27f,0.31f,0.34f);
            draw(0,1.2f,-15,30,2.5f,0.4f,0.38f,0.42f,0.44f);
            draw(-15,1.2f,0,0.4f,2.5f,30,0.38f,0.42f,0.44f);
            draw(15,1.2f,0,0.4f,2.5f,30,0.38f,0.42f,0.44f);
            draw(-5,0.8f,-4,3,1.6f,2,0.22f,0.34f,0.37f);
            draw(4,0.6f,-7,2,1.2f,3,0.48f,0.40f,0.28f);
            draw(0,1.1f,1,1.5f,2.2f,1.5f,0.28f,0.39f,0.32f);
            draw(-8,0.5f,5,2.5f,1,1.5f,0.45f,0.46f,0.43f);
            draw(8,0.5f,4,2.5f,1,1.5f,0.45f,0.46f,0.43f);
        }
        private void draw(float x,float y,float z,float sx,float sy,float sz,float r,float g,float b) {
            Matrix.setIdentityM(model,0);
            Matrix.translateM(model,0,x,y,z);
            Matrix.scaleM(model,0,sx,sy,sz);
            Matrix.multiplyMM(mvp,0,view,0,model,0);
            Matrix.multiplyMM(mvp,0,projection,0,mvp,0);
            cube.draw(mvp,r,g,b);
        }
    }

    static class Cube {
        private final FloatBuffer vertices;
        private final int program;
        private final int positionHandle, matrixHandle, colorHandle;
        private static final float[] V = {
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f, -0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,
            -0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,-0.5f,0.5f,
            0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f,
            -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, 0.5f,-0.5f,0.5f
        };
        Cube() {
            ByteBuffer bb=ByteBuffer.allocateDirect(V.length*4).order(ByteOrder.nativeOrder());
            vertices=bb.asFloatBuffer(); vertices.put(V).position(0);
            String vs="attribute vec4 aPosition; uniform mat4 uMatrix; void main(){ gl_Position=uMatrix*aPosition; }";
            String fs="precision mediump float; uniform vec4 uColor; void main(){ gl_FragColor=uColor; }";
            int v=shader(GLES20.GL_VERTEX_SHADER,vs), f=shader(GLES20.GL_FRAGMENT_SHADER,fs);
            program=GLES20.glCreateProgram(); GLES20.glAttachShader(program,v); GLES20.glAttachShader(program,f); GLES20.glLinkProgram(program);
            positionHandle=GLES20.glGetAttribLocation(program,"aPosition");
            matrixHandle=GLES20.glGetUniformLocation(program,"uMatrix");
            colorHandle=GLES20.glGetUniformLocation(program,"uColor");
        }
        static int shader(int type,String source) {
            int s=GLES20.glCreateShader(type); GLES20.glShaderSource(s,source); GLES20.glCompileShader(s); return s;
        }
        void draw(float[] matrix,float r,float g,float b) {
            GLES20.glUseProgram(program);
            GLES20.glEnableVertexAttribArray(positionHandle);
            GLES20.glVertexAttribPointer(positionHandle,3,GLES20.GL_FLOAT,false,12,vertices);
            GLES20.glUniformMatrix4fv(matrixHandle,1,false,matrix,0);
            GLES20.glUniform4f(colorHandle,r,g,b,1f);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
            GLES20.glDisableVertexAttribArray(positionHandle);
        }
    }
}
