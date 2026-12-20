#version 330

// Kynex ClickGUI animated backgrounds - one procedural quad for every style.
// Vertex packing (GLASS_FORMAT): UV0 = local px, UV1 = (secondary 0xRRGGBB,
// cornerRadius*4), UV2 = size*4, LineWidth = bits:
//   bits = style (0..7) | intensity63 << 3 | phase14 << 9
//   style: 0 MINIMAL, 1 GRADIENT, 2 AURORA, 3 EMBER, 4 CYBER_GRID, 5 SAKURA
// phase runs 0..1 over a 24 s loop; every motion is periodic in phase so the
// loop is seamless. Output is premultiplied-additive (ONE, ONE_MINUS_SRC_ALPHA)
// and clipped to the rounded window shape.

in vec2 vLocal;
in vec4 vAccent;
flat in vec3 vSecondary;
flat in vec2 vSize;
flat in float vRadius;
flat in float vBits;

out vec4 fragColor;

const float TAU = 6.28318530718;

float roundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float hash1(float n) {
    return fract(sin(n * 12.9898 + 78.233) * 43758.5453);
}

// 0 - MINIMAL: clean static wash, a faint top sheen and two corner tints.
vec3 styleMinimal(vec2 uv, vec3 accent, vec3 secondary, float intensity) {
    float top = pow(clamp(1.0 - uv.y, 0.0, 1.0), 2.2);
    float tl = exp(-length((uv - vec2(0.12, 0.08)) * vec2(1.0, 1.5)) * 2.4);
    float br = exp(-length((uv - vec2(0.88, 0.94)) * vec2(1.0, 1.5)) * 2.4);
    vec3 col = accent * (tl * 0.50 + top * 0.10) + secondary * br * 0.50;
    return col * (0.11 * intensity);
}

// 1 - GRADIENT: dual-tone diagonal wash plus four soft orbiting light pools.
vec3 styleGradient(float t, vec2 uv, vec2 size, vec3 accent, vec3 secondary, float intensity) {
    float aspect = size.x / max(size.y, 1.0);
    float diag = clamp(uv.x * 0.62 + uv.y * 0.38, 0.0, 1.0);
    vec3 col = mix(accent, secondary, diag) * 0.14;

    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float dir = (i == 1 || i == 3) ? -1.0 : 1.0;
        vec2 c = vec2(
            0.5 + 0.33 * sin(t * dir + fi * 1.7 + 0.4),
            0.5 + 0.29 * cos(t + fi * 2.3 + 0.8));
        vec2 q = (uv - c) * vec2(aspect, 1.0);
        float g = exp(-dot(q, q) * 9.0);
        vec3 bc = mix(accent, secondary, 0.5 + 0.5 * sin(t * 2.0 + fi * 1.9));
        col += bc * g * (0.34 - fi * 0.04);
    }

    return col * intensity;
}

// 2 - AURORA: layered light curtains with a bright hem and drifting ray filaments.
vec3 styleAurora(float t, vec2 uv, vec3 accent, vec3 secondary, float intensity) {
    vec3 col = vec3(0.0);

    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float dir = (i == 1) ? -1.0 : 1.0;
        float baseY = 0.20 + 0.16 * fi;
        float w1 = sin(uv.x * (4.6 + fi * 1.4) + t * dir * (1.0 + fi));
        float w2 = sin(uv.x * (10.2 - fi * 1.3) - t * dir * 2.0 + fi * 1.3);
        float w3 = sin(uv.x * (17.0 + fi * 2.0) + t * 2.0 + fi);
        float yc = baseY + 0.065 * w1 + 0.028 * w2 + 0.010 * w3;

        float dy = uv.y - yc;
        // thin bright hem at the bottom of the curtain, soft diffuse fade upward
        float hem = exp(-abs(dy) * 95.0);
        float up = dy < 0.0 ? exp(dy * 5.2) : exp(-dy * 26.0);
        // vertical rays: bright filaments separated by darker gaps
        float rayPhase = uv.x * (38.0 + fi * 12.0) + sin(uv.x * (7.0 + fi * 2.0) + t * dir) * 3.0 + fi * 1.7;
        float rays = pow(0.5 + 0.5 * sin(rayPhase), 1.6);
        float rays2 = pow(0.5 + 0.5 * sin(rayPhase * 2.3 + 1.1), 2.0);
        float curtain = up * (0.28 + 0.72 * rays) * (0.72 + 0.28 * rays2);
        float swell = 0.55 + 0.45 * sin(uv.x * (2.1 + fi * 0.8) + t * dir * 2.0 + fi * 1.9);

        vec3 c = mix(accent, secondary, clamp(0.5 + 0.5 * sin(uv.x * 1.9 + fi * 1.7 + t * dir), 0.0, 1.0));
        c = mix(c, vec3(1.0), 0.10);
        col += c * curtain * swell * (0.62 - fi * 0.10);
        col += mix(c, vec3(1.0), 0.35) * hem * (0.55 + 0.45 * rays) * (0.55 - fi * 0.08);
    }

    // faint upper-atmosphere glow
    col += mix(accent, secondary, 0.5) * exp(-uv.y * 5.0) * 0.05;
    return col * intensity;
}

