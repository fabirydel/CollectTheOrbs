package com.spaceship.handlers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader.TextureParameter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.Texture.TextureWrap;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;

/**
 * Planets, moons, suns and comets that drift by between the galaxy picture and the stars. The planets are spheres: a
 * shader wraps a world map around each one, turns it and lights it from the side. The bigger one is, the slower it goes
 * by; the huge ones hang over a side of the screen. All of it is kept dim (below the brightness where {@link Bloom}
 * starts to glow) and tinted by the galaxy, so that the orbs stay the brightest things on the screen.
 *
 * The menu and the play screen share one sky, so a planet does not vanish when a run starts.
 */
public class SkyBodies {
	/** master switch */
	public static boolean ENABLED = true;

	private static final int MOON = 0, DESERT = 1, ICE = 2, OCEAN = 3, LAVA = 4, GIANT = 5, SUN = 6;
	/** world maps drawn by tools/art/planets.py */
	private static final String[] MAPS = { "moon", "desert", "ice", "ocean", "lava", "giant", "sun" };
	/** air around each kind (r, g, b) and how rough its ground looks in slanting light */
	private static final float[][] AIR = { { 0f, 0f, 0f }, { 0.55f, 0.32f, 0.2f }, { 0.4f, 0.62f, 0.8f }, { 0.3f, 0.55f, 0.95f }, { 0.4f, 0.12f, 0.05f },
			{ 0.55f, 0.45f, 0.32f }, { 1f, 0.45f, 0.12f } };
	private static final float[] ROUGH = { 2.4f, 1.3f, 0.9f, 0.5f, 1.6f, 0.15f, 0f };

	/** the colour of the distance in each galaxy (in the order of the Galaxies menu): far things fade into it */
	private static final float[][] HAZE = {
			{ 0.05f, 0.06f, 0.10f }, { 0.20f, 0.11f, 0.02f }, { 0.17f, 0.03f, 0.11f }, { 0.16f, 0.04f, 0.02f }, { 0.02f, 0.14f, 0.15f },
			{ 0.12f, 0.03f, 0.25f }, { 0.03f, 0.12f, 0.24f }, { 0.14f, 0.07f, 0.20f }, { 0.04f, 0.07f, 0.22f }, { 0.04f, 0.15f, 0.12f } };

