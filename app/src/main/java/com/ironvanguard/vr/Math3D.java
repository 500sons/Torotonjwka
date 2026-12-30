package com.ironvanguard.vr;

/**
 * Column-major 4x4 matrix math (OpenGL convention) and small 3D vector helpers.
 * All float[] matrices have length 16, all float[] vectors have length 3.
 */
final class Math3D {
    static final float PI = 3.141592653589793f;
    static final float DEG = PI / 180f;
    static final float TAU = PI * 2f;

    private Math3D() {}

    static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    static float smoothstep(float a, float b, float x) {
        float t = clamp((x - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }
    static float wrapAngle(float a) {
        return ((a + PI) % TAU + TAU) % TAU - PI;
    }
    static float lerpAngle(float a, float b, float t) {
        return a + wrapAngle(b - a) * t;
    }

    static float[] v3(float x, float y, float z) { return new float[] {x, y, z}; }
    static void set3(float[] v, float x, float y, float z) { v[0] = x; v[1] = y; v[2] = z; }
    static void add3(float[] a, float[] b) { a[0] += b[0]; a[1] += b[1]; a[2] += b[2]; }
    static void sub3(float[] out, float[] a, float[] b) {
        out[0] = a[0] - b[0]; out[1] = a[1] - b[1]; out[2] = a[2] - b[2];
    }
    static void scale3(float[] v, float s) { v[0] *= s; v[1] *= s; v[2] *= s; }
    static float dot3(float[] a, float[] b) { return a[0]*b[0] + a[1]*b[1] + a[2]*b[2]; }
    static void cross3(float[] out, float[] a, float[] b) {
        float x = a[1]*b[2] - a[2]*b[1];
        float y = a[2]*b[0] - a[0]*b[2];
        float z = a[0]*b[1] - a[1]*b[0];
        out[0] = x; out[1] = y; out[2] = z;
    }
    static float len3(float[] a) { return (float) Math.sqrt(dot3(a, a)); }
    static void normalize3(float[] a) {
        float l = len3(a);
        if (l > 1e-6f) scale3(a, 1f / l); else { a[0] = 0; a[1] = 0; a[2] = -1; }
    }
    static void lerp3(float[] out, float[] a, float[] b, float t) {
        out[0] = lerp(a[0], b[0], t); out[1] = lerp(a[1], b[1], t); out[2] = lerp(a[2], b[2], t);
    }
    static float dist3(float[] a, float[] b) {
        float dx = a[0]-b[0], dy = a[1]-b[1], dz = a[2]-b[2];
        return (float) Math.sqrt(dx*dx + dy*dy + dz*dz);
    }

    static float[] identity() {
        float[] m = new float[16];
        m[0] = m[5] = m[10] = m[15] = 1f;
        return m;
    }

    /** Returns a * b (column-major). */
    static float[] mul(float[] a, float[] b) {
        float[] o = new float[16];
        for (int c = 0; c < 4; c++) {
            float b0 = b[c*4], b1 = b[c*4+1], b2 = b[c*4+2], b3 = b[c*4+3];
            o[c*4+0] = a[0]*b0 + a[4]*b1 + a[8]*b2  + a[12]*b3;
            o[c*4+1] = a[1]*b0 + a[5]*b1 + a[9]*b2  + a[13]*b3;
            o[c*4+2] = a[2]*b0 + a[6]*b1 + a[10]*b2 + a[14]*b3;
            o[c*4+3] = a[3]*b0 + a[7]*b1 + a[11]*b2 + a[15]*b3;
        }
        return o;
    }

    static float[] translation(float x, float y, float z) {
        float[] m = identity();
        m[12] = x; m[13] = y; m[14] = z;
        return m;
    }

    static float[] scaling(float x, float y, float z) {
        float[] m = identity();
        m[0] = x; m[5] = y; m[10] = z;
        return m;
    }

    static float[] rotX(float r) {
        float[] m = identity();
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        m[5] = c; m[6] = s; m[9] = -s; m[10] = c;
        return m;
    }

    static float[] rotY(float r) {
        float[] m = identity();
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        m[0] = c; m[2] = -s; m[8] = s; m[10] = c;
        return m;
    }

    static float[] rotZ(float r) {
        float[] m = identity();
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        m[0] = c; m[1] = s; m[4] = -s; m[5] = c;
        return m;
    }

    static float[] perspective(float fovY, float aspect, float near, float far) {
        float f = 1f / (float) Math.tan(fovY * 0.5f);
        float[] m = new float[16];
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1f;
        m[14] = (2f * far * near) / (near - far);
        return m;
    }

    static float[] ortho(float l, float r, float b, float t, float n, float f) {
        float[] m = identity();
        m[0] = 2f / (r - l);
        m[5] = 2f / (t - b);
        m[10] = -2f / (f - n);
        m[12] = -(r + l) / (r - l);
        m[13] = -(t + b) / (t - b);
        m[14] = -(f + n) / (f - n);
        return m;
    }

    /** Camera view matrix for eye at (ex,ey,ez) looking with yaw/pitch (radians). */
    static float[] view(float[] eye, float yaw, float pitch, float roll) {
        float[] m = rotX(-pitch);
        m = mul(m, rotY(-yaw));
        m = mul(m, rotZ(-roll));
        m = mul(m, translation(-eye[0], -eye[1], -eye[2]));
        return m;
    }

    /** Forward unit vector for yaw/pitch (yaw 0 = -Z). */
    static void forward(float[] out, float yaw, float pitch) {
        float cp = (float) Math.cos(pitch);
        out[0] = -(float) Math.sin(yaw) * cp;
        out[1] = (float) Math.sin(pitch);
        out[2] = -(float) Math.cos(yaw) * cp;
    }

    static void right(float[] out, float yaw) {
        out[0] = (float) Math.cos(yaw);
        out[1] = 0f;
        out[2] = -(float) Math.sin(yaw);
    }

    /** Transform point by matrix (full homogeneous divide). */
    static float[] transform(float[] m, float x, float y, float z) {
        float w = m[3]*x + m[7]*y + m[11]*z + m[15];
        if (Math.abs(w) < 1e-7f) w = 1e-7f;
        return new float[] {
            (m[0]*x + m[4]*y + m[8]*z + m[12]) / w,
            (m[1]*x + m[5]*y + m[9]*z + m[13]) / w,
            (m[2]*x + m[6]*y + m[10]*z + m[14]) / w
        };
    }

    static float[] invert(float[] m) {
        float[] inv = new float[16];
        float a00=m[0], a01=m[1], a02=m[2], a03=m[3];
        float a10=m[4], a11=m[5], a12=m[6], a13=m[7];
        float a20=m[8], a21=m[9], a22=m[10], a23=m[11];
        float a30=m[12], a31=m[13], a32=m[14], a33=m[15];
        float b00 = a00*a11 - a01*a10, b01 = a00*a12 - a02*a10, b02 = a00*a13 - a03*a10;
        float b03 = a01*a12 - a02*a11, b04 = a01*a13 - a03*a11, b05 = a02*a13 - a03*a12;
        float b06 = a20*a31 - a21*a30, b07 = a20*a32 - a22*a30, b08 = a20*a33 - a23*a30;
        float b09 = a21*a32 - a22*a31, b10 = a21*a33 - a23*a31, b11 = a22*a33 - a23*a32;
        float det = b00*b11 - b01*b10 + b02*b09 + b03*b08 - b04*b07 + b05*b06;
        if (Math.abs(det) < 1e-9f) return identity();
        det = 1f / det;
        inv[0]  = (a11*b11 - a12*b10 + a13*b09) * det;
        inv[1]  = (a02*b10 - a01*b11 - a03*b09) * det;
        inv[2]  = (a31*b05 - a32*b04 + a33*b03) * det;
        inv[3]  = (a22*b04 - a21*b05 - a23*b03) * det;
        inv[4]  = (a12*b08 - a10*b11 - a13*b07) * det;
        inv[5]  = (a00*b11 - a02*b08 + a03*b07) * det;
        inv[6]  = (a32*b02 - a30*b05 - a33*b01) * det;
        inv[7]  = (a20*b05 - a22*b02 + a23*b01) * det;
        inv[8]  = (a10*b10 - a11*b08 + a13*b06) * det;
        inv[9]  = (a01*b08 - a00*b10 - a03*b06) * det;
        inv[10] = (a30*b04 - a31*b02 + a33*b00) * det;
        inv[11] = (a21*b02 - a20*b04 - a23*b00) * det;
        inv[12] = (a11*b07 - a10*b09 - a12*b06) * det;
        inv[13] = (a00*b09 - a01*b07 + a02*b06) * det;
        inv[14] = (a31*b01 - a30*b03 - a32*b00) * det;
        inv[15] = (a20*b03 - a21*b01 + a22*b00) * det;
        return inv;
    }

    /** Axis-aligned bounding box (min then max). */
    static final class AABB {
        public final float[] min, max;
        public boolean shootable = true;
        public AABB(float x0, float y0, float z0, float x1, float y1, float z1) {
            min = new float[] {Math.min(x0,x1), Math.min(y0,y1), Math.min(z0,z1)};
            max = new float[] {Math.max(x0,x1), Math.max(y0,y1), Math.max(z0,z1)};
        }
        public boolean contains(float x, float y, float z) {
            return x >= min[0] && x <= max[0] && y >= min[1] && y <= max[1] && z >= min[2] && z <= max[2];
        }
    }

    /** Slab ray intersection; returns hit distance t >= 0 or -1. */
    static float rayAABB(float[] ro, float[] rd, AABB b, float maxT) {
        float tmin = 0f, tmax = maxT;
        for (int i = 0; i < 3; i++) {
            float inv = 1f / (Math.abs(rd[i]) < 1e-7f ? (rd[i] < 0 ? -1e-7f : 1e-7f) : rd[i]);
            float t1 = (b.min[i] - ro[i]) * inv;
            float t2 = (b.max[i] - ro[i]) * inv;
            if (t1 > t2) { float t = t1; t1 = t2; t2 = t; }
            if (t1 > tmin) tmin = t1;
            if (t2 < tmax) tmax = t2;
            if (tmin > tmax) return -1f;
        }
        return tmin;
    }

    /** Ray vs sphere, returns nearest positive t or -1. */
    static float raySphere(float[] ro, float[] rd, float[] c, float r, float maxT) {
        float ox = ro[0]-c[0], oy = ro[1]-c[1], oz = ro[2]-c[2];
        float b = ox*rd[0] + oy*rd[1] + oz*rd[2];
        float cc = ox*ox + oy*oy + oz*oz - r*r;
        float disc = b*b - cc;
        if (disc < 0) return -1f;
        float s = (float) Math.sqrt(disc);
        float t = -b - s;
        if (t < 0) t = -b + s;
        return (t >= 0 && t <= maxT) ? t : -1f;
    }

    /** Deterministic pseudo-random generator (xorshift32). */
    static final class Rng {
        private int s;
        public Rng(int seed) { s = seed == 0 ? 0x6D2B79F5 : seed; }
        public float next() {
            s ^= s << 13; s ^= s >>> 17; s ^= s << 5;
            return ((s >>> 0) & 0x00FFFFFF) / 16777216f;
        }
        public float range(float a, float b) { return a + (b - a) * next(); }
        public int rangeInt(int a, int b) { return a + (int) (next() * (b - a + 1)); }
    }
}
