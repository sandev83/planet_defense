precision mediump float;

uniform vec4 uColor;
uniform float uTime;
uniform int uEffect;

varying vec2 vLocal;
varying float vPhase;

void main() {
    if (uEffect == 1) {
        float distanceFromCenter = length(gl_PointCoord - vec2(0.5)) * 2.0;
        float edge = 1.0 - smoothstep(0.35, 1.0, distanceFromCenter);
        float twinkle = 0.62 + 0.38 * sin(uTime * 1.7 + vPhase);
        gl_FragColor = vec4(uColor.rgb, uColor.a * edge * twinkle);
    } else if (uEffect == 2) {
        float radius = length(vLocal);
        float light = 0.78 + 0.22 * max(0.0, dot(normalize(vec3(vLocal, 0.8)), normalize(vec3(-0.55, 0.7, 0.85))));
        float bands = 0.035 * sin(vLocal.y * 25.0 + sin(vLocal.x * 9.0 + uTime * 0.18));
        float rim = 1.0 - 0.14 * smoothstep(0.72, 1.0, radius);
        gl_FragColor = vec4(uColor.rgb * (light + bands) * rim, uColor.a);
    } else if (uEffect == 3) {
        float radius = length(vLocal);
        float alpha = (1.0 - smoothstep(0.12, 1.0, radius)) * 0.55;
        gl_FragColor = vec4(uColor.rgb, uColor.a * alpha);
    } else {
        gl_FragColor = uColor;
    }
}
