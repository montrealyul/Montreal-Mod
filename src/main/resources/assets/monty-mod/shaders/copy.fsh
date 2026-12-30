#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D u_Color;

layout (location = 0) in vec2 v_Uv;
layout (location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(texture(u_Color, v_Uv).rgb, 1.0);
}
