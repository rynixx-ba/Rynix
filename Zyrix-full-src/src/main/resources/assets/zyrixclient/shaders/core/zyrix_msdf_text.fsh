#version 330

layout(std140) uniform ZyrixMsdf {
    vec2 uScaledRes;
    float uPxRange;
};

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float median(vec3 c) {
    return max(min(c.r, c.g), min(max(c.r, c.g), c.b));
}

const float EDGE = 0.48;
// Anti-alias band = SMOOTHNESS * sqrt(2) * atlasRange / uPxRange screen px.
// 0.48 restores the legacy look (old const 25 with range-12 atlases gave a
// 0.68 px band); 1.0 doubled the band to 1.41 px and capped stroke interiors
// at ~0.7 alpha, making every glyph look washed-out and soft.
const float SMOOTHNESS = 0.48;

void main() {
    vec3 msd = texture(Sampler0, texCoord0).rgb;
    float dist = median(msd) - EDGE;

    vec2 h = vec2(dFdx(texCoord0.x), dFdy(texCoord0.y)) * vec2(textureSize(Sampler0, 0));
    float pixels = uPxRange * inversesqrt(h.x * h.x + h.y * h.y);

    float alpha = smoothstep(-SMOOTHNESS, SMOOTHNESS, dist * pixels);
    if (alpha <= 0.001) {
        discard;
    }
    fragColor = vec4(vertexColor.rgb, vertexColor.a * alpha);
}
