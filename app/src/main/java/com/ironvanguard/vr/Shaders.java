package com.ironvanguard.vr;

/** GLSL ES 3.00 shader sources for the Vanguard VR renderer. */
final class Shaders {
    private Shaders() {}

    static final String SCENE_VERT =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "layout(location=0) in vec3 aPos;\n" +
        "layout(location=1) in vec3 aNorm;\n" +
        "layout(location=2) in vec2 aUV;\n" +
        "layout(location=3) in vec3 aColor;\n" +
        "layout(location=4) in vec2 aMat;\n" +
        "uniform mat4 uModel;\n" +
        "uniform mat4 uViewProj;\n" +
        "uniform mat4 uLightVP;\n" +
        "out vec3 vWorld;\n" +
        "out vec3 vNormal;\n" +
        "out vec2 vUV;\n" +
        "out vec3 vColor;\n" +
        "out vec2 vMat;\n" +
        "out vec4 vLightSpace;\n" +
        "void main() {\n" +
        "  vec4 wp = uModel * vec4(aPos, 1.0);\n" +
        "  vWorld = wp.xyz;\n" +
        "  vNormal = normalize(mat3(uModel) * aNorm);\n" +
        "  vUV = aUV;\n" +
        "  vColor = aColor;\n" +
        "  vMat = aMat;\n" +
        "  vLightSpace = uLightVP * wp;\n" +
        "  gl_Position = uViewProj * wp;\n" +
        "}\n";

    static final String SCENE_FRAG =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "in vec3 vWorld;\n" +
        "in vec3 vNormal;\n" +
        "in vec2 vUV;\n" +
        "in vec3 vColor;\n" +
        "in vec2 vMat;\n" +
        "in vec4 vLightSpace;\n" +
        "uniform sampler2D uTex;\n" +
        "uniform sampler2D uShadow;\n" +
        "uniform float uUseTex;\n" +
        "uniform vec2 uUVScale;\n" +
        "uniform vec3 uTint;\n" +
        "uniform vec3 uCamPos;\n" +
        "uniform vec3 uSunDir;\n" +
        "uniform vec3 uFogColor;\n" +
        "uniform float uFogDensity;\n" +
        "uniform float uShadowStrength;\n" +
        "uniform float uEmissive;\n" +
        "uniform vec3 uFlashPos;\n" +
        "uniform vec3 uFlashColor;\n" +
        "uniform float uTime;\n" +
        "out vec4 fragColor;\n" +
        "float hash(vec3 p) {\n" +
        "  p = fract(p * 0.3183099 + 0.1);\n" +
        "  p *= 17.0;\n" +
        "  return fract(p.x * p.y * p.z * (p.x + p.y + p.z));\n" +
        "}\n" +
        "float noise(vec3 x) {\n" +
        "  vec3 i = floor(x), f = fract(x);\n" +
        "  f = f * f * (3.0 - 2.0 * f);\n" +
        "  return mix(mix(mix(hash(i+vec3(0,0,0)),hash(i+vec3(1,0,0)),f.x),\n" +
        "                 mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),\n" +
        "             mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x),\n" +
        "                 mix(hash(i+vec3(0,1,1)),hash(i+vec3(1,1,1)),f.x),f.y),f.z);\n" +
        "}\n" +
        "float shadowPCF(vec4 ls, float ndl) {\n" +
        "  vec3 p = ls.xyz / ls.w;\n" +
        "  p = p * 0.5 + 0.5;\n" +
        "  if (p.x <= 0.0 || p.x >= 1.0 || p.y <= 0.0 || p.y >= 1.0 || p.z > 1.0) return 1.0;\n" +
        "  float bias = max(0.0018, 0.006 * (1.0 - ndl));\n" +
        "  float s = 0.0;\n" +
        "  vec2 texel = vec2(1.0 / 1024.0);\n" +
        "  for (int y = -1; y <= 1; y++) {\n" +
        "    for (int x = -1; x <= 1; x++) {\n" +
        "      float d = texture(uShadow, p.xy + vec2(float(x), float(y)) * texel).r;\n" +
        "      s += (p.z - bias <= d) ? 1.0 : 0.0;\n" +
        "    }\n" +
        "  }\n" +
        "  return s / 9.0;\n" +
        "}\n" +
        "void main() {\n" +
        "  vec3 N = normalize(vNormal);\n" +
        "  vec3 V = normalize(uCamPos - vWorld);\n" +
        "  vec3 albedo = vColor * uTint;\n" +
        "  if (uUseTex > 0.5) albedo *= texture(uTex, vUV * uUVScale).rgb;\n" +
        "  float grain = noise(vWorld * 5.5) * 0.10 + noise(vWorld * 23.0) * 0.045;\n" +
        "  albedo *= (0.90 + grain);\n" +
        "  float metal = clamp(vMat.x, 0.0, 1.0);\n" +
        "  float emis = clamp(vMat.y + uEmissive, 0.0, 4.0);\n" +
        "  vec3 L = normalize(uSunDir);\n" +
        "  float ndl = max(dot(N, L), 0.0);\n" +
        "  float sh = mix(1.0, shadowPCF(vLightSpace, ndl), uShadowStrength);\n" +
        "  vec3 H = normalize(L + V);\n" +
        "  float shininess = mix(10.0, 96.0, metal);\n" +
        "  float spec = pow(max(dot(N, H), 0.0), shininess) * (0.06 + metal * 0.55) * sh;\n" +
        "  vec3 sunCol = vec3(1.12, 1.02, 0.88);\n" +
        "  vec3 skyAmb = vec3(0.34, 0.43, 0.56);\n" +
        "  vec3 gndAmb = vec3(0.24, 0.20, 0.16);\n" +
        "  vec3 amb = mix(gndAmb, skyAmb, N.y * 0.5 + 0.5) * (1.0 - metal * 0.35);\n" +
        "  float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.09;\n" +
        "  vec3 col = albedo * (amb + sunCol * ndl * sh) + vec3(spec) * sunCol + albedo * rim;\n" +
        "  vec3 fd = uFlashPos - vWorld;\n" +
        "  float dist = length(fd);\n" +
        "  float att = 1.0 / (1.0 + 0.35 * dist * dist);\n" +
        "  float fndl = max(dot(N, fd / max(dist, 0.001)), 0.0);\n" +
        "  col += uFlashColor * att * fndl * (0.4 + albedo * 0.9);\n" +
        "  col += albedo * emis;\n" +
        "  float fog = 1.0 - exp(-uFogDensity * uFogDensity * dot(vWorld - uCamPos, vWorld - uCamPos));\n" +
        "  col = mix(col, uFogColor, clamp(fog, 0.0, 0.92));\n" +
        "  col = (col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14);\n" +
        "  col = pow(max(col, vec3(0.0)), vec3(1.0 / 2.2));\n" +
        "  fragColor = vec4(col, 1.0);\n" +
        "}\n";

