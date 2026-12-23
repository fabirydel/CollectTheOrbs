package com.spaceship.handlers;

public interface ActionResolver {
	  
	public void loadInterstital();
	  
	public void showInterstital();
	
	public int getAdHeight();
	
	public boolean getSignedIn();
	public void logIn();
	public void submitScore(int score);
	public void unlockAchievement(String achievementId);
	public void getLeaderboard();
	public void getAchievements();
	
	public void loadAdBuddiz();
	public void giftizOnResume();
	public void giftizOnPause();
	public void giftizMission();
	
	public void giftizButtonClicked();
	public void giftizDelegate();
	public boolean isGifitzAvailable();
	
	public void share(String str);
	/** Link to the game's store page, added to the shared message. */
	public default String storeUrl(){
		return "https://play.google.com/store/apps/details?id=com.fabirydel.collecttheorbs";
	}
	
	public int updateButtonImage();

	/** Whether this build shows ads (and so offers to remove them). */
	public default boolean hasAds(){
		return true;
	}

	/** Whether the game offers an exit button (Apple does not want apps that close themselves). */
	public default boolean canExit(){
		return true;
	}

	/** Height at the top of the screen the menus must stay out of (the iPhone's Dynamic Island or notch). */
	public default int getTopInset(){
		return 0;
	}

	/** In-app purchase that removes the ads (Google Play Billing). */
	public boolean isAdsRemoved();
	public void buyRemoveAds();
	public void restorePurchases();
	
}