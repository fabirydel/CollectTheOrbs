package com.spaceship.handlers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader.TextureParameter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Pixmap.Format;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.Texture.TextureWrap;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.IntArray;

import java.nio.ByteBuffer;

/**
 * Planets, moons, comets and, seldom, a black hole that drift by in the distance, lit like in a film: one hard light from
 * the side, black shadows and a little grain. They are always larger than the screen is wide and slow. Each galaxy lends
 * them its light and the colour of their air, so that they belong to it. A shader wraps a map (its light and dark ground
 * and its heights) around a sphere, turns it and lights it. They are kept dim: the orbs stay the brightest things.
 *
 * Drawn after the star layers, so no star shines through a planet. Only the play screen has them, not the menu.
 */
public class SkyBodies {
	/** master switch */
	public static boolean ENABLED = true;

	private static final int ROCK = 0, DUST = 1, ICE = 2, STORM = 3, GIANT = 4, LAVA = 5, CRACKED = 6, CANYONS = 7, MARIA = 8, EYES = 9,
			BOULDER = 10, SHARD = 11, HOLE = 12, COMET = 13;
	/** maps drawn by tools/art/planets.py */
	private static final String[] MAPS = { "rock", "dust", "ice", "storm", "giant", "lava", "cracked", "canyons", "maria", "eyes" };
	private static final String[] ASTEROIDS = { "boulder", "shard" };
	private static final int RINGS = 8;		// how many different ones ring.png holds
	/** per kind: dark ground, light ground, air, how rough, how soft the edge of the night is, how much fine detail close up */
	private static final float[][] LOOK = {
			{ 0.030f, 0.028f, 0.026f, 0.36f, 0.335f, 0.305f, 0f, 0f, 0f, 1.5f, 0.04f, 1f },
			{ 0.050f, 0.028f, 0.017f, 0.42f, 0.285f, 0.185f, 0.11f, 0.075f, 0.05f, 1.2f, 0.10f, 1f },
			{ 0.050f, 0.062f, 0.075f, 0.50f, 0.525f, 0.54f, 0.09f, 0.115f, 0.14f, 1.4f, 0.10f, 1f },
			{ 0.004f, 0.010f, 0.017f, 0.50f, 0.52f, 0.53f, 0.07f, 0.13f, 0.21f, 0.5f, 0.16f, 0.4f },
			{ 0.075f, 0.050f, 0.032f, 0.46f, 0.385f, 0.285f, 0.05f, 0.04f, 0.028f, 0.0f, 0.22f, 0.3f },
			{ 0.012f, 0.011f, 0.011f, 0.20f, 0.18f, 0.17f, 0.06f, 0.035f, 0.02f, 1.4f, 0.08f, 1f },
			{ 0.090f, 0.070f, 0.055f, 0.54f, 0.54f, 0.53f, 0.03f, 0.04f, 0.05f, 1.3f, 0.06f, 0.7f },
			{ 0.045f, 0.028f, 0.020f, 0.46f, 0.36f, 0.27f, 0.07f, 0.055f, 0.045f, 1.4f, 0.09f, 1f },
			{ 0.022f, 0.022f, 0.023f, 0.44f, 0.43f, 0.41f, 0f, 0f, 0f, 1.4f, 0.04f, 1f },
			{ 0.060f, 0.045f, 0.040f, 0.50f, 0.45f, 0.38f, 0.05f, 0.045f, 0.04f, 0.0f, 0.20f, 0.3f } };

	/** the colour of each galaxy (in the order of the Galaxies menu): a trace of it lies on the night side */
	private static final float[][] HAZE = {
			{ 0.05f, 0.06f, 0.10f }, { 0.20f, 0.11f, 0.02f }, { 0.17f, 0.03f, 0.11f }, { 0.16f, 0.04f, 0.02f }, { 0.02f, 0.14f, 0.15f },
			{ 0.12f, 0.03f, 0.25f }, { 0.03f, 0.12f, 0.24f }, { 0.14f, 0.07f, 0.20f }, { 0.04f, 0.07f, 0.22f }, { 0.04f, 0.15f, 0.12f } };

	/** the light of each galaxy, and the colour that air and glowing dust take on in it */
	private static final float[][] LIGHT = {
			{ 0.86f, 0.92f, 1f }, { 1f, 0.68f, 0.28f }, { 1f, 0.40f, 0.62f }, { 1f, 0.44f, 0.26f }, { 0.42f, 1f, 0.78f },
			{ 0.72f, 0.50f, 1f }, { 0.46f, 0.76f, 1f }, { 1f, 0.62f, 0.56f }, { 0.60f, 0.70f, 1f }, { 1f, 0.84f, 0.42f } };
	private static final float[][] AIR = {
			{ 0.70f, 0.82f, 1f }, { 1f, 0.56f, 0.12f }, { 1f, 0.18f, 0.48f }, { 1f, 0.24f, 0.08f }, { 0.15f, 1f, 0.70f },
			{ 0.55f, 0.28f, 1f }, { 0.20f, 0.62f, 1f }, { 0.72f, 0.36f, 1f }, { 0.22f, 0.42f, 1f }, { 0.25f, 0.95f, 0.55f } };

