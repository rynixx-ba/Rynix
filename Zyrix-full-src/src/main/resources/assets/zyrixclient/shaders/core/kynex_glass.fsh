#version 330

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

in vec2 vLocal;
in vec4 vAccent;
in vec2 vScreenUv;
in vec2 vMouse;
flat in vec2 vSize;
flat in float vBits;

out vec4 fragColor;

float roundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

void main() {
    // Kynex bits: radius*4 | quality<<8 | alpha63<<11 | border63<<17 | flag<<23
    float radius = mod(vBits, 256.0) / 4.0;
    float alpha = floor(mod(vBits / 2048.0, 64.0)) / 63.0;
    float border = floor(mod(vBits / 131072.0, 64.0)) / 63.0;
    bool hasBorder = vBits >= 8388608.0;

    vec2 p = vLocal - vSize * 0.5;
    float d = roundedBox(p, vSize * 0.5 - 1.0, radius);
    float coverage = 1.0 - smoothstep(-1.0, 0.0, d);
    if (coverage <= 0.0) discard;

    // ramp texel 0: (brightness, tint, glow, shadow); texel 1: blend flag.
    // The glass pipeline binds the ramp to Sampler2; the solid pipeline binds
    // it to Sampler0, so each branch reads the ramp from its own sampler.
    float brightness;
    float tint;
    float glow;

    vec3 col;
#if KYNEX_GLASS == 1
    vec4 ramp0 = texture(Sampler2, vec2(0.25, 0.5));
    vec4 ramp1 = texture(Sampler2, vec2(0.75, 0.5));
    brightness = ramp0.r * 2.0;
    tint = ramp0.g * 2.0;
    glow = ramp0.b * 2.0;
    float blend = clamp(ramp1.r * 2.0, 0.0, 1.0);
    vec4 blurred = texture(Sampler0, vScreenUv);
    vec4 sharp = texture(Sampler1, vScreenUv);
    col = mix(blurred.rgb, sharp.rgb * 0.6 + blurred.rgb * 0.4, blend) * max(brightness, 0.05);
    // extreme-light accent tint (Theme phasing) + a soft mouse highlight
    col = mix(col, vAccent.rgb, tint * 0.05);
    float mouseGlow = exp(-length(vLocal - vMouse) / max(vSize.x, 40.0)) * glow * 0.12;
    col += vec3(mouseGlow);
#else
    vec4 solidRamp = texture(Sampler0, vec2(0.25, 0.5));
    brightness = solidRamp.r * 2.0;
    tint = solidRamp.g * 2.0;
    col = mix(vec3(0.0), vAccent.rgb, 0.045) * brightness + vec3(0.05, 0.06, 0.09);
#endif

    if (hasBorder) {
        // the 1px POPUP_BORDER: a light accent-tinged edge band
        float edge = 1.0 - smoothstep(-1.75, -0.25, d);
        col = mix(col, col * 1.45 + vec3(0.02), edge * border);
    }

    fragColor = vec4(col, alpha * coverage);
}
