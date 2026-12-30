#version 330
#extension GL_ARB_separate_shader_objects : require

// Atmospheric passes merged into one.
uniform sampler2D u_Color;
uniform sampler2D u_Depth;

layout (std140) uniform AtmosData {
    mat4 u_Proj;
    mat4 u_InvProj;
    vec4 u_Scene;     // haze, ambient occlusion, bloom, ray strength
    vec4 u_Sun;       // view-space sun direction, sunlight strength
    vec4 u_Misc;      // shadow strength, reversed depth, -1..1 clip range
    vec4 u_HazeColor;
    vec4 u_RayColor;
    vec4 u_SunScreen; // sun position in uv space
};

layout (location = 0) in vec2 v_Uv;
layout (location = 0) out vec4 fragColor;

bool isSky(float d) {
    return u_Misc.y > 0.5 ? d <= 0.0000001 : d >= 0.999999;
}

vec3 viewPos(vec2 uv, float d) {
    float z = u_Misc.z > 0.5 ? d * 2.0 - 1.0 : d;
    vec4 p = u_InvProj * vec4(uv * 2.0 - 1.0, z, 1.0);
    return p.xyz / p.w;
}

void main() {
    vec2 res = vec2(textureSize(u_Color, 0));
    vec2 uv = v_Uv;
    vec3 col = texture(u_Color, uv).rgb;
    float d = texture(u_Depth, uv).r;
    bool sky = isSky(d);
    vec3 P = viewPos(uv, sky ? 0.5 : d);
    float depth = -P.z;

    if (u_Scene.y > 0.001 && !sky) {
        float ao = 0.0;
        for (int i = 0; i < 8; i++) {
            float a = 0.7853982 * float(i);
            vec2 o = uv + vec2(cos(a), sin(a)) * 3.0 / res;
            float dn = texture(u_Depth, o).r;
            if (isSky(dn)) continue;
            ao += clamp((depth + viewPos(o, dn).z) / max(0.4, depth * 0.02) - 0.15, 0.0, 1.0);
        }
        col *= 1.0 - clamp(ao / 8.0, 0.0, 1.0) * u_Scene.y * 0.55;
    }

    if (u_Scene.x > 0.001 && !sky) {
        float f = 1.0 - exp(-depth * 0.004 * u_Scene.x);
        col = mix(col, u_HazeColor.rgb, clamp(f, 0.0, 0.85));
    }

    if (u_Scene.z > 0.001) {
        vec3 glow = vec3(0.0);
        for (int i = 0; i < 8; i++) {
            float a = 0.7853982 * float(i) + 0.39;
            vec3 s = texture(u_Color, uv + vec2(cos(a), sin(a)) * 3.0 / res).rgb;
            glow += max(s - vec3(0.62), vec3(0.0));
        }
        col += glow * (u_Scene.z * 0.16);
    }

    // Derivatives are taken outside the branch so they stay well defined.
    vec3 dx = dFdx(P);
    vec3 dy = dFdy(P);

    if (!sky && (u_Sun.w > 0.001 || u_Misc.x > 0.001)) {
        vec3 L = u_Sun.xyz;
        vec3 N = normalize(cross(dx, dy));
        if (dot(N, P) > 0.0) N = -N;

        float damp = 1.0 - smoothstep(0.02, 0.10, (length(dx) + length(dy)) / max(0.25, depth));
        float lit = clamp(dot(N, L), 0.0, 1.0);

        float shadow = 0.0;
        if (u_Misc.x > 0.001) {
            vec3 p = P + N * 0.05;
            for (int i = 0; i < 14; i++) {
                p += L * 0.13;
                if (p.z > -0.06) break;
                vec4 clip = u_Proj * vec4(p, 1.0);
                vec2 suv = clip.xy / clip.w * 0.5 + 0.5;
                if (suv.x < 0.0 || suv.x > 1.0 || suv.y < 0.0 || suv.y > 1.0) break;
                float sd = texture(u_Depth, suv).r;
                if (isSky(sd)) continue;
                float dz = viewPos(suv, sd).z - p.z;
                if (dz > 0.02 && dz < 1.4) {
                    float graze = smoothstep(0.02, 0.30, dz) * (1.0 - smoothstep(0.55, 1.4, dz));
                    float near = 1.0 - float(i) / 16.0;
                    shadow = max(shadow, graze * (0.30 + 0.70 * near));
                }
            }
            shadow = smoothstep(0.05, 0.85, shadow);
        }

        float ds = u_Sun.w * damp;
        col *= 1.0 - ds * 0.35 * (1.0 - lit);
        col *= 1.0 + ds * 0.18 * lit;
        col *= 1.0 - u_Misc.x * damp * 0.40 * shadow * (0.3 + 0.7 * lit);
    }

    if (u_Scene.w > 0.001) {
        vec2 toSun = u_SunScreen.xy - uv;
        vec2 p = uv;
        float weight = 1.0;
        float light = 0.0;
        for (int i = 0; i < 48; i++) {
            p += toSun / 48.0;
            if (isSky(texture(u_Depth, clamp(p, vec2(0.0), vec2(1.0))).r)) light += weight;
            weight *= 0.965;
        }
        float falloff = clamp(1.0 - length(toSun) * 0.8, 0.0, 1.0);
        vec3 c = u_RayColor.rgb * (light / 48.0 * falloff * falloff * u_Scene.w * 0.6);
        col += 1.0 - exp(-c * 1.5);
    }

    fragColor = vec4(col, 1.0);
}