	private static final String VERT = "attribute vec4 a_position;\nattribute vec4 a_color;\nattribute vec2 a_texCoord0;\n"
			+ "uniform mat4 u_projTrans;\nvarying vec4 v_color;\nvarying vec2 v_uv;\n"
			+ "void main(){ v_color = a_color; v_color.a = v_color.a*(255.0/254.0); v_uv = a_texCoord0; gl_Position = u_projTrans*a_position; }";
	/** moving light: soft noise around a circle (ang), n cells to the turn, and the same carried along an orbit */
	private static final String FLOW = "uniform float u_clock;\n"
			+ "float hash(vec2 p){ vec3 q = fract(vec3(p.xyx)*0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y)*q.z); }\n"
			+ "float swirl(float ang, float y, float n){\n"
			+ " float x = (ang*0.1591549 + 0.5)*n;\n vec2 i = floor(vec2(x, y)), f = fract(vec2(x, y));\n f = f*f*(3.0 - 2.0*f);\n"
			+ " float a = mod(i.x, n), b = mod(i.x + 1.0, n);\n"
			+ " return mix(mix(hash(vec2(a, i.y)), hash(vec2(b, i.y)), f.x), mix(hash(vec2(a, i.y + 1.0)), hash(vec2(b, i.y + 1.0)), f.x), f.y);\n}\n"
			// what is further in goes round faster; two copies take turns, so that it never winds up into stripes
			+ "float orbit(float ang, float lane, float speed, float n){\n"
			+ " float k = u_clock*0.125, a = fract(k), b = fract(k + 0.5);\n"
			+ " return mix(swirl(ang - speed*(a - 0.5)*8.0, lane + floor(k)*17.0, n), swirl(ang - speed*(b - 0.5)*8.0, lane + 7.0 + floor(k + 0.5)*17.0, n), abs(a*2.0 - 1.0));\n}\n";
	private static final String FRAG = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\nuniform sampler2D u_rings;\n"
			+ "uniform vec4 u_shape;\n"		// half size of the drawn square in planet radii, turn (0..1), cos and sin of the axis' tilt
			+ "uniform vec4 u_look;\n"		// width of a pixel in radii, roughness, softness of dusk, exposure
			+ "uniform vec3 u_ring;\n"		// inner and outer radius (0 = no ring), how flat it looks
			+ "uniform vec3 u_light;\nuniform vec3 u_lo;\nuniform vec3 u_hi;\nuniform vec3 u_air;\nuniform vec3 u_night;\nuniform vec3 u_dusk;\nuniform vec3 u_dust;\nuniform float u_time;\nuniform float u_fine;\nuniform float u_storm;\nuniform float u_band;\nuniform vec3 u_melt;\n" + FLOW
			+ "float band(float r){ float k = (r - u_ring.x)/(u_ring.y - u_ring.x); return k <= 0.0 || k >= 1.0 ? 0.0 : texture2D(u_rings, vec2(k, u_band)).r; }\n"
			+ "float grain(vec2 p){ return fract(sin(dot(p, vec2(12.9898, 78.233)))*43758.5453) - 0.5; }\n"
			+ "void main(){\n"
			+ " vec2 p = vec2(v_uv.x*2.0 - 1.0, 1.0 - v_uv.y*2.0)*u_shape.x;\n"
			+ " float r = length(p);\n"
			+ " float z = sqrt(max(1.0 - r*r, 0.0));\n"
			+ " mat2 tilt = mat2(u_shape.z, -u_shape.w, u_shape.w, u_shape.z);\n"
			+ " vec2 q = tilt*p;\n"
			+ " vec3 m = vec3(q, z);\n"
			+ " vec3 l = vec3(tilt*u_light.xy, u_light.z);\n"
			+ " vec2 uv = vec2(atan(m.x, m.z + 0.0001)*0.1591549 + u_shape.y, 0.5 - asin(clamp(m.y, -1.0, 1.0))*0.3183099);\n"
			+ " uv.x += sin(uv.y*40.0)*u_clock*0.00025*(1.0 - min(u_look.y, 1.0));\n"		// the bands of clouds slide past each other
			+ " vec2 e = vec2(1.0/2048.0, 1.0/1024.0);\n"
			+ " float t = texture2D(u_texture, uv).r;\n"
			// close up the map alone is soft: it is laid over itself again, much smaller
			+ " vec2 uf = uv*vec2(6.0, 5.0) + vec2(0.37, 0.21);\n"
			+ " vec2 e2 = e*1.5;\n"
			+ " t = clamp(t + (texture2D(u_texture, uf).r - 0.5)*0.22*u_fine, 0.0, 1.0);\n"
			// the slope of the ground, from the heights around this point
			+ " float gx = texture2D(u_texture, uv + vec2(e.x, 0.0)).a - texture2D(u_texture, uv - vec2(e.x, 0.0)).a;\n"
			+ " float gy = texture2D(u_texture, uv - vec2(0.0, e.y)).a - texture2D(u_texture, uv + vec2(0.0, e.y)).a;\n"
			+ " gx += (texture2D(u_texture, uf + vec2(e2.x, 0.0)).a - texture2D(u_texture, uf - vec2(e2.x, 0.0)).a)*0.6*u_fine;\n"
			+ " gy += (texture2D(u_texture, uf - vec2(0.0, e2.y)).a - texture2D(u_texture, uf + vec2(0.0, e2.y)).a)*0.6*u_fine;\n"
			+ " float c = max(sqrt(1.0 - m.y*m.y), 0.12);\n"
			+ " vec3 east = vec3(m.z, 0.0, -m.x)/c;\n"
			+ " vec3 north = cross(m, east);\n"
			+ " vec3 n = normalize(m - u_look.y*6.0*(east*gx/c + north*gy));\n"
			+ " float flat0 = dot(m, l);\n"
			+ " float day = smoothstep(-u_look.z*0.5, u_look.z, flat0);\n"
			+ " float sun = max(mix(dot(n, l), flat0*0.5 + 0.5*u_look.z, u_look.y > 0.0 ? 0.0 : 0.25), 0.0);\n"
			+ " float shade = day*sun*(1.0 + 0.35*(1.0 - z));\n"
			+ " float cosT = sqrt(max(1.0 - u_ring.z*u_ring.z, 0.0));\n"
			+ " vec3 up = vec3(0.0, cosT, u_ring.z);\n"
			+ " if(u_ring.y > 0.0){\n"
			+ "  float s = -dot(m, up)/dot(l, up);\n"
			+ "  if(s > 0.0) shade *= 1.0 - 0.9*band(length(m + l*s));\n }\n"
			// light that comes low through the air takes on its colour
			// lava: the lower part of the map is the crust, what is above it glows, day and night
			+ " float hot = 0.0;\n if(u_melt.r + u_melt.g + u_melt.b > 0.0){ hot = smoothstep(0.34, 0.88, t); t = min(t, 0.38)*2.2; }\n"
			+ " vec3 dusk = mix(vec3(1.0), u_dusk, (1.0 - smoothstep(0.0, 0.35, flat0))*min(1.0, dot(u_air, vec3(3.0))));\n"
			+ " vec3 col = mix(u_lo, u_hi, t*t*(1.6 - 0.6*t))*shade*dusk;\n"
			+ " float rim = smoothstep(-0.30, 0.55, flat0);\n"
			// the edge shimmers: waves of light run along it, and it sparkles where the light just comes past
			+ " float glow = 1.0, bead = 0.0;\n"
			+ " if(r > 0.7){\n"
			+ "  float ang = atan(p.y, p.x);\n"
			+ "  float wave = swirl(ang + u_clock*0.02, u_clock*0.35, 22.0)*0.6 + swirl(ang - u_clock*0.035, u_clock*0.6 + 9.0, 61.0)*0.4;\n"
			+ "  glow = 0.45 + 2.7*wave*wave;\n"
			+ "  float facing = dot(p/max(r, 0.001), normalize(u_light.xy));\n"
			+ "  bead = pow(max(facing, 0.0), 14.0)*smoothstep(0.35, 0.95, swirl(ang + u_clock*0.01, u_clock*0.5 + 40.0, 90.0))*(0.4 + wave);\n }\n"
			+ " col += u_air*rim*(0.22 + 2.6*pow(1.0 - z, 4.0)*glow);\n"
			// a thunderstorm on the night side, now and then
			+ " if(u_storm > 0.0){\n"
			+ "  float k = floor(u_clock*0.9), h = hash(vec2(k, 3.0)), s = fract(u_clock*0.9);\n"
			+ "  vec2 at = vec2(hash(vec2(k, 5.0)) - 0.5, hash(vec2(k, 8.0)) - 0.5)*vec2(0.7, 1.3) + vec2(sign(u_light.x)*0.45, 0.0);\n"
			+ "  float bolt = step(0.4, h)*exp(-s*5.0)*(0.6 + 0.4*sin(s*70.0))*exp(-dot(p - at, p - at)*60.0);\n"
			+ "  col += (u_air + 0.06)*bolt*(1.0 - 0.5*day)*(4.0 + 30.0*t)*u_storm;\n }\n"
			+ " if(hot > 0.0) col += (u_melt + vec3(0.20, 0.16, 0.12)*hot*hot*hot)*hot*(0.4 + 1.5*swirl(uv.x*6.2831853, uv.y*24.0 + u_clock*0.22, 48.0))*z;\n"
			+ " col = col*u_look.w + u_night;\n"
			+ " float edge = clamp((1.0 - r)/u_look.x + 0.5, 0.0, 1.0);\n"
			// a thin shell of air that glows past the edge
			+ " float out0 = max(r - 1.0, 0.0);\n"
			+ " vec3 shell = u_air*(2.6*exp(-out0/(0.003 + 0.0055*glow))*glow + 0.16*exp(-out0/0.03)*(0.5 + glow*0.5))*smoothstep(-0.35, 0.6, dot(p/max(r, 0.001), u_light.xy)*0.9)*u_look.w;\n"
			+ " shell += (u_hi + u_air)*bead*1.5*exp(-abs(r - 1.0)/0.004)*u_look.w;\n"
			+ " shell *= 1.0 - smoothstep(1.10, 1.17, r);\n"
			+ " float a = edge;\n vec3 pre = col*edge + shell*(1.0 - edge) + (u_hi + u_air)*bead*1.5*exp(-abs(r - 1.0)/0.004)*edge*u_look.w;\n"
			+ " if(u_ring.y > 0.0){\n"
			+ "  vec2 g = vec2(q.x, q.y/u_ring.z);\n"
			+ "  float gr = length(g), d = band(gr);\n"
			+ "  vec3 at = vec3(q.x, q.y, -g.y*cosT);\n"
			+ "  float back = dot(at, l);\n"
			+ "  float dark = back < 0.0 ? smoothstep(0.96, 1.02, length(at - l*back)) : 1.0;\n"
			+ "  vec3 rc = (u_dust*(0.25 + 0.75*d)*(0.16 + 0.6*abs(dot(l, up)))*dark)*u_look.w + u_night*0.6;\n"
			// the dust goes round in clumps, and pieces of ice in it catch the light
			+ "  if(d > 0.0){\n"
			+ "   float ga = atan(g.y, g.x), w = 0.30/(gr*sqrt(gr));\n"
			+ "   float c = orbit(ga, gr*16.0, w, 18.0)*0.6 + orbit(ga, gr*55.0 + 90.0, w, 40.0)*0.4;\n"
			+ "   rc *= 0.30 + 4.2*c*c;\n"
			+ "   float lane = floor(gr*70.0), sa = (ga - u_clock*0.30/pow(lane/70.0, 1.5))*0.1591549*260.0;\n"
			+ "   vec2 id = vec2(mod(floor(sa), 260.0), lane), o = vec2(fract(sa), fract(gr*70.0)) - 0.5;\n"
			+ "   float h = hash(id + 11.0);\n"
			+ "   float glint = step(0.90, h)*pow(0.5 + 0.5*sin(u_clock*(1.5 + 3.0*hash(id)) + h*900.0), 6.0)*max(1.0 - dot(o, o)*5.0, 0.0);\n"
			+ "   rc += u_dust*glint*dark*8.0*u_look.w;\n  }\n"
			+ "  d *= 0.92;\n"
			+ "  if(q.y < 0.0){ pre = rc*d + pre*(1.0 - d); a = d + a*(1.0 - d); }\n"
			+ "  else { pre = pre + rc*d*(1.0 - a); a = a + d*(1.0 - a); }\n }\n"
			// film: a shoulder for the bright parts, then grain
			+ " vec3 film = pow(1.0 - exp(-pre*1.25), vec3(0.4545));\n"
			+ " float lum = dot(film, vec3(0.333));\n"
			+ " film += grain(gl_FragCoord.xy + u_time)*0.04*smoothstep(0.02, 0.25, lum);\n"
			+ " gl_FragColor = vec4(film*v_color.a, a*v_color.a);\n}";

