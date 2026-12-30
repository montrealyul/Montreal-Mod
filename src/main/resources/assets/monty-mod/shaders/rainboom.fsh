#version 330
#extension GL_ARB_separate_shader_objects : require

// The sonic rainboom's shockwave ring.
//
// One quad is drawn per boom, facing along the flight axis and scaled to the ring's current radius. Every
// band, the shock rim and the feathered wake are generated here, so the whole effect costs four vertices
// however wide it gets — a ring built from line segments needs hundreds and still looks like a polygon up
// close.
//
// v_Params carries, per vertex:
//   r  expansion progress, 0 at the burst and 1 at the end of its life
//   g  hue offset, so successive booms are not identical
//   b  intensity
//   a  overall fade

layout (location = 0) in vec2 v_Uv;
layout (location = 1) in vec4 v_Params;

layout (location = 0) out vec4 fragColor;

// The show's ring is banded in spectrum order rather than a smooth gradient — six flat colours with hard
// edges between them. Sampling a palette instead of using a smooth HSV sweep is what keeps that look.
vec3 spectrum(float x) {
    x = fract(x);
    vec3 red    = vec3(0.98, 0.15, 0.17);
    vec3 orange = vec3(1.00, 0.55, 0.10);
    vec3 yellow = vec3(1.00, 0.93, 0.20);
    vec3 green   = vec3(0.20, 0.82, 0.29);
    vec3 blue   = vec3(0.16, 0.45, 0.95);
    vec3 purple = vec3(0.60, 0.24, 0.85);

    float band = x * 6.0;
    if (band < 1.0) return mix(red, orange, smoothstep(0.7, 1.0, band));
    if (band < 2.0) return mix(orange, yellow, smoothstep(1.7, 2.0, band));
    if (band < 3.0) return mix(yellow, green, smoothstep(2.7, 3.0, band));
    if (band < 4.0) return mix(green, blue, smoothstep(3.7, 4.0, band));
    if (band < 5.0) return mix(blue, purple, smoothstep(4.7, 5.0, band));
    return mix(purple, red, smoothstep(5.7, 6.0, band));
}

void main() {
    vec2 quadCoord = v_Uv * 2.0 - 1.0;
    float t = v_Params.r;
    float radius = length(quadCoord);

    // The ring always sits at the quad's edge; the quad itself is what grows. Its band narrows as it
    // expands, which is what sells the energy thinning out rather than a circle simply getting bigger.
    float thickness = mix(0.62, 0.26, t);
    float across = (radius - 1.0) / thickness;
    if (abs(across) > 1.15) discard;

    // Spectrum runs across the band's thickness, red on the leading edge.
    float along = clamp(0.5 - across * 0.5, 0.0, 1.0);
    vec3 colour = spectrum(along * 0.85 + v_Params.g);

    // A white shock rim rides the leading edge — the compressed-air flash the colour trails behind.
    float rim = smoothstep(0.35, 1.0, across);
    colour = mix(colour, vec3(1.0), rim * 0.85);

    // Fine radial striations, turning slowly, so the ring reads as moving air rather than a flat decal.
    float angle = atan(quadCoord.y, quadCoord.x);
    float striations = 0.82 + 0.18 * sin(angle * 26.0 + t * 9.0);

    // Trailing side feathers out much more softly than the leading edge.
    float profile = across > 0.0 ? (1.0 - across) : pow(1.0 + across, 0.65);

    float alpha = profile * striations * v_Params.a * v_Params.b;
    alpha *= smoothstep(0.0, 0.07, t);   // a beat of build-up rather than appearing at full size

    if (alpha <= 0.004) discard;
    fragColor = vec4(colour, clamp(alpha, 0.0, 1.0));
}
