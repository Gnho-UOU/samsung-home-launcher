attribute vec2 a;
varying vec2 uv; // 0,0 is the top left
void main() { uv = vec2(a.x, -a.y) * .5 + .5; gl_Position = vec4(a, 0., 1.); }
