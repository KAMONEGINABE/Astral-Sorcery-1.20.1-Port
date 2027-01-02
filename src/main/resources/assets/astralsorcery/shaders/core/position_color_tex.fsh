#version 150

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// The shader of the game drops everything that is less than 10% opaque, which cuts off effects that fade out
void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    if (color.a < 0.001) {
        discard;
    }
    fragColor = color * ColorModulator;
}
