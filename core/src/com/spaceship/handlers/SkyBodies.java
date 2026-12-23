package com.spaceship.handlers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader.TextureParameter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.Texture.TextureWrap;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.IntArray;

/**
 * Planets, moons and, seldom, a black hole that drift by in the distance, lit like in a film: one hard light from the side,
 * black shadows, muted colours and a little grain. A shader wraps a map (its light and dark ground and its heights) around
 * a sphere, turns it and lights it. The bigger one is, the slower it goes by; the huge ones hang over a side of the screen.
 * They are kept dim, so that the orbs stay the brightest things.
 *
 * Drawn after the star layers, so no star shines through a planet. The menu and the play screen share one sky, so a planet
 * does not vanish when a run starts.
 */
public class SkyBodies {
	/** master switch */
	public static boolean ENABLED = true;
	/** for judging the looks on a phone: every kind comes by in turn, with short gaps. Off for a release. */
	private static final boolean TOUR = true;

	private static final int ROCK = 0, DUST = 1, ICE = 2, STORM = 3, GIANT = 4, HOLE = 5;
	/** maps drawn by tools/art/planets.py */
	private static final String[] MAPS = { "rock", "dust", "ice", "storm", "giant" };
	/** per kind: dark ground, light ground, air, how rough, how soft the edge of the night is */
	private static final float[][] LOOK = {
			{ 0.030f, 0.028f, 0.026f, 0.36f, 0.335f, 0.305f, 0f, 0f, 0f, 1.5f, 0.04f },
			{ 0.050f, 0.028f, 0.017f, 0.42f, 0.285f, 0.185f, 0.11f, 0.075f, 0.05f, 1.2f, 0.10f },
			{ 0.050f, 0.062f, 0.075f, 0.50f, 0.525f, 0.54f, 0.09f, 0.115f, 0.14f, 1.4f, 0.10f },
			{ 0.004f, 0.010f, 0.017f, 0.50f, 0.52f, 0.53f, 0.07f, 0.13f, 0.21f, 0.5f, 0.16f },
			{ 0.075f, 0.050f, 0.032f, 0.46f, 0.385f, 0.285f, 0.05f, 0.04f, 0.028f, 0.0f, 0.22f } };

	/** the colour of each galaxy (in the order of the Galaxies menu): a trace of it lies on the night side */
	private static final float[][] HAZE = {
			{ 0.05f, 0.06f, 0.10f }, { 0.20f, 0.11f, 0.02f }, { 0.17f, 0.03f, 0.11f }, { 0.16f, 0.04f, 0.02f }, { 0.02f, 0.14f, 0.15f },
			{ 0.12f, 0.03f, 0.25f }, { 0.03f, 0.12f, 0.24f }, { 0.14f, 0.07f, 0.20f }, { 0.04f, 0.07f, 0.22f }, { 0.04f, 0.15f, 0.12f } };