    static final String SHADOW_VERT =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "layout(location=0) in vec3 aPos;\n" +
        "uniform mat4 uLightVP;\n" +
        "uniform mat4 uModel;\n" +
        "void main() { gl_Position = uLightVP * uModel * vec4(aPos, 1.0); }\n";

    static final String SHADOW_FRAG =
        "#version 300 es\n" +
        "precision mediump float;\n" +
        "void main() {}\n";

    static final String SKY_VERT =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "layout(location=0) in vec2 aPos;\n" +
        "uniform mat4 uInvVP;\n" +
        "out vec3 vDir;\n" +
        "void main() {\n" +
        "  vec4 p = uInvVP * vec4(aPos, 1.0, 1.0);\n" +
        "  vDir = normalize(p.xyz / p.w);\n" +
        "  gl_Position = vec4(aPos, 0.9999, 1.0);\n" +
        "}\n";

    static final String SKY_FRAG =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "in vec3 vDir;\n" +
        "uniform vec3 uSunDir;\n" +
        "uniform float uTime;\n" +
        "out vec4 fragColor;\n" +
        "float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }\n" +
        "float noise(vec2 p) {\n" +
        "  vec2 i = floor(p), f = fract(p);\n" +
        "  f = f*f*(3.0-2.0*f);\n" +
        "  return mix(mix(hash(i), hash(i+vec2(1,0)), f.x),\n" +
        "             mix(hash(i+vec2(0,1)), hash(i+vec2(1,1)), f.x), f.y);\n" +
        "}\n" +
        "float fbm(vec2 p) {\n" +
        "  float v = 0.0, a = 0.5;\n" +
        "  for (int i = 0; i < 4; i++) { v += a * noise(p); p *= 2.03; a *= 0.5; }\n" +
        "  return v;\n" +
        "}\n" +
        "void main() {\n" +
        "  vec3 d = normalize(vDir);\n" +
        "  float up = clamp(d.y, -0.2, 1.0);\n" +
        "  vec3 zenith = vec3(0.15, 0.33, 0.58);\n" +
        "  vec3 horizon = vec3(0.72, 0.76, 0.79);\n" +
        "  vec3 ground = vec3(0.32, 0.28, 0.23);\n" +
        "  vec3 col = mix(horizon, zenith, pow(max(up, 0.0), 0.55));\n" +
        "  if (up < 0.0) col = mix(horizon, ground, clamp(-up * 4.0, 0.0, 1.0));\n" +
        "  float sun = max(dot(d, normalize(uSunDir)), 0.0);\n" +
        "  col += vec3(1.0, 0.86, 0.62) * pow(sun, 900.0) * 2.5;\n" +
        "  col += vec3(1.0, 0.72, 0.44) * pow(sun, 22.0) * 0.45;\n" +
        "  if (d.y > 0.015) {\n" +
        "    vec2 cuv = d.xz / (d.y + 0.12) * 1.4 + vec2(uTime * 0.004, uTime * 0.002);\n" +
        "    float c = smoothstep(0.48, 0.78, fbm(cuv));\n" +
        "    col = mix(col, vec3(0.95, 0.94, 0.92), c * 0.55 * smoothstep(0.02, 0.2, d.y));\n" +
        "  }\n" +
        "  float az = atan(d.z, d.x);\n" +
        "  float mtn = 0.018 + 0.045 * fbm(vec2(az * 3.5, 1.7));\n" +
        "  if (d.y > -0.01 && d.y < mtn) col = mix(vec3(0.34,0.35,0.36), col, smoothstep(-0.01, 0.01, d.y));\n" +
        "  col = (col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14);\n" +
        "  fragColor = vec4(pow(max(col, vec3(0.0)), vec3(1.0/2.2)), 1.0);\n" +
        "}\n";