	private static final String VERT = "attribute vec4 a_position;\nattribute vec4 a_color;\nattribute vec2 a_texCoord0;\n"
			+ "uniform mat4 u_projTrans;\nvarying vec4 v_color;\nvarying vec2 v_uv;\n"
			+ "void main(){ v_color = a_color; v_color.a = v_color.a*(255.0/254.0); v_uv = a_texCoord0; gl_Position = u_projTrans*a_position; }";
	private static final String FRAG = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\n"
			+ "uniform vec4 u_shape;\n"		// half size of the drawn square in planet radii, turn (0..1), cos and sin of the axis' tilt
			+ "uniform vec4 u_look;\n"		// width of a pixel in radii, roughness, glow of the lava, 1 = sun
			+ "uniform vec4 u_ring;\n"		// inner and outer radius (0 = no ring), how flat it looks, gain
			+ "uniform vec3 u_light;\nuniform vec3 u_air;\nuniform vec4 u_haze;\n"
			+ "float bands(float r){\n"
			+ " float e = smoothstep(u_ring.x, u_ring.x + 0.06, r)*(1.0 - smoothstep(u_ring.y - 0.05, u_ring.y, r));\n"
			+ " float gap = 1.0 - 0.85*exp(-pow((r - mix(u_ring.x, u_ring.y, 0.66))/0.035, 2.0));\n"
			+ " return e*gap*(0.62 + 0.2*sin(r*37.0) + 0.13*sin(r*83.0 + 1.0));\n}\n"
			+ "void main(){\n"
			+ " vec2 p = vec2(v_uv.x*2.0 - 1.0, 1.0 - v_uv.y*2.0)*u_shape.x;\n"
			+ " float r = length(p);\n"
			+ " float z = sqrt(max(1.0 - r*r, 0.0));\n"
			+ " mat2 tilt = mat2(u_shape.z, -u_shape.w, u_shape.w, u_shape.z);\n"
			+ " vec2 q = tilt*p;\n"						// seen along the planet's own axis
			+ " vec3 m = vec3(q, z);\n"
			+ " vec3 l = vec3(tilt*u_light.xy, u_light.z);\n"
			+ " vec2 uv = vec2(atan(m.x, m.z + 0.0001)*0.1591549 + u_shape.y, 0.5 - asin(clamp(m.y, -1.0, 1.0))*0.3183099);\n"
			+ " vec3 t = texture2D(u_texture, uv).rgb;\n"
			+ " float edge = clamp((1.0 - r)/u_look.x + 0.5, 0.0, 1.0);\n"
			+ " if(u_look.w > 0.5){\n"					// a sun: glowing gas, darker toward its rim, in a soft corona
			+ "  vec3 body = t*(0.7 + 0.3*z);\n"
			+ "  float ang = atan(p.y, p.x);\n"
			+ "  float ray = 0.8 + 0.12*sin(ang*7.0 + u_shape.y*40.0) + 0.08*sin(ang*17.0 - u_shape.y*70.0);\n"
			+ "  float fall = clamp((u_shape.x - r)/(u_shape.x - 1.0), 0.0, 1.0);\n"
			+ "  float corona = 0.5*pow(fall, 3.2)*ray;\n"
			+ "  gl_FragColor = vec4(mix(u_air, body, edge)*u_ring.w, mix(corona, 1.0, edge)*v_color.a);\n"
			+ "  return;\n }\n"
			+ " float high = dot(t, vec3(0.333));\n"		// slopes that face the light are brighter
			+ " float next = dot(texture2D(u_texture, uv + vec2(l.x, -l.y)*vec2(0.004, 0.008)).rgb, vec3(0.333));\n"
			+ " float sun = dot(m, l) + u_look.y*(high - next)*z;\n"
			+ " float shade = smoothstep(-0.06, 0.75, sun)*(0.45 + 0.55*z);\n"
			+ " float cosT = sqrt(max(1.0 - u_ring.z*u_ring.z, 0.0));\n"
			+ " vec3 up = vec3(0.0, cosT, u_ring.z);\n"
			+ " if(u_ring.y > 0.0){\n"					// the ring's shadow on the planet
			+ "  float s = -dot(m, up)/dot(l, up);\n"
			+ "  if(s > 0.0) shade *= 1.0 - 0.75*bands(length(m + l*s));\n }\n"
			+ " vec3 c = t*shade + t*u_look.z*smoothstep(0.15, 0.55, t.r - t.b);\n"
			+ " c += u_air*pow(1.0 - z, 3.0)*smoothstep(-0.25, 0.6, dot(m, l))*0.9;\n"
			+ " float a = edge;\n"
			+ " float air = exp(-max(r - 1.0, 0.0)/0.035)*clamp(dot(p/max(r, 0.001), u_light.xy) + 0.35, 0.0, 1.0)*0.45*dot(u_air, vec3(1.0));\n"
			+ " if(u_ring.y <= 0.0){ c = mix(u_air, c, edge); a = max(edge, min(air, 1.0)*(1.0 - smoothstep(u_shape.x*0.9, u_shape.x, r))); }\n"
			+ " else {\n"
			+ "  vec2 g = vec2(q.x, q.y/u_ring.z);\n"
			+ "  float d = bands(length(g));\n"
			+ "  vec3 at = vec3(q.x, q.y, -g.y*cosT);\n"
			+ "  float back = dot(at, l);\n"
			+ "  float dark = back < 0.0 ? 1.0 - 0.85*(1.0 - smoothstep(0.93, 1.03, length(at - l*back))) : 1.0;\n"
			+ "  vec3 rc = vec3(0.86, 0.76, 0.62)*(0.35 + 0.5*abs(dot(l, up)))*dark;\n"
			+ "  d *= 0.9;\n"
			+ "  a = d + edge - d*edge;\n"		// the near half of the ring crosses the planet, the far half is behind it
			+ "  c = (q.y < 0.0 ? rc*d + c*edge*(1.0 - d) : c*edge + rc*d*(1.0 - edge))/max(a, 0.001);\n }\n"
			+ " gl_FragColor = vec4(mix(c*u_ring.w, u_haze.rgb, u_haze.a), a*v_color.a);\n}";

	/** one thing in the sky; sizes and places in screen widths (r, x) and screen heights (y) */
	private static class Body {
		boolean on;
		int kind;
		float x, y, r, speed, drift, turn, spin, tilt, ring, flat, haze;
		float light;			// which side the light comes from (x of its direction)
		boolean moon;			// a small moon circles it
		float moonAt, moonSpin;
		float extent() { return ring > 0f ? ring + 0.05f : kind == SUN ? 2.1f : 1.18f; }
	}