	private static final String VERT = "attribute vec4 a_position;\nattribute vec4 a_color;\nattribute vec2 a_texCoord0;\n"
			+ "uniform mat4 u_projTrans;\nvarying vec4 v_color;\nvarying vec2 v_uv;\n"
			+ "void main(){ v_color = a_color; v_color.a = v_color.a*(255.0/254.0); v_uv = a_texCoord0; gl_Position = u_projTrans*a_position; }";
	private static final String FRAG = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "varying vec4 v_color;\nvarying vec2 v_uv;\nuniform sampler2D u_texture;\nuniform sampler2D u_rings;\n"
			+ "uniform vec4 u_shape;\n"		// half size of the drawn square in planet radii, turn (0..1), cos and sin of the axis' tilt
			+ "uniform vec4 u_look;\n"		// width of a pixel in radii, roughness, softness of dusk, exposure
			+ "uniform vec3 u_ring;\n"		// inner and outer radius (0 = no ring), how flat it looks
			+ "uniform vec3 u_light;\nuniform vec3 u_lo;\nuniform vec3 u_hi;\nuniform vec3 u_air;\nuniform vec3 u_night;\nuniform float u_time;\n"
			+ "float band(float r){ float k = (r - u_ring.x)/(u_ring.y - u_ring.x); return k <= 0.0 || k >= 1.0 ? 0.0 : texture2D(u_rings, vec2(k, 0.5)).r; }\n"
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
			+ " vec2 e = vec2(1.0/2048.0, 1.0/1024.0);\n"
			+ " float t = texture2D(u_texture, uv).r;\n"
			// the slope of the ground, from the heights around this point
			+ " float gx = texture2D(u_texture, uv + vec2(e.x, 0.0)).g - texture2D(u_texture, uv - vec2(e.x, 0.0)).g;\n"
			+ " float gy = texture2D(u_texture, uv - vec2(0.0, e.y)).g - texture2D(u_texture, uv + vec2(0.0, e.y)).g;\n"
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
			// light that comes low through the air turns warm
			+ " vec3 dusk = mix(vec3(1.0), vec3(1.0, 0.62, 0.38), (1.0 - smoothstep(0.0, 0.35, flat0))*min(1.0, dot(u_air, vec3(3.0))));\n"
			+ " vec3 col = mix(u_lo, u_hi, t*t*(1.6 - 0.6*t))*shade*dusk;\n"
			+ " float rim = smoothstep(-0.30, 0.55, flat0);\n"
			+ " col += u_air*rim*(0.22 + 2.6*pow(1.0 - z, 4.0));\n"
			+ " col = col*u_look.w + u_night;\n"
			+ " float edge = clamp((1.0 - r)/u_look.x + 0.5, 0.0, 1.0);\n"
			// a thin shell of air that glows past the edge
			+ " float out0 = max(r - 1.0, 0.0);\n"
			+ " vec3 shell = u_air*(2.6*exp(-out0/0.007) + 0.16*exp(-out0/0.03))*smoothstep(-0.35, 0.6, dot(p/max(r, 0.001), u_light.xy)*0.9)*u_look.w;\n"
			+ " shell *= 1.0 - smoothstep(1.10, 1.17, r);\n"
			+ " float a = edge;\n vec3 pre = col*edge + shell*(1.0 - edge);\n"
			+ " if(u_ring.y > 0.0){\n"
			+ "  vec2 g = vec2(q.x, q.y/u_ring.z);\n"
			+ "  float d = band(length(g));\n"
			+ "  vec3 at = vec3(q.x, q.y, -g.y*cosT);\n"
			+ "  float back = dot(at, l);\n"
			+ "  float dark = back < 0.0 ? smoothstep(0.96, 1.02, length(at - l*back)) : 1.0;\n"
			+ "  vec3 rc = (vec3(0.42, 0.36, 0.285)*(0.25 + 0.75*d)*(0.16 + 0.6*abs(dot(l, up)))*dark)*u_look.w + u_night*0.6;\n"
			+ "  d *= 0.92;\n"
			+ "  if(q.y < 0.0){ pre = rc*d + pre*(1.0 - d); a = d + a*(1.0 - d); }\n"
			+ "  else { pre = pre + rc*d*(1.0 - a); a = a + d*(1.0 - a); }\n }\n"
			// film: a shoulder for the bright parts, then grain
			+ " vec3 film = pow(1.0 - exp(-pre*1.25), vec3(0.4545));\n"
			+ " float lum = dot(film, vec3(0.333));\n"
			+ " film += grain(gl_FragCoord.xy + u_time)*0.04*smoothstep(0.02, 0.25, lum);\n"
			+ " gl_FragColor = vec4(film*v_color.a, a*v_color.a);\n}";

	/** one thing in the sky; sizes and places in screen widths (r, x) and screen heights (y) */
	private static class Body {
		boolean on;
		int kind;
		float x, y, r, speed, drift, turn, spin, tilt, ring, flat, expo;
		/** where its light comes from: from behind (z below 0) leaves only a thin bright edge */
		float lx, ly, lz;
		boolean moon;
		float moonAt, moonSpin;

