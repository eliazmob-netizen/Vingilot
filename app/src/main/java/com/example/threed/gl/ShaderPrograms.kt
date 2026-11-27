package com.example.threed.gl

import android.opengl.GLES30
import android.util.Log

object ShaderCompiler {
    private const val TAG = "VingilotShaders"

    fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES30.glGetProgramInfoLog(prog)}")
            GLES30.glDeleteProgram(prog)
            return 0
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error ($type): ${GLES30.glGetShaderInfoLog(shader)}")
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}

object ShadowShaders {
    const val VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 4) in float aClothWeight;

uniform mat4 uLightVP;
uniform mat4 uModel;
uniform float uTime;
uniform float uWindStrength;
uniform float uIsSail;

void main() {
    vec3 pos = aPos;
    if (uIsSail > 0.5 && aClothWeight > 0.001) {
        float w = aClothWeight * uWindStrength;
        float wave1 = sin(pos.x * 2.6 + pos.y * 1.4 - uTime * 3.2);
        float wave2 = cos(pos.y * 3.1 - pos.z * 2.0 + uTime * 2.3);
        float wave3 = sin(pos.x * 5.8 - pos.y * 4.4 - uTime * 4.4);
        float flutter = (wave1 * 0.55 + wave2 * 0.30 + wave3 * 0.15) * 0.078 * w;
        float swell = 0.08 * w * (0.5 + 0.5 * sin(uTime * 1.15));
        pos += aNormal * (flutter + swell);
    }
    gl_Position = uLightVP * (uModel * vec4(pos, 1.0));
}
"""

    const val FRAGMENT = """#version 300 es
precision highp float;

out vec4 fragColor;

void main() {
    fragColor = vec4(1.0);
}
"""
}

object ShipShaders {
    const val VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUV;
layout(location = 3) in vec3 aTangent;
layout(location = 4) in float aClothWeight;

uniform mat4 uMVP;
uniform mat4 uModel;
uniform mat4 uLightVP;
uniform float uTime;
uniform float uWindStrength;
uniform float uIsSail;

out vec3 vWorldPos;
out vec3 vNormal;
out vec3 vTangent;
out vec2 vUV;
out vec4 vLightClipPos;

void main() {
    vec3 pos = aPos;
    vec3 norm = aNormal;

    if (uIsSail > 0.5 && aClothWeight > 0.001) {
        float w = aClothWeight * uWindStrength;
        float wave1 = sin(pos.x * 2.6 + pos.y * 1.4 - uTime * 3.2);
        float wave2 = cos(pos.y * 3.1 - pos.z * 2.0 + uTime * 2.3);
        float wave3 = sin(pos.x * 5.8 - pos.y * 4.4 - uTime * 4.4);
        float flutter = (wave1 * 0.55 + wave2 * 0.30 + wave3 * 0.15) * 0.078 * w;
        float swell = 0.08 * w * (0.5 + 0.5 * sin(uTime * 1.15));
        pos += norm * (flutter + swell);
        norm = normalize(norm + vec3((wave1 + wave3 * 0.5) * 0.12 * w, wave2 * 0.08 * w, 0.0));
    }

    vec4 worldPos = uModel * vec4(pos, 1.0);
    vWorldPos = worldPos.xyz;
    vLightClipPos = uLightVP * worldPos;
    mat3 normalMat = mat3(uModel);
    vNormal = normalize(normalMat * norm);
    vTangent = normalize(normalMat * aTangent);
    vUV = aUV;
    gl_Position = uMVP * vec4(pos, 1.0);
}
"""

    const val FRAGMENT = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec3 vTangent;
in vec2 vUV;
in vec4 vLightClipPos;

uniform sampler2D uAlbedoMap;
uniform sampler2D uNormalMap;
uniform sampler2D uRoughAoMap;
uniform sampler2D uShadowMap;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uAmbientColor;
uniform vec3 uFogColor;
uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform vec3 uOceanDeep;
uniform vec3 uSilmarilPos;
uniform float uSilmarilGlow;
uniform float uRoughness;
uniform float uMetallic;
uniform float uSpecular;
uniform float uEmissiveBoost;
uniform float uIsSail;
uniform float uWireframe;
uniform float uClipBelowWater;
uniform float uWetWaterline;

