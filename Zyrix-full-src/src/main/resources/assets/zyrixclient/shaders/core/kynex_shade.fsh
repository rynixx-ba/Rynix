#version 330

in vec2 vUv;
in vec4 vColor;
in vec2 vPos;

out vec4 fragColor;

void main() {
    // animated theme gradient over the 620x360 window design space:
    // a slow diagonal drift between accent and its deep secondary
    float t = vUv.x * 0.001;
    vec2 p = vPos / vec2(620.0, 360.0);
    float wave = sin((p.x + p.y) * 2.2 + t) * 0.5 + 0.5;
    vec3 accent = vColor.rgb;
    vec3 secondary = vec3(vUv.y / 255.0);
    secondary = accent * 0.22;
    vec3 col = mix(accent * 0.12, secondary, wave * 0.85 + 0.15);
    fragColor = vec4(col, vColor.a * 0.55);
}