    static final String POST_VERT =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "layout(location=0) in vec2 aPos;\n" +
        "out vec2 vUV;\n" +
        "void main() { vUV = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.0, 1.0); }\n";

    static final String POST_FRAG =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "in vec2 vUV;\n" +
        "uniform sampler2D uEye;\n" +
        "uniform float uEyeSide;\n" +
        "uniform float uDistort;\n" +
        "out vec4 fragColor;\n" +
        "void main() {\n" +
        "  vec2 ndc = vUV * 2.0 - 1.0;\n" +
        "  vec2 local = vec2((ndc.x - uEyeSide * 0.5) * 2.0, ndc.y);\n" +
        "  float r2 = dot(local, local);\n" +
        "  vec2 p = local * (1.0 + uDistort * r2 + uDistort * 0.25 * r2 * r2);\n" +
        "  p.x *= 0.94;\n" +
        "  vec2 uv = p * 0.5 + 0.5;\n" +
        "  if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {\n" +
        "    fragColor = vec4(0.01, 0.01, 0.015, 1.0);\n" +
        "    return;\n" +
        "  }\n" +
        "  vec2 dir = normalize(local + vec2(0.0001, 0.0));\n" +
        "  float ca = 0.003 * (1.0 + uDistort);\n" +
        "  vec3 c;\n" +
        "  c.r = texture(uEye, clamp(uv + dir * ca, 0.0, 1.0)).r;\n" +
        "  c.g = texture(uEye, uv).g;\n" +
        "  c.b = texture(uEye, clamp(uv - dir * ca, 0.0, 1.0)).b;\n" +
        "  float vig = 1.0 - smoothstep(0.75, 1.45, length(local));\n" +
        "  fragColor = vec4(c * mix(0.15, 1.0, vig), 1.0);\n" +
        "}\n";

    static final String SPRITE_VERT =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "layout(location=0) in vec3 aPos;\n" +
        "layout(location=1) in vec2 aUV;\n" +
        "layout(location=2) in vec4 aColor;\n" +
        "uniform mat4 uViewProj;\n" +
        "out vec2 vUV;\n" +
        "out vec4 vColor;\n" +
        "void main() { vUV = aUV; vColor = aColor; gl_Position = uViewProj * vec4(aPos, 1.0); }\n";

    static final String SPRITE_FRAG =
        "#version 300 es\n" +
        "precision mediump float;\n" +
        "in vec2 vUV;\n" +
        "in vec4 vColor;\n" +
        "uniform sampler2D uTex;\n" +
        "uniform float uUseTex;\n" +
        "uniform float uAlpha;\n" +
        "out vec4 fragColor;\n" +
        "void main() {\n" +
        "  vec4 t = uUseTex > 0.5 ? texture(uTex, vUV) : vec4(1.0);\n" +
        "  vec4 c = t * vColor;\n" +
        "  fragColor = vec4(c.rgb, c.a * uAlpha);\n" +
        "}\n";
}