	/** an asteroid: a picture of which way every piece of it faces, lit like the planets; close up it borrows the moon's craters */
	private static final String STONE = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\nuniform sampler2D u_moon;\n"
			+ "uniform vec3 u_light;\nuniform vec3 u_lo;\nuniform vec3 u_hi;\nuniform vec3 u_night;\nuniform vec3 u_air;\nuniform vec4 u_shape;\n"		// cos and sin of its turn, exposure, grain
			+ "void main(){\n"
			+ " vec4 k = texture2D(u_texture, v_uv);\n"
			+ " vec2 uv = v_uv*vec2(0.9, 1.8) + 0.13, e = vec2(1.0/2048.0, 1.0/1024.0)*1.5;\n"
			+ " float t = texture2D(u_moon, uv).r;\n"
			+ " float gx = texture2D(u_moon, uv + vec2(e.x, 0.0)).a - texture2D(u_moon, uv - vec2(e.x, 0.0)).a;\n"
			+ " float gy = texture2D(u_moon, uv - vec2(0.0, e.y)).a - texture2D(u_moon, uv + vec2(0.0, e.y)).a;\n"
			+ " vec2 f = k.rg*2.0 - 1.0;\n"
			+ " vec3 n = vec3(f, sqrt(max(1.0 - dot(f, f), 0.0)));\n"
			+ " float face = n.z;\n"
			+ " n = normalize(n - vec3(gx, gy, 0.0)*4.5);\n"
			+ " n.xy = vec2(n.x*u_shape.x - n.y*u_shape.y, n.x*u_shape.y + n.y*u_shape.x);\n"
			+ " float sun = max(dot(n, u_light), 0.0)*(0.35 + 0.9*k.b);\n"
			+ " vec3 col = mix(u_lo, u_hi, clamp(t*0.7 + k.b*0.4 - 0.05, 0.0, 1.0))*sun*1.25;\n"
			+ " col += u_air*pow(1.0 - face, 3.0)*max(dot(n.xy, u_light.xy) + 0.2, 0.0);\n"
			+ " col = col*u_shape.z + u_night*(0.5 + 0.5*k.b);\n"
			+ " vec3 film = pow(1.0 - exp(-col*1.25), vec3(0.4545));\n"
			+ " film += (fract(sin(dot(gl_FragCoord.xy + u_shape.w, vec2(12.9898, 78.233)))*43758.5453) - 0.5)*0.04*smoothstep(0.02, 0.25, film.g);\n"
			+ " gl_FragColor = vec4(film*k.a, k.a)*v_color.a;\n}";

