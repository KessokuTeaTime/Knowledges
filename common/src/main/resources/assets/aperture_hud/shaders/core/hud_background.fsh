#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D InSampler;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 background;

void main() {
    background = texture(InSampler, (texCoord - 0.5) * ColorModulator.xy + 0.5);
}
