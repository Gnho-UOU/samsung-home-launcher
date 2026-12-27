// Snowflakes and raindrops: each is a small quad that falls by itself. seed: place, height, nearness, swing
attribute vec4 seed;
attribute vec2 corner;
uniform float T, rain, alpha;
varying vec2 k;
varying float a, soft;
float rounds(float speed) { return floor(speed * 600. / 1240.) / 600.; } // whole falls in 600 s, so that T can start again
void main() {
    float z = seed.z;
    k = corner;
    vec2 p, size;
    float y = fract(seed.y + T * rounds(rain > .5 ? mix(1500., 2700., z) : mix(26., 92., z * z))) * 1240. - 80.;
    if (rain > .5) {
        size = vec2(mix(.8, 1.5, z), mix(26., 82., z));
        p = vec2(seed.x * 2040. - 20. - y * .07 + corner.x * size.x - corner.y * size.y * .07, y + corner.y * size.y);
        a = mix(.10, .24, z); soft = 0.;
    } else {
        size = vec2(mix(1.6, 7.5, z * z * z));
        float swing = sin(T * 6.2831853 * floor(20. + 40. * seed.w) / 600. + seed.w * 40.) * mix(8., 30., z);
        p = vec2(seed.x * 2000. - 40. + swing, y) + corner * size;
        a = mix(.85, .42, z * z); soft = mix(.55, .0, z);
    }
    a *= alpha;
    gl_Position = vec4(p.x / 960. - 1., 1. - p.y / 540., 0., 1.);
}