	private static SkyBodies sky;
	private static AssetManager owner;

	private final Texture[] maps = new Texture[MAPS.length];
	private final ShaderProgram shader;
	private final Body big = new Body(), small = new Body();
	private float nextBig = MathUtils.random(4f, 8f), nextSmall = MathUtils.random(8f, 16f), nextComet = MathUtils.random(18f, 35f);
	private int lastKind = -1;
	private boolean lastLeft = MathUtils.randomBoolean(), lastHuge;
	private float cometX, cometY, cometDx, cometDy, cometAge = -1f, cometLife;
	private float lean;
	private long lastFrame = -1;

	/** queue the world maps (once, with the game's other pictures) */
	public static void load(AssetManager am) {
		TextureParameter p = new TextureParameter();
		p.genMipMaps = true;
		p.minFilter = TextureFilter.MipMapLinearLinear;
		p.magFilter = TextureFilter.Linear;
		p.wrapU = TextureWrap.Repeat;
		for (String m : MAPS)
			am.load("res/sky/" + m + ".jpg", Texture.class, p);
	}

	private SkyBodies(AssetManager am) {
		for (int i = 0; i < MAPS.length; i++)
			maps[i] = am.get("res/sky/" + MAPS[i] + ".jpg", Texture.class);
		ShaderProgram s = new ShaderProgram(VERT, FRAG);
		if (!s.isCompiled()) {
			Gdx.app.error("SkyBodies", s.getLog());
			s.dispose();
			s = null;		// the sky simply stays as it was without them
		}
		shader = s;
	}

	/** see Fx.init: after a restart in the same process the old textures and shader are dead */
	private static SkyBodies get(AssetManager am) {
		if (sky == null || owner != am) {
			owner = am;
			sky = new SkyBodies(am);
		}
		return sky;
	}

	/**
	 * Move and draw everything, over the galaxy picture and under the stars, inside the batch.
	 * @param scroll how fast the galaxy picture is moving down, in pixels per second
	 * @param alpha fades with the picture
	 * @param shipX where the ship is, -1 (left edge) to 1 (right edge): near things shift a little the other way
	 */
	public static void draw(SpriteBatch sb, AssetManager am, int galaxy, float scroll, float alpha, float shipX) {
		if (!ENABLED)
			return;
		SkyBodies s = get(am);
		if (s.shader == null)
			return;
		long frame = Gdx.graphics.getFrameId();
		if (frame != s.lastFrame) {		// two screens can overlap for a moment
			s.lastFrame = frame;
			s.update(Math.min(Gdx.graphics.getDeltaTime(), 0.1f), scroll, shipX);
		}
		if (alpha > 0.01f)
			s.render(sb, galaxy >= 0 && galaxy < HAZE.length ? galaxy : 0, alpha);
	}

	private void update(float dt, float scroll, float shipX) {
		lean += (shipX - lean)*Math.min(1f, dt*3f);
		float rush = 0.8f + 1.3f*scroll/(scroll + 450f);		// a little faster as the run speeds up
		move(big, dt, rush);
		move(small, dt, rush);
		if (!big.on && (nextBig -= dt) <= 0f) {
			nextBig = MathUtils.random(5f, 13f);
			spawnBig();
		}
		if (!small.on && (nextSmall -= dt) <= 0f) {
			nextSmall = MathUtils.random(9f, 20f);
			float r = MathUtils.random(0.022f, 0.06f);
			int k = MathUtils.random(4);
			place(small, k, r, MathUtils.random(0.12f, 0.88f), 0.42f);
			if (big.on)
				small.light = big.light;		// one sun for both
		}
		if (cometAge >= 0f) {
			cometAge += dt;
			cometX += cometDx*dt;
			cometY += cometDy*dt*rush;
			if (cometAge > cometLife)
				cometAge = -1f;
		} else if ((nextComet -= dt) <= 0f) {
			nextComet = MathUtils.random(25f, 50f);
			comet();
		}
	}

	private static void move(Body b, float dt, float rush) {
		if (!b.on)
			return;
		b.y -= b.speed*rush*dt;
		b.x += b.drift*dt;
		b.turn = (b.turn + b.spin*dt) % 1f;
		b.moonAt += b.moonSpin*dt;
		float half = b.r*Math.max(b.extent(), b.moon ? 1.9f : 0f)*Gdx.graphics.getWidth()/Gdx.graphics.getHeight();
		if (b.y < -half)
			b.on = false;
	}