// 3 - EMBER: rising glowing embers with sway, flicker and a hot core.
vec3 styleEmber(float t, float phase, vec2 local, vec2 size, vec3 accent, vec3 secondary, float intensity) {
    vec3 col = vec3(0.0);
    float pxScale = max(min(size.x, size.y) / 360.0, 0.5);

    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float h1 = hash1(fi * 1.31 + 0.7);
        float h2 = hash1(fi * 2.17 + 3.1);
        float h3 = fract(h1 * 7.13 + 0.37);
        float h4 = fract(h2 * 5.71 + 0.61);

        float speed = 1.0 + floor(h2 * 2.0);                  // 1..2 rises per loop
        float fy = fract(h1 + phase * speed);                 // 0 bottom -> 1 top
        float yNorm = 1.0 - fy;                               // 1 bottom -> 0 top
        float swayCycles = 1.0 + floor(h4 * 2.0);
        float xNorm = fract(h3 + 0.035 * sin(t * swayCycles + h4 * TAU) + 0.012 * sin(t * 3.0 + fi));
        vec2 pos = vec2(xNorm * size.x, yNorm * size.y);

        float radius = (1.2 + 2.2 * h4) * pxScale * 2.0;
        vec2 d = local - pos;
        float dist2 = dot(d, d);
        float core = exp(-dist2 / (radius * radius));
        float halo = exp(-dist2 / (radius * radius * 10.0));

        float fade = smoothstep(0.0, 0.20, yNorm) * (1.0 - smoothstep(0.93, 1.0, yNorm));
        float flicker = 0.72 + 0.28 * sin(t * 3.0 + fi * 2.7);
        vec3 c = mix(accent, secondary, h4);
        c = mix(c, vec3(1.0), core * 0.38);
        col += (core + halo * 0.32) * fade * flicker * c * (0.55 + 0.35 * h3);
    }

    return col * (1.25 * intensity);
}

// 4 - CYBER_GRID: synthwave perspective neon floor with a glowing horizon.
vec3 styleCyber(float phase, vec2 uv, vec2 size, vec3 accent, vec3 secondary, float intensity) {
    float aspect = size.x / max(size.y, 1.0);
    float horizon = 0.44;
    float dy = uv.y - horizon;
    vec3 col = vec3(0.0);

    // perspective floor coordinates (derivatives stay in uniform control flow)
    float dyG = max(dy, 0.0025);
    float inv = 1.0 / dyG;
    float wx = (uv.x - 0.5) * aspect * inv * 0.34;
    float wz = inv * 1.05 + phase * 3.0;
    float lx = abs(fract(wx + 0.5) - 0.5);
    float lz = abs(fract(wz + 0.5) - 0.5);
    float fwx = fwidth(wx) * 1.35;
    float fwz = fwidth(wz) * 1.35;
    float gx = 1.0 - smoothstep(0.0, fwx, lx);
    float gz = 1.0 - smoothstep(0.0, fwz, lz);

    if (dy > 0.0) {
        float fade = smoothstep(0.0, 0.14, dy) * (0.40 + 0.60 * smoothstep(0.0, 0.55, dy));
        col += (accent * gz * 0.95 + secondary * gx * 0.85) * fade * 0.62;
    }

    // horizon line + haze on both sides
    col += mix(accent, vec3(1.0), 0.35) * exp(-abs(dy) * 46.0) * 0.72;
    col += secondary * exp(-abs(dy) * 10.0) * 0.14;
    if (dy > 0.0) {
        col += accent * exp(-dy * 22.0) * 0.10;
    }
    return col * intensity;
}

