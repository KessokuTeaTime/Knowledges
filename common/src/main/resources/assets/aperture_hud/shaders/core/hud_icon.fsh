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
    // A bright fleck in stone should not punch a hole in a stroke. A real edge
    // has bright neighbors along at least one axis, so it retains the local mask.
    float bright = smoothstep(0.55, 0.64, light);
    if (bright > 0.0 && light < 0.82) {
        vec2 d = vec2(8.0) / size;
        vec3 horizontal = texture(Sampler1, uv + vec2(d.x, 0)).rgb + texture(Sampler1, uv - vec2(d.x, 0)).rgb;
        vec3 vertical = texture(Sampler1, uv + vec2(0, d.y)).rgb + texture(Sampler1, uv - vec2(0, d.y)).rgb;
        float support = 0.5 * max(dot(horizontal, luma), dot(vertical, luma));
        bright *= max(smoothstep(0.48, 0.60, support), smoothstep(0.68, 0.82, light));
    }
    // Saturated highlights (notably cyan ore) carry less white than their luma suggests.
    float neutral = min(backdrop.r, min(backdrop.g, backdrop.b));
    bright *= smoothstep(0.38, 0.59, neutral);
    vec3 ink = mix(1.0 - backdrop, vec3(1.0), 0.84) * (1.0 - 0.82 * bright);
    bool accent = any(lessThan(vertexColor.rgb, vec3(0.995)));
    if (accent) {
        ink = vertexColor.rgb;
        // Preserve the status hue; only nudge it when the background is similar.
        float proximity = 1.0 - smoothstep(0.06, 0.48, distance(ink, backdrop));
        float direction = light >= dot(ink, luma) - 0.04 ? -1.0 : 1.0;
        ink = clamp(ink + direction * proximity * vec3(0.04, 0.14, 0.06), 0.0, 1.0);
    }
    // Foliage can match the growth accent in hue even at a different saturation.
    bool green = accent && ink.g > max(ink.r, ink.b) && backdrop.g > max(backdrop.r, backdrop.b);
    if (green) {
        float match = 1.0 - smoothstep(0.12, 0.54, abs(dot(ink, luma) - light));
        ink = mix(ink, vec3(0.93, 1.0, 0.72), 0.72 * match);
    }
    if (feather != 0) {
        ink = vec3(!accent && dot(ink, luma) < 0.5 ? 1.0 : 0.0);
        coverage *= feather == 1 ? (green ? 0.38 : 0.14) : (green ? 0.12 : 0.055);
    }
    fragColor = vec4(ink, coverage * vertexColor.a) * ColorModulator;
#endif
}