out vec4 fragColor;

float computeShadowPCF(vec4 lightClip, vec3 worldN, vec3 L) {
    vec3 proj = lightClip.xyz / max(lightClip.w, 0.0001);
    proj = proj * 0.5 + 0.5;
    if (proj.x < 0.02 || proj.x > 0.98 || proj.y < 0.02 || proj.y > 0.98 || proj.z > 1.0 || proj.z < 0.0) {
        return 1.0;
    }
    float bias = max(0.0042 * (1.0 - max(dot(worldN, L), 0.0)), 0.0014);
    float texel = 1.0 / 1024.0;
    float lit = 0.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            float depth = texture(uShadowMap, proj.xy + vec2(float(x), float(y)) * texel).r;
            lit += (proj.z - bias <= depth) ? 1.0 : 0.0;
        }
    }
    return lit / 9.0;
}

vec3 sampleProceduralIBL(vec3 R, vec3 sunDir) {
    float upMask = smoothstep(-0.18, 0.22, R.y);
    vec3 skyEnv = mix(uSkyHorizon, uSkyZenith, pow(clamp(R.y, 0.0, 1.0), 0.55));
    vec3 seaEnv = mix(uOceanDeep * 1.45, uSkyHorizon * 0.65, smoothstep(-0.8, 0.0, R.y));
    vec3 env = mix(seaEnv, skyEnv, upMask);
    float sunGlint = pow(max(dot(R, sunDir), 0.0), 28.0);
    env += uSunColor * sunGlint * 0.45;
    return env;
}

