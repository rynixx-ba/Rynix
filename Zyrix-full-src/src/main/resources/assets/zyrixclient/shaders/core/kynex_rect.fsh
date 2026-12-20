#version 330

in vec2 vLocal;
in vec4 vColor;
flat in ivec2 vSize;
flat in float vRadius;

out vec4 fragColor;

float roundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

vec3 hsv2rgb(vec3 c) {
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

void main() {
    vec2 size = vec2(vSize);
    vec2 p = vLocal - size * 0.5;
    float r = min(vRadius, min(size.x, size.y) * 0.5 - 0.5);
    float d = roundedBox(p, size * 0.5 - 0.5, max(r, 0.0));
    float alpha = 1.0 - smoothstep(-1.0, 0.0, d);
    if (alpha <= 0.0) discard;
#if KYNEX_SHAPE == 0
    fragColor = vec4(vColor.rgb, vColor.a * alpha);
#elif KYNEX_SHAPE == 1
    // hue bar: horizontal hue sweep across the box
    float hue = clamp((vLocal.x + 1.0) / max(size.x, 1.0), 0.0, 1.0);
    fragColor = vec4(hsv2rgb(vec3(hue, 1.0, 1.0)), alpha);
#else
    // saturation / value square: base hue from the vertex color
    vec3 hue = vColor.rgb;
    float sat = clamp(vLocal.x / max(size.x, 1.0), 0.0, 1.0);
    float val = 1.0 - clamp(vLocal.y / max(size.y, 1.0), 0.0, 1.0);
    vec3 col = mix(vec3(1.0), hue, sat) * val;
    fragColor = vec4(col, alpha);
#endif
}