	private void spawnBig() {
		boolean huge = !lastHuge && MathUtils.random(9) < 6;		// never two huge ones in a row
		lastHuge = huge;
		lastLeft = !lastLeft;
		int k;
		do {
			k = MathUtils.random(11) == 0 ? SUN : MathUtils.random(GIANT);
		} while (k == lastKind);
		lastKind = k;
		float r = huge ? MathUtils.random(0.42f, 0.72f) : MathUtils.random(0.11f, 0.21f);
		if (k == SUN)
			r = huge ? MathUtils.random(0.34f, 0.46f) : MathUtils.random(0.1f, 0.16f);
		// the huge ones hang over a side, so the middle, where the orbs matter most, stays clearer
		float x = huge ? MathUtils.random(-0.06f, 0.1f) : MathUtils.random(0.16f, 0.36f);
		place(big, k, r, lastLeft ? x : 1f - x, huge ? 0.2f : 0.28f);
		if (k == GIANT && MathUtils.randomBoolean(0.6f) || k == ICE && MathUtils.randomBoolean(0.25f)) {
			big.ring = MathUtils.random(2.05f, 2.35f);
			big.flat = MathUtils.random(0.16f, 0.34f);
			big.tilt = MathUtils.random(12f, 28f)*(MathUtils.randomBoolean() ? 1f : -1f);
			big.r = Math.min(big.r, 0.44f);
			big.y = top(big);
		} else if (k != SUN && MathUtils.randomBoolean(0.4f)) {
			big.moon = true;
			big.moonAt = MathUtils.random(MathUtils.PI2);
			big.moonSpin = MathUtils.random(0.05f, 0.09f);
			big.y = top(big);
		}
	}

	private static float top(Body b) {
		return 1f + b.r*Math.max(b.extent(), b.moon ? 1.9f : 0f)*Gdx.graphics.getWidth()/Gdx.graphics.getHeight();
	}

	private static void place(Body b, int kind, float r, float x, float haze) {
		b.on = true;
		b.kind = kind;
		b.r = r;
		b.x = x;
		b.haze = haze;
		b.ring = b.flat = 0f;
		b.moon = false;
		// screen heights per second: about 15 s from top to bottom for the smallest, about a minute for the huge ones
		b.speed = MathUtils.lerp(0.085f, 0.018f, MathUtils.clamp((float) Math.sqrt(r/0.5f), 0f, 1f));
		b.drift = MathUtils.random(-0.002f, 0.002f);
		b.turn = MathUtils.random();
		b.spin = MathUtils.random(0.006f, 0.011f)*(kind == GIANT ? 1.4f : 1f);
		b.tilt = MathUtils.random(-28f, 28f);
		// lit from the middle of the screen: the bright half of a huge one is the half that shows
		b.light = x < 0.5f ? 0.74f : -0.74f;
		b.y = top(b);
	}

	private void comet() {
		boolean right = MathUtils.randomBoolean();
		cometX = right ? -0.15f : 1.15f;
		cometY = MathUtils.random(0.62f, 0.95f);
		cometLife = MathUtils.random(15f, 21f);
		cometDx = (right ? 1.5f : -1.5f)/cometLife;
		cometDy = -MathUtils.random(0.15f, 0.4f)/cometLife;
		cometAge = 0f;
	}

	private void render(SpriteBatch sb, int galaxy, float alpha) {
		float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
		if (cometAge >= 0f)
			drawComet(sb, w, h, alpha);
		if (!small.on && !big.on)
			return;
		float lx = big.light, ly = 0.46f, lz = 0.49f;
		sb.setShader(shader);
		if (small.on)
			sphere(sb, small, small.x*w, small.y*h, small.r*w, small.kind, small.turn, small.haze, galaxy, alpha, small.light, ly, lz);
		if (big.on) {
			float x = (big.x - lean*0.045f*big.r/0.5f)*w, y = big.y*h, r = big.r*w;
			float mx = MathUtils.cos(big.moonAt)*1.75f*r, my = MathUtils.sin(big.moonAt)*0.42f*r + mx*0.25f, mr = r*0.11f;
			boolean front = MathUtils.sin(big.moonAt) < 0f;
			if (big.moon && !front)
				sphere(sb, null, x + mx, y + my, mr*0.93f, MOON, big.turn, big.haze + 0.1f, galaxy, alpha, lx, ly, lz);
			sphere(sb, big, x, y, r, big.kind, big.turn, big.haze, galaxy, alpha, lx, ly, lz);
			if (big.moon && front)
				sphere(sb, null, x + mx, y + my, mr, MOON, big.turn, big.haze, galaxy, alpha, lx, ly, lz);
		}
		sb.setShader(null);
		sb.setColor(1f, 1f, 1f, 1f);
	}