void main() {
    if (uClipBelowWater > 0.5 && vWorldPos.y < -0.06) {
        discard;
    }

    if (uWireframe > 0.5) {
        fragColor = vec4(0.58, 0.85, 1.0, 1.0);
        return;
    }

    vec3 albedo = texture(uAlbedoMap, vUV).rgb;
    vec3 nSample = texture(uNormalMap, vUV).xyz * 2.0 - 1.0;
    vec3 rao = texture(uRoughAoMap, vUV).rgb;

    float texRough = rao.r;
    float texAo = mix(0.45, 1.0, rao.g);
    float sheenMask = rao.b;

    vec3 N = normalize(vNormal);
    if (!gl_FrontFacing && uIsSail > 0.5) {
        N = -N;
    }
    vec3 T = normalize(vTangent - N * dot(vTangent, N));
    vec3 B = cross(N, T);
    vec3 worldN = normalize(T * nSample.x + B * nSample.y + N * nSample.z);

    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);
    vec3 H = normalize(L + V);

    float rough = clamp(mix(uRoughness, texRough, 0.65), 0.04, 0.96);
    float specScale = uSpecular;

    // Wet waterline Nimbrethil birch hull effect near sea level
    if (uWetWaterline > 0.5 && uIsSail < 0.5 && uEmissiveBoost < 0.01 && vWorldPos.y < 0.36) {
        float wet = smoothstep(0.36, -0.02, vWorldPos.y);
        albedo *= mix(1.0, 0.66, wet);
        rough = mix(rough, 0.07, wet);
        specScale *= mix(1.0, 1.55, wet);
    }

    // Real-time PCF shadow map (sails preserve soft silver-linen translucency in shadow)
    float shadowRaw = computeShadowPCF(vLightClipPos, worldN, L);
    float shadow = uIsSail > 0.5 ? mix(0.28, 1.0, shadowRaw) : mix(0.14, 1.0, shadowRaw);

    // Hemisphere sky-water ambient bounce (occluded by PBR AO)
    float hemi = worldN.y * 0.5 + 0.5;
    vec3 hemiAmbient = mix(uFogColor * 0.45, uAmbientColor * 1.38, hemi) * texAo;

    float NdotL = max(dot(worldN, L), 0.0);
    float wrapDiff = max(dot(worldN, L) * 0.72 + 0.28, 0.0);
    float shininess = mix(170.0, 12.0, rough);
    float specPow = pow(max(dot(worldN, H), 0.0), shininess);
    vec3 specTint = uIsSail > 0.5
        ? mix(albedo, vec3(0.92, 0.96, 1.0), 0.72)
        : mix(vec3(1.0), albedo, uMetallic);

    vec3 color = albedo * (hemiAmbient + uSunColor * NdotL * 0.96 * shadow);
    color += specTint * uSunColor * specPow * specScale * 0.78 * shadow;

    // Procedural Sky/Ocean IBL environment reflections (gold oars, mithril, wet wood, silver threads)
    vec3 R = reflect(-V, worldN);
    vec3 envCol = sampleProceduralIBL(R, L);
    float NdotV = max(dot(worldN, V), 0.0);
    float fresnel = pow(1.0 - NdotV, 3.8);
    float envWeight = (mix(0.05, 0.55, uMetallic) + fresnel * 0.32 + sheenMask * 0.16) * (1.0 - rough * 0.78) * texAo;
    color += mix(vec3(1.0), albedo, uMetallic * 0.8) * envCol * envWeight;

    // Silver-thread sails gleaming like moonlight & sea-foam + subsurface scattering
    if (uIsSail > 0.5) {
        float backLight = pow(max(dot(V, -L), 0.0), 2.2) * 0.46;
        float silverThreadSheen = pow(1.0 - NdotV, 2.0) * (0.20 + 0.18 * sheenMask);
        color += albedo * uSunColor * backLight * mix(0.45, 1.0, shadowRaw);
        color += albedo * hemiAmbient * wrapDiff * 0.25;
        color += vec3(0.90, 0.95, 1.0) * silverThreadSheen;
    }

    // Overhead Silmaril radiant starlight point light
    vec3 toSil = uSilmarilPos - vWorldPos;
    float silDist = length(toSil);
    vec3 silDir = toSil / max(silDist, 0.001);
    float silAtten = 1.0 / (1.0 + 0.11 * silDist + 0.030 * silDist * silDist);
    float silDiff = max(dot(worldN, silDir), uIsSail > 0.5 ? 0.36 : 0.12);
    vec3 silLightCol = vec3(1.0, 0.97, 0.88) * uSilmarilGlow * 1.95;
    vec3 silH = normalize(silDir + V);
    float silSpec = pow(max(dot(worldN, silH), 0.0), shininess * 0.75);
    color += albedo * silLightCol * silDiff * silAtten * texAo;
    color += specTint * silLightCol * silSpec * silAtten * specScale * 0.68;

    // Fresnel celestial rim glow
    color += mix(uSunColor, vec3(0.82, 0.92, 1.0), 0.55) * fresnel * (0.14 + 0.16 * uMetallic) * texAo;

    // Emissive Silmaril & Silver Lantern cores (high luminance so Bloom picks them up)
    if (uEmissiveBoost > 0.01) {
        float coreGlow = 0.75 + 0.25 * NdotV;
        vec3 emCol = uEmissiveBoost > 2.5 ? vec3(1.0, 0.98, 0.92) : vec3(0.86, 0.94, 1.0);
        color += emCol * uEmissiveBoost * (uEmissiveBoost > 2.5 ? uSilmarilGlow : 1.0) * coreGlow;
    }

    // Distance atmospheric horizon fog
    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp((dist - 14.0) / 36.0, 0.0, 0.85);
    color = mix(color, uFogColor, fogFactor);

    // Soft highlight rolloff to fit RGBA8 while keeping bright values > 0.82 for Bloom pass
    color = color / (1.0 + color * 0.28);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
