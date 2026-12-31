package com.ironvanguard.vr;

import android.opengl.GLES30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Dynamic billboard/quad batch for particles, tracers, decals and HUD textures. */
final class SpriteBatch {
    private static final int STRIDE = 9; // pos3 uv2 rgba4
    private static final int MAX_QUADS = 3000;
    private final float[] data = new float[MAX_QUADS * 6 * STRIDE];
    private final FloatBuffer fb;
    private int verts;
    private final int vbo;
    private int prog, vpLoc, uTexLoc, uUseTexLoc, uAlphaLoc, posLoc, uvLoc, colLoc;

    SpriteBatch() {
        int[] ids = new int[1];
        fb = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        GLES30.glGenBuffers(1, ids, 0);
        vbo = ids[0];
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.length * 4, null, GLES30.GL_DYNAMIC_DRAW);
    }

    void init(int program) {
        prog = program;
        vpLoc = GL.uniform(program, "uViewProj");
        uTexLoc = GL.uniform(program, "uTex");
        uUseTexLoc = GL.uniform(program, "uUseTex");
        uAlphaLoc = GL.uniform(program, "uAlpha");
        posLoc = GL.attrib(program, "aPos");
        uvLoc = GL.attrib(program, "aUV");
        colLoc = GL.attrib(program, "aColor");
    }

    void begin() { verts = 0; }

    void quad(float[] p0, float[] p1, float[] p2, float[] p3, float[] rgba) {
        if (verts + 6 > MAX_QUADS * 6) return;
        v(p0, 0f, 0f, rgba); v(p1, 1f, 0f, rgba); v(p2, 1f, 1f, rgba);
        v(p0, 0f, 0f, rgba); v(p2, 1f, 1f, rgba); v(p3, 0f, 1f, rgba);
    }

    private void v(float[] p, float u, float vv, float[] c) {
        int o = verts * STRIDE;
        data[o] = p[0]; data[o+1] = p[1]; data[o+2] = p[2];
        data[o+3] = u; data[o+4] = vv;
        data[o+5] = c[0]; data[o+6] = c[1]; data[o+7] = c[2]; data[o+8] = c[3];
        verts++;
    }

    void flush(float[] viewProj, int tex, boolean additive, float alpha) {
        if (verts == 0) return;
        GLES30.glUseProgram(prog);
        GLES30.glUniformMatrix4fv(vpLoc, 1, false, viewProj, 0);
        GLES30.glUniform1i(uTexLoc, 0);
        GLES30.glUniform1f(uUseTexLoc, tex != 0 ? 1f : 0f);
        GLES30.glUniform1f(uAlphaLoc, alpha);
        Textures.bindUnit(0, tex);
        GLES30.glDisableVertexAttribArray(3);
        GLES30.glDisableVertexAttribArray(4);
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
        fb.clear();
        fb.put(data, 0, verts * STRIDE).position(0);
        android.opengl.GLES20.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, verts * STRIDE * 4, fb);
        GLES30.glEnableVertexAttribArray(posLoc);
        GLES30.glVertexAttribPointer(posLoc, 3, GLES30.GL_FLOAT, false, STRIDE * 4, 0);
        GLES30.glEnableVertexAttribArray(uvLoc);
        GLES30.glVertexAttribPointer(uvLoc, 2, GLES30.GL_FLOAT, false, STRIDE * 4, 12);
        GLES30.glEnableVertexAttribArray(colLoc);
        GLES30.glVertexAttribPointer(colLoc, 4, GLES30.GL_FLOAT, false, STRIDE * 4, 20);
        GLES30.glEnable(GLES30.GL_BLEND);
        if (additive) GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE);
        else GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA);
        GLES30.glDepthMask(false);
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, verts);
        GLES30.glDepthMask(true);
        GLES30.glDisable(GLES30.GL_BLEND);
        verts = 0;
    }

    void dispose() { GLES30.glDeleteBuffers(1, new int[] {vbo}, 0); }
}
