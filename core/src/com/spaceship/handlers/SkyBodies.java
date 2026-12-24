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
 * Planets, moons, asteroids, suns, a derelict station and, seldom, a black hole that drift by in the distance, lit like in a film: one hard light from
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
			BOULDER = 10, SHARD = 11, STATION = 12, HOLE = 13, PULSAR = 14, SUN = 15, ECLIPSE = 16, KINDS = 17;
	/** maps drawn by tools/art/planets.py */
	private static final String[] MAPS = { "rock", "dust", "ice", "storm", "giant", "lava", "cracked", "canyons", "maria", "eyes" };
	private static final String[] STONES = { "boulder", "shard", "station" };
	/** made of light, each with a shader of its own */
	private static final String[] LIGHTS = { "pulsar", "sun", "eclipse" };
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

	/** the bodies each galaxy is known for, and those that seldom stray into it */
	private static final int[][] HOME = {
			{ ROCK, MARIA, BOULDER, SHARD }, { DUST, CANYONS, GIANT }, { EYES, CANYONS, DUST }, { LAVA, ROCK, SUN }, { STORM, GIANT, CRACKED },
			{ EYES, CRACKED, PULSAR }, { ICE, CRACKED, STORM }, { LAVA, PULSAR, BOULDER, SHARD }, { STORM, ICE, MARIA }, { GIANT, EYES, DUST, SUN } };
	private static final int[][] STRANGE = {
			{}, { ICE, CRACKED, STORM }, { ICE, STORM }, { ICE, CRACKED, STORM }, { LAVA, SUN },
			{ LAVA, DUST }, { LAVA, DUST, CANYONS, SUN }, { ICE, STORM }, { LAVA, DUST, SUN }, { ICE, LAVA } };

	/** per world, how likely: clear, some clouds, overcast, haze, storm. Those without air have no weather */
	private static final int CLEAR = 0, SOME = 1, OVERCAST = 2, MURK = 3, TEMPEST = 4;
	private static final int[][] WEATHER = {
			{ 1, 0, 0, 0, 0 }, { 3, 1, 0, 3, 3 }, { 3, 3, 1, 2, 1 }, { 2, 3, 1, 1, 3 }, { 4, 0, 0, 3, 3 },
			{ 3, 2, 1, 2, 3 }, { 5, 1, 0, 1, 0 }, { 3, 3, 1, 2, 1 }, { 1, 0, 0, 0, 0 }, { 3, 0, 0, 2, 4 } };
	/** water, dust and ash */
	private static final float[] CLOUDS = { 0.52f, 0.53f, 0.54f, 0.44f, 0.31f, 0.21f, 0.15f, 0.135f, 0.125f };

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
			+ "uniform vec3 u_light;\nuniform vec3 u_lo;\nuniform vec3 u_hi;\nuniform vec3 u_air;\nuniform vec3 u_night;\nuniform vec3 u_dusk;\nuniform vec3 u_dust;\nuniform float u_time;\nuniform float u_fine;\nuniform float u_storm;\nuniform float u_band;\nuniform vec3 u_melt;\n"
			+ "uniform sampler2D u_clouds;\nuniform vec4 u_weather;\nuniform vec3 u_cloud;\n" + FLOW		// weather: how much cloud, which part of the cloud map, how hazy, around where lightning strikes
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
			// clouds drift over the ground and throw their shadows on it
			+ " float cloud = 0.0, wisp = t;\n"
			+ " if(u_weather.x > 0.0){\n"
			+ "  vec2 cu = vec2(uv.x + u_weather.y + u_clock*0.0012, uv.y);\n"
			+ "  vec2 to = vec2(dot(l, east)/c*0.5, -dot(l, north))*0.006;\n"
			+ "  float lo = 0.52 - 0.62*u_weather.x;\n"
			// large weather fronts, and the same map much smaller for their ragged edges and folds
			+ "  float k = texture2D(u_clouds, cu).r*0.55, fold = texture2D(u_clouds, cu*vec2(4.0, 3.0) + vec2(0.13, 0.41)).r;\n"
			+ "  float tuft = texture2D(u_clouds, cu*vec2(11.0, 8.0) + vec2(0.57, 0.23)).r;\n"
			+ "  k += fold*0.32 + tuft*0.13;\n  wisp = k;\n"
			+ "  cloud = smoothstep(lo, lo + 0.34, k)*min(1.0, 0.6 + u_weather.x);\n"
			+ "  float over = smoothstep(lo, lo + 0.34, texture2D(u_clouds, cu + to).r*0.55 + fold*0.45);\n"
			+ "  col = mix(col*(1.0 - 0.6*over), u_cloud*day*max(flat0 + 0.08, 0.0)*(0.62 + 0.75*fold + 0.35*tuft - 0.25*over + 0.25*k)*dusk, cloud*0.94);\n }\n"
			// haze swallows the ground, most of all towards the edge
			+ " col = mix(col, (u_cloud*0.55 + u_air)*day*max(flat0*0.8 + 0.12, 0.0)*dusk, u_weather.z*(1.0 - 0.45*z));\n"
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
			+ "  vec2 at = vec2(hash(vec2(k, 5.0)) - 0.5, hash(vec2(k, 8.0)) - 0.5)*vec2(0.6, 1.3) + vec2(u_weather.w, 0.0);\n"
			+ "  float bolt = step(0.4, h)*exp(-s*5.0)*(0.6 + 0.4*sin(s*70.0))*exp(-dot(p - at, p - at)*(16.0 + 50.0*(1.0 - wisp)));\n"
			+ "  col += (u_air + 0.06)*bolt*(1.0 - 0.5*day)*(2.0 + 34.0*wisp + 90.0*wisp*wisp)*u_storm;\n }\n"
			+ " hot *= 1.0 - 0.9*cloud;\n if(hot > 0.0) col += (u_melt + vec3(0.20, 0.16, 0.12)*hot*hot*hot)*hot*(0.4 + 1.5*swirl(uv.x*6.2831853, uv.y*24.0 + u_clock*0.22, 48.0))*z;\n"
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

	/** the asteroids and the station: pictures of 3D models that already hold their light and shadows (see tools/art/hulks.py), coloured here */
	private static final String STONE = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\n"
			+ "uniform vec3 u_hi;\nuniform vec3 u_night;\nuniform vec4 u_shape;\n"		// which sun (0 in front, 1 behind), exposure, grain
			+ "uniform vec4 u_lamp;\n"		// where a lamp blinks, and how brightly
			+ "void main(){\n"
			+ " vec4 k = texture2D(u_texture, v_uv);\n"
			+ " vec3 lit = k.rgb*k.rgb;\n"
			+ " vec3 col = u_hi*mix(lit.r, lit.g, u_shape.x)*u_shape.y + u_night*lit.b;\n"
			+ " vec3 film = pow(1.0 - exp(-col*1.25), vec3(0.4545));\n"
			+ " film += (fract(sin(dot(gl_FragCoord.xy + u_shape.z, vec2(12.9898, 78.233)))*43758.5453) - 0.5)*0.04*smoothstep(0.02, 0.25, film.g);\n"
			+ " vec2 g = v_uv - u_lamp.xy;\n"
			+ " vec3 lamp = u_lamp.z*(vec3(1.0, 0.86, 0.66)*exp(-dot(g, g)*60000.0) + 0.35*vec3(1.0, 0.6, 0.35)*exp(-length(g)*70.0));\n"
			+ " gl_FragColor = vec4(film*k.a + lamp, k.a)*v_color.a;\n}";

	/** what the four bodies of light share; p runs from -1 to 1 across the drawn square, y up */
	private static final String BEAM = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\nuniform vec3 u_deep;\nuniform vec3 u_hot;\nuniform vec3 u_night;\n"
			+ "uniform vec4 u_form;\n"		// cos and sin of its tilt, how flat or how far along, turn
			+ FLOW
			+ "vec4 film(vec3 c, float a){\n"
			+ " c = pow(1.0 - exp(-c*1.25), vec3(0.4545));\n"
			+ " c += (hash(gl_FragCoord.xy + floor(u_clock*12.0)*1.7) - 0.5)*0.04*smoothstep(0.02, 0.25, dot(c, vec3(0.333)));\n"
			+ " c = max(c, 0.0);\n"
			+ " return vec4(c, max(a, min(max(c.r, max(c.g, c.b))*1.1, 1.0)))*v_color.a;\n}\n"		// covers what is behind it, or a bright galaxy would turn white
			+ "void main(){\n vec2 p = vec2(v_uv.x*2.0 - 1.0, 1.0 - v_uv.y*2.0);\n vec2 q = vec2(p.x*u_form.x + p.y*u_form.y, p.y*u_form.x - p.x*u_form.y);\n";

	/** a pulsar: a tiny fierce star that sweeps two beams around, in a cloud that it blows away in waves */
	private static final String PULSAR_LIGHT = BEAM
			+ " float r = length(q), w = u_clock*1.25, frame = 1.0 - smoothstep(0.7, 1.0, r);\n"
			+ " vec3 b = vec3(cos(w)*0.86, 0.51, sin(w)*0.86);\n"		// the beams lean away from the axis, so they sweep over a cone
			+ " float len = length(b.xy);\n vec2 d = b.xy/len;\n"
			+ " float along = dot(q, d), across = abs(q.x*d.y - q.y*d.x), s = abs(along);\n"
			+ " float wide = 0.006 + 0.075*s, k = across/wide;\n"
			+ " float dust = 0.55 + 0.9*swirl(k*sign(along)*0.8, s*9.0 - u_clock*2.2, 14.0);\n"
			+ " float toward = 0.5 + 0.5*b.z*sign(along);\n"		// the one that points at us is the brighter
			+ " float beam = (exp(-k*k*1.6) + 0.35*exp(-k*k*0.25))*exp(-s*1.9/len)*dust*(0.25 + 0.9*toward)*smoothstep(0.0, 0.05, s);\n"
			+ " vec2 g = vec2(q.x, q.y/0.42);\n float e = length(g), ang = atan(g.y, g.x);\n"
			+ " float wave = swirl(ang, e*7.0 - u_clock*0.45, 9.0)*0.6 + swirl(ang + e*2.0, e*19.0 - u_clock*0.9, 30.0)*0.4;\n"
			+ " float cloud = pow(wave, 2.5)*exp(-e*2.6)*smoothstep(0.03, 0.25, e);\n"
			+ " float flash = pow(abs(b.z), 10.0);\n"
			+ " float star = exp(-r*(90.0 - 30.0*flash))*2.6 + 0.010*(1.0 + 1.3*flash)/(r + 0.012);\n"
			+ " vec3 c = u_deep*(cloud*0.45 + beam*0.5) + u_hot*(beam*beam*0.8 + star*0.6);\n"
			+ " gl_FragColor = film(c*v_color.r*frame, 0.0);\n}";

	/** a sun that fills the sky: boiling cells, dark threads, and flames along its edge. Dim, as if through a dark glass */
	private static final String SUN_LIGHT = BEAM
			+ " q *= 1.4;\n float r = length(q), z = sqrt(max(1.0 - r*r, 0.0));\n"
			+ " vec2 uv = vec2(atan(q.x, z + 0.0001)*0.1591549 + u_form.w, 0.5 - asin(clamp(q.y, -1.0, 1.0))*0.3183099);\n"
			// the cells well up and drift apart; two copies take turns, so that it never ends
			+ " vec2 go = texture2D(u_texture, uv*vec2(1.0, 1.0) + 0.31).ra - 0.5;\n"
			+ " float k = u_clock*0.11, a = fract(k), b = fract(k + 0.5);\n"
			+ " vec2 fine = uv*vec2(3.0, 3.0);\n"
			+ " float t = mix(texture2D(u_texture, fine + go*0.07*a + floor(k)*0.37).r, texture2D(u_texture, fine + go*0.07*b + 0.19 + floor(k + 0.5)*0.37).r, abs(a*2.0 - 1.0));\n"
			+ " vec2 big = texture2D(u_texture, uv + go*0.004*sin(u_clock*0.3)).ra;\n"
			+ " float heat = t*0.75 + big.r*0.55 - 0.12;\n"
			+ " heat *= 1.0 - 0.55*smoothstep(0.60, 0.80, big.y);\n"
			+ " heat = max(heat, 0.0);\n"
			+ " vec3 col = (u_deep*u_deep*heat*heat*1.5 + u_deep*u_hot*pow(heat, 4.0)*1.1)*(0.25 + 0.75*pow(z, 0.6));\n"
			+ " col += u_deep*pow(1.0 - z, 5.0)*0.5;\n"
			+ " float edge = clamp((1.0 - r)*250.0 + 0.5, 0.0, 1.0), o = max(r - 1.0, 0.0), ang = atan(q.y, q.x);\n"
			// flames: how high they reach differs along the edge and changes slowly
			+ " float high = pow(swirl(ang, u_clock*0.10, 17.0), 3.0)*0.34 + 0.012;\n"
			+ " float lean = (swirl(ang, 40.0 + u_clock*0.07, 11.0) - 0.5)*o*5.0;\n"
			+ " float lick = swirl(ang + lean, o*16.0 - u_clock*0.55, 90.0)*0.6 + swirl(ang + lean, o*34.0 - u_clock*0.9, 200.0)*0.4;\n"
			+ " float flame = smoothstep(high, high*0.15, o)*pow(lick, 2.0)*2.2*exp(-o*5.0);\n"
			+ " vec3 out0 = u_deep*u_deep*(flame*1.3 + 0.7*exp(-o/0.035) + 0.12*exp(-o/0.14)) + u_hot*(0.5*exp(-o/0.006) + flame*flame*0.35);\n"
			+ " out0 *= 1.0 - smoothstep(1.25, 1.39, r);\n"
			+ " gl_FragColor = film(mix(out0, col, edge)*v_color.r, edge);\n}";

	/** an eclipse: a dark world slides past a sun, whose crown streams out behind it; light bursts through at the edge */
	private static final String ECLIPSE_LIGHT = BEAM
			+ " q *= 2.1;\n float r = length(q), ang = atan(q.y, q.x);\n"
			+ " vec2 sun = vec2(u_form.z, 0.35*u_form.z);\n"		// where the sun has got to behind the world
			+ " vec2 f = q - sun;\n float e = length(f), a2 = atan(f.y, f.x), o = max(e - 0.93, 0.0);\n"
			+ " float rays = swirl(a2, u_clock*0.05, 13.0)*0.55 + swirl(a2, 9.0 + u_clock*0.08 + o*0.7, 41.0)*0.3 + swirl(a2, 20.0 + u_clock*0.12 + o*1.5, 140.0)*0.15;\n"
			+ " float stream = swirl(a2, o*5.0 - u_clock*0.25, 60.0);\n"
			+ " float reach = 0.05 + 0.55*rays*rays;\n"
			+ " float crown = exp(-o/reach)*(0.35 + 0.9*rays)*(0.75 + 0.5*stream) + 0.10*exp(-o/0.5);\n"
			+ " crown *= 1.0 - smoothstep(1.5, 2.05, r);\n"
			+ " float edge = clamp((1.0 - r)*220.0 + 0.5, 0.0, 1.0);\n"
			+ " float bare = clamp((0.985 - e)*70.0, 0.0, 1.0)*(1.0 - edge);\n"		// the sliver of the sun that still shows
			+ " float side = dot(q/max(r, 0.001), normalize(sun + 0.0001)), off = length(sun);\n"
			+ " float shell = max(r - 1.0, 0.0);\n"
			+ " float air = exp(-abs(r - 1.0)/0.008)*(0.35 + 0.9*swirl(ang, u_clock*0.3, 40.0))*(0.35 + 0.65*smoothstep(-0.9, 1.0, side));\n"
			+ " float burst = exp(-length(q - normalize(sun + 0.0001)*1.0)*9.0)*smoothstep(0.02, 0.07, off);\n"
			+ " vec3 col = (u_deep*crown*0.62 + u_hot*crown*crown*0.28)*(1.0 - edge) + u_hot*bare*2.2;\n"
			+ " col += (u_deep*1.1 + u_hot*0.35)*air + (u_deep*0.7 + u_hot*0.6)*burst*(0.85 + 0.3*swirl(0.0, u_clock*2.0, 5.0))*(1.0 - 0.75*edge);\n"
			+ " col = col*v_color.r + u_night*0.35*edge;\n"
			+ " gl_FragColor = film(col, edge);\n}";

	/** a black hole: a picture in grey that glows in the galaxy's colours, the hottest parts paler */
	private static final String GLOW = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\nuniform sampler2D u_where;\nuniform vec3 u_deep;\nuniform vec3 u_hot;\n" + FLOW
			+ "void main(){\n"
			+ " vec4 t = texture2D(u_texture, v_uv);\n float k;\n"
			// where on the disc this is: the dust there circles, with two hot knots in it
			+ " vec3 w = texture2D(u_where, v_uv).rgb;\n"
			+ " float a = atan(w.g - 0.5, w.r - 0.5), rad = 2.0 + w.b*11.0, sp = 3.6/(rad*sqrt(rad));\n"
			+ " float c = orbit(a, rad*2.2, sp, 9.0)*0.55 + orbit(a, rad*7.0 + 50.0, sp, 26.0)*0.45;\n"
			+ " float far = (rad - 3.6)*1.3;\n"
			+ " float knot = pow(0.5 + 0.5*cos(a - u_clock*0.55), 14.0) + 0.6*pow(0.5 + 0.5*cos(a - u_clock*0.43 - 2.4), 22.0);\n"
			+ " k = 0.35 + 2.5*c*c + 0.75*knot*exp(-far*far);\n"
			+ " k = mix(0.9, k, smoothstep(0.10, 0.46, length(w.rg - 0.5)));\n"		// calm where two views of the disc meet
			+ " t.r *= k;\n t.r = 1.25*t.r/(1.0 + 0.62*t.r);\n"
			+ " t.r *= 1.0 + (hash(gl_FragCoord.xy + floor(u_clock*12.0)*1.7) - 0.5)*0.12;\n"		// film grain
			+ " gl_FragColor = vec4(mix(u_deep, u_hot, t.r*t.r)*t.r*v_color.r, t.a)*v_color.a;\n}";

	/** one thing in the sky; sizes and places in screen widths (r, x) and screen heights (y) */
	private static class Body {
		boolean on, behind;
		int kind;
		float x, y, r, speed, turn, spin, tilt, ring, inner, flat, expo;
		/** what sets it apart from others of its kind: how light, how much contrast, how warm, which ring, mirrored */
		float pale, dark, warm;
		int band;
		boolean flip;
		/** its weather: how much cloud, which clouds, how hazy, how much lightning, how thick its air is */
		float cover, seed, haze, bolts, air;
		/** where its light comes from: from behind (z below 0) leaves only a thin bright edge */
		float lx, ly, lz;

		float extent() { return kind == HOLE ? 0.5f : light() ? 1f : stone() ? 1.3f : ring > 0f ? ring + 0.02f : 1.2f; }
		boolean stone() { return kind >= BOULDER && kind <= STATION; }
		boolean light() { return kind >= PULSAR; }
		/** how far it reaches up and down, in screen heights */
		float reach() {
			float e = r*extent();
			if (kind < BOULDER) {		// only the part that is on the screen counts, or one that peeks in from the side would keep everyone waiting
				float off = Math.max(0f, Math.max(-x, x - 1f));
				e = (float) Math.sqrt(Math.max(0.01f, e*e - off*off));
			}
			return e*Gdx.graphics.getWidth()/Gdx.graphics.getHeight() + (kind == HOLE ? 0.12f : 0f);
		}
	}

	private static SkyBodies sky;
	private static AssetManager owner;

	/** a map holds two values a pixel, so it is kept as two bytes, not four: twice as many fit in the same memory. With a mask: three values and the mask */
	private static class MapData implements TextureData {
		private final String name, mask;
		private Pixmap map;
		private int w, h;

		MapData(String name, String mask) { this.name = name; this.mask = mask; }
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
			int n = mask == null ? 2 : 4;
			Pixmap m = mask == null ? null : new Pixmap(Gdx.files.internal(mask));
			map = new Pixmap(w, h, getFormat());
			ByteBuffer from = p.getPixels(), to = map.getPixels();
			byte[] a = new byte[w*3], b = new byte[w*n], c = null;
			ByteBuffer cover = null;
			int step = 1;
			if (m != null) {
				cover = m.getPixels();
				step = cover.capacity()/(w*h);		// grey, however this device unpacks it
				c = new byte[w*step];
			}
			for (int y = 0; y < h; y++) {
				from.position(y*w*3);
				from.get(a);
				if (cover != null) {
					cover.position(y*w*step);
					cover.get(c);
				}
				for (int x = 0; x < w; x++) {
					b[x*n] = a[x*3];
					b[x*n + 1] = a[x*3 + 1];
					if (c != null) {
						b[x*n + 2] = a[x*3 + 2];
						b[x*n + 3] = c[x*step];
					}
				}
				to.position(y*w*n);
				to.put(b);
			}
			to.position(0);
			p.dispose();
			if (m != null)
				m.dispose();
		}
		@Override public boolean isPrepared() { return map != null; }
		@Override public Pixmap consumePixmap() { Pixmap p = map; map = null; return p; }
		@Override public boolean disposePixmap() { return true; }
		@Override public TextureDataType getType() { return TextureDataType.Pixmap; }
		@Override public void consumeCustomData(int target) { throw new UnsupportedOperationException(); }
		@Override public int getWidth() { return w; }
		@Override public int getHeight() { return h; }
		@Override public Format getFormat() { return mask == null ? Format.LuminanceAlpha : Format.RGBA8888; }
		@Override public boolean useMipMaps() { return true; }
		@Override public boolean isManaged() { return true; }
	}

	private final Texture[] maps = new Texture[MAPS.length], stones = new Texture[STONES.length];
	private final Texture rings, hole, where, sun;
	private final ShaderProgram shader, glow, stone;
	private final ShaderProgram[] lights = { compile(PULSAR_LIGHT), compile(SUN_LIGHT), compile(ECLIPSE_LIGHT) };
	private final Body big = new Body();
	private final IntArray forced = new IntArray();		// see debugShow
	private final float[] odds = new float[KINDS];
	/** what now and then goes along with the big one: a moon, a second asteroid. It keeps its own distance (depth, lift) */
	private final Body mate = new Body();
	private boolean front;
	private float depth, lift;
	private int before2 = -1, plain = MathUtils.random(3, 9), galaxy;
	private float nextBig = MathUtils.random(2f, 5f);
	private boolean left = MathUtils.randomBoolean();
	private int last = -1;
	private float film, clock, pace, awake;
	private long lastFrame = -1;

	/** queue the maps (once, with the game's other pictures) */
	public static void load(AssetManager am) {
		for (int i = 0; i <= MAPS.length; i++) {
			String m = i < MAPS.length ? MAPS[i] : "sun";
			TextureParameter p = new TextureParameter();
			p.textureData = new MapData("res/sky/" + m + ".jpg", null);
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
		for (String a : STONES) {
			TextureParameter p = new TextureParameter();
			p.textureData = new MapData("res/sky/" + a + ".jpg", "res/sky/" + a + "-mask.png");
			p.minFilter = TextureFilter.MipMapLinearLinear;
			p.magFilter = TextureFilter.Linear;
			am.load("res/sky/" + a + ".jpg", Texture.class, p);
		}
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
		for (int i = 0; i < STONES.length; i++)
			stones[i] = am.get("res/sky/" + STONES[i] + ".jpg", Texture.class);
		sun = am.get("res/sky/sun.jpg", Texture.class);
		rings = am.get("res/sky/ring.png", Texture.class);
		hole = am.get("res/sky/hole.png", Texture.class);
		where = am.get("res/sky/hole-where.png", Texture.class);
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

	/** make the shaders while the game is still loading, not in the first moment of a run */
	public static void init(AssetManager am) {
		if (ENABLED && (sky == null || owner != am)) {
			owner = am;
			sky = new SkyBodies(am);
		}
	}

	/**
	 * Move and draw everything, over the galaxy picture and the star layers, inside the batch.
	 * @param scroll how fast the sky goes by, in screen heights per second, speed-ups included; 0 when the ship is not flying
	 * @param alpha fades with the picture
	 */
	public static void draw(SpriteBatch sb, AssetManager am, int galaxy, float scroll, float alpha) {
		if (!ENABLED)
			return;
		// see Fx.init: after a restart in the same process the old textures and shader are dead
		init(am);
		if (sky.shader == null || sky.glow == null || sky.stone == null)
			return;
		long frame = Gdx.graphics.getFrameId();
		if (frame != sky.lastFrame) {		// two screens can overlap for a moment
			sky.lastFrame = frame;
			sky.galaxy = galaxy >= 0 && galaxy < HAZE.length ? galaxy : 0;
			sky.update(Math.min(Gdx.graphics.getDeltaTime(), 0.1f), scroll);
		}
		if (alpha > 0.01f && sky.big.on)
			sky.render(sb, sky.galaxy, alpha);
	}

	/** a new run starts with an empty sky, and the first one comes soon */
	public static void clear() {
		if (sky == null)
			return;
		sky.big.on = false;
		sky.nextBig = MathUtils.random(1f, 10f);
		sky.pace = 0f;
		sky.awake = 1f;
	}

	private void update(float dt, float scroll) {
		film = (film + dt) % 10f;
		// in step with the picture and the orbs without a delay, so that a speed-up hits them too; only coming to rest is softened
		pace = scroll > 0f ? scroll : pace*Math.max(0f, 1f - dt*6f);
		awake += ((scroll > 0f ? 1f : 0f) - awake)*Math.min(1f, dt*6f);
		clock += dt*awake;		// what shimmers and circles also rests when the ship does
		move(big, dt, pace, awake);
		if (!big.on && (nextBig -= dt*awake) <= 0f) {
			nextBig = gap(vary(GAP));
			spawnBig();
		}
	}

	private void move(Body b, float dt, float pace, float awake) {
		if (!b.on)
			return;
		b.y -= b.speed*pace*dt;
		b.turn = (b.turn + b.spin*awake*dt + 1f) % 1f;
		if (mate.on) {
			mate.turn = (mate.turn + mate.spin*awake*dt + 1f) % 1f;
			follow();
		}
		if (b.y < -b.reach() && (!mate.on || mate.y < -mate.reach()))
			b.on = false;
	}

	/** the nearer of the two goes by a little faster */
	private void follow() { mate.y = 0.5f + (big.y - 0.5f)*depth + lift; }

	private static boolean in(int[] list, int k) {
		for (int i : list)
			if (i == k)
				return true;
		return false;
	}

	/** the next kind: mostly what the galaxy is known for, never one of the last two; a black hole, an eclipse and the station are rare */
	private int next() {
		int k = forced.size > 0 ? forced.pop() : -1;
		if (k < 0) {
			float sum = 0f;
			for (int i = 0; i < KINDS; i++) {
				boolean rare = i == HOLE || i == ECLIPSE || i == STATION;
				float o = rare ? 0.14f*Math.max(0, plain - 4) : in(HOME[galaxy], i) ? 3f : in(STRANGE[galaxy], i) ? 0.15f : 0.7f;		// the longer there was none, the likelier
				if (i == last || i == before2 || i >= PULSAR && lights[i - PULSAR] == null)
					o = 0f;
				sum += odds[i] = o;
			}
			float at = MathUtils.random(sum);
			for (int i = 0; i < KINDS; i++)
				if (odds[i] > 0f) {
					k = i;
					if ((at -= odds[i]) <= 0f)
						break;
				}
		}
		plain = k == HOLE || k == ECLIPSE || k == STATION ? 0 : plain + 1;
		before2 = last;
		return last = k;
	}

	private static final int SIZE = 0, PLACE = 1, GAP = 2;
	private final float[] before = { 0.5f, 0.5f, 0.5f };
	private int sameSide;

	/** 0 to 1, but never close to the last one: plain chance often looks like more of the same */
	private float vary(int what) {
		float v;
		do
			v = MathUtils.random();
		while (Math.abs(v - before[what]) < 0.22f);
		return before[what] = v;
	}

	/** seconds of empty sky: often short, now and then long */
	private static float gap(float v) { return 1.5f + 32f*v*v; }

	/** what differs from one to the next, whatever it is */
	private static void fresh(Body b, int k) {
		b.on = true;
		b.kind = k;
		b.ring = b.flat = b.cover = b.haze = b.bolts = 0f;
		b.air = 1f;
		b.turn = MathUtils.random();
		b.spin = MathUtils.random(0.0008f, 0.005f)*(MathUtils.randomBoolean() ? 1f : -1f);
		b.tilt = k == STORM ? MathUtils.random(-40f, 40f) : MathUtils.random(-180f, 180f);
		b.pale = MathUtils.random(0.72f, 1.25f);
		b.dark = MathUtils.random(0.4f, 1.8f);
		b.warm = MathUtils.random(-0.16f, 0.16f);
		b.flip = MathUtils.randomBoolean();
	}

	/** what: one of the kinds of weather, or -1 for any that this world can have */
	private static void weather(Body b, int what) {
		if (b.kind >= WEATHER.length)
			return;
		if (what < 0) {
			int[] w = WEATHER[b.kind];
			int at = MathUtils.random(w[0] + w[1] + w[2] + w[3] + w[4] - 1);
			for (what = 0; at >= w[what]; what++)
				at -= w[what];
		}
		boolean gas = b.kind == GIANT || b.kind == EYES;
		b.seed = MathUtils.random();
		b.cover = gas || what == CLEAR ? 0f : what == SOME ? MathUtils.random(0.3f, 0.5f) : what == MURK ? MathUtils.random(0f, 0.3f) : MathUtils.random(0.65f, 0.9f);
		b.haze = what == MURK ? MathUtils.random(0.45f, 0.8f) : what == TEMPEST && b.kind == DUST ? 0.35f : 0f;
		b.bolts = what == TEMPEST ? (gas ? 0.35f : 1f) : what == OVERCAST || b.kind == STORM && what == SOME ? 0.5f : 0f;
		b.air = what == MURK ? 1.6f : MathUtils.random(0.6f, 1.25f);
	}

	/** always larger than the screen is wide; shows: how far it reaches in from its side of the screen */
	private void spawnBig() {
		int k = next();
		boolean side = MathUtils.randomBoolean();
		if (side == left && ++sameSide > 2)		// not more than three times on the same side
			side = !left;
		if (side != left)
			sameSide = 0;
		left = side;
		float size = vary(SIZE), place = vary(PLACE);
		Body b = big;
		clock = 0f;
		fresh(b, k);
		weather(b, -1);
		b.speed = MathUtils.lerp(1.6f, 1f, size)*MathUtils.random(1f, 1.2f);		// times the pace of the sky; the largest take their time
		float shows = 0.3f + 0.8f*place;		// from a limb at the edge to one that fills the width
		b.r = 0.6f + 1.4f*size*size;
		boolean gas = k == GIANT || k == EYES;
		if (gas)
			b.tilt = MathUtils.random(-30f, 30f);
		// most giants have rings, and now and then another world: wide or narrow, seen from the edge or from high up, lying or standing
		if (gas ? MathUtils.randomBoolean(0.8f) : k != STORM && k < MAPS.length && MathUtils.randomBoolean(0.2f)) {
			b.r = 0.58f + 0.52f*size;
			b.band = MathUtils.random(RINGS - 1);
			b.inner = MathUtils.random(1.15f, 1.5f);
			b.ring = Math.max(b.inner + 0.45f, MathUtils.random(1.7f, 2.5f));
			b.flat = MathUtils.random(0.05f, 0.5f);
			b.tilt = MathUtils.random(8f, MathUtils.randomBoolean(0.3f) ? 80f : 32f)*(MathUtils.randomBoolean() ? 1f : -1f);
			shows = 0.3f + 0.6f*place;
		}
		b.x = left ? shows - b.r : 1f - shows + b.r;
		if (b.stone()) {		// they tumble, and go by a little faster
			b.r = (k == SHARD ? 0.95f : 0.8f) + 0.7f*size;
			if (k == SHARD)			// long and thin: closer to the middle, whichever way it points
				shows += 0.15f;
			b.x = left ? shows - 0.8f*b.r : 1f - shows + 0.8f*b.r;
			b.behind = MathUtils.randomBoolean(0.3f);
			b.flip = left == b.behind;		// so that the lit side is the one that shows
			b.turn = 0f;
			b.tilt = MathUtils.random(-50f, 50f);
			b.spin = MathUtils.random(0.001f, 0.007f)*(b.tilt > 0f ? -1f : 1f);
			b.speed = MathUtils.lerp(1.9f, 1.2f, size)*MathUtils.random(0.95f, 1.1f);
		}
		if (k == STATION) {
			b.r = 0.85f + 0.75f*size;
			b.x = 0.1f + 0.8f*place;
			b.spin *= 0.35f;
			b.pale = MathUtils.random(1.05f, 1.35f);
		} else if (k == PULSAR) {		// the star is small, its beams reach far beyond the screen
			b.r = 1.3f + size;
			b.x = 0.12f + 0.76f*place;
			b.tilt = MathUtils.random(-65f, 65f);
		} else if (k == SUN) {
			b.r = (0.62f + 0.9f*size)*1.4f;
			shows = 0.3f + 0.55f*place;		// never the whole screen: it is the brightest
			b.x = left ? shows - b.r/1.4f : 1f - shows + b.r/1.4f;
			b.tilt = MathUtils.random(-60f, 60f);
			b.spin = 0.0012f;
		} else if (k == ECLIPSE) {
			b.r = (0.54f + 0.36f*size)*2.1f;
			b.x = left ? 0.4f*place : 1f - 0.4f*place;
			b.tilt = MathUtils.random(-180f, 180f);
		}
		if (k == HOLE) {
			b.r = 1.55f + 0.75f*size;		// its shadow alone covers most of the screen's width
			b.x = left ? 0.5f*place : 1f - 0.5f*place;
			b.tilt = MathUtils.random(-45f, 45f);
		}
		// lit from the middle of the screen, so that the bright edge is the one that shows; mostly from behind, now and then from the side.
		// The light stands high, level or low; where the sides are out of sight it has to come from above or below
		float z = b.ring == 0f && MathUtils.randomBoolean(0.7f) ? MathUtils.random(-0.62f, -0.3f) : MathUtils.random(-0.08f, 0.2f);
		float y = MathUtils.random(0.1f, 0.8f)*(MathUtils.randomBoolean(0.65f) ? 1f : -1f), x = 0.8f;
		if (shows > 0.9f) {
			x = 0.35f;
			y = Math.copySign(0.8f, y);
		}
		float n = 1f/(float) Math.sqrt(x*x + y*y + z*z);
		b.lx = (left ? x : -x)*n;
		b.ly = y*n;
		b.lz = z*n;
		b.expo = k == PULSAR ? 0.6f : k == SUN ? 0.36f : k == ECLIPSE ? 0.32f : k == HOLE ? 0.5f : z < -0.2f ? 0.42f : 0.27f;
		b.expo *= MathUtils.random(0.75f, 1.08f);
		b.y = 1f + b.reach();
		mate.on = false;
		if (MathUtils.randomBoolean(k == BOULDER || k == SHARD ? 0.5f : k == HOLE ? 0.4f : k < BOULDER ? 0.4f : 0f))
			pair(-1, left ? shows : 1f - shows);
	}

	private static final int[] MOONS = { ROCK, MARIA, CRACKED, ICE, CANYONS, LAVA };

	/** a moon in front of its planet or half behind it, a second asteroid, or a world before a black hole; edge: where the big one ends */
	private void pair(int k, float edge) {
		Body b = big, m = mate;
		boolean stone = b.kind == BOULDER || b.kind == SHARD;
		if (k < 0)
			do
				k = stone ? (b.kind == BOULDER ? SHARD : BOULDER) : MOONS[MathUtils.random(MOONS.length - 1)];
			while (k == b.kind || in(STRANGE[galaxy], k));
		fresh(m, k);
		front = b.kind == HOLE || MathUtils.randomBoolean(0.65f);
		depth = front ? MathUtils.random(1.06f, 1.3f) : MathUtils.random(0.8f, 0.95f);
		lift = MathUtils.random(-0.22f, 0.22f);
		m.expo = b.expo;
		m.lx = b.lx;
		m.ly = b.ly;
		m.lz = b.lz;
		if (stone) {
			m.r = MathUtils.random(0.3f, 0.65f);
			m.x = left ? MathUtils.random(0.7f, 1f) : MathUtils.random(0f, 0.3f);
			m.behind = b.behind;		// the same sun
			m.flip = b.flip;
			m.turn = 0f;
			m.tilt = b.tilt + MathUtils.random(-25f, 25f);
			m.spin = MathUtils.random(0.003f, 0.012f)*(MathUtils.randomBoolean() ? 1f : -1f);
			m.pale = b.pale;
			m.warm = b.warm;
		} else if (b.kind == HOLE) {
			m.r = MathUtils.random(0.1f, 0.22f);
			m.x = MathUtils.clamp(b.x + MathUtils.random(-0.45f, 0.45f), 0.12f, 0.88f);
			float x = b.x - m.x, y = -lift, n = 1f/(float) Math.sqrt(x*x + y*y + 0.02f);		// the hole's glowing disc lights it
			m.lx = x*n*0.85f;
			m.ly = y*n*0.85f;
			m.lz = -0.5f;
			m.expo = 0.42f;
		} else {
			m.r = b.r*MathUtils.random(0.14f, 0.3f);
			m.x = MathUtils.clamp(edge + MathUtils.random(-0.35f, front ? 0.35f : 0.1f)*(left ? 1f : -1f), 0.1f, 0.9f);
		}
		// both start out of sight
		b.y = Math.max(b.y, 0.5f + (0.5f + m.reach() - lift)/depth);
		follow();
	}

	private void render(SpriteBatch sb, int galaxy, float alpha) {
		if (mate.on && !front)
			render(sb, mate, galaxy, alpha);
		render(sb, big, galaxy, alpha);
		if (mate.on && front)
			render(sb, mate, galaxy, alpha);
	}

	private void render(SpriteBatch sb, Body b, int galaxy, float alpha) {
		if (b.y - b.reach() > 1f || b.y + b.reach() < 0f)
			return;
		float w = Gdx.graphics.getWidth(), x = b.x*w, y = b.y*Gdx.graphics.getHeight(), r = b.r*w;
		int src = sb.getBlendSrcFunc(), dst = sb.getBlendDstFunc();
		sb.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);		// the colours already carry their own cover
		if (b.kind == HOLE) {
			float[] deep = AIR[galaxy], hot = LIGHT[galaxy];
			float d = even(deep), t = even(hot);
			sb.setShader(glow);
			where.bind(1);
			Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
			glow.setUniformi("u_where", 1);
			glow.setUniformf("u_clock", clock);
			glow.setUniformf("u_deep", deep[0]*d*0.8f, deep[1]*d*0.8f, deep[2]*d*0.8f);
			glow.setUniformf("u_hot", 0.4f + 0.6f*hot[0]*t, 0.4f + 0.6f*hot[1]*t, 0.4f + 0.6f*hot[2]*t);
			sb.setColor(b.expo, 1f, 1f, alpha);
			sb.draw(hole, x - r, y - r/2f, r, r/2f, 2f*r, r, 1f, 1f, b.tilt, 0, 0, hole.getWidth(), hole.getHeight(), b.flip, false);
			sb.setShader(null);
		} else if (b.light())
			light(sb, b, x, y, r, galaxy, alpha);
		else if (b.stone())
			hulk(sb, b, x, y, r, galaxy, alpha);
		else
			sphere(sb, b, x, y, r, galaxy, alpha);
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

	private static final float[] FIRE = { 1f, 0.42f, 0.10f };

	/** a pulsar, a sun, another galaxy or an eclipse */
	private void light(SpriteBatch sb, Body b, float x, float y, float r, int galaxy, float alpha) {
		ShaderProgram s = lights[b.kind - PULSAR];
		if (s == null)
			return;
		// in the black galaxy, which lends no colour, a sun burns in its own
		boolean fire = galaxy == 0 && (b.kind == SUN || b.kind == ECLIPSE);
		float[] deep = fire ? FIRE : AIR[galaxy], hot = LIGHT[fire ? 1 : galaxy], hz = HAZE[galaxy];
		float d = even(deep), t = even(hot);
		sb.setShader(s);
		s.setUniformf("u_deep", deep[0]*d*0.8f, deep[1]*d*0.8f, deep[2]*d*0.8f);
		s.setUniformf("u_hot", 0.4f + 0.6f*hot[0]*t, 0.4f + 0.6f*hot[1]*t, 0.4f + 0.6f*hot[2]*t);
		if (s.hasUniform("u_night"))
			s.setUniformf("u_night", hz[0]*hz[0]*0.22f, hz[1]*hz[1]*0.22f, hz[2]*hz[2]*0.22f);
		s.setUniformf("u_clock", clock);
		// the sun of an eclipse comes out a little on one side, hides halfway down the screen, and comes out on the other
		float form = b.kind == ECLIPSE ? 0.085f*MathUtils.sin(MathUtils.clamp((b.y - 0.5f)*2.2f, -1.57f, 1.57f)) : b.flat;
		s.setUniformf("u_form", MathUtils.cosDeg(b.tilt), MathUtils.sinDeg(b.tilt), form, b.turn);
		sb.setColor(b.expo, 1f, 1f, alpha);
		sb.draw(sun, x - r, y - r, 2f*r, 2f*r);
		sb.setShader(null);
	}

	/** an asteroid or the station */
	private void hulk(SpriteBatch sb, Body b, float x, float y, float r, int galaxy, float alpha) {
		float[] hz = HAZE[galaxy];
		float much = galaxy == 0 ? 0.35f : 0.68f, turn = b.tilt + b.turn*360f;
		boolean ship = b.kind == STATION;
		sb.setShader(stone);
		tinted(stone, "u_hi", LOOK[ROCK], 3, LIGHT[galaxy], much, ship ? 1f : b.pale, b.warm);
		stone.setUniformf("u_night", hz[0]*hz[0]*0.5f, hz[1]*hz[1]*0.5f, hz[2]*hz[2]*0.5f);
		// the station's last lamp: a double blink every three seconds
		float beat = clock % 3f, blink = ship ? Math.max(1f - Math.abs(beat - 0.10f)*9f, 0.8f*(1f - Math.abs(beat - 0.42f)*9f)) : 0f;
		stone.setUniformf("u_lamp", 0.1061f, 0.1880f, Math.max(0f, blink), 0f);		// hulks.py prints the place
		stone.setUniformf("u_shape", b.behind ? 1f : 0f, (ship ? 1.1f : 1.15f)*(b.behind ? 1.6f : 1f), (float) Math.floor(film*12f)*1.7f, 0f);
		sb.setColor(1f, 1f, 1f, alpha);
		Texture t = stones[b.kind - BOULDER];
		sb.draw(t, x - r, y - r, r, r, 2f*r, 2f*r, 1f, 1f, turn, 0, 0, t.getWidth(), t.getHeight(), b.flip, false);
		sb.setShader(null);
	}

	private void sphere(SpriteBatch sb, Body b, float x, float y, float r, int galaxy, float alpha) {
		float ext = b.extent(), s = r*ext;
		float[] k = LOOK[b.kind], hz = HAZE[galaxy], light = LIGHT[galaxy], air = AIR[galaxy];
		float much = galaxy == 0 ? 0.35f : 0.68f;		// the black galaxy leaves them most of their own colour
		sb.setShader(shader);
		rings.bind(1);
		maps[STORM].bind(2);
		Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
		shader.setUniformi("u_rings", 1);
		shader.setUniformi("u_clouds", 2);
		shader.setUniformf("u_weather", b.cover, b.seed, b.haze, MathUtils.clamp((0.5f - b.x)/b.r, -0.6f, 0.6f));		// the last: lightning strikes where the screen shows it
		tinted(shader, "u_cloud", CLOUDS, b.kind == DUST ? 3 : b.kind == LAVA ? 6 : 0, light, much, 1f, b.warm);
		shader.setUniformf("u_shape", ext, b.turn, MathUtils.cosDeg(b.tilt), MathUtils.sinDeg(b.tilt));
		shader.setUniformf("u_look", 2f/r, k[9], k[10], b.expo);
		shader.setUniformf("u_fine", k[11]);
		shader.setUniformf("u_ring", b.ring > 0f ? b.inner : 0f, b.ring, b.ring > 0f ? b.flat : 0.3f);
		// the sun creeps along, so that the shadows do too
		float sway = (b.ring > 0f ? 0.05f : 0.16f)*MathUtils.sin(clock*0.16f), c = (float) Math.cos(sway), n = (float) Math.sin(sway);
		shader.setUniformf("u_light", b.lx*c - b.ly*n, b.lx*n + b.ly*c, b.lz);
		shader.setUniformf("u_clock", clock);
		shader.setUniformf("u_storm", b.bolts);
		shader.setUniformf("u_band", (b.band*4f + 2f)/(RINGS*4f));
		float[] fire = galaxy == 0 ? AIR[3] : air;		// real lava where nothing lends it a colour
		float melt = b.kind == LAVA ? 0.9f*even(fire) : 0f;
		shader.setUniformf("u_melt", fire[0]*melt, fire[1]*melt, fire[2]*melt);
		tinted(shader, "u_lo", k, 0, light, much, b.dark, b.warm);
		tinted(shader, "u_hi", k, 3, light, much, b.pale, b.warm);
		tinted(shader, "u_air", k, 6, air, 0.95f, b.air, 0f);
		tinted(shader, "u_dust", RING_DUST, 0, light, galaxy == 0 ? much : 0.92f, 1f, b.warm);
		shader.setUniformf("u_dusk", 0.35f + 0.65f*air[0], 0.35f + 0.65f*air[1], 0.35f + 0.65f*air[2]);
		shader.setUniformf("u_night", hz[0]*hz[0]*0.22f, hz[1]*hz[1]*0.22f, hz[2]*hz[2]*0.22f);
		shader.setUniformf("u_time", (float) Math.floor(film*12f)*1.7f);		// the grain changes 12 times a second
		sb.setColor(1f, 1f, 1f, alpha);
		sb.draw(maps[b.kind], x - s, y - s, 2f*s, 2f*s);
		sb.setShader(null);
	}

	private static int kind(String what) {
		int k = java.util.Arrays.asList(MAPS).indexOf(what), a = java.util.Arrays.asList(STONES).indexOf(what), l = java.util.Arrays.asList(LIGHTS).indexOf(what);
		return k >= 0 ? k : a >= 0 ? BOULDER + a : l >= 0 ? PULSAR + l : HOLE;
	}

	/** dev driver: bring up a kind (a name of MAPS, STONES or LIGHTS, or "hole") right now, y screen heights up; "ice~2" with a kind of weather, "giant+rock" with a moon */
	public static void debugShow(String what, float y) {
		if (sky == null)
			return;
		String[] two = what.split("\\+"), one = two[0].split("~");
		sky.forced.add(kind(one[0]));
		sky.spawnBig();
		if (one.length > 1) {
			weather(sky.big, Integer.parseInt(one[1]));
			if (sky.big.bolts > 0f) {		// lightning shows on the night side
				sky.big.lx = sky.left ? 0.7f : -0.7f;
				sky.big.ly = 0.35f;
				sky.big.lz = -0.62f;
				sky.big.x = sky.left ? 0.1f : 0.9f;
			}
		}
		if (two.length > 1)
			sky.pair(kind(two[1]), sky.big.x + (sky.left ? sky.big.r : -sky.big.r));
		else if (one.length > 1)
			sky.mate.on = false;
		sky.big.y = y;
		if (sky.mate.on)
			sky.follow();
	}
}