"""
}

object OceanShaders {
    const val VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aXZ;

uniform mat4 uVP;
uniform float uTime;
uniform float uWaveIntensity;

out vec3 vWorldPos;

void main() {
    float r = length(aXZ);
    float falloff = clamp(1.0 - r / 52.0, 0.0, 1.0);
    float w1 = sin(aXZ.x * 0.65 + aXZ.y * 0.45 + uTime * 1.45) * 0.11;
    float w2 = cos(aXZ.x * 0.38 - aXZ.y * 0.85 + uTime * 1.10) * 0.09;
    float w3 = sin(aXZ.y * 1.35 - uTime * 2.15) * 0.045;
    float y = (w1 + w2 + w3) * uWaveIntensity * falloff - 0.08;

    vWorldPos = vec3(aXZ.x, y, aXZ.y);
    gl_Position = uVP * vec4(vWorldPos, 1.0);
}
"""

    const val FRAGMENT = """#version 300 es
precision highp float;

in vec3 vWorldPos;

uniform sampler2D uReflectionMap;
uniform mat4 uReflVP;
uniform float uHasReflection;
uniform float uTime;
uniform float uWaveIntensity;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyHorizon;
uniform vec3 uSkyZenith;
uniform vec3 uOceanDeep;
uniform vec3 uOceanShallow;
uniform vec3 uFogColor;
uniform vec3 uSilmarilPos;
uniform float uSilmarilGlow;

out vec4 fragColor;

void main() {
    vec2 p = vWorldPos.xz;
    float t = uTime;
    float amp = 0.25 + 0.75 * uWaveIntensity;

    // Multi-octave procedural water ripples
    float dx = cos(p.x * 1.8 + p.y * 0.9 + t * 1.9) * 0.14
             + sin(p.x * 3.7 - p.y * 2.4 - t * 2.6) * 0.08
             + cos(p.x * 7.5 + p.y * 5.2 + t * 3.4) * 0.04;
    float dz = sin(p.y * 1.6 - p.x * 1.1 + t * 1.7) * 0.14
             + cos(p.y * 3.9 + p.x * 2.1 - t * 2.5) * 0.08
             + sin(p.y * 8.1 - p.x * 4.8 + t * 3.1) * 0.04;

    vec3 N = normalize(vec3(-dx * amp, 1.0, -dz * amp));
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);

    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.6);
    vec3 baseWater = mix(uOceanDeep, uOceanShallow, fresnel * 0.72 + 0.15);

    vec3 R = reflect(-V, N);
    float skyGrad = clamp(R.y * 0.8 + 0.2, 0.0, 1.0);
    vec3 reflColor = mix(uSkyHorizon, uSkyZenith, skyGrad);

    // Real-time planar reflection of Vingilot, sails, lanterns & Silmaril
    if (uHasReflection > 0.5) {
        vec4 reflClip = uReflVP * vec4(vWorldPos, 1.0);
        if (reflClip.w > 0.001) {
            vec2 reflUV = (reflClip.xy / reflClip.w) * 0.5 + 0.5;
            vec2 distUV = reflUV + N.xz * vec2(0.055, 0.085);
            if (distUV.x > 0.005 && distUV.x < 0.995 && distUV.y > 0.005 && distUV.y < 0.995) {
                float edgeFade = smoothstep(0.005, 0.08, distUV.x)
                               * smoothstep(0.995, 0.92, distUV.x)
                               * smoothstep(0.005, 0.08, distUV.y)
                               * smoothstep(0.995, 0.92, distUV.y);
                vec3 texRefl = texture(uReflectionMap, distUV).rgb;
                reflColor = mix(reflColor, texRefl, edgeFade * 0.92);
            }
        }
    }

    vec3 color = mix(baseWater, reflColor, clamp(fresnel * 0.86 + 0.12, 0.12, 0.92));

    // Sun / Moon specular path across water
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 150.0);
    float broadSpec = pow(max(dot(N, H), 0.0), 22.0);
    color += uSunColor * (spec * 1.35 + broadSpec * 0.18);

    // Silmaril reflection shimmer on water
    vec3 silDir = normalize(uSilmarilPos - vWorldPos);
    vec3 silH = normalize(silDir + V);
    float silSpec = pow(max(dot(N, silH), 0.0), 52.0);
    float silDist = length(uSilmarilPos - vWorldPos);
    color += vec3(1.0, 0.92, 0.68) * uSilmarilGlow * silSpec * (11.0 / (4.0 + silDist * silDist));

    // Hull waterline foam + Kelvin V-wake + frothy bow spray at swan prow
    float hullDist = length(vec2(p.x * 1.85, (p.y - 0.10) * 0.36));
    float hullFoam = smoothstep(1.38, 0.86, hullDist) * smoothstep(0.55, 0.82, hullDist);

    float dzBehindBow = 3.05 - p.y;
    float wakeSpread = max(0.0, dzBehindBow) * 0.34 + 0.12;
    float vArmDist = abs(abs(p.x) - wakeSpread);
    float kelvinMask = step(0.0, dzBehindBow) * smoothstep(9.5, 0.4, dzBehindBow) * smoothstep(0.42, 0.04, vArmDist);

    float bowSprayDist = length(vec2(p.x * 1.45, (p.y - 2.95) * 1.15));
    float bowSpray = smoothstep(0.95, 0.18, bowSprayDist);

    float foamWave = 0.5 + 0.5 * sin(p.x * 9.5 + p.y * 6.5 - t * 4.2);
    float foamFine = 0.5 + 0.5 * cos(p.x * 18.0 - p.y * 14.0 + t * 5.6);
    float foamPattern = clamp(foamWave * 0.65 + foamFine * 0.45, 0.0, 1.0);
    float totalFoam = clamp((hullFoam * 0.48 + kelvinMask * 0.42 + bowSpray * 0.58) * foamPattern, 0.0, 0.78);
    vec3 foamCol = mix(vec3(0.76, 0.86, 0.95), vec3(0.94, 0.97, 1.0), foamFine) * max(dot(uSunColor, vec3(0.33)), 0.55);
    color = mix(color, foamCol, totalFoam);

    float camDist = length(uCameraPos - vWorldPos);
    float fog = clamp((camDist - 12.0) / 38.0, 0.0, 1.0);
    color = mix(color, uFogColor, fog);

    color = color / (1.0 + color * 0.25);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
"""
}

