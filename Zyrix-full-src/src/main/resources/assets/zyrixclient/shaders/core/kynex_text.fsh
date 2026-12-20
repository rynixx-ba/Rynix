#version 330

uniform sampler2D Sampler0;

in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

void main() {
    vec3 dist = texture(Sampler0, vUv).rgb;
    float d = max(min(dist.r, dist.g), min(max(dist.r, dist.g), dist.b));
    float window = clamp(1.0 / float(KYNEX_DISTANCE_RANGE) * 4.0, 0.05, 0.45);
    float alpha = smoothstep(0.5 - window, 0.5 + window, d);
    if (alpha <= 0.0) discard;
#ifdef KYNEX_PREMULTIPLIED
    fragColor = vec4(vColor.rgb * vColor.a * alpha, vColor.a * alpha);
#else
    fragColor = vec4(vColor.rgb, vColor.a * alpha);
#endif
}