	/** a black hole or a comet: a picture in grey that glows in the galaxy's colours, the hottest parts paler */
	private static final String GLOW = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\nuniform sampler2D u_where;\nuniform vec3 u_deep;\nuniform vec3 u_hot;\nuniform float u_comet;\n" + FLOW
			+ "void main(){\n"
			+ " vec4 t = texture2D(u_texture, v_uv);\n float k;\n"
			+ " if(u_comet > 0.5){\n"		// gas streams down the tail, the head flickers
			+ "  float x = v_uv.x - 0.0833, s = max(x, 0.0)*1.09, y = (v_uv.y - 0.5)*0.5;\n"
			+ "  float v = (y - 0.15*pow(s, 1.7))/(0.012 + 0.13*pow(s, 0.85));\n"
			+ "  float c = swirl(v*1.3, sqrt(s)*11.0 - u_clock*1.0, 12.0)*0.65 + swirl(v*1.3 + 1.0, sqrt(s)*26.0 - u_clock*2.0, 23.0)*0.35;\n"
			+ "  float head = exp(-length(vec2(x, y))*45.0);\n"
			+ "  k = mix(0.4 + 2.3*c*c, 0.8 + 0.45*swirl(0.0, u_clock*3.0, 8.0), head);\n"
			+ " } else {\n"				// where on the disc this is: the dust there circles, with two hot knots in it
			+ "  vec3 w = texture2D(u_where, v_uv).rgb;\n"
			+ "  float a = atan(w.g - 0.5, w.r - 0.5), rad = 2.0 + w.b*11.0, sp = 3.6/(rad*sqrt(rad));\n"
			+ "  float c = orbit(a, rad*2.2, sp, 9.0)*0.55 + orbit(a, rad*7.0 + 50.0, sp, 26.0)*0.45;\n"
			+ "  float far = (rad - 3.6)*1.3;\n"
			+ "  float knot = pow(0.5 + 0.5*cos(a - u_clock*0.55), 14.0) + 0.6*pow(0.5 + 0.5*cos(a - u_clock*0.43 - 2.4), 22.0);\n"
			+ "  k = 0.35 + 2.5*c*c + 0.75*knot*exp(-far*far);\n"
			+ "  k = mix(0.9, k, smoothstep(0.10, 0.46, length(w.rg - 0.5)));\n }\n"		// calm where two views of the disc meet
			+ " t.r *= k;\n t.r = 1.25*t.r/(1.0 + 0.62*t.r);\n"
			+ " t.r *= 1.0 + (hash(gl_FragCoord.xy + floor(u_clock*12.0)*1.7) - 0.5)*0.12;\n"		// film grain
			+ " gl_FragColor = vec4(mix(u_deep, u_hot, t.r*t.r)*t.r*v_color.r, t.a)*v_color.a;\n}";

