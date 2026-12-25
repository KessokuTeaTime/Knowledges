#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
#ifndef TOOL
#include <minecraft:globals.glsl>

uniform sampler2D Sampler1;
layout(location = 3) flat in int feather;
#endif
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

const vec3 luma = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec4 sprite = texture(Sampler0, texCoord0);
#ifdef GRAY
    sprite = sprite.rrrr;
#endif
    if (sprite.a == 0.0) discard;
#ifdef TOOL
    // Keep the original colored silhouette, lifting only the midtones.
    float peak = max(sprite.r, max(sprite.g, sprite.b));
    sprite.rgb *= 1.0 + smoothstep(0.10, 0.38, dot(sprite.rgb, luma)) * (1.0 - peak);
    fragColor = sprite * vertexColor * ColorModulator;
#else
    float coverage = sprite.a;
#ifdef MONO
    coverage *= mix(0.16, 1.0, smoothstep(0.06, 0.85, dot(sprite.rgb, luma)));
#endif
    vec2 size = vec2(textureSize(Sampler1, 0));
    vec2 uv = 0.5 + (gl_FragCoord.xy - ScreenSize * 0.5) / size;
    vec3 backdrop = texture(Sampler1, uv).rgb;
    float light = dot(backdrop, luma);
    // Keep high-contrast silhouettes pixel accurate; stabilize only ambiguous midtones.
    if (light > 0.31 && light < 0.63) {
        vec2 d = vec2(5.0, 3.0) / size;
        vec3 nearby = texture(Sampler1, uv + d).rgb + texture(Sampler1, uv - d).rgb
                    + texture(Sampler1, uv + vec2(d.x, -d.y)).rgb + texture(Sampler1, uv - vec2(d.x, -d.y)).rgb;
        light = 0.25 * light + 0.1875 * dot(nearby, luma);
    }
    bool accent = any(lessThan(vertexColor.rgb, vec3(0.995)));
    vec3 ink = vec3(light > 0.49 ? 0.0 : 1.0);
    if (accent) {
        ink = vertexColor.rgb;
        // Preserve the status hue; only nudge it when the background is similar.
        float proximity = 1.0 - smoothstep(0.06, 0.48, distance(ink, backdrop));
        float direction = light >= dot(ink, luma) - 0.04 ? -1.0 : 1.0;
        ink = clamp(ink + direction * proximity * vec3(0.04, 0.14, 0.06), 0.0, 1.0);
    }
    if (feather != 0) {
        ink = accent ? vec3(0.0) : 1.0 - ink;
        coverage *= feather == 1 ? 0.14 : 0.055;
    }
    fragColor = vec4(ink, coverage * vertexColor.a) * ColorModulator;
#endif
}
