precision highp float;
varying vec2 k;
varying float a, soft;
uniform float rain, dim;
void main() {
    float s = rain > .5 ? (1. - abs(k.x)) * smoothstep(-1., .7, k.y) * smoothstep(1., .8, k.y) : smoothstep(1., soft, length(k));
    gl_FragColor = vec4(vec3(.93, .96, 1.) * dim, s * a);
}