	/** one thing in the sky; sizes and places in screen widths (r, x) and screen heights (y) */
	private static class Body {
		boolean on;
		int kind;
		float x, y, r, speed, drift, turn, spin, tilt, ring, inner, flat, expo;
		/** what sets it apart from others of its kind: how light, how much contrast, how warm, which ring, mirrored */
		float pale, dark, warm;
		int band;
		boolean flip;
		/** where its light comes from: from behind (z below 0) leaves only a thin bright edge */
		float lx, ly, lz;

		float extent() { return kind == HOLE ? 0.5f : stone() ? 0.9f : ring > 0f ? ring + 0.02f : 1.2f; }
		boolean stone() { return kind == BOULDER || kind == SHARD; }
		/** how far it reaches up and down, in screen heights; a comet's tail stands above its head */
		float up() { return kind == COMET ? 0.12f : down(); }
		float down() { return kind == COMET ? 0.12f : r*extent()*Gdx.graphics.getWidth()/Gdx.graphics.getHeight() + (kind == HOLE ? 0.12f : 0f); }
	}

	private static SkyBodies sky;
	private static AssetManager owner;

	/** a map holds two values a pixel, so it is kept as two bytes, not four: twice as many fit in the same memory */
	private static class MapData implements TextureData {
		private final String name;
		private Pixmap map;
		private int w, h;

		MapData(String name) { this.name = name; }
		@Override public void prepare() {
			Pixmap p = new Pixmap(Gdx.files.internal(name));
			if (p.getFormat() != Format.RGB888) {
				Pixmap q = new Pixmap(p.getWidth(), p.getHeight(), Format.RGB888);
				q.setBlending(Pixmap.Blending.None);
				q.drawPixmap(p, 0, 0);
				p.dispose();
				p = q;
			}
			w = p.getWidth();
			h = p.getHeight();
			map = new Pixmap(w, h, Format.LuminanceAlpha);
			ByteBuffer from = p.getPixels(), to = map.getPixels();
			byte[] a = new byte[w*3], b = new byte[w*2];
			for (int y = 0; y < h; y++) {
				from.position(y*w*3);
				from.get(a);
				for (int x = 0; x < w; x++) {
					b[x*2] = a[x*3];
					b[x*2 + 1] = a[x*3 + 1];
				}
				to.position(y*w*2);
				to.put(b);
			}
			to.position(0);
			p.dispose();
		}
		@Override public boolean isPrepared() { return map != null; }
		@Override public Pixmap consumePixmap() { Pixmap p = map; map = null; return p; }
		@Override public boolean disposePixmap() { return true; }
		@Override public TextureDataType getType() { return TextureDataType.Pixmap; }
		@Override public void consumeCustomData(int target) { throw new UnsupportedOperationException(); }
		@Override public int getWidth() { return w; }
		@Override public int getHeight() { return h; }
		@Override public Format getFormat() { return Format.LuminanceAlpha; }
		@Override public boolean useMipMaps() { return true; }
		@Override public boolean isManaged() { return true; }
	}

	private final Texture[] maps = new Texture[MAPS.length], stones = new Texture[ASTEROIDS.length];
	private final Texture rings, hole, where, comet;
	private final ShaderProgram shader, glow, stone;
	private final Body big = new Body();
	private final IntArray deck = new IntArray();
	private float nextBig = MathUtils.random(2f, 5f);
	private boolean left = MathUtils.randomBoolean();
	private int last = -1;
	private float film, clock, pace = 1f;
	private long lastFrame = -1;

