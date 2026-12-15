#version 120

// Motion Blur de Bonth: mezcla cada cuadro con el anterior (BlurFactor = cuanto se queda del anterior)
uniform sampler2D DiffuseSampler;
uniform sampler2D PrevSampler;
uniform float BlurFactor;

varying vec2 texCoord;

void main() {
    vec4 cur = texture2D(DiffuseSampler, texCoord);
    vec4 prev = texture2D(PrevSampler, texCoord);
    gl_FragColor = vec4(mix(cur.rgb, prev.rgb, BlurFactor), 1.0);
}