// 5 - SAKURA: rotating petals falling with drift and a notched teardrop shape.
vec3 styleSakura(float t, float phase, vec2 local, vec2 size, vec3 accent, vec3 secondary, float intensity) {
    vec3 col = vec3(0.0);
    float pxScale = max(min(size.x, size.y) / 360.0, 0.5);

    for (int i = 0; i < 14; i++) {
        float fi = float(i);
        float h1 = hash1(fi * 1.73 + 1.9);
        float h2 = hash1(fi * 2.41 + 4.3);
        float h3 = fract(h1 * 6.31 + 0.19);
        float h4 = fract(h2 * 4.87 + 0.53);

        float speed = 1.0 + floor(h2 * 2.0);                  // 1..2 falls per loop
        float fy = fract(h1 + phase * speed);                 // 0 top -> 1 bottom
        float swayCycles = 1.0 + floor(h4 * 2.0);
        float xNorm = fract(h3 + 0.10 * fy + 0.03 * sin(t * swayCycles + h4 * TAU));
        vec2 pos = vec2(xNorm * size.x, (fy * 1.12 - 0.06) * size.y);

        float sizePx = (3.6 + 3.6 * h4) * pxScale * 1.8;
        float turns = floor(h4 * 5.0) - 2.0;                  // -2..2 whole turns per loop
        float rot = h3 * TAU + t * turns;
        float cr = cos(rot);
        float sr = sin(rot);
        vec2 d = local - pos;
        vec2 q = vec2(d.x * cr + d.y * sr, -d.x * sr + d.y * cr);
        vec2 qn = vec2(q.x / sizePx, q.y / (sizePx * 0.62));
        float e = dot(qn, qn);
        float notch = smoothstep(0.35, 1.05, qn.x) * smoothstep(0.72, 0.0, abs(qn.y));
        float shape = smoothstep(1.0, 0.58, e) * (1.0 - 0.88 * notch);

        float fade = smoothstep(0.0, 0.06, fy) * (1.0 - smoothstep(0.92, 1.0, fy));
        vec3 c = mix(accent, secondary, h4);
        c = mix(c, vec3(1.0), 0.22);
        float edge = 0.85 + 0.15 * (1.0 - clamp(e, 0.0, 1.0));
        col += c * shape * fade * edge * 0.72;
    }

    return col * intensity;
}

void main() {
    float styleId = mod(vBits, 8.0);
    float intensity = floor(mod(vBits / 8.0, 64.0)) / 63.0;
    float phase = floor(vBits / 512.0) / 16383.0;
    float t = phase * TAU;

    vec2 halfSize = vSize * 0.5;
    float r = clamp(vRadius, 0.0, max(min(halfSize.x, halfSize.y) - 1.0, 0.0));
    float d = roundedBox(vLocal - halfSize, halfSize - 1.0, r);
    float cover = 1.0 - smoothstep(-1.0, 0.0, d);
    // no discard: keep the style branches (and their derivatives) uniform
    vec2 uv = vLocal / max(vSize, vec2(1.0));
    vec3 accent = vAccent.rgb;
    vec3 secondary = vSecondary;

    vec3 col = vec3(0.0);
    if (styleId < 0.5) {
        col = styleMinimal(uv, accent, secondary, intensity);
    } else if (styleId < 1.5) {
        col = styleGradient(t, uv, vSize, accent, secondary, intensity);
    } else if (styleId < 2.5) {
        col = styleAurora(t, uv, accent, secondary, intensity);
    } else if (styleId < 3.5) {
        col = styleEmber(t, phase, vLocal, vSize, accent, secondary, intensity);
    } else if (styleId < 4.5) {
        col = styleCyber(phase, uv, vSize, accent, secondary, intensity);
    } else {
        col = styleSakura(t, phase, vLocal, vSize, accent, secondary, intensity);
    }

    col = max(col, vec3(0.0));
    float alpha = clamp(max(col.r, max(col.g, col.b)) * 0.9, 0.0, 1.0);
    fragColor = vec4(col * cover, alpha * cover);
}