	/** queue the maps (once, with the game's other pictures) */
	public static void load(AssetManager am) {
		for (String m : MAPS) {
			TextureParameter p = new TextureParameter();
			p.textureData = new MapData("res/sky/" + m + ".jpg");
			p.minFilter = TextureFilter.MipMapLinearLinear;
			p.magFilter = TextureFilter.Linear;
			p.wrapU = TextureWrap.Repeat;
			p.wrapV = TextureWrap.MirroredRepeat;
			am.load("res/sky/" + m + ".jpg", Texture.class, p);
		}
		TextureParameter h = new TextureParameter();
		h.genMipMaps = true;
		h.minFilter = TextureFilter.MipMapLinearLinear;
		h.magFilter = TextureFilter.Linear;
		am.load("res/sky/hole.png", Texture.class, h);
		for (String a : ASTEROIDS)
			am.load("res/sky/" + a + ".png", Texture.class, h);
		am.load("res/sky/comet.png", Texture.class, h);
		TextureParameter w = new TextureParameter();
		w.minFilter = w.magFilter = TextureFilter.Linear;
		am.load("res/sky/hole-where.png", Texture.class, w);
		TextureParameter r = new TextureParameter();
		r.minFilter = r.magFilter = TextureFilter.Linear;
		am.load("res/sky/ring.png", Texture.class, r);
	}

	private SkyBodies(AssetManager am) {
		for (int i = 0; i < MAPS.length; i++)
			maps[i] = am.get("res/sky/" + MAPS[i] + ".jpg", Texture.class);
		for (int i = 0; i < ASTEROIDS.length; i++)
			stones[i] = am.get("res/sky/" + ASTEROIDS[i] + ".png", Texture.class);
		rings = am.get("res/sky/ring.png", Texture.class);
		hole = am.get("res/sky/hole.png", Texture.class);
		where = am.get("res/sky/hole-where.png", Texture.class);
		comet = am.get("res/sky/comet.png", Texture.class);
		shader = compile(FRAG);
		glow = compile(GLOW);
		stone = compile(STONE);
	}

	/** null if this device cannot: the sky then simply stays as it was without them */
	private static ShaderProgram compile(String frag) {
		ShaderProgram s = new ShaderProgram(VERT, frag);
		if (s.isCompiled())
			return s;
		Gdx.app.error("SkyBodies", s.getLog());
		s.dispose();
		return null;
	}

	/**
	 * Move and draw everything, over the galaxy picture and the star layers, inside the batch.
	 * @param pace how fast everything goes by: 1 at the start of a run, then in step with the orbs, 0 when the ship is not flying
	 * @param alpha fades with the picture
	 */
	public static void draw(SpriteBatch sb, AssetManager am, int galaxy, float pace, float alpha) {
		if (!ENABLED)
			return;
		// see Fx.init: after a restart in the same process the old textures and shader are dead
		if (sky == null || owner != am) {
			owner = am;
			sky = new SkyBodies(am);
		}
		if (sky.shader == null || sky.glow == null || sky.stone == null)
			return;
		long frame = Gdx.graphics.getFrameId();
		if (frame != sky.lastFrame) {		// two screens can overlap for a moment
			sky.lastFrame = frame;
			sky.update(Math.min(Gdx.graphics.getDeltaTime(), 0.1f), pace);
		}
		if (alpha > 0.01f && sky.big.on)
			sky.render(sb, galaxy >= 0 && galaxy < HAZE.length ? galaxy : 0, alpha);
	}

	/** a new run starts with an empty sky, and the first one comes soon */
	public static void clear() {
		if (sky == null)
			return;
		sky.big.on = false;
		sky.nextBig = MathUtils.random(2f, 5f);
		sky.pace = 1f;
	}

	private void update(float dt, float pace) {
		film = (film + dt) % 10f;
		this.pace += (pace - this.pace)*Math.min(1f, dt*3f);		// something this big does not jerk
		clock += dt*Math.min(1f, this.pace);		// what shimmers and circles also rests when the ship does
		move(big, dt, this.pace);
		if (!big.on && (nextBig -= dt*Math.min(1f, this.pace)) <= 0f) {
			nextBig = MathUtils.random(8f, 20f);
			spawnBig();
		}
	}

	private static void move(Body b, float dt, float pace) {
		if (!b.on)
			return;
		b.y -= b.speed*pace*dt;
		b.x += b.drift*pace*dt;
		b.turn = (b.turn + b.spin*Math.min(1f, pace)*dt) % 1f;
		if (b.y < -(b.kind == COMET ? 0.8f : b.up()))
			b.on = false;
	}

	/** the next kind: a shuffled deck, never the same twice in a row, with one black hole somewhere in between */
	private int next() {
		if (deck.size == 0) {
			for (int k = 0; k <= COMET; k++)
				if (k != HOLE)
					deck.add(k);
			deck.shuffle();
			if (deck.peek() == last)
				deck.swap(0, deck.size - 1);
			deck.insert(MathUtils.random(1, deck.size - 1), HOLE);
		}
		return last = deck.pop();
	}

