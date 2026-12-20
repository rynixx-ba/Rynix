#version 330

in vec2 vUv;
in vec4 vColor;
in vec2 vPos;

out vec4 fragColor;

void main() {
    // radial blob: UV0 = (x - cx) / r, (y - cy) / r
    float dist = length(vUv);
    float alpha = clamp(1.0 - dist, 0.0, 1.0);
    fragColor = vec4(vColor.rgb, vColor.a * alpha * alpha);
}
