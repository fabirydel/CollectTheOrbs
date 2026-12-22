package com.spaceship.main.ios;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration;
import com.badlogic.gdx.backends.iosrobovm.IOSAudio;
import com.badlogic.gdx.backends.iosrobovm.objectal.OALIOSAudio;
import com.badlogic.gdx.files.FileHandle;
import com.spaceship.handlers.ActionResolver;
import com.spaceship.handlers.Databases;
import com.spaceship.main.Main;

import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.UIActivityViewController;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIViewController;

import java.util.Collections;

/** iPhone launcher: Game Center and the share sheet. There are no ads yet, so nothing to buy either (see hasAds). */
public class IOSLauncher extends IOSApplication.Delegate implements ActionResolver {

	private final GameCenter gameCenter = new GameCenter();

	public static void main(String[] argv) {
		try (NSAutoreleasePool pool = new NSAutoreleasePool()) {
			UIApplication.main(argv, null, IOSLauncher.class);
		}
	}

	@Override
	protected IOSApplication createApplication() {
		Databases.setManager(new IOSDatabaseManager());
		IOSApplicationConfiguration config = new IOSApplicationConfiguration();
		config.orientationPortrait = true;
		config.orientationLandscape = false;
		config.useAccelerometer = false;
		config.useCompass = false;
		// without it every vibration is the same long buzz, whatever its length
		config.useHaptics = true;
		// OpenGL ES 2 on iOS draws mipmapped textures black unless their sides are powers of two (most of the art is not)
		config.useGL30 = true;
		Main game = new Main(this) {
			@Override
			public void create() {
				super.create();
				gameCenter.start();
			}
		};
		return new IOSApplication(game, config) {
			@Override
			protected IOSAudio createAudio(IOSApplicationConfiguration config) {
				return new ConvertedAudio(config);
			}
		};
	}

	/** iOS cannot be relied on to play .ogg: tools/ios/audio.sh makes a .wav of each sound and an .m4a of the music. */
	private static class ConvertedAudio extends OALIOSAudio {
		ConvertedAudio(IOSApplicationConfiguration config) {
			super(config);
		}

		private static FileHandle converted(FileHandle file, String extension) {
			return file.extension().equals("ogg") ? file.sibling(file.nameWithoutExtension() + extension) : file;
		}

		@Override
		public Sound newSound(FileHandle file) {
			return super.newSound(converted(file, ".wav"));
		}

		@Override
		public Music newMusic(FileHandle file) {
			return super.newMusic(converted(file, ".m4a"));
		}
	}

	private static UIViewController screen() {
		return ((IOSApplication) Gdx.app).getUIViewController();
	}

	@Override public boolean getSignedIn() { return gameCenter.isSignedIn(); }
	@Override public void logIn() { gameCenter.show(screen(), false); }
	@Override public void submitScore(int score) { gameCenter.submitScore(score); }
	@Override public void unlockAchievement(String achievementId) { gameCenter.unlock(achievementId); }
	@Override public void getLeaderboard() { gameCenter.show(screen(), true); }
	@Override public void getAchievements() { gameCenter.show(screen(), false); }

	@Override
	public void share(String str) {
		screen().presentViewController(new UIActivityViewController(Collections.singletonList(str.trim()), null), true, null);
	}

	/** No link until the game has its App Store page (App Review rejects links to other stores). */
	@Override public String storeUrl() { return ""; }

	@Override public boolean canExit() { return false; }
	@Override public int getTopInset() { return Gdx.graphics.getSafeInsetTop(); }

	@Override public boolean hasAds() { return false; }
	@Override public void loadInterstital() {}
	@Override public void showInterstital() {}
	@Override public int getAdHeight() { return 0; }
	@Override public boolean isAdsRemoved() { return true; }
	@Override public void buyRemoveAds() {}
	@Override public void restorePurchases() {}

	@Override public void loadAdBuddiz() {}
	@Override public void giftizOnResume() {}
	@Override public void giftizOnPause() {}
	@Override public void giftizMission() {}
	@Override public void giftizButtonClicked() {}
	@Override public void giftizDelegate() {}
	@Override public boolean isGifitzAvailable() { return false; }
	@Override public int updateButtonImage() { return 0; }
}
