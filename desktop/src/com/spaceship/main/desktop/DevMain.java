package com.spaceship.main.desktop;

import com.badlogic.gdx.Gdx;
import com.spaceship.main.Main;

public class DevMain extends Main {
	/** dev driver: CTO_IOS=1 shows what the iPhone version shows (no ads or exit buttons, menus below the Dynamic Island) */
	private static final boolean IOS = System.getenv("CTO_IOS") != null;

	private final DevHarness harness;

	public DevMain(DevHarness harness) {
		super(0, 0);
		this.harness = harness;
		// the test driver has no ad/billing SDK: a do-nothing resolver so the Settings "Remove ads" rows show up
		Main.setActionResolver((com.spaceship.handlers.ActionResolver) java.lang.reflect.Proxy.newProxyInstance(
				getClass().getClassLoader(), new Class<?>[] { com.spaceship.handlers.ActionResolver.class },
				(proxy, method, args) -> method.getName().equals("hasAds") || method.getName().equals("canExit") ? (Object) !IOS
						: method.getName().equals("getTopInset") ? (Object) (IOS ? Math.round(0.068f*Gdx.graphics.getHeight()) : 0) : method.getReturnType() == boolean.class ? Boolean.FALSE : method.getReturnType() == int.class ? Integer.valueOf(0) : null));
	}

	@Override
	public void create() {
		if (System.getenv("CTO_SIZE") != null) {		// the size is in pixels: on a Retina screen the window must be half as big
			String[] size = System.getenv("CTO_SIZE").split("x");
			int w = Integer.parseInt(size[0]), h = Integer.parseInt(size[1]), pixels = Gdx.graphics.getBackBufferWidth();
			if (pixels > Gdx.graphics.getWidth())
				Gdx.graphics.setWindowedMode(w*Gdx.graphics.getWidth()/pixels, h*Gdx.graphics.getWidth()/pixels);
		}
		super.create();
		if (System.getenv("CTO_TUTORIAL") != null)
			Main.setTutorial(true);		// dev driver: play the guided first run in the next game
		harness.install();
		if (System.getenv("CTO_ITEMS") != null) {		// dev driver: e.g. CTO_ITEMS=0,4,9 starts every game holding those power-ups
			String[] parts = System.getenv("CTO_ITEMS").split(",");
			int[] items = new int[parts.length];
			for (int i = 0; i < parts.length; i++) items[i] = Integer.parseInt(parts[i].trim());
			com.spaceship.main.PlayScreen.debugItems = items;
		}
		if (System.getenv("CTO_SHOTS") != null)
			com.spaceship.handlers.Starfield.DEV_OFTEN = true;		// dev driver: constant shooting stars
		if (System.getenv("CTO_SIZE") != null)
			com.spaceship.handlers.Bloom.DEV_KEEP = true;		// dev driver: big sizes draw slowly, keep the glow all the same
		if (System.getenv("CTO_NO_BLOOM") != null)
			com.spaceship.handlers.Bloom.ENABLED = false;		// dev driver: compare with and without the glow pass
		com.spaceship.main.PlayScreen.debugHideControls = System.getenv("CTO_NO_CONTROLS") != null;		// dev driver: screenshots without the control overlay
		harness.speedHook = v -> { if (getPS() == null) return; if (v == -1) getPS().debugCharge(); else if (v == -2) getPS().debugKeepAlive(true); else if (v == -3) getPS().debugItem(); else getPS().debugSetTier(v); };
	}

	@Override
	public void render() {
		harness.beforeRender();
		super.render();
		harness.afterRender();
	}
}