		float extent() { return kind == HOLE ? 1f : ring > 0f ? ring + 0.02f : 1.2f; }
		float half() { return r*Math.max(extent(), moon ? 2.2f : 0f)*Gdx.graphics.getWidth()/Gdx.graphics.getHeight(); }
	}

	private static SkyBodies sky;
	private static AssetManager owner;

	private final Texture[] maps = new Texture[MAPS.length];
	private final Texture rings, hole;
	private final ShaderProgram shader;
	private final Body big = new Body(), small = new Body();
	private final IntArray deck = new IntArray();
	private float nextBig = TOUR ? 2f : MathUtils.random(4f, 9f), nextSmall = MathUtils.random(12f, 25f);
	private boolean left = MathUtils.randomBoolean(), lastHuge;
	private float lean, film;
	private long lastFrame = -1;

	/** queue the maps (once, with the game's other pictures) */
	public static void load(AssetManager am) {
		TextureParameter p = new TextureParameter();
		p.genMipMaps = true;
		p.minFilter = TextureFilter.MipMapLinearLinear;
		p.magFilter = TextureFilter.Linear;
		p.wrapU = TextureWrap.Repeat;
		for (String m : MAPS)
			am.load("res/sky/" + m + ".jpg", Texture.class, p);
		TextureParameter h = new TextureParameter();
		h.genMipMaps = true;
		h.minFilter = TextureFilter.MipMapLinearLinear;
		h.magFilter = TextureFilter.Linear;
		am.load("res/sky/hole.png", Texture.class, h);
		TextureParameter r = new TextureParameter();
		r.minFilter = r.magFilter = TextureFilter.Linear;
		am.load("res/sky/ring.png", Texture.class, r);
	}

	private SkyBodies(AssetManager am) {
		for (int i = 0; i < MAPS.length; i++)
			maps[i] = am.get("res/sky/" + MAPS[i] + ".jpg", Texture.class);
		rings = am.get("res/sky/ring.png", Texture.class);
		hole = am.get("res/sky/hole.png", Texture.class);
		ShaderProgram s = new ShaderProgram(VERT, FRAG);
		if (!s.isCompiled()) {
			Gdx.app.error("SkyBodies", s.getLog());
			s.dispose();
			s = null;		// the sky simply stays as it was without them
		}
		shader = s;
	}

	/**
	 * Move and draw everything, over the galaxy picture and the star layers, inside the batch.
	 * @param scroll how fast the galaxy picture is moving down, in pixels per second
	 * @param alpha fades with the picture
	 * @param shipX where the ship is, -1 (left edge) to 1 (right edge): near things shift a little the other way
	 */
	public static void draw(SpriteBatch sb, AssetManager am, int galaxy, float scroll, float alpha, float shipX) {
		if (!ENABLED)
			return;
		// see Fx.init: after a restart in the same process the old textures and shader are dead
		if (sky == null || owner != am) {
			owner = am;
			sky = new SkyBodies(am);
		}
		if (sky.shader == null)
			return;
		long frame = Gdx.graphics.getFrameId();
		if (frame != sky.lastFrame) {		// two screens can overlap for a moment
			sky.lastFrame = frame;
			sky.update(Math.min(Gdx.graphics.getDeltaTime(), 0.1f), scroll, shipX);
		}
		if (alpha > 0.01f && (sky.big.on || sky.small.on))
			sky.render(sb, galaxy >= 0 && galaxy < HAZE.length ? galaxy : 0, alpha);
	}

	private void update(float dt, float scroll, float shipX) {
		film = (film + dt) % 10f;
		lean += (shipX - lean)*Math.min(1f, dt*3f);
		float rush = 0.8f + 1.3f*scroll/(scroll + 450f);		// a little faster as the run speeds up
		move(big, dt, rush);
		move(small, dt, rush);
		if (!big.on && (nextBig -= dt) <= 0f) {
			nextBig = TOUR ? 2f : MathUtils.random(6f, 16f);
			spawnBig();
		}
		if (!small.on && (nextSmall -= dt) <= 0f) {
			nextSmall = MathUtils.random(15f, 35f);
			boolean l = big.on ? big.lx > 0f : MathUtils.randomBoolean();
			place(small, MathUtils.random(ICE), MathUtils.random(0.02f, 0.05f), MathUtils.random(0.12f, 0.88f), l);
			small.expo *= 0.8f;
		}
	}

