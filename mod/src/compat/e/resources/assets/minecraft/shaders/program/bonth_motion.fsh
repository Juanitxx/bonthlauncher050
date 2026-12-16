#version 150

// Motion blur de Bonth: mezcla el cuadro de ahora con el anterior (que ya traia la mezcla de antes), asi queda una estela suave.
uniform sampler2D DiffuseSampler;
uniform sampler2D PrevSampler;
uniform float Strength;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 now = texture(DiffuseSampler, texCoord).rgb;
    vec3 before = texture(PrevSampler, texCoord).rgb;
    fragColor = vec4(mix(now, before, clamp(Strength, 0.0, 0.95)), 1.0);
}