	/** always larger than the screen is wide; shows: how far it reaches in from its side of the screen */
	private void spawnBig() {
		int k = next();
		left = !left;
		Body b = big;
		b.on = true;
		clock = 0f;
		b.kind = k;
		b.ring = b.flat = 0f;
		b.turn = MathUtils.random();
		b.spin = MathUtils.random(0.0015f, 0.003f);
		b.tilt = k == STORM ? MathUtils.random(-40f, 40f) : MathUtils.random(-180f, 180f);
		b.pale = MathUtils.random(0.72f, 1.25f);
		b.dark = MathUtils.random(0.4f, 1.8f);
		b.warm = MathUtils.random(-0.16f, 0.16f);
		b.flip = MathUtils.randomBoolean();
		b.drift = 0f;
		b.speed = MathUtils.random(0.017f, 0.021f);		// screen heights per second: more than a minute from top to bottom at the slowest
		float shows = MathUtils.random(0.55f, 0.8f);
		b.r = MathUtils.random(0.8f, 1.15f);
		boolean gas = k == GIANT || k == EYES;
		if (gas)
			b.tilt = MathUtils.random(-30f, 30f);
		// most giants have rings, and now and then another world: wide or narrow, seen from the edge or from high up, lying or standing
		if (gas ? MathUtils.randomBoolean(0.8f) : k != STORM && k < MAPS.length && MathUtils.randomBoolean(0.2f)) {
			b.r = MathUtils.random(0.62f, 0.8f);
			b.band = MathUtils.random(RINGS - 1);
			b.inner = MathUtils.random(1.15f, 1.5f);
			b.ring = Math.max(b.inner + 0.45f, MathUtils.random(1.7f, 2.5f));
			b.flat = MathUtils.random(0.07f, 0.42f);
			b.tilt = MathUtils.random(8f, MathUtils.randomBoolean(0.3f) ? 80f : 32f)*(MathUtils.randomBoolean() ? 1f : -1f);
			shows = MathUtils.random(0.5f, 0.7f);
		}
		b.x = left ? shows - b.r : 1f - shows + b.r;
		if (b.stone()) {		// they tumble, and go by a little faster
			b.r = k == SHARD ? MathUtils.random(1.0f, 1.25f) : MathUtils.random(0.9f, 1.15f);
			if (k == SHARD)			// long and thin: closer to the middle, whichever way it points
				shows += 0.15f;
			b.x = left ? shows - 0.8f*b.r : 1f - shows + 0.8f*b.r;
			b.spin = MathUtils.random(0.004f, 0.007f)*(b.flip ? 1f : -1f);
			b.speed = MathUtils.random(0.022f, 0.027f);
		}
		if (k == HOLE) {
			b.r = MathUtils.random(1.68f, 2.08f);		// its shadow alone covers most of the screen's width
			b.x = left ? MathUtils.random(0.15f, 0.4f) : MathUtils.random(0.6f, 0.85f);
			b.tilt = MathUtils.random(-32f, 32f);
		} else if (k == COMET) {
			b.r = MathUtils.random(1.5f, 2.3f);		// the length of its tail
			b.x = left ? MathUtils.random(0.1f, 0.3f) : MathUtils.random(0.7f, 0.9f);
			b.tilt = left ? MathUtils.random(52f, 66f) : MathUtils.random(114f, 128f);
			b.speed = 0.028f;
			b.drift = left ? -0.004f : 0.004f;
		}
		// lit from the middle of the screen, so that the bright edge is the one that shows; mostly from behind, now and then from the side
		float z = b.ring == 0f && MathUtils.randomBoolean(b.stone() ? 0.35f : 0.7f) ? MathUtils.random(-0.62f, -0.35f) : MathUtils.random(-0.08f, 0.08f), y = MathUtils.random(0.3f, 0.5f);
		float n = 1f/(float) Math.sqrt(0.64f + y*y + z*z);
		b.lx = (left ? 0.8f : -0.8f)*n;
		b.ly = y*n;
		b.lz = z*n;
		b.expo = k == HOLE ? 0.5f : k == COMET ? 0.4f : z < -0.2f ? 0.42f : 0.27f;
		b.y = 1f + b.down();
	}