	private static void move(Body b, float dt, float rush) {
		if (!b.on)
			return;
		b.y -= b.speed*rush*dt;
		b.x += b.drift*dt;
		b.turn = (b.turn + b.spin*dt) % 1f;
		b.moonAt += b.moonSpin*dt;
		if (b.y < -b.half())
			b.on = false;
	}

	/** the next kind: a shuffled deck, so nothing comes twice in a row, with a black hole in every other deck */
	private int next() {
		if (deck.size == 0) {
			if (TOUR)
				deck.addAll(DUST, ICE, ROCK, GIANT, HOLE, STORM);		// taken from the end
			else {
				deck.addAll(ROCK, DUST, ICE, STORM, GIANT);
				deck.shuffle();
				if (MathUtils.randomBoolean())
					deck.insert(MathUtils.random(1, 4), HOLE);
			}
		}
		return deck.pop();
	}

	private void spawnBig() {
		int k = next();
		left = !left;
		boolean huge = TOUR ? k != GIANT : !lastHuge && MathUtils.randomBoolean(0.65f);		// never two huge ones in a row
		if (k == HOLE) {
			place(big, k, huge ? MathUtils.random(0.5f, 0.68f) : MathUtils.random(0.26f, 0.36f), MathUtils.random(0.3f, 0.7f), left);
			lastHuge = huge;
			return;
		}
		if (k == GIANT) {
			place(big, k, MathUtils.random(0.26f, 0.38f), left ? MathUtils.random(0.12f, 0.3f) : MathUtils.random(0.7f, 0.88f), left);
			big.ring = MathUtils.random(2.15f, 2.4f);
			big.flat = MathUtils.random(0.12f, 0.24f);
			big.tilt = MathUtils.random(12f, 24f)*(MathUtils.randomBoolean() ? 1f : -1f);
			big.moon = true;
		} else {
			// the huge ones hang over a side, so the middle, where the orbs matter most, stays clearer
			float x = huge ? MathUtils.random(-0.05f, 0.08f) : MathUtils.random(0.15f, 0.35f);
			place(big, k, huge ? MathUtils.random(0.48f, 0.7f) : MathUtils.random(0.12f, 0.22f), left ? x : 1f - x, left);
			big.moon = k != ROCK && MathUtils.randomBoolean(0.3f);
		}
		lastHuge = huge;
		big.moonAt = MathUtils.random(MathUtils.PI2);
		big.moonSpin = MathUtils.random(0.02f, 0.04f);
		big.y = 1f + big.half();
	}

	/** puts it above the screen; fromRight: lit from the right, so that the bright edge of one on the left is the one that shows */
	private static void place(Body b, int kind, float r, float x, boolean fromRight) {
		b.on = true;
		b.kind = kind;
		b.r = r;
		b.x = x;
		b.ring = b.flat = 0f;
		b.moon = false;
		// screen heights per second: about 15 s from top to bottom for the smallest, one to one and a half minutes for the huge ones
		b.speed = MathUtils.lerp(0.085f, 0.018f, MathUtils.clamp((float) Math.sqrt(r/0.5f), 0f, 1f));
		b.drift = MathUtils.random(-0.001f, 0.001f);
		b.turn = MathUtils.random();
		b.spin = MathUtils.random(0.002f, 0.004f);
		b.tilt = kind == HOLE ? MathUtils.random(-16f, 16f) : MathUtils.random(-28f, 28f);
		// mostly from behind, now and then from the side
		float z = kind != GIANT && MathUtils.randomBoolean(0.7f) ? MathUtils.random(-0.62f, -0.35f) : MathUtils.random(-0.08f, 0.08f), y = MathUtils.random(0.3f, 0.5f);
		float n = 1f/(float) Math.sqrt(0.64f + y*y + z*z);
		b.lx = (fromRight ? 0.8f : -0.8f)*n;
		b.ly = y*n;
		b.lz = z*n;
		b.expo = kind == HOLE ? 0.42f : z < -0.2f ? 0.42f : 0.27f;
		b.y = 1f + b.half();
	}