object SkyShaders {
    const val VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aNDC;
uniform mat4 uInvVP;
out vec3 vRayDir;

void main() {
    vec4 farPt = uInvVP * vec4(aNDC, 1.0, 1.0);
    vRayDir = farPt.xyz / farPt.w;
    gl_Position = vec4(aNDC, 0.9999, 1.0);
}
"""

    const val FRAGMENT = """#version 300 es
precision highp float;

in vec3 vRayDir;

uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform float uTime;
uniform float uStarDensity;
uniform float uAuroraBoost;

out vec4 fragColor;

float hash31(vec3 p) {
    p = fract(p * vec3(443.8975, 397.2973, 491.1871));
    p += dot(p, p.yxz + 19.19);
    return fract((p.x + p.y) * p.z);
}

void main() {
    vec3 dir = normalize(vRayDir);
    float h = clamp(dir.y, 0.0, 1.0);
    vec3 sky = mix(uSkyHorizon, uSkyZenith, pow(h, 0.58));

    // Subtle celestial aurora band (stronger in Voyage in Ilmen)
    if (uAuroraBoost > 0.01 && dir.y > 0.02) {
        float band = sin(dir.x * 4.5 + uTime * 0.18 + sin(dir.z * 3.0) * 1.2);
        float auroraMask = smoothstep(0.05, 0.48, dir.y) * smoothstep(0.85, 0.25, dir.y);
        vec3 auroraCol = mix(vec3(0.18, 0.72, 0.85), vec3(0.55, 0.35, 0.88), 0.5 + 0.5 * band);
        sky += auroraCol * max(band, 0.0) * auroraMask * uAuroraBoost * 0.38;
    }

    // Sun / Moon atmospheric disc & halo
    vec3 L = normalize(uSunDir);
    float sunDot = max(dot(dir, L), 0.0);
    sky += uSunColor * (pow(sunDot, 10.0) * 0.22 + pow(sunDot, 160.0) * 0.85);

    // Crisp multi-layer twinkling starfield in upper hemisphere
    if (dir.y > -0.04) {
        float horizonFade = smoothstep(-0.02, 0.22, dir.y);
        vec3 starGrid1 = floor(dir * 260.0);
        float rnd1 = hash31(starGrid1);
        float threshold = mix(0.9965, 0.986, clamp(uStarDensity / 1.5, 0.0, 1.0));
        if (rnd1 > threshold) {
            float twinkle = 0.65 + 0.35 * sin(uTime * (2.0 + rnd1 * 5.0) + rnd1 * 62.8);
            float intensity = ((rnd1 - threshold) / (1.0 - threshold)) * twinkle * horizonFade;
            vec3 starTint = mix(vec3(0.75, 0.86, 1.0), vec3(1.0, 0.94, 0.80), fract(rnd1 * 37.0));
            sky += starTint * intensity * 1.25;
        }
    }

    sky = sky / (1.0 + sky * 0.22);
    fragColor = vec4(clamp(sky, 0.0, 1.0), 1.0);
}
"""
}

object HaloShaders {
    const val VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aCorner;
uniform mat4 uVP;
uniform vec3 uWorldCenter;
uniform vec3 uCamRight;
uniform vec3 uCamUp;
uniform float uSize;

out vec2 vLocal;

void main() {
    vLocal = aCorner;
    vec3 pos = uWorldCenter + (uCamRight * aCorner.x + uCamUp * aCorner.y) * uSize;
    gl_Position = uVP * vec4(pos, 1.0);
}
"""

