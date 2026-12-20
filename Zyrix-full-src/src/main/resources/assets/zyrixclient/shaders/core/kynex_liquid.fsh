#version 330

// Liquid Glass surface (Kynex ClickGUI "Liquid Glass" material).
// Reuses the kynex_glass vertex stage: UV0 = local px, UV1 = mouse*4,
// UV2 = size*4, LineWidth = packed bits (radius*4 | phaseHi<<8 | alpha63<<11 |
// border63<<17 | borderFlag<<23), Color = accent rgb + liquid phase low byte.
//
// Sampler0 = blurred backdrop (half-res), Sampler1 = lightly blurred backdrop,
// Sampler2 = 2x1 ramp: texel 0 (brightness, tint, glow, shadow),
// texel 1 (blend, refraction, -, -).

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

const float TAU = 6.28318530718;
const float LUMA_R = 0.2126;
const float LUMA_G = 0.7152;
const float LUMA_B = 0.0722;

float roundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

// Outward unit normal of the rounded-box SDF at p.
vec2 boxOutward(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    if (q.x > 0.0 && q.y > 0.0) {
        return normalize(q) * s;
    }
    return q.x > q.y ? vec2(s.x, 0.0) : vec2(0.0, s.y);
}

void main() {
    // ---- unpack the glass bits -------------------------------------------
    float radius = mod(vBits, 256.0) / 4.0;
    float phaseHi = floor(mod(vBits / 256.0, 8.0));
    float alpha = floor(mod(vBits / 2048.0, 64.0)) / 63.0;
    float border = floor(mod(vBits / 131072.0, 64.0)) / 63.0;
    bool hasBorder = vBits >= 8388608.0;
    float phase = (phaseHi * 256.0 + floor(vAccent.a * 255.0 + 0.5)) / 2047.0;

    // ---- glass settings ramp ---------------------------------------------
    vec4 ramp0 = texture(Sampler2, vec2(0.25, 0.5));
    vec4 ramp1 = texture(Sampler2, vec2(0.75, 0.5));
    float brightness = ramp0.r * 2.0;
    float tint = ramp0.g * 2.0;
    float glow = ramp0.b * 2.0;
    float shadow = ramp0.a * 2.0;
    float blend = clamp(ramp1.r * 2.0, 0.0, 1.0);
    float refraction = clamp(ramp1.g * 2.0, 0.0, 1.5);

    // ---- rounded-box SDF ---------------------------------------------------
    vec2 halfSize = vSize * 0.5;
    vec2 p = vLocal - halfSize;

    // UV shift per GUI pixel (independent of GUI scale / entrance zoom).
    // Evaluated before the discard so derivatives stay in uniform control flow.
    vec2 uvPerPx = vec2(
        length(dFdx(vScreenUv)) / max(length(dFdx(vLocal)), 0.0001),
        length(dFdy(vScreenUv)) / max(length(dFdy(vLocal)), 0.0001));

    float r = clamp(radius, 0.0, max(min(halfSize.x, halfSize.y) - 1.0, 0.0));
    float d = roundedBox(p, halfSize - 1.0, r);
    float coverage = 1.0 - smoothstep(-1.0, 0.0, d);
    if (coverage <= 0.0) discard;

    float edge = max(-d, 0.0);
    vec2 outward = boxOutward(p, halfSize - 1.0, r);
    float shortSide = max(min(vSize.x, vSize.y), 1.0);
    float rim = clamp(border, 0.0, 1.0);
    float t = phase * TAU;

    // ---- lens bezel: the curved band along the rim that bends the backdrop -
    float bezel = clamp(shortSide * 0.20, 5.0, 28.0);
    float lens = clamp(1.0 - edge / bezel, 0.0, 1.0);
    float bulge = lens * lens * (3.0 - 2.0 * lens);
    float slope = lens / sqrt(max(1.0 - lens * lens, 0.035));

    // ---- slow liquid drift: two counter-phased waves travel through the glass
    float flowA = sin(vLocal.x * 0.042 + vLocal.y * 0.031 + t);
    float flowB = sin(vLocal.y * 0.050 - vLocal.x * 0.026 - t * 2.0 + 1.7);
    vec2 ripple = vec2(flowA, flowB);

    // ---- refraction: displacement in GUI px, strongest at the rim ----------
    vec2 bendDir = outward + ripple * (0.16 * lens);
    vec2 offsetPx = bendDir * (bezel * 0.62 * bulge * refraction);
    vec2 shift = offsetPx * uvPerPx;

    // chromatic dispersion: red bends least, blue bends most
    vec2 uvR = clamp(vScreenUv + shift * 0.86, vec2(0.002), vec2(0.998));
    vec2 uvG = clamp(vScreenUv + shift, vec2(0.002), vec2(0.998));
    vec2 uvB = clamp(vScreenUv + shift * 1.14, vec2(0.002), vec2(0.998));
    vec3 blurCol = vec3(texture(Sampler0, uvR).r, texture(Sampler0, uvG).g, texture(Sampler0, uvB).b);
    vec3 sharpCol = texture(Sampler1, uvG).rgb;
    vec3 col = mix(blurCol, sharpCol * 0.62 + blurCol * 0.38, blend);

    // ---- frosted richness + tinted glass darkening -------------------------
    float lum = dot(col, vec3(LUMA_R, LUMA_G, LUMA_B));
    col = mix(vec3(lum), col, 1.0 + 0.24 * tint);
    float dim = mix(1.0, clamp(brightness * 1.25, 0.06, 1.0), 0.88);
    col *= dim;
    col = mix(col, vAccent.rgb, tint * 0.06);

    // ---- inner shadow hugging the bottom / right rim for depth -------------
    float v = clamp(vLocal.y / max(vSize.y, 1.0), 0.0, 1.0);
    float sideWeight = 0.25 + 0.45 * max(outward.y, 0.0) + 0.35 * max(outward.x, 0.0);
    col *= 1.0 - shadow * 0.42 * bulge * sideWeight;

    // ---- top gloss + bottom accent glow (analytic, band-free) --------------
    float gloss = pow(1.0 - v, 2.3);
    col += vec3(1.0) * gloss * (0.045 + 0.075 * rim) * (0.6 + 0.4 * bulge);
    col += vAccent.rgb * pow(v, 2.6) * (0.035 + 0.085 * rim);

    // ---- liquid caustics: soft travelling light filaments ------------------
    float c1 = sin(vLocal.x * 0.046 + t + sin(vLocal.y * 0.055 - t * 1.4) * 1.25);
    float c2 = sin(vLocal.y * 0.041 - t * 1.2 + sin(vLocal.x * 0.033 + t * 0.8) * 1.15);
    float caustic = (c1 * 0.5 + 0.5) * (c2 * 0.5 + 0.5);
    float midMask = clamp(1.0 - abs(v - 0.46) * 1.7, 0.0, 1.0);
    col += vec3(1.0) * caustic * midMask * (0.018 + 0.040 * rim);

    // ---- pointer light: soft halo + tight specular spot following the mouse -
    float md = length(vLocal - vMouse);
    float halo = exp(-md / max(shortSide * 0.55, 26.0));
    float spot = exp(-md / max(shortSide * 0.16, 9.0));
    col += mix(vec3(1.0), vAccent.rgb, 0.35) * halo * glow * 0.13;
    col += vec3(1.0) * spot * glow * 0.09;

    // ---- fresnel rim: white key light top-left, accent counter-light bottom-right
    float nz = 1.0 / sqrt(1.0 + slope * slope * 1.9);
    float fresnel = pow(1.0 - clamp(nz, 0.0, 1.0), 2.2) * 1.35;
    vec2 lightDir = normalize(vec2(-0.52, -0.85));
    float facing = dot(outward, lightDir);
    float key = max(facing, 0.0);
    float counter = max(-facing, 0.0);
    float rimScale = 0.35 + 0.65 * rim;
    col = mix(col, vec3(1.0), clamp(fresnel * (0.10 + 0.85 * key * key) * rimScale, 0.0, 1.0));
    col = mix(col, mix(vAccent.rgb, vec3(1.0), 0.30), clamp(fresnel * counter * counter * (0.22 + 0.55 * rim), 0.0, 1.0));

    // ---- crisp 1px inner specular line --------------------------------------
    float lineMask = 1.0 - smoothstep(0.0, 1.5, edge);
    col += vec3(1.0) * lineMask * (0.26 + 0.50 * key) * rimScale * 0.65;
    col += vAccent.rgb * lineMask * (0.20 + 0.55 * counter) * rimScale * 0.55;

    // ---- optional crisp accent border (cards / panels) ----------------------
    if (hasBorder) {
        float edgeBand = 1.0 - smoothstep(-1.75, -0.25, d);
        col = mix(col, mix(col * 1.18 + 0.02, vAccent.rgb, 0.38), edgeBand * rim * 0.80);
    }

    fragColor = vec4(clamp(col, 0.0, 1.0), alpha * coverage);
}