	private void render(SpriteBatch sb, int galaxy, float alpha) {
		float w = Gdx.graphics.getWidth(), x = big.x*w, y = big.y*Gdx.graphics.getHeight(), r = big.r*w;
		int src = sb.getBlendSrcFunc(), dst = sb.getBlendDstFunc();
		sb.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);		// the colours already carry their own cover
		if (big.kind == HOLE || big.kind == COMET) {
			float[] deep = AIR[galaxy], hot = LIGHT[galaxy];
			float d = even(deep), t = even(hot);
			sb.setShader(glow);
			where.bind(1);
			Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
			glow.setUniformi("u_where", 1);
			glow.setUniformf("u_clock", clock);
			glow.setUniformf("u_comet", big.kind == COMET ? 1f : 0f);
			glow.setUniformf("u_deep", deep[0]*d*0.8f, deep[1]*d*0.8f, deep[2]*d*0.8f);
			glow.setUniformf("u_hot", 0.4f + 0.6f*hot[0]*t, 0.4f + 0.6f*hot[1]*t, 0.4f + 0.6f*hot[2]*t);
			sb.setColor(big.expo, 1f, 1f, alpha);
			if (big.kind == HOLE)
				sb.draw(hole, x - r, y - r/2f, r, r/2f, 2f*r, r, 1f, 1f, big.tilt, 0, 0, hole.getWidth(), hole.getHeight(), big.flip, false);
			else {		// its head sits a twelfth into the picture; the tail always bends down toward where it came from
				float th = r/2f;
				sb.draw(comet, x - r/12f, y - th/2f, r/12f, th/2f, r, th, 1f, 1f, big.tilt, 0, 0, comet.getWidth(), comet.getHeight(), false, big.tilt < 90f);
			}
			sb.setShader(null);
		} else if (big.stone())
			asteroid(sb, big, x, y, r, galaxy, alpha);
		else
			sphere(sb, big, x, y, r, galaxy, alpha);
		sb.setBlendFunction(src, dst);
		sb.setColor(1f, 1f, 1f, 1f);
	}

	private static float light(float r, float g, float b) { return 0.3f*r + 0.59f*g + 0.11f*b; }

	/** colours differ in how bright they look: this evens them out, mostly */
	private static float even(float[] c) { return 1f/(0.45f + 0.55f*light(c[0], c[1], c[2])); }

	/** a colour of the ground in the light of the galaxy */
	private static void tinted(ShaderProgram shader, String name, float[] k, int i, float[] tint, float much, float gain, float warm) {
		float l = light(k[i], k[i + 1], k[i + 2])*even(tint)*gain;
		shader.setUniformf(name, k[i]*(1f + warm)*gain*(1f - much) + l*tint[0]*much, k[i + 1]*gain*(1f - much) + l*tint[1]*much, k[i + 2]*(1f - warm)*gain*(1f - much) + l*tint[2]*much);
	}

	private static final float[] RING_DUST = { 0.42f, 0.36f, 0.285f };

	private void asteroid(SpriteBatch sb, Body b, float x, float y, float r, int galaxy, float alpha) {
		float[] k = LOOK[ROCK], hz = HAZE[galaxy], light = LIGHT[galaxy];
		float much = galaxy == 0 ? 0.35f : 0.68f, turn = b.tilt + b.turn*360f, sway = 0.16f*MathUtils.sin(clock*0.16f);
		float c = (float) Math.cos(sway), n = (float) Math.sin(sway);
		sb.setShader(stone);
		maps[ROCK].bind(1);
		Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
		stone.setUniformi("u_moon", 1);
		stone.setUniformf("u_light", b.lx*c - b.ly*n, b.lx*n + b.ly*c, b.lz);
		tinted(stone, "u_lo", k, 0, light, much, b.dark, b.warm);
		tinted(stone, "u_hi", k, 3, light, much, b.pale, b.warm);
		tinted(stone, "u_air", k, 3, AIR[galaxy], 0.8f, 0.5f, 0f);
		stone.setUniformf("u_night", hz[0]*hz[0]*0.22f, hz[1]*hz[1]*0.22f, hz[2]*hz[2]*0.22f);
		stone.setUniformf("u_shape", MathUtils.cosDeg(turn), MathUtils.sinDeg(turn), b.expo*1.15f, (float) Math.floor(film*12f)*1.7f);
		sb.setColor(1f, 1f, 1f, alpha);
		Texture t = stones[b.kind - BOULDER];
		sb.draw(t, x - r, y - r, r, r, 2f*r, 2f*r, 1f, 1f, turn, 0, 0, t.getWidth(), t.getHeight(), false, false);
		sb.setShader(null);
	}

	private void sphere(SpriteBatch sb, Body b, float x, float y, float r, int galaxy, float alpha) {
		float ext = b.extent(), s = r*ext;
		float[] k = LOOK[b.kind], hz = HAZE[galaxy], light = LIGHT[galaxy], air = AIR[galaxy];
		float much = galaxy == 0 ? 0.35f : 0.68f;		// the black galaxy leaves them most of their own colour
		sb.setShader(shader);
		rings.bind(1);
		Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
		shader.setUniformi("u_rings", 1);
		shader.setUniformf("u_shape", ext, b.turn, MathUtils.cosDeg(b.tilt), MathUtils.sinDeg(b.tilt));
		shader.setUniformf("u_look", 2f/r, k[9], k[10], b.expo);
		shader.setUniformf("u_fine", k[11]);
		shader.setUniformf("u_ring", b.ring > 0f ? b.inner : 0f, b.ring, b.ring > 0f ? b.flat : 0.3f);
		// the sun creeps along, so that the shadows do too
		float sway = (b.ring > 0f ? 0.05f : 0.16f)*MathUtils.sin(clock*0.16f), c = (float) Math.cos(sway), n = (float) Math.sin(sway);
		shader.setUniformf("u_light", b.lx*c - b.ly*n, b.lx*n + b.ly*c, b.lz);
		shader.setUniformf("u_clock", clock);
		shader.setUniformf("u_storm", b.kind == STORM ? 1f : 0f);
		shader.setUniformf("u_band", (b.band*4f + 2f)/(RINGS*4f));
		float[] fire = galaxy == 0 ? AIR[3] : air;		// real lava where nothing lends it a colour
		float melt = b.kind == LAVA ? 0.9f*even(fire) : 0f;
		shader.setUniformf("u_melt", fire[0]*melt, fire[1]*melt, fire[2]*melt);
		tinted(shader, "u_lo", k, 0, light, much, b.dark, b.warm);
		tinted(shader, "u_hi", k, 3, light, much, b.pale, b.warm);
		tinted(shader, "u_air", k, 6, air, 0.95f, 1f, 0f);
		tinted(shader, "u_dust", RING_DUST, 0, light, galaxy == 0 ? much : 0.92f, 1f, b.warm);
		shader.setUniformf("u_dusk", 0.35f + 0.65f*air[0], 0.35f + 0.65f*air[1], 0.35f + 0.65f*air[2]);
		shader.setUniformf("u_night", hz[0]*hz[0]*0.22f, hz[1]*hz[1]*0.22f, hz[2]*hz[2]*0.22f);
		shader.setUniformf("u_time", (float) Math.floor(film*12f)*1.7f);		// the grain changes 12 times a second
		sb.setColor(1f, 1f, 1f, alpha);
		sb.draw(maps[b.kind], x - s, y - s, 2f*s, 2f*s);
		sb.setShader(null);
	}

	/** dev driver: bring up a kind (a name of MAPS or ASTEROIDS, "hole" or "comet") right now, y screen heights up */
	public static void debugShow(String what, float y) {
		if (sky == null)
			return;
		int k = java.util.Arrays.asList(MAPS).indexOf(what);
		int a = java.util.Arrays.asList(ASTEROIDS).indexOf(what);
		sky.deck.add(k >= 0 ? k : a >= 0 ? BOULDER + a : what.equals("comet") ? COMET : HOLE);
		sky.spawnBig();
		sky.big.y = y;
	}
}
