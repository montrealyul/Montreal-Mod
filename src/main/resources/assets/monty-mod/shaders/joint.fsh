#version 330
#extension GL_ARB_separate_shader_objects : require

layout (location = 0) in vec2 v_Uv;
layout (location = 1) in vec4 v_Params;

uniform sampler2D JointTexture;
layout (location = 0) out vec4 fragColor;

void main() {
    vec4 texel = texture(JointTexture, v_Uv);
    if (texel.a <= 0.02) discard;

    fragColor = vec4(texel.rgb * v_Params.rgb, texel.a * v_Params.a);
}
