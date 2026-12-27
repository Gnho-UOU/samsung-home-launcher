// Puts the baked layers together: moving clouds, twinkling stars, the clock behind the mountain, rippling water, mist.
precision highp float;
varying vec2 uv;
uniform sampler2D land, mask, sky, stars, noise, clock, moon;
uniform float T;     // seconds, starting again after 600: every speed below is a whole number of rounds in 600 s
uniform float night; // 1 when stars and moon are out
uniform float mist;
uniform float alpha; // for fading one scene into the next

const float HORIZON = 837.;
const vec2 MOON = vec2(1463., 134.);

vec3 clouds() {
    float a = fract(T / 60.), b = fract(a + .5);
    vec2 way = vec2(-.075, .004) * (1.25 - uv.y) * (1. - night);
    return mix(texture2D(sky, uv + way * (a - .5)).rgb, texture2D(sky, uv + way * (b - .5)).rgb, abs(2. * a - 1.));
}

void main() {
    vec2 p = uv * vec2(1920., 1080.);
    vec4 m = texture2D(mask, uv);
    vec3 c = vec3(0.);
    if (m.r < .999) {
        c = clouds();
        if (night > .5) {
            float tw = texture2D(noise, p / 97. + vec2(fract(T / 40.), fract(T / 60.))).r;
            float words = smoothstep(70., 30., abs(p.y - 120.)) * smoothstep(340., 260., abs(p.x - 936.)); // fewer stars behind the date
            c += texture2D(stars, uv).rgb * smoothstep(.22, .62, tw) * 1.15 * (1. - .85 * words);
            vec2 q = (p - MOON) / 88. + .5;
            if (all(greaterThan(q, vec2(0.))) && all(lessThan(q, vec2(1.)))) { vec4 k = texture2D(moon, q); c = c * (1. - k.a) + k.rgb; }
        }
        float t = texture2D(clock, uv * vec2(1., 2.)).a * step(uv.y, .499);
        c = mix(c, mix(vec3(.995), vec3(.875, .905, .95), smoothstep(.17, .40, uv.y)), t);
        c *= 1. - m.r;
    }
    if (m.r > .001) {
        vec3 l;
        if (m.g > .5) {
            float d = max(p.y - HORIZON, 6.), z = 89.5 / d;
            vec2 w = vec2((p.x - 960.) / 1053. * z * .28, z * 1.06);
            vec2 g = texture2D(noise, w + vec2(fract(T / 200.), fract(T / 60.))).rg - .5;
            g += .6 * (texture2D(noise, w * 2.7 + vec2(-fract(T / 150.), fract(T / 40.))).rg - .5);
            float calm = smoothstep(.35, .68, texture2D(noise, w * .31 + vec2(0., fract(T / 300.))).b);
            vec2 o = vec2(g.x * .45, g.y) * 15. * (1. + 3. * calm) / (1. + .3 * z) / vec2(1920., 1080.);
            vec2 to = min(uv + o, vec2(1., .9995));
            l = texture2D(land, texture2D(mask, to).g > .95 ? to : uv).rgb;
        } else l = texture2D(land, uv).rgb;
        vec2 f = p / vec2(1500., 420.);
        float n = texture2D(noise, f + vec2(fract(T / 300.), 0.)).b * .6 + texture2D(noise, f * 1.7 + vec2(-fract(T / 200.), .37)).b * .4;
        float band = smoothstep(690., 850., p.y) * smoothstep(960., 868., p.y);
        l = mix(l, texture2D(sky, vec2(uv.x, .74)).rgb * .72, band * smoothstep(.40, .72, n) * mist);
        c += l;
    }
    c += (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(.06711056, .00583715)))) - .5) / 255.; // no banding
    gl_FragColor = vec4(c, alpha);
}
