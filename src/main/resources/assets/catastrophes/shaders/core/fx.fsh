#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// Comme position_tex_color, mais SANS le "discard si alpha < 0.1" ni le brouillard :
// les lueurs et fumées gardent leurs bords doux au lieu d'être coupées en disques.
void main() {
    fragColor = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
}