	private void sphere(SpriteBatch sb, Body b, float x, float y, float r, int kind, float turn, float haze, int galaxy, float alpha, float lx, float ly, float lz) {
		float ext = b == null ? 1.1f : b.extent(), tilt = b == null ? 0f : b.tilt, ring = b == null ? 0f : b.ring;
		float s = r*ext;
		if (x + s < 0f || x - s > Gdx.graphics.getWidth() || y + s < 0f || y - s > Gdx.graphics.getHeight())
			return;
		float[] air = AIR[kind], hz = HAZE[galaxy];
		// the bigger, the dimmer: a huge bright disc would pull the eye away from the orbs
		float gain = MathUtils.lerp(0.7f, 0.58f, MathUtils.clamp(r/(0.5f*Gdx.graphics.getWidth()), 0f, 1f))*(kind == SUN ? 0.85f : 1f);
		shader.setUniformf("u_shape", ext, turn, MathUtils.cosDeg(tilt), MathUtils.sinDeg(tilt));
		shader.setUniformf("u_look", 1.5f/r, ROUGH[kind], kind == LAVA ? 0.75f : 0f, kind == SUN ? 1f : 0f);
		shader.setUniformf("u_ring", ring > 0f ? 1.32f : 0f, ring, b != null && ring > 0f ? b.flat : 0.3f, gain);
		shader.setUniformf("u_light", lx, ly, lz);
		shader.setUniformf("u_air", air[0], air[1], air[2]);
		shader.setUniformf("u_haze", hz[0], hz[1], hz[2], haze);
		sb.setColor(1f, 1f, 1f, alpha);
		sb.draw(maps[kind], x - s, y - s, 2f*s, 2f*s);
		sb.flush();		// the next one has other settings
	}

	/** a faint pale smudge with two wide tails that point away from the light: slow, and nothing like an orb */
	private void drawComet(SpriteBatch sb, float w, float h, float alpha) {
		float k = cometAge/cometLife, a = alpha*Math.min(1f, Math.min(k, 1f - k)*6f), unit = w/360f;
		float x = cometX*w, y = cometY*h;
		float dx = -Math.signum(cometDx)*0.85f, dy = 0.53f;
		Fx.additiveOn(sb);
		Fx.tail(sb, false, x, y, dx, dy, 135f*unit, 20f*unit, 0.62f, 0.72f, 0.66f, 0.3f*a);
		Fx.tail(sb, false, x, y, dx*0.93f, dy + 0.14f, 105f*unit, 9f*unit, 0.45f, 0.6f, 0.85f, 0.36f*a);
		sb.setColor(0.7f, 0.85f, 0.78f, 0.36f*a);
		sb.draw(Fx.glow(), x - 11f*unit, y - 11f*unit, 22f*unit, 22f*unit);
		sb.setColor(0.9f, 1f, 0.95f, 0.8f*a);
		sb.draw(Fx.glow(), x - 2.6f*unit, y - 2.6f*unit, 5.2f*unit, 5.2f*unit);
		Fx.additiveOff(sb);
	}

	/** dev driver: put something in the sky right now. what = a world map's name, "ring", "system" (with a moon) or "comet" */
	public static void debugShow(String what, float r, float x, float y) {
		SkyBodies s = sky;
		if (s == null)
			return;
		if (what.equals("comet")) {
			s.comet();
			s.cometX = x;
			s.cometY = y;
			s.cometAge = s.cometLife*0.4f;
			return;
		}
		int k = what.equals("ring") ? GIANT : what.equals("system") ? OCEAN : java.util.Arrays.asList(MAPS).indexOf(what);
		place(s.big, k, r, x, r > 0.3f ? 0.2f : 0.28f);
		if (what.equals("ring")) {
			s.big.ring = 2.25f;
			s.big.flat = 0.26f;
			s.big.tilt = 20f;
		}
		s.big.moon = what.equals("system");
		s.big.moonAt = 5.4f;
		s.big.moonSpin = 0.07f;
		s.big.y = y;
	}
}
