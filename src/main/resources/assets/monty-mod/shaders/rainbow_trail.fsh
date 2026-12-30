#version 330
#extension GL_ARB_separate_shader_objects : require

// The rainbow wake, as a ribbon rather than a bundle of lines.
//
// Lines cannot do this: the bands have to hold their width whatever the distance, keep hard edges between
// each other, stay soft at the outside, and brighten toward the head. Six coloured lines give six lines —
// at range they converge into one, and up close they separate into stripes with gaps between them.
//
// v_Params carries, per vertex:
//   r  flow offset, drifting the bands slowly along their own order
//   g  head brightness, 1 at the newest segment
//   b  use the trans pride flag palette when greater than 0.5
//   a  fade with age

layout (location = 0) in vec2 v_Uv;
layout (location = 1) in vec4 v_Params;

layout (location = 0) out vec4 fragColor;

// Same six as the shockwave, in the same order, so the wake and the ring are obviously the one effect.
vec3 bands(float x) {
    x = fract(x);
    vec3 red    = vec3(0.98, 0.15, 0.17);
    vec3 orange = vec3(1.00, 0.55, 0.10);
    vec3 yellow = vec3(1.00, 0.93, 0.20);
    vec3 green  = vec3(0.20, 0.82, 0.29);
    vec3 blue   = vec3(0.16, 0.45, 0.95);
    vec3 purple = vec3(0.60, 0.24, 0.85);

    float b = x * 6.0;
    // Narrow blends only — the show's bands meet, they do not gradient into one another.
    if (b < 1.0) return mix(red, orange, smoothstep(0.86, 1.0, b));
    if (b < 2.0) return mix(orange, yellow, smoothstep(1.86, 2.0, b));
    if (b < 3.0) return mix(yellow, green, smoothstep(2.86, 3.0, b));
    if (b < 4.0) return mix(green, blue, smoothstep(3.86, 4.0, b));
    if (b < 5.0) return mix(blue, purple, smoothstep(4.86, 5.0, b));
    return mix(purple, red, smoothstep(5.86, 6.0, b));
}

vec3 transPrideBands(float x) {
    float band = min(floor(clamp(x, 0.0, 0.999999) * 5.0), 4.0);
    vec3 lightBlue = vec3(91.0, 206.0, 250.0) / 255.0;
    vec3 pink = vec3(245.0, 169.0, 184.0) / 255.0;
    vec3 white = vec3(1.0);

    if (band < 0.5 || band > 3.5) return lightBlue;
    if (band < 1.5 || band > 2.5) return pink;
    return white;
}

void main() {
    float across = v_Uv.x;
    float along = v_Uv.y;

    vec3 colour = v_Params.b > 0.5
        ? transPrideBands(across)
        : bands(across * 0.92 + 0.04 + v_Params.r);

    // Feathered outer edges, so the ribbon has no hard silhouette against the sky.
    float edge = smoothstep(0.0, 0.07, across) * smoothstep(1.0, 0.93, across);

    // A brighter core down the middle — the trail in the show reads as lit from inside, not painted flat.
    float core = 1.0 - abs(across - 0.5) * 2.0;
    colour = mix(colour, colour + vec3(0.35), pow(max(core, 0.0), 3.0) * 0.55);

    // Fine lengthwise striations, drifting, so a long straight run is not a flat slab of colour.
    float grain = 0.9 + 0.1 * sin(along * 90.0 + v_Params.r * 40.0);

    // The newest length is hottest and fades back along the tail.
    float head = mix(0.7, 1.0, v_Params.g);

    float alpha = v_Params.a * edge * grain * head;
    if (alpha <= 0.004) discard;
    fragColor = vec4(colour, clamp(alpha, 0.0, 1.0));
}
