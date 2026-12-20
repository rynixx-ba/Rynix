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
flat out vec3 vSecondary;
flat out vec2 vSize;
flat out float vRadius;
flat out float vBits;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vLocal = UV0;
    vAccent = Color * ColorModulator;
    // UV1.x = secondary colour 0xRRGGBB, UV1.y = corner radius * 4
    int sec = UV1.x;
    vSecondary = vec3(float((sec >> 16) & 255), float((sec >> 8) & 255), float(sec & 255)) / 255.0;
    vSize = vec2(UV2) / 4.0;
    vRadius = float(UV1.y) / 4.0;
    vBits = LineWidth;
}
