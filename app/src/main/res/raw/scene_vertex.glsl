attribute vec2 aPosition;
attribute float aPhase;

uniform mat4 uMvp;
uniform float uTime;
uniform float uPointSize;

varying vec2 vLocal;
varying float vPhase;

void main() {
    vLocal = aPosition;
    vPhase = aPhase;
    gl_Position = uMvp * vec4(aPosition, 0.0, 1.0);
    gl_PointSize = uPointSize * (0.72 + 0.38 * sin(uTime * 1.7 + aPhase));
}
