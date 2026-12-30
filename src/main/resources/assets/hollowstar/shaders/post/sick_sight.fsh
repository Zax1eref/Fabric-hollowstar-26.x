#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform SickConfig {
    vec2 Direction;
    float Radius;
    float Ghost;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// A box blur that is weaker in the middle of the screen, and a second picture beside the first, as with double vision.
// Radius and Ghost are pixels on a screen that is 1080 pixels high.
void main() {
    float scale = InSize.y / 1080.0;
    vec2 fromCentre = (texCoord - 0.5) * 2.0;
    float weight = mix(0.55, 1.0, smoothstep(0.1, 0.9, length(fromCentre)));
    float radius = max(0.5, Radius * weight * scale);
    vec2 texel = Direction / InSize;

    vec4 sum = vec4(0.0);
    float count = 0.0;
    for (float a = -radius; a <= radius + 0.01; a += 1.5) {
        sum += texture(InSampler, texCoord + texel * a);
        count += 1.0;
    }
    if (Ghost > 0.0) {
        vec2 beside = texel * Ghost * weight * scale;
        sum += count * 0.35 * (texture(InSampler, texCoord + beside * 2.0) + texture(InSampler, texCoord - beside));
        count *= 1.7;
    }
    fragColor = sum / count;
}
