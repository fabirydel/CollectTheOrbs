package com.spaceship.main.ios;

import com.badlogic.gdx.Gdx;

import org.robovm.apple.foundation.NSArray;
import org.robovm.apple.foundation.NSError;
import org.robovm.apple.foundation.NSString;
import org.robovm.apple.gamekit.GKAchievement;
import org.robovm.apple.gamekit.GKGameCenterControllerDelegateAdapter;
import org.robovm.apple.gamekit.GKGameCenterViewController;
import org.robovm.apple.gamekit.GKGameCenterViewControllerState;
import org.robovm.apple.gamekit.GKLeaderboard;
import org.robovm.apple.gamekit.GKLocalPlayer;
import org.robovm.apple.uikit.UIAlertAction;
import org.robovm.apple.uikit.UIAlertActionStyle;
import org.robovm.apple.uikit.UIAlertController;
import org.robovm.apple.uikit.UIAlertControllerStyle;
import org.robovm.apple.uikit.UIViewController;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Scores and achievements in Apple's Game Center. The ids below must be created with these same names in App Store Connect. */
class GameCenter {

	private static final String LEADERBOARD = "high_score", PLATINUM = "platinum";

	/** The game code unlocks achievements by their old (2014) Play Games ids, as in AndroidLauncher. */
	private static final String[][] ACHIEVEMENTS = {
			{"CgkIrLf9wZgEEAIQCQ", "score_25"}, {"CgkIrLf9wZgEEAIQCg", "score_50"}, {"CgkIrLf9wZgEEAIQCw", "score_75"},
			{"CgkIrLf9wZgEEAIQDA", "score_100"}, {"CgkIrLf9wZgEEAIQDQ", "score_200"}, {"CgkIrLf9wZgEEAIQDg", "score_300"},
			{"CgkIrLf9wZgEEAIQAA", "ships_1"}, {"CgkIrLf9wZgEEAIQAQ", "ships_5"}, {"CgkIrLf9wZgEEAIQAg", "ships_10"},
			{"CgkIrLf9wZgEEAIQAw", "ships_25"}, {"CgkIrLf9wZgEEAIQBA", "ships_50"}, {"CgkIrLf9wZgEEAIQBQ", "ships_74"},
			{"CgkIrLf9wZgEEAIQBg", "galaxies_1"}, {"CgkIrLf9wZgEEAIQBw", "galaxies_5"}, {"CgkIrLf9wZgEEAIQCA", "galaxies_9"},
			{"CgkIrLf9wZgEEAIQEQ", "games_1"}, {"CgkIrLf9wZgEEAIQEg", "games_10"}, {"CgkIrLf9wZgEEAIQEw", "games_25"},
			{"CgkIrLf9wZgEEAIQFA", "games_50"}, {"CgkIrLf9wZgEEAIQFQ", "games_100"}, {"CgkIrLf9wZgEEAIQFg", "games_500"},
			{"CgkIrLf9wZgEEAIQFw", "upgrades_1"}, {"CgkIrLf9wZgEEAIQGA", "upgrades_5"}, {"CgkIrLf9wZgEEAIQGQ", "upgrades_10"},
			{"CgkIrLf9wZgEEAIQGg", "upgrades_18"},
	};

	private final Map<String, String> ids = new HashMap<>();
	/** Unlocked achievements (null until Game Center has sent them), so each one is reported and announced only once. */
	private Set<String> unlocked;
	private final Set<String> pending = new HashSet<>();
	private boolean loading;
	private UIViewController signInScreen;
	/** Game Center can say the player is authenticated and still report an error: its screen then opens invisible and blocks all touches. */
	private boolean signInOk;
	private final GKGameCenterControllerDelegateAdapter closer = new GKGameCenterControllerDelegateAdapter() {
		@Override
		public void didFinish(GKGameCenterViewController controller) {
			controller.dismissViewController(true, null);
		}
	};

	GameCenter() {
		for (String[] a : ACHIEVEMENTS)
			ids.put(a[0], a[1]);
	}

	/** Signs in silently if the phone has a Game Center account. The sign-in screen, if needed, waits until the player taps an icon. */
	void start() {
		GKLocalPlayer.getLocalPlayer().setAuthenticateHandler((screen, error) -> {
			signInScreen = screen;
			signInOk = error == null;
			if (isSignedIn())
				loadUnlocked();
			else if (error != null)
				Gdx.app.log("GameCenter", "not signed in: " + error.getLocalizedDescription());
		});
	}

	boolean isSignedIn() {
		return signInOk && GKLocalPlayer.getLocalPlayer().isAuthenticated();
	}

	private void loadUnlocked() {
		if (loading)
			return;
		loading = true;
		GKAchievement.loadAchievements((list, error) -> Gdx.app.postRunnable(() -> {
			loading = false;
			if (error != null) {
				logError("load achievements", error);
				return;
			}
			unlocked = new HashSet<>();
			if (list != null)
				for (GKAchievement a : list)
					if (a.isCompleted())
						unlocked.add(a.getIdentifier());
			for (String id : pending)
				report(id);
			pending.clear();
		}));
	}

	void submitScore(int score) {
		if (isSignedIn())
			GKLeaderboard.submitScore(score, 0, GKLocalPlayer.getLocalPlayer(),
					new NSArray<>(new NSString(LEADERBOARD)), error -> logError("score", error));
	}

	void unlock(String oldId) {
		String id = ids.get(oldId);
		if (id == null || !isSignedIn())
			return;
		if (unlocked == null) {
			pending.add(id);
			loadUnlocked();	// tries again if it failed before (no connection)
		} else
			report(id);
	}

	private void report(String id) {
		if (!unlocked.add(id))
			return;
		GKAchievement a = new GKAchievement(id);
		a.setPercentComplete(100);
		a.setShowsCompletionBanner(true);
		GKAchievement.reportAchievements(new NSArray<>(a), error -> logError(id, error));
		// Platinum: unlocked once every other achievement is unlocked
		if (!id.equals(PLATINUM) && unlocked.containsAll(ids.values()))
			report(PLATINUM);
	}

	private static void logError(String what, NSError error) {
		if (error != null)
			Gdx.app.error("GameCenter", what + ": " + error.getLocalizedDescription());
	}

	void show(UIViewController parent, boolean leaderboard) {
		if (isSignedIn()) {
			GKGameCenterViewController screen = new GKGameCenterViewController(
					leaderboard ? GKGameCenterViewControllerState.Leaderboards : GKGameCenterViewControllerState.Achievements);
			screen.setGameCenterDelegate(closer);
			parent.presentViewController(screen, true, null);
		} else if (signInScreen != null) {
			parent.presentViewController(signInScreen, true, null);
		} else {
			boolean es = "es".equals(Locale.getDefault().getLanguage());
			UIAlertController alert = new UIAlertController("Game Center", es ? "Game Center no est\u00e1 disponible. Comprueba en Ajustes que has iniciado sesi\u00f3n."
					: "Game Center is not available. Check in Settings that you are signed in.", UIAlertControllerStyle.Alert);
			alert.addAction(new UIAlertAction("OK", UIAlertActionStyle.Default, null));
			parent.presentViewController(alert, true, null);
		}
	}
}
