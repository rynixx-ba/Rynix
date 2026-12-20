#version 330

in vec2 vLocal;
in vec4 vColor;
flat in vec2 vSize;
flat in float vRadius;

out vec4 fragColor;

float roundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

void main() {
    vec2 p = vLocal - vSize * 0.5;
    float d = roundedBox(p, vSize * 0.5 - 1.0, vRadius);
    float alpha = 1.0 - smoothstep(-1.0, 0.0, d);
    if (alpha <= 0.0) discard;
    fragColor = vec4(vColor.rgb, vColor.a * alpha);
}