    const val FRAGMENT = """#version 300 es
precision highp float;

in vec2 vLocal;
uniform float uGlow;
out vec4 fragColor;

void main() {
    float r = length(vLocal);
    if (r > 1.0) discard;
    float angle = atan(vLocal.y, vLocal.x);
    float star6 = pow(abs(sin(angle * 3.0 + 1.5707963)), 18.0);
    float core = exp(-r * 6.0);
    float halo = exp(-r * 2.6) * 0.38;
    float rays = star6 * exp(-r * 2.4) * 0.72;
    float alpha = clamp((core + halo + rays) * (1.0 - r), 0.0, 1.0) * uGlow;
    vec3 col = mix(vec3(0.78, 0.90, 1.0), vec3(1.0, 0.98, 0.90), clamp(core * 1.4 + 0.25, 0.0, 1.0));
    fragColor = vec4(col * alpha, alpha);
}
"""
}

object PostShaders {
    const val VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aNDC;
out vec2 vUV;

void main() {
    vUV = aNDC * 0.5 + 0.5;
    gl_Position = vec4(aNDC, 0.0, 1.0);
}
"""

    const val BRIGHT_PASS = """#version 300 es
precision highp float;

in vec2 vUV;
uniform sampler2D uSceneTex;
uniform float uBloomBoost;

out vec4 fragColor;

void main() {
    vec3 col = texture(uSceneTex, vUV).rgb;
    float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    float threshold = 0.74;
    float soft = clamp((luma - threshold) / 0.24, 0.0, 1.0);
    vec3 bright = col * soft * soft * uBloomBoost;
    fragColor = vec4(clamp(bright, 0.0, 1.0), 1.0);
}
"""

    const val BLUR = """#version 300 es
precision highp float;

in vec2 vUV;
uniform sampler2D uTex;
uniform vec2 uTexelOffset;

out vec4 fragColor;

void main() {
    vec3 res = texture(uTex, vUV).rgb * 0.227027;
    res += texture(uTex, vUV + uTexelOffset * 1.3846).rgb * 0.1945946;
    res += texture(uTex, vUV - uTexelOffset * 1.3846).rgb * 0.1945946;
    res += texture(uTex, vUV + uTexelOffset * 3.2307).rgb * 0.1216216;
    res += texture(uTex, vUV - uTexelOffset * 3.2307).rgb * 0.1216216;
    res += texture(uTex, vUV + uTexelOffset * 5.0).rgb * 0.054054;
    res += texture(uTex, vUV - uTexelOffset * 5.0).rgb * 0.054054;
    fragColor = vec4(res, 1.0);
}
"""

    const val COMPOSITE = """#version 300 es
precision highp float;

in vec2 vUV;
uniform sampler2D uSceneTex;
uniform sampler2D uBloomTex;

out vec4 fragColor;

vec3 acesToneMap(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec3 scene = texture(uSceneTex, vUV).rgb;
    vec3 bloom = texture(uBloomTex, vUV).rgb;
    // Slight inverse curve to restore crisp dynamic range before final ACES filmic curve
    vec3 hdr = scene / max(1.0 - scene * 0.24, vec3(0.15));
    hdr += bloom * 1.15;

    // Subtle cinematic edge vignette
    vec2 centered = vUV * 2.0 - 1.0;
    float vig = 1.0 - dot(centered, centered) * 0.11;
    hdr *= clamp(vig, 0.72, 1.0);

    vec3 finalCol = acesToneMap(hdr * 0.96);
    fragColor = vec4(finalCol, 1.0);
}
"""
}