	private void render(SpriteBatch sb, int galaxy, float alpha) {
		float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
		int src = sb.getBlendSrcFunc(), dst = sb.getBlendDstFunc();
		sb.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);		// the colours already carry their own cover
		if (small.on)
			sphere(sb, small, small.x*w, small.y*h, small.r*w, small.kind, small.expo, false, galaxy, alpha);
		if (big.on) {
			float x = (big.x - lean*0.03f*big.r/0.5f)*w, y = big.y*h, r = big.r*w;
			if (big.kind == HOLE) {
				float e = big.expo*alpha;
				sb.setColor(e, e, e, alpha);
				sb.draw(hole, x - r, y - r, r, r, 2f*r, 2f*r, 1f, 1f, big.tilt, 0, 0, hole.getWidth(), hole.getHeight(), false, false);
			} else {
				float mx = MathUtils.cos(big.moonAt)*2.05f*r, my = MathUtils.sin(big.moonAt)*0.3f*r + mx*MathUtils.sinDeg(big.tilt), mr = Math.max(r*0.07f, 0.008f*w);
				boolean front = MathUtils.sin(big.moonAt) < 0f;
				if (big.moon && !front)
					sphere(sb, big, x + mx, y + my, mr, ROCK, big.expo, true, galaxy, alpha);
				sphere(sb, big, x, y, r, big.kind, big.expo, false, galaxy, alpha);
				if (big.moon && front)
					sphere(sb, big, x + mx, y + my, mr, ROCK, big.expo, true, galaxy, alpha);
			}
		}
		sb.setBlendFunction(src, dst);
		sb.setColor(1f, 1f, 1f, 1f);
	}

	private void sphere(SpriteBatch sb, Body b, float x, float y, float r, int kind, float expo, boolean moon, int galaxy, float alpha) {
		float ring = moon ? 0f : b.ring, ext = ring > 0f ? ring + 0.02f : 1.2f, s = r*ext;
		if (x + s < 0f || x - s > Gdx.graphics.getWidth() || y + s < 0f || y - s > Gdx.graphics.getHeight())
			return;
		float[] k = LOOK[kind], hz = HAZE[galaxy];
		sb.setShader(shader);
		rings.bind(1);
		Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
		shader.setUniformi("u_rings", 1);
		shader.setUniformf("u_shape", ext, b.turn, MathUtils.cosDeg(b.tilt), MathUtils.sinDeg(b.tilt));
		shader.setUniformf("u_look", 2f/r, k[9], k[10], expo);
		shader.setUniformf("u_ring", ring > 0f ? 1.24f : 0f, ring, ring > 0f ? b.flat : 0.3f);
		shader.setUniformf("u_light", b.lx, b.ly, b.lz);
		shader.setUniformf("u_lo", k[0], k[1], k[2]);
		shader.setUniformf("u_hi", k[3], k[4], k[5]);
		shader.setUniformf("u_air", k[6], k[7], k[8]);
		shader.setUniformf("u_night", hz[0]*hz[0]*0.22f, hz[1]*hz[1]*0.22f, hz[2]*hz[2]*0.22f);
		shader.setUniformf("u_time", (float) Math.floor(film*12f)*1.7f);		// the grain changes 12 times a second
		sb.setColor(1f, 1f, 1f, alpha);
		sb.draw(maps[kind], x - s, y - s, 2f*s, 2f*s);
		sb.setShader(null);
	}

	/** dev driver: bring up a kind ("rock", "dust", "ice", "storm", "giant" or "hole") right now, y screen heights up */
	public static void debugShow(String what, float y) {
		if (sky == null)
			return;
		int k = java.util.Arrays.asList(MAPS).indexOf(what);
		sky.deck.add(k < 0 ? HOLE : k);
		sky.spawnBig();
		sky.big.y = y;
	}
}
