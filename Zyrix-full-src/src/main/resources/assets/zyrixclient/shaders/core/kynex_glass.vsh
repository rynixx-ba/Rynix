#version 330
layout(std140) uniform DynamicTransforms { mat4 ModelViewMat; vec4 ColorModulator; vec3 ModelOffset; mat4 TextureMat; };
layout(std140) uniform Projection { mat4 ProjMat; };

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in float LineWidth;

out vec2 vLocal;
out vec4 vAccent;
out vec2 vScreenUv;
out vec2 vMouse;
flat out vec2 vSize;
flat out float vBits;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vLocal = UV0;
    vAccent = Color * ColorModulator;
    vScreenUv = gl_Position.xy / gl_Position.w * 0.5 + 0.5;
    vMouse = vec2(UV1) / 4.0;
    vSize = vec2(UV2) / 4.0;
    vBits = LineWidth;
}
