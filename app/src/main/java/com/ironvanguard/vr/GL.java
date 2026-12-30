package com.ironvanguard.vr;

import android.opengl.GLES30;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

/** OpenGL helpers: shader compilation, GPU meshes, procedural geometry builder, framebuffers. */
final class GL {
    private static final String TAG = "VanguardGL";
    static final int STRIDE = 14; // pos3 norm3 uv2 col3 mat2
    private GL() {}

    static int compile(int type, String src) {
        int id = GLES30.glCreateShader(type);
        GLES30.glShaderSource(id, src);
        GLES30.glCompileShader(id);
        int[] ok = new int[1];
        GLES30.glGetShaderiv(id, GLES30.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            Log.e(TAG, "Shader compile error: " + GLES30.glGetShaderInfoLog(id));
            throw new RuntimeException("Shader compile failed: " + GLES30.glGetShaderInfoLog(id));
        }
        return id;
    }

    static int program(String vert, String frag) {
        int vs = compile(GLES30.GL_VERTEX_SHADER, vert);
        int fs = compile(GLES30.GL_FRAGMENT_SHADER, frag);
        int p = GLES30.glCreateProgram();
        GLES30.glAttachShader(p, vs);
        GLES30.glAttachShader(p, fs);
        GLES30.glLinkProgram(p);
        int[] ok = new int[1];
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0);
        GLES30.glDeleteShader(vs);
        GLES30.glDeleteShader(fs);
        if (ok[0] == 0) {
            Log.e(TAG, "Program link error: " + GLES30.glGetProgramInfoLog(p));
            throw new RuntimeException("Program link failed: " + GLES30.glGetProgramInfoLog(p));
        }
        return p;
    }

    static int uniform(int p, String name) { return GLES30.glGetUniformLocation(p, name); }
    static int attrib(int p, String name) { return GLES30.glGetAttribLocation(p, name); }

    static int texture(int width, int height, int[] pixels, boolean repeat, boolean linear) {
        int[] tex = new int[1];
        GLES30.glGenTextures(1, tex, 0);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0]);
        if (pixels != null) {
            ByteBuffer bb = ByteBuffer.allocateDirect(pixels.length * 4).order(ByteOrder.nativeOrder());
            bb.asIntBuffer().put(pixels);
            bb.position(0);
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, width, height, 0,
                    GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, bb);
        } else {
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, width, height, 0,
                    GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null);
        }
        int wrap = repeat ? GLES30.GL_REPEAT : GLES30.GL_CLAMP_TO_EDGE;
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap);
        int filter = linear ? GLES30.GL_LINEAR : GLES30.GL_NEAREST;
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, filter);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, filter);
        return tex[0];
    }

    static float[] color(int hex) {
        return new float[] {
            ((hex >> 16) & 255) / 255f,
            ((hex >> 8) & 255) / 255f,
            (hex & 255) / 255f
        };
    }

    /** Static GPU mesh with interleaved vertex data. */
    static final class Mesh {
        public final int vbo, ibo, count;
        public Mesh(float[] verts, int[] indices) {
            count = indices.length;
            int[] ids = new int[2];
            GLES30.glGenBuffers(2, ids, 0);
            vbo = ids[0]; ibo = ids[1];
            FloatBuffer vb = ByteBuffer.allocateDirect(verts.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            vb.put(verts).position(0);
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.length * 4, vb, GLES30.GL_STATIC_DRAW);
            IntBuffer ib = ByteBuffer.allocateDirect(indices.length * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            ib.put(indices).position(0);
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo);
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.length * 4, ib, GLES30.GL_STATIC_DRAW);
        }
        public void bind(int posLoc, int normLoc, int uvLoc, int colLoc, int matLoc) {
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo);
            int strideBytes = STRIDE * 4;
            if (posLoc >= 0) { GLES30.glEnableVertexAttribArray(posLoc); GLES30.glVertexAttribPointer(posLoc, 3, GLES30.GL_FLOAT, false, strideBytes, 0); }
            if (normLoc >= 0) { GLES30.glEnableVertexAttribArray(normLoc); GLES30.glVertexAttribPointer(normLoc, 3, GLES30.GL_FLOAT, false, strideBytes, 12); }
            if (uvLoc >= 0) { GLES30.glEnableVertexAttribArray(uvLoc); GLES30.glVertexAttribPointer(uvLoc, 2, GLES30.GL_FLOAT, false, strideBytes, 24); }
            if (colLoc >= 0) { GLES30.glEnableVertexAttribArray(colLoc); GLES30.glVertexAttribPointer(colLoc, 3, GLES30.GL_FLOAT, false, strideBytes, 32); }
            if (matLoc >= 0) { GLES30.glEnableVertexAttribArray(matLoc); GLES30.glVertexAttribPointer(matLoc, 2, GLES30.GL_FLOAT, false, strideBytes, 44); }
        }
        public void draw() { GLES30.glDrawElements(GLES30.GL_TRIANGLES, count, GLES30.GL_UNSIGNED_INT, 0); }
        public void dispose() { GLES30.glDeleteBuffers(2, new int[] {vbo, ibo}, 0); }
    }

    /** Offscreen color/depth target for shadow maps and VR eye rendering. */
    static final class Framebuffer {
        public final int fbo, colorTex, depthTex, width, height;
        public Framebuffer(int w, int h, boolean withColor, boolean depthTexture) {
            width = w; height = h;
            int[] ids = new int[1];
            GLES30.glGenFramebuffers(1, ids, 0);
            fbo = ids[0];
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo);
            colorTex = withColor ? GL.texture(w, h, null, false, true) : 0;
            if (withColor) GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
                    GLES30.GL_TEXTURE_2D, colorTex, 0);
            if (depthTexture) {
                GLES30.glGenTextures(1, ids, 0);
                depthTex = ids[0];
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, depthTex);
                GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24, w, h, 0,
                        GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null);
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST);
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST);
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
                GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
                        GLES30.GL_TEXTURE_2D, depthTex, 0);
            } else {
                GLES30.glGenRenderbuffers(1, ids, 0);
                int rb = ids[0];
                GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, rb);
                GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, w, h);
                GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
                        GLES30.GL_RENDERBUFFER, rb);
                depthTex = 0;
            }
            if (!withColor) {
                GLES30.glDrawBuffers(1, new int[] {GLES30.GL_NONE}, 0);
                GLES30.glReadBuffer(GLES30.GL_NONE);
            }
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
        }
        public void bind() {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo);
            GLES30.glViewport(0, 0, width, height);
        }
    }

    /** Builds composite triangle meshes out of primitives with per-vertex color & material. */
    static final class MeshBuilder {
        private float[] verts = new float[STRIDE * 2048];
        private int vCount = 0;
        private int[] indices = new int[3072];
        private int iCount = 0;
        private final List<float[]> stack = new ArrayList<>();
        private float[] cur = Math3D.identity();

        public MeshBuilder() { stack.add(cur); }

        public void push() { stack.add(cur.clone()); }
        public void pop() { stack.remove(stack.size() - 1); cur = stack.get(stack.size() - 1); }
        public void translate(float x, float y, float z) { cur = Math3D.mul(cur, Math3D.translation(x, y, z)); }
        public void rotateX(float r) { cur = Math3D.mul(cur, Math3D.rotX(r)); }
        public void rotateY(float r) { cur = Math3D.mul(cur, Math3D.rotY(r)); }
        public void rotateZ(float r) { cur = Math3D.mul(cur, Math3D.rotZ(r)); }
        public void scale(float x, float y, float z) { cur = Math3D.mul(cur, Math3D.scaling(x, y, z)); }
        public void loadIdentity() { cur = Math3D.identity(); }

        private void ensure(int addV, int addI) {
            if ((vCount + addV) * STRIDE > verts.length) {
                float[] nv = new float[Math.max(verts.length * 2, (vCount + addV) * STRIDE)];
                System.arraycopy(verts, 0, nv, 0, vCount * STRIDE);
                verts = nv;
            }
            if (iCount + addI > indices.length) {
                int[] ni = new int[Math.max(indices.length * 2, iCount + addI)];
                System.arraycopy(indices, 0, ni, 0, iCount);
                indices = ni;
            }
        }

        private void vertex(float x, float y, float z, float nx, float ny, float nz,
                            float u, float v, float[] col, float metallic, float emissive) {
            int o = vCount * STRIDE;
            verts[o]   = cur[0]*x + cur[4]*y + cur[8]*z + cur[12];
            verts[o+1] = cur[1]*x + cur[5]*y + cur[9]*z + cur[13];
            verts[o+2] = cur[2]*x + cur[6]*y + cur[10]*z + cur[14];
            float tx = cur[0]*nx + cur[4]*ny + cur[8]*nz;
            float ty = cur[1]*nx + cur[5]*ny + cur[9]*nz;
            float tz = cur[2]*nx + cur[6]*ny + cur[10]*nz;
            float l = (float) Math.sqrt(tx*tx + ty*ty + tz*tz);
            if (l > 1e-6f) { tx /= l; ty /= l; tz /= l; }
            verts[o+3] = tx; verts[o+4] = ty; verts[o+5] = tz;
            verts[o+6] = u; verts[o+7] = v;
            verts[o+8] = col[0]; verts[o+9] = col[1]; verts[o+10] = col[2];
            verts[o+11] = metallic; verts[o+12] = emissive;
            vCount++;
        }

        private void tri(int a, int b, int c) {
            indices[iCount++] = a; indices[iCount++] = b; indices[iCount++] = c;
        }

        public void quad(float[] p0, float[] p1, float[] p2, float[] p3, float[] n,
                         float u0, float v0, float u1, float v1, float[] col, float metal, float emis) {
            ensure(4, 6);
            int b = vCount;
            vertex(p0[0],p0[1],p0[2], n[0],n[1],n[2], u0,v0, col, metal, emis);
            vertex(p1[0],p1[1],p1[2], n[0],n[1],n[2], u1,v0, col, metal, emis);
            vertex(p2[0],p2[1],p2[2], n[0],n[1],n[2], u1,v1, col, metal, emis);
            vertex(p3[0],p3[1],p3[2], n[0],n[1],n[2], u0,v1, col, metal, emis);
            tri(b, b+1, b+2); tri(b, b+2, b+3);
        }

        public void box(float cx, float cy, float cz, float sx, float sy, float sz,
                        float[] col, float metal, float emis) {
            ensure(24, 36);
            float hx = sx*0.5f, hy = sy*0.5f, hz = sz*0.5f;
            float x0 = cx-hx, x1 = cx+hx, y0 = cy-hy, y1 = cy+hy, z0 = cz-hz, z1 = cz+hz;
            int b = vCount;
            // +Z
            vertex(x0,y0,z1, 0,0,1, 0,0, col,metal,emis); vertex(x1,y0,z1, 0,0,1, sx,0, col,metal,emis);
            vertex(x1,y1,z1, 0,0,1, sx,sy, col,metal,emis); vertex(x0,y1,z1, 0,0,1, 0,sy, col,metal,emis);
            // -Z
            vertex(x1,y0,z0, 0,0,-1, 0,0, col,metal,emis); vertex(x0,y0,z0, 0,0,-1, sx,0, col,metal,emis);
            vertex(x0,y1,z0, 0,0,-1, sx,sy, col,metal,emis); vertex(x1,y1,z0, 0,0,-1, 0,sy, col,metal,emis);
            // +X
            vertex(x1,y0,z1, 1,0,0, 0,0, col,metal,emis); vertex(x1,y0,z0, 1,0,0, sz,0, col,metal,emis);
            vertex(x1,y1,z0, 1,0,0, sz,sy, col,metal,emis); vertex(x1,y1,z1, 1,0,0, 0,sy, col,metal,emis);
            // -X
            vertex(x0,y0,z0, -1,0,0, 0,0, col,metal,emis); vertex(x0,y0,z1, -1,0,0, sz,0, col,metal,emis);
            vertex(x0,y1,z1, -1,0,0, sz,sy, col,metal,emis); vertex(x0,y1,z0, -1,0,0, 0,sy, col,metal,emis);
            // +Y
            vertex(x0,y1,z1, 0,1,0, 0,0, col,metal,emis); vertex(x1,y1,z1, 0,1,0, sx,0, col,metal,emis);
            vertex(x1,y1,z0, 0,1,0, sx,sz, col,metal,emis); vertex(x0,y1,z0, 0,1,0, 0,sz, col,metal,emis);
            // -Y
            vertex(x0,y0,z0, 0,-1,0, 0,0, col,metal,emis); vertex(x1,y0,z0, 0,-1,0, sx,0, col,metal,emis);
            vertex(x1,y0,z1, 0,-1,0, sx,sz, col,metal,emis); vertex(x0,y0,z1, 0,-1,0, 0,sz, col,metal,emis);
            for (int f = 0; f < 6; f++) {
                int o = b + f*4;
                tri(o, o+1, o+2); tri(o, o+2, o+3);
            }
        }

        /** Cylinder along chosen axis ('X','Y','Z'), supports cones via rTop=0. */
        public void cylinder(float cx, float cy, float cz, float rBottom, float rTop,
                             float length, int segs, char axis, float[] col, float metal, float emis) {
            ensure((segs+1)*4, segs*12);
            int b = vCount;
            float half = length * 0.5f;
            for (int i = 0; i <= segs; i++) {
                float a = Math3D.TAU * i / segs;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float slope = (rBottom - rTop) / Math.max(length, 1e-4f);
                for (int end = 0; end < 2; end++) {
                    float r = end == 0 ? rBottom : rTop;
                    float t = end == 0 ? -half : half;
                    float px, py, pz, nx, ny, nz;
                    if (axis == 'Y') {
                        px = cx + ca*r; py = cy + t; pz = cz + sa*r;
                        nx = ca; ny = slope; nz = sa;
                    } else if (axis == 'X') {
                        px = cx + t; py = cy + ca*r; pz = cz + sa*r;
                        nx = slope; ny = ca; nz = sa;
                    } else {
                        px = cx + ca*r; py = cy + sa*r; pz = cz + t;
                        nx = ca; ny = sa; nz = slope;
                    }
                    vertex(px, py, pz, nx, ny, nz, i/(float)segs, end, col, metal, emis);
                }
            }
            for (int i = 0; i < segs; i++) {
                int o = b + i*2;
                tri(o, o+1, o+3); tri(o, o+3, o+2);
            }
            // Caps
            for (int end = 0; end < 2; end++) {
                float r = end == 0 ? rBottom : rTop;
                if (r <= 0.0001f) continue;
                float t = end == 0 ? -half : half;
                float sign = end == 0 ? -1f : 1f;
                int center = vCount;
                float[] n = axis == 'Y' ? new float[]{0,sign,0} : (axis == 'X' ? new float[]{sign,0,0} : new float[]{0,0,sign});
                float[] c = axis == 'Y' ? new float[]{cx,cy+t,cz} : (axis == 'X' ? new float[]{cx+t,cy,cz} : new float[]{cx,cy,cz+t});
                vertex(c[0],c[1],c[2], n[0],n[1],n[2], 0.5f,0.5f, col, metal, emis);
                int start = vCount;
                for (int i = 0; i <= segs; i++) {
                    float a = Math3D.TAU * i / segs;
                    float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                    float px, py, pz;
                    if (axis == 'Y') { px = cx+ca*r; py = cy+t; pz = cz+sa*r; }
                    else if (axis == 'X') { px = cx+t; py = cy+ca*r; pz = cz+sa*r; }
                    else { px = cx+ca*r; py = cy+sa*r; pz = cz+t; }
                    vertex(px,py,pz, n[0],n[1],n[2], 0.5f+ca*0.5f, 0.5f+sa*0.5f, col, metal, emis);
                }
                for (int i = 0; i < segs; i++) {
                    if (end == 0) tri(center, start+i, start+i+1);
                    else tri(center, start+i+1, start+i);
                }
            }
        }

        public void sphere(float cx, float cy, float cz, float r, int segs, int rings,
                           float[] col, float metal, float emis) {
            ensure((segs+1)*(rings+1), segs*rings*6);
            int b = vCount;
            for (int j = 0; j <= rings; j++) {
                float phi = Math3D.PI * j / rings;
                float sp = (float) Math.sin(phi), cp = (float) Math.cos(phi);
                for (int i = 0; i <= segs; i++) {
                    float th = Math3D.TAU * i / segs;
                    float nx = sp * (float) Math.cos(th), ny = cp, nz = sp * (float) Math.sin(th);
                    vertex(cx+nx*r, cy+ny*r, cz+nz*r, nx,ny,nz, i/(float)segs, j/(float)rings, col, metal, emis);
                }
            }
            for (int j = 0; j < rings; j++) {
                for (int i = 0; i < segs; i++) {
                    int o = b + j*(segs+1) + i;
                    tri(o, o+1, o+segs+1);
                    tri(o+1, o+segs+2, o+segs+1);
                }
            }
        }

        public Mesh build() {
            float[] v = new float[vCount * STRIDE];
            System.arraycopy(verts, 0, v, 0, v.length);
            int[] idx = new int[iCount];
            System.arraycopy(indices, 0, idx, 0, iCount);
            return new Mesh(v, idx);
        }
    }
}
