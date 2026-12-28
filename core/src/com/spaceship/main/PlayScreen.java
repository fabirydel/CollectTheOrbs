package com.spaceship.main;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.moveTo;

import java.util.ArrayList;
import java.util.Iterator;

import aurelienribon.tweenengine.BaseTween;
import aurelienribon.tweenengine.Timeline;
import aurelienribon.tweenengine.Tween;
import aurelienribon.tweenengine.TweenCallback;
import aurelienribon.tweenengine.TweenEquations;
import aurelienribon.tweenengine.TweenManager;
import aurelienribon.tweenengine.equations.Sine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Circle;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.sql.DatabaseCursor;
import com.badlogic.gdx.sql.SQLiteGdxException;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.gdx.utils.Timer;
import com.badlogic.gdx.utils.Timer.Task;
import com.spaceship.handlers.Fx;
import com.spaceship.handlers.BitmapFontAccessor;
import com.spaceship.handlers.CircleAccessor;
import com.spaceship.handlers.SpriteAccessor;
import com.spaceship.objects.Ball;
import com.spaceship.objects.Spaceship;

public class PlayScreen implements Screen {

	final Main game;
	private OrthographicCamera camera;
	private TweenManager tweenManager;
	private static int state;
	public static int galaxySelected;

	public final int PLAY = 0;
	public static final int PAUSE = 1;
	public static final int DEAD = 2;
	public static final int DEADLEAVING = 3;
	public static final int PAUSELEAVING = 4;
	public static final int HELP = 5;

	public ArrayList<Ball> random;

	private TextureRegion[] lifeTextures;
	private TextureRegion[] objectsTextures;

	private Sprite[] lifeSprites;
	private Sprite lifeBarSprite;
	private com.spaceship.handlers.EnergyBar energyBar;
	public static Sprite arrowLeft;
	public static Sprite arrowRight;
	private Sprite bHome;
	private Sprite bRetry;
	private Sprite bExit;
	private Sprite bHome2;
	private Sprite bRetry2;
	private Sprite bExit2;
	private Sprite bPlay;
	private Sprite bPause;
	private Sprite bPauseCant;
	private Sprite bSoundOn;
	private Sprite bSoundOff;
	private Sprite bVibrationOn;
	private Sprite bVibrationOff;
	private Sprite bControlsOn;
	private Sprite bControlsOff;
	private Sprite bHelp;
	private Sprite bNo;
	private Sprite bYes;
	private Sprite bQuestionEN;
	private Sprite bQuestionES;
	private Sprite bShare;
	private Sprite[] redParticles;
	private Sprite[] blueParticles;
	private Sprite[] lifeParticles;
	private Sprite[] objectsParticles;
	private Sprite blueCounter;
	private Sprite redCounter;
	private Sprite[] blueWrong;
	private Sprite[] redWrong;
	private Texture objects;
	private Sprite ring1;
	private Sprite ring2;
	private Sprite ring3;
	private Sprite[] objectsSprites1;
	private Sprite[] objectsSprites2;
	private Sprite[] objectsSprites3;
	public static Sprite padVerticalLeft;
	public static Sprite padVerticalRight;
	public static Sprite padHorizontalUp;
	public static Sprite padHorizontalDown;
	public static Sprite padVerticalLeftEsp;
	public static Sprite padVerticalRightEsp;
	public static Sprite padHorizontalUpEsp;
	public static Sprite padHorizontalDownEsp;
	public Sprite cover;

	private final com.spaceship.handlers.Starfield starfield = new com.spaceship.handlers.Starfield();
	public static Sprite bgs1;
	public static Sprite bgs2;

	public Sound absorb;
	public Sound error;
	public Sound life;
	public Sound dead;
	public Sound buttonLarge;
	public Sound addScore;
	public Sound shield;
	public Sound object;
	public Sound objectCount;
	public Sound slowDown;
	public Sound chargeSound;
	public Sound boostSound;
	public Sound slowDownReverse;
	public Sound sword;
	public Sound swordReverse;
	public Sound swap;
	public Sound swapReverse;
	public Sound mult;
	public Sound multReverse;

	private Spaceship ship;
	private Array<Ball> dBalls;
	private Ball[] balls;
	private DatabaseCursor cursor;

	private float scorePulse;
	public BitmapFont bluesFont;
	public BitmapFont redsFont;
	public BitmapFont lifesFont;
	public BitmapFont bluesFont2;
	public BitmapFont redsFont2;
	public BitmapFont greysFont;
	public BitmapFont greysFont2;
	public BitmapFont redsFont3;
	public BitmapFont bluesFont3;

	public int velocityBg;
	public int velocityBall;
	/** Below 1 on screens shorter than 20:9 (1600 design units tall): orbs fall slower there, so they take as long to reach the ship as on a tall phone. */
	private final float speedScale = Math.min(1f, Gdx.graphics.getHeight()/Math.min(Gdx.graphics.getWidth()/720f, Gdx.graphics.getHeight()/1280f)/1600f);
	private final com.spaceship.handlers.SpeedDirector director = new com.spaceship.handlers.SpeedDirector();
	private final com.spaceship.handlers.SpeedUpFx speedFx = new com.spaceship.handlers.SpeedUpFx();
	private boolean chargeSoundStarted;
	public int blues;
	public int reds;
	public int lifes;
	public int finalScore;
	public int bestScore;
	public int ballToAdd;
	public int xx;
	public int yy;
	public int d;
	public int blueP;
	public int redP;
	public int lifeP;
	public int objectsP;
	public int redW;
	public int blueW;
	public int adHeight;
	public int ballSpawnSpeed;

	// guided first run (see TutorialFlow): non-null while it is playing
	private TutorialFlow tutorial;

	public int bluesValue;
	public int redsValue;
	public int auxObj;
	public int life1x;
	private static final int POPUPS = 8;
	private final float[] popX = new float[POPUPS], popY = new float[POPUPS], popA = new float[POPUPS];
	private final int[] popValue = new int[POPUPS];
	private final boolean[] popBlue = new boolean[POPUPS];
	private int popNext;
	public int life1y;
	public int deathAngle;
	public int deathAngle2;
	public float redFont3Height;
	public float blueFont3Height;

	public int games;
	public int totalPoints;
	public int avgPoints;
	public int totalOrbs;
	public int totalBlues;
	public int totalReds;
	public int totalLifes;
	public int totalObjects;
	public int timePlaying;
	public int lifesCounter;
	public int objCounter;
	public int[] obj;

	public int barWidth;
	public int object1;
	public int object2;
	public int object3;

	public float currentBgY;

	public long lastVelocityIncrease;
	public long lastBallTime;
	public long timeBetweenBalls;
	public long lastTimeBg;
	public long blueTimer;
	public long redTimer;
	public long meterTimer;
	public long lastMeterTimer;
	public long objectClock;
	public long time;

	public boolean first, firstBall, firstBallHelper, firstDeath, firstMMS, updatedDB;
	public boolean tweenEnd, clicked, canTouch, upBoth, upRed, upBlue, changeBothScore, changeRedScore, changeBlueScore, canTweenRedScore, canTweenBlueScore;
	public boolean redToBlue, blueToRed, blueX2, redX2, slow, blueShield, redShield, blueX3, redX3, goldShield;
	public boolean canIncreaseSpeed, drawLife, objectClockEnable, canPlayRetreat;

	private Stage stageHelp;
	private Table containerHelp;
	private Table imgsHelp;
	private ScrollPane scrollHelp;
	private Label itemsLabel;
	private Label orbsLabel;
	private Label padsTitleLabel;
	private Label tutoLabel;
	private Image padsControlsEN;
	private Image padsControlsES;
	private Image orbsEN;
	private Image itemsEN;
	private Image instEN;
	private Image instES;
	private Image orbsES;
	private Image itemsES;
	private Sprite bBack;
	
//	private ParticleEffect effect;
	
	float ratioMotoG = 0.5625f;
	float ratioV = (float) Gdx.graphics.getWidth()/Gdx.graphics.getHeight();
	float x = Math.min(Gdx.graphics.getWidth()/720f, Gdx.graphics.getHeight()/1280f);
	float y = Math.min(Gdx.graphics.getWidth()/720f, Gdx.graphics.getHeight()/1280f);

	public PlayScreen(final Main gam){
		this.game = gam;

		adHeight = game.getMMS().adHeight;

		// tween stuff
		tweenManager = new TweenManager();
		Tween.setCombinedAttributesLimit(4);
		Tween.registerAccessor(Sprite.class, new SpriteAccessor());
		Tween.registerAccessor(Circle.class, new CircleAccessor());
		Tween.registerAccessor(BitmapFont.class, new BitmapFontAccessor());

		firstMMS = true;

		// create and set the camera
		camera = new OrthographicCamera();
		camera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		
//		effect = new ParticleEffect();
//		effect.load(Gdx.files.internal("res/ptest.p"), Gdx.files.internal("res"));
//		effect.setPosition(Gdx.graphics.getWidth()/2, Gdx.graphics.getHeight()/2);
//		effect.getEmitters().get(0).getSprite().setSize(20, 45);
//		effect.start();
		
		//load sounds
		absorb = game.assetManager.get("audio/absorb.ogg", Sound.class);
		error = game.assetManager.get("audio/loseLife.ogg", Sound.class);
		life = game.assetManager.get("audio/life.ogg", Sound.class);
		dead = game.assetManager.get("audio/dead.ogg", Sound.class);
		buttonLarge = game.assetManager.get("audio/buttonLarge.ogg", Sound.class);
		addScore = game.assetManager.get("audio/bought.ogg", Sound.class);
		shield = game.assetManager.get("audio/shield.ogg", Sound.class);
		object = game.assetManager.get("audio/object.ogg", Sound.class);
		objectCount = game.assetManager.get("audio/objectCount.ogg", Sound.class);
		slowDown = game.assetManager.get("audio/slow.ogg", Sound.class);
		chargeSound = game.assetManager.get("audio/charge.ogg", Sound.class);
		boostSound = game.assetManager.get("audio/boost.ogg", Sound.class);
		slowDownReverse = game.assetManager.get("audio/slowReverse.ogg", Sound.class);
		sword = game.assetManager.get("audio/sword.ogg", Sound.class);
		swordReverse = game.assetManager.get("audio/swordReverse.ogg", Sound.class);
		swap = game.assetManager.get("audio/swap.ogg", Sound.class);
		swapReverse = game.assetManager.get("audio/swapReverse.ogg", Sound.class);
		mult = game.assetManager.get("audio/mult.ogg", Sound.class);
		multReverse = game.assetManager.get("audio/multReverse.ogg", Sound.class);
		//load fonts
		bluesFont = game.assetManager.get("fonts/prototype128blueWhite.fnt", BitmapFont.class);
		redsFont = game.assetManager.get("fonts/prototype128redBlack.fnt", BitmapFont.class);
		lifesFont = game.assetManager.get("fonts/prototype64yellowOrange.fnt", BitmapFont.class);
		bluesFont2 = game.assetManager.get("fonts/prototype64blueWhite2.fnt", BitmapFont.class);
		redsFont2 = game.assetManager.get("fonts/prototype64redBlack2.fnt", BitmapFont.class);
		greysFont = game.assetManager.get("fonts/prototype96grey.fnt", BitmapFont.class);
		greysFont2 = game.assetManager.get("fonts/prototype96grey2.fnt", BitmapFont.class);
		redsFont3 = game.assetManager.get("fonts/prototype64redBlack.fnt", BitmapFont.class);
		bluesFont3 = game.assetManager.get("fonts/prototype64blueWhite.fnt", BitmapFont.class);
		//load buttons
		bHome = new Sprite(game.assetManager.get("res/gui/bHome.png", Texture.class));
		bRetry = new Sprite(game.assetManager.get("res/gui/bRetry.png", Texture.class));
		bShare = new Sprite(game.assetManager.get("res/gui/bShare.png", Texture.class));
		bExit = new Sprite(game.assetManager.get("res/gui/bExit.png", Texture.class));
		bHome2 = new Sprite(game.assetManager.get("res/gui/bHome.png", Texture.class));
		bRetry2 = new Sprite(game.assetManager.get("res/gui/bRetry.png", Texture.class));
		bExit2 = new Sprite(game.assetManager.get("res/gui/bExit.png", Texture.class));
		bPlay = new Sprite(game.assetManager.get("res/gui/bPlay.png", Texture.class));
		bPause = new Sprite(game.assetManager.get("res/gui/bPause.png", Texture.class));
		bPauseCant = new Sprite(game.assetManager.get("res/gui/bPauseCant.png", Texture.class));
		bSoundOn = new Sprite(game.assetManager.get("res/gui/bSoundOn.png", Texture.class));
		bSoundOff = new Sprite(game.assetManager.get("res/gui/bSoundOff.png", Texture.class));
		bVibrationOn = new Sprite(game.assetManager.get("res/gui/bVibrationOn.png", Texture.class));
		bVibrationOff = new Sprite(game.assetManager.get("res/gui/bVibrationOff.png", Texture.class));
		bControlsOn = new Sprite(game.assetManager.get("res/gui/bControlsOn.png", Texture.class));
		bControlsOff = new Sprite(game.assetManager.get("res/gui/bControlsOff.png", Texture.class));
		bHelp = new Sprite(game.assetManager.get("res/gui/bTutorial.png", Texture.class));
		bNo = new Sprite(game.assetManager.get("res/gui/bNo.png", Texture.class));
		bYes = new Sprite(game.assetManager.get("res/gui/bYes.png", Texture.class));
		bQuestionEN = new Sprite(game.assetManager.get("res/gui/bQuestionEN.png", Texture.class));
		bQuestionES = new Sprite(game.assetManager.get("res/gui/bQuestionES.png", Texture.class));

		padVerticalLeft = new Sprite(game.assetManager.get("res/hud/padsLeft.png", Texture.class));
		padVerticalRight = new Sprite(game.assetManager.get("res/hud/padsRight.png", Texture.class));
		padHorizontalUp = new Sprite(game.assetManager.get("res/hud/padsItem.png", Texture.class));
		// on short screens (16:9) without a banner the ship and the energy bar cover the label, so there it goes below the bar
		boolean lowShieldLabel = adHeight == 0 && Gdx.graphics.getHeight() < 1.9f*Gdx.graphics.getWidth();
		padHorizontalDown = new Sprite(game.assetManager.get(lowShieldLabel ? "res/hud/padsShieldLow.png" : "res/hud/padsShield.png", Texture.class));
		padVerticalLeftEsp = new Sprite(game.assetManager.get("res/hud/padsIzq.png", Texture.class));
		padVerticalRightEsp = new Sprite(game.assetManager.get("res/hud/padsDer.png", Texture.class));
		padHorizontalUpEsp = new Sprite(game.assetManager.get("res/hud/padsItemEsp.png", Texture.class));
		padHorizontalDownEsp = new Sprite(game.assetManager.get(lowShieldLabel ? "res/hud/padsShieldLowEsp.png" : "res/hud/padsShieldEsp.png", Texture.class));

		cover = new Sprite(game.assetManager.get("res/hud/padVertical.png", Texture.class));

		//load help menu
		padsControlsEN = new Image (new Sprite(game.assetManager.get("res/objects/padsControls.png", Texture.class)));
		padsControlsEN.setSize(fx(padsControlsEN.getWidth()), fy(padsControlsEN.getHeight()));
		padsControlsES = new Image (new Sprite(game.assetManager.get("res/objects/padsControlsEsp.png", Texture.class)));
		padsControlsES.setSize(fx(padsControlsES.getWidth()), fy(padsControlsES.getHeight()));
		orbsEN = new Image (new Sprite(game.assetManager.get("res/objects/orbs.png", Texture.class)));
		orbsEN.setSize(fx(orbsEN.getWidth()), fy(orbsEN.getHeight()));
		orbsES = new Image (new Sprite(game.assetManager.get("res/objects/orbsEsp.png", Texture.class)));
		orbsES.setSize(fx(orbsES.getWidth()), fy(orbsES.getHeight()));
		itemsEN = new Image (new Sprite(game.assetManager.get("res/objects/items.png", Texture.class)));
		itemsEN.setSize(fx(itemsEN.getWidth()), fy(itemsEN.getHeight()));
		itemsES = new Image (new Sprite(game.assetManager.get("res/objects/itemsEsp.png", Texture.class)));
		itemsES.setSize(fx(itemsES.getWidth()), fy(itemsES.getHeight()));
		instEN = new Image (new Sprite(game.assetManager.get("res/objects/inst.png", Texture.class)));
		instEN.setSize(fx(instEN.getWidth()), fy(instEN.getHeight()));
		instES = new Image (new Sprite(game.assetManager.get("res/objects/instEsp.png", Texture.class)));
		instES.setSize(fx(instES.getWidth()), fy(instES.getHeight()));
		bBack = new Sprite(game.assetManager.get("res/gui/bBack.png", Texture.class));
		bBack.setSize((fx(bBack.getWidth()) + fy(bBack.getHeight()))/2, (fy(bBack.getWidth()) + fy(bBack.getHeight()))/2);
		
		//load objects
		ring1 = new Sprite(game.assetManager.get("res/objects/ring.png", Texture.class));
		ring2 = new Sprite(game.assetManager.get("res/objects/ring.png", Texture.class));
		ring3 = new Sprite(game.assetManager.get("res/objects/ring.png", Texture.class));
		objects = game.assetManager.get("res/objects/objects.png", Texture.class);
		objectsTextures = TextureRegion.split(objects, 160, 160)[0];
		objectsSprites1 = new Sprite[objectsTextures.length];
		objectsSprites2 = new Sprite[objectsTextures.length];
		objectsSprites3 = new Sprite[objectsTextures.length];
		for(int i = 0; i < objectsTextures.length; i++){
			objectsSprites1[i] = new Sprite(objectsTextures[i]);
			objectsSprites2[i] = new Sprite(objectsTextures[i]);
			objectsSprites3[i] = new Sprite(objectsTextures[i]);
		}

		//load counters
		blueCounter = new Sprite(game.assetManager.get("res/shapes/blueCounter.png", Texture.class));
		redCounter = new Sprite(game.assetManager.get("res/shapes/redCounter.png", Texture.class));

		//load arrows
		arrowLeft = new Sprite(game.assetManager.get("res/hud/arrowLeft.png", Texture.class));
		arrowRight = new Sprite(game.assetManager.get("res/hud/arrowRight.png", Texture.class));

		//load particles and wrongs
		redWrong = new Sprite[5];
		blueWrong = new Sprite[5];
		for(int h = 0; h < 5; h++){
			redWrong[h] = new Sprite(game.assetManager.get("res/shapes/redWrong.png", Texture.class));
			redWrong[h].setSize(20, 20);
			redWrong[h].setScale(fxy(20)/20, fxy(20)/20);
			blueWrong[h] = new Sprite(game.assetManager.get("res/shapes/blueWrong.png", Texture.class));
			blueWrong[h].setSize(20, 20);
			blueWrong[h].setScale(fxy(20)/20, fxy(20)/20);
		}
		Fx.init(game.assetManager);
		redParticles = new Sprite[20];
		blueParticles = new Sprite[20];
		lifeParticles = new Sprite[20];
		objectsParticles = new Sprite[20];
		for(int h = 0; h < 20; h++){
			redParticles[h] = new Sprite(Fx.spark(Fx.SPARK_RED));
			redParticles[h].setSize(fxy(16), fxy(16));
			blueParticles[h] = new Sprite(Fx.spark(Fx.SPARK_BLUE));
			blueParticles[h].setSize(fxy(16), fxy(16));
			lifeParticles[h] = new Sprite(Fx.spark(Fx.SPARK_GOLD));
			lifeParticles[h].setSize(fxy(16), fxy(16));
			objectsParticles[h] = new Sprite(Fx.spark(Fx.SPARK_PURPLE));
			objectsParticles[h].setSize(fxy(16), fxy(16));
		}

		//set positions and scales for buttons, objects and arrows
		arrowLeft.setSize(fx(arrowLeft.getWidth()), fy(arrowLeft.getHeight()));
		arrowRight.setSize(fx(arrowRight.getWidth()), fy(arrowRight.getHeight()));
		bHome2.setSize(fx(bHome2.getWidth()), fy(bHome2.getHeight()));
		bRetry2.setSize(fx(bRetry2.getWidth()), fy(bRetry2.getHeight()));
		bExit2.setSize(fx(bExit2.getWidth()), fy(bExit2.getHeight()));
		bHome.setSize(fx(bHome.getWidth()), fy(bHome.getHeight()));
		bRetry.setSize(fx(bRetry.getWidth()), fy(bRetry.getHeight()));
		bShare.setSize(fx(bShare.getWidth()), fy(bShare.getHeight()));
		bExit.setSize(fx(bExit.getWidth()), fy(bExit.getHeight()));
		bPause.setSize((fx(bPause.getWidth()) + fy(bPause.getHeight()))/2, (fx(bPause.getWidth()) + fy(bPause.getHeight()))/2);
		bPauseCant.setSize((fx(bPauseCant.getWidth()) + fy(bPauseCant.getHeight()))/2, (fx(bPauseCant.getWidth()) + fy(bPauseCant.getHeight()))/2);
		bPlay.setSize((fx(bPlay.getWidth()) + fy(bPlay.getHeight()))/2, (fx(bPlay.getWidth()) + fy(bPlay.getHeight()))/2);
		bVibrationOn.setSize((fx(bVibrationOn.getWidth()) + fy(bVibrationOn.getHeight()))/2, (fx(bVibrationOn.getWidth()) + fy(bVibrationOn.getHeight()))/2);
		bVibrationOff.setSize((fx(bVibrationOff.getWidth()) + fy(bVibrationOff.getHeight()))/2, (fx(bVibrationOff.getWidth()) + fy(bVibrationOff.getHeight()))/2);
		bControlsOn.setSize((fx(bControlsOn.getWidth()) + fy(bControlsOn.getHeight()))/2, (fx(bControlsOn.getWidth()) + fy(bControlsOn.getHeight()))/2);
		bControlsOff.setSize((fx(bControlsOff.getWidth()) + fy(bControlsOff.getHeight()))/2, (fx(bControlsOff.getWidth()) + fy(bControlsOff.getHeight()))/2);
		bSoundOn.setSize((fx(bSoundOn.getWidth()) + fy(bSoundOn.getHeight()))/2, (fx(bSoundOn.getWidth()) + fy(bSoundOn.getHeight()))/2);
		bSoundOff.setSize((fx(bSoundOff.getWidth()) + fy(bSoundOff.getHeight()))/2, (fx(bSoundOff.getWidth()) + fy(bSoundOff.getHeight()))/2);
		bHelp.setSize((fx(bHelp.getWidth()) + fy(bHelp.getHeight()))/2, (fx(bHelp.getWidth()) + fy(bHelp.getHeight()))/2);
		bYes.setSize((fx(bYes.getWidth()) + fy(bYes.getHeight()))/2, (fx(bYes.getWidth()) + fy(bYes.getHeight()))/2);
		bNo.setSize((fx(bNo.getWidth()) + fy(bNo.getHeight()))/2, (fx(bNo.getWidth()) + fy(bNo.getHeight()))/2);
		bQuestionEN.setSize(fx(bQuestionEN.getWidth()), fy(bQuestionEN.getHeight()));
		bQuestionES.setSize(fx(bQuestionES.getWidth()), fy(bQuestionES.getHeight()));
		padVerticalLeft.setSize(fx(padVerticalLeft.getWidth()), fy(padVerticalLeft.getHeight()) - adHeight/4);
		padVerticalRight.setSize(fx(padVerticalRight.getWidth()), fy(padVerticalRight.getHeight()) - adHeight/4);
		padHorizontalUp.setSize(fx(padHorizontalUp.getWidth()), fy(padHorizontalUp.getHeight()) - adHeight/8);
		padHorizontalDown.setSize(fx(padHorizontalDown.getWidth()), fy(padHorizontalDown.getHeight()) - adHeight/8);
		padVerticalLeftEsp.setSize(fx(padVerticalLeftEsp.getWidth()), fy(padVerticalLeftEsp.getHeight()) - adHeight/4);
		padVerticalRightEsp.setSize(fx(padVerticalRightEsp.getWidth()), fy(padVerticalRightEsp.getHeight()) - adHeight/4);
		padHorizontalUpEsp.setSize(fx(padHorizontalUpEsp.getWidth()), fy(padHorizontalUpEsp.getHeight()) - adHeight/8);
		padHorizontalDownEsp.setSize(fx(padHorizontalDownEsp.getWidth()), fy(padHorizontalDownEsp.getHeight()) - adHeight/8);
		ring1.setSize((fx(ring1.getWidth()) + fy(ring1.getHeight()))/2, (fx(ring1.getWidth()) + fy(ring1.getHeight()))/2);
		ring2.setSize((fx(0.75f*ring2.getWidth()) + fy(0.75f*ring2.getHeight()))/2, (fx(0.75f*ring2.getWidth()) + fy(0.75f*ring2.getHeight()))/2);
		ring3.setSize((fx(0.75f*ring3.getWidth()) + fy(0.75f*ring3.getHeight()))/2, (fx(0.75f*ring3.getWidth()) + fy(0.75f*ring3.getHeight()))/2);
		ring1.setPosition(ring1.getHeight()/3, Gdx.graphics.getHeight() - 4*ring1.getHeight()/3);
		// the ring art has a 10% transparent margin on each side: keep the same small gap between the visible rings
		float slotGap = 0.12f*ring1.getWidth();
		ring2.setPosition(ring1.getX() + 0.9f*ring1.getWidth() + slotGap - 0.1f*ring2.getWidth(), ring1.getY());
		ring3.setPosition(ring2.getX() + 0.9f*ring2.getWidth() + slotGap - 0.1f*ring3.getWidth(), ring1.getY());
		for(int i = 0; i < objectsSprites1.length; i++){
			objectsSprites1[i].setSize((fx(objectsSprites1[i].getWidth()) + fy(objectsSprites1[i].getHeight()))/2, (fx(objectsSprites1[i].getWidth()) + fy(objectsSprites1[i].getHeight()))/2);
			objectsSprites2[i].setSize((fx(0.75f*objectsSprites2[i].getWidth()) + fy(0.75f*objectsSprites2[i].getHeight()))/2, (fx(0.75f*objectsSprites2[i].getWidth()) + fy(0.75f*objectsSprites2[i].getHeight()))/2);
			objectsSprites3[i].setSize((fx(0.75f*objectsSprites3[i].getWidth()) + fy(0.75f*objectsSprites3[i].getHeight()))/2, (fx(0.75f*objectsSprites3[i].getWidth()) + fy(0.75f*objectsSprites3[i].getHeight()))/2);
			objectsSprites1[i].setPosition(ring1.getX(), ring1.getY());	
			objectsSprites2[i].setPosition(ring2.getX(), ring2.getY());	
			objectsSprites3[i].setPosition(ring3.getX(), ring3.getY());	
		}
		arrowLeft.setColor(1f, 1f, 1f, 0.3f);
		arrowRight.setColor(1f, 1f, 1f, 0.3f);
		blueCounter.setSize((fx(blueCounter.getWidth()) + fy(blueCounter.getHeight()))/2, (fx(blueCounter.getWidth()) + fy(blueCounter.getHeight()))/2);
		redCounter.setSize((fx(redCounter.getWidth()) + fy(redCounter.getHeight()))/2, (fx(redCounter.getWidth()) + fy(redCounter.getHeight()))/2);
		bluesFont2.getData().setScale(x, y);
		redsFont2.getData().setScale(x, y);
		bluesFont2.setColor(1f, 1f, 1f, 0.8f);
		redsFont2.setColor(1f, 1f, 1f, 0.8f);

		//set controls
		padVerticalLeft.setColor(1f, 1f, 1f, 0.225f);
		padVerticalRight.setColor(1f, 1f, 1f, 0.225f);
		padHorizontalUp.setColor(1f, 1f, 1f, 0.225f);
		padHorizontalDown.setColor(1f, 1f, 1f, 0.225f);
		padVerticalLeftEsp.setColor(1f, 1f, 1f, 0.225f);
		padVerticalRightEsp.setColor(1f, 1f, 1f, 0.225f);
		padHorizontalUpEsp.setColor(1f, 1f, 1f, 0.225f);
		padHorizontalDownEsp.setColor(1f, 1f, 1f, 0.225f);
		
		cover.setSize(Gdx.graphics.getWidth()*1.5f, Gdx.graphics.getHeight()*1.5f);
		cover.setColor(0.15f, 0.15f, 0.15f, 0.4f);
		cover.setPosition(-Gdx.graphics.getWidth()*0.25f, -Gdx.graphics.getHeight()*0.25f);
		
		bQuestionEN.setPosition(Gdx.graphics.getWidth()/2 - bQuestionEN.getWidth()/2, Gdx.graphics.getHeight()/2 + (bQuestionEN.getHeight() + 4*bNo.getHeight()/3)/2);
		bQuestionES.setPosition(Gdx.graphics.getWidth()/2 - bQuestionES.getWidth()/2, Gdx.graphics.getHeight()/2 + (bQuestionES.getHeight() + 4*bNo.getHeight()/3)/2);
		bYes.setPosition(Gdx.graphics.getWidth()/2 - 1.75f*bYes.getWidth(), bQuestionEN.getY() - 4*bYes.getHeight()/3);
		bNo.setPosition(Gdx.graphics.getWidth()/2 + 1.75f*bNo.getWidth() - bNo.getWidth(), bQuestionEN.getY() - 4*bNo.getHeight()/3);

		blueCounter.setPosition(Gdx.graphics.getWidth()/2 - 1.25f*blueCounter.getWidth(), Gdx.graphics.getHeight()/8 + 3*adHeight/4);
		redCounter.setPosition(Gdx.graphics.getWidth()/2 + 0.25f*redCounter.getWidth(), Gdx.graphics.getHeight()/8 + 3*adHeight/4);

		// create ship
		ship = new Spaceship(fxy(64), tweenManager, game);
		ship.forceFieldSelected = game.getMMS().forceFieldSelected;

		// creat balls array
		balls = new Ball[50];
		random = new ArrayList<Ball>();
		for(int h = 0; h < balls.length; h++){
			balls[h] = new Ball(MathUtils.random((fx(20) + fy(20))/2, Gdx.graphics.getWidth() - (fx(20) + fy(20))/2),
					Gdx.graphics.getHeight() + fxy(20), (fx(10) + fy(10))/2, MathUtils.random(0, 60), 350, tweenManager, game);
			random.add(balls[h]);
		}

		dBalls = new Array<Ball>();

		obj = new int[10];

	}

	@Override
	public void show(){

		if(!firstMMS){

			if(Main.isMobile())
				game.getActionResolver().loadInterstital();

			loadStats();

			boolean seenTutorial = Gdx.app.getPreferences("tutorial").getBoolean("done", false);
			if(tutorial != null)
				tutorial.dispose();
			tutorial = (Main.isTutorial() || (!seenTutorial && games == 0)) ? new TutorialFlow(this, game) : null;
			Main.setTutorial(false);
			// a tutorial run plays as on a fresh install, whatever upgrades have been bought (see the up...() getters)
			freshInstallRun = tutorial != null;
			ship.speed = 600 + 100*(freshInstallRun ? 1 : game.getMMS().shipSpeed);

			state = PLAY;
			galaxySelected = game.getMMS().galaxySelected;
			cursor = null;
			clicked = false;

			this.first = true;
			this.firstBall = true;
			this.firstBallHelper = true;
			this.firstDeath = true;
			this.canTouch = false;
			this.updatedDB = false;
			upRed = false;
			upBlue = false;
			upBoth = false;
			changeBothScore = false;
			changeRedScore = false;
			changeBlueScore = false;
			canTweenRedScore = true;
			canTweenBlueScore = true;
			canIncreaseSpeed = true;
			drawLife = false;
			java.util.Arrays.fill(popA, 0f);
			
			redToBlue = false;
			blueToRed = false;
			blueX2 = false;
			redX2 = false;
			slow = false;
			blueShield = false;
			redShield = false;
			blueX3 = false;
			redX3 = false;
			goldShield = false;
			objectClockEnable = false;
			canPlayRetreat = false;

			// load galaxy
			loadBgs(galaxySelected);

			// set starting velocity
			director.reset();
			speedFx.reset();
			chargeSoundStarted = false;
			com.spaceship.handlers.SkyBodies.clear();
			velocityBg = Math.round(350*speedScale);
			velocityBall = Math.round(350*speedScale);

			// set ball spawn frequency
			timeBetweenBalls = 350000000;
			time = TimeUtils.nanoTime();

			// set score counters
			blues = 0;
			reds = 0;
			lifes = 0;
			lifesCounter = 0;
			objCounter = 0;

			// set collecting values
			bluesValue = 1;
			redsValue = 1;

			//set ship stuff
			ship.setLifes(upEnergyStart());
			if(energyBar != null) energyBar.snap(upEnergyStart()/(float)barWidth);
			ship.shipSelected = game.getMMS().shipSelected;
			ship.setShipScale();
			deathAngle = MathUtils.random(0, 1);
			deathAngle2 = (int) MathUtils.random(-fxy(64), Gdx.graphics.getWidth() + fxy(64));

			//get best score
			try{
				cursor = game.getDataBase().rawQuery("SELECT highScore FROM seleccionsAndNumbers");
				if(cursor.next()) 
					bestScore = Integer.valueOf(cursor.getInt(0));
			}catch (SQLiteGdxException e) {
				e.printStackTrace();
			}

			barWidth = upEnergyMeter();

			// load life bar
			switch(barWidth){
			case 3:
				lifeBarSprite = new Sprite(game.assetManager.get("res/hud/lifeBar3Lifes.png", Texture.class));
				lifeTextures = TextureRegion.split(game.assetManager.get("res/hud/lifeEnergy3Lifes.png", Texture.class), 104, 36)[0];
				break;
			case 4:
				lifeBarSprite = new Sprite(game.assetManager.get("res/hud/lifeBar4Lifes.png", Texture.class));
				lifeTextures = TextureRegion.split(game.assetManager.get("res/hud/lifeEnergy4Lifes.png", Texture.class), 124, 36)[0];
				break;
			case 5:
				lifeBarSprite = new Sprite(game.assetManager.get("res/hud/lifeBar5Lifes.png", Texture.class));
				lifeTextures = TextureRegion.split(game.assetManager.get("res/hud/lifeEnergy5Lifes.png", Texture.class), 145, 36)[0];
				break;

			}
			lifeSprites = new Sprite[lifeTextures.length];
			for(int i = 0; i < lifeTextures.length; i++){
				lifeSprites[i] = new Sprite(lifeTextures[i]);
			}

			lifeBarSprite.setSize(fx(1.75f*lifeBarSprite.getWidth()), fy(1.75f*lifeBarSprite.getHeight()));
			lifeBarSprite.setPosition(Gdx.graphics.getWidth()/2 - lifeBarSprite.getWidth()/2, Gdx.graphics.getHeight()/15 + adHeight/2);
			for(int k = 0; k < lifeSprites.length; k++){
				lifeSprites[k].setSize(fx(1.75f*lifeSprites[k].getWidth()), 1.75f*fy(lifeSprites[k].getHeight()));
				lifeSprites[k].setPosition(Gdx.graphics.getWidth()/2 - lifeSprites[k].getWidth()/2, Gdx.graphics.getHeight()/15 + adHeight/2);
			}
			energyBar = new com.spaceship.handlers.EnergyBar(game.assetManager, barWidth);
			lastTimeBg = TimeUtils.nanoTime();
			currentBgY = (bgs1.getHeight() + bgs2.getHeight())/3;

			// set ball's velocity increase time
			lastVelocityIncrease = TimeUtils.nanoTime();
			ballSpawnSpeed = 1;

			// set particles counter
			redP = 0;
			blueP = 0;
			lifeP = 0;
			blueW = 0;
			redW = 0;

			//set pause buttons
			bHome2.setColor(1f, 1f, 1f, 1f);
			bRetry2.setColor(1f, 1f, 1f, 1f);
			bExit2.setColor(1f, 1f, 1f, 1f);
			bVibrationOn.setColor(1f, 1f, 1f, 1f);
			bVibrationOff.setColor(1f, 1f, 1f, 1f);
			bControlsOn.setColor(1f, 1f, 1f, 1f);
			bControlsOff.setColor(1f, 1f, 1f, 1f);
			bSoundOff.setColor(1f, 1f, 1f, 1f);
			bSoundOn.setColor(1f, 1f, 1f, 1f);
			bHelp.setColor(1f, 1f, 1f, 1f);

			//set font height
			redFont3Height = Gdx.graphics.getHeight()/8 + 1.2f*com.spaceship.handlers.FontUtil.bounds(bluesFont2, String.valueOf(game.getMMS().redBalls)).height + 3*adHeight/4;
			blueFont3Height = Gdx.graphics.getHeight()/8 + 1.2f*com.spaceship.handlers.FontUtil.bounds(bluesFont2, String.valueOf(game.getMMS().blueBalls)).height + 3*adHeight/4;

			// set particles and wrongs color
			for(int h = 0; h < 20; h++){
				redParticles[h].setColor(1f, 1f, 1f, 0f);
				blueParticles[h].setColor(1f, 1f, 1f, 0f);
				lifeParticles[h].setColor(1f, 1f, 1f, 0f);
				objectsParticles[h].setColor(1f, 1f, 1f, 0f);
			}
			for(int h = 0; h < 5; h++){
				redWrong[h].setColor(1f, 1f, 1f, 0f);
				blueWrong[h].setColor(1f, 1f, 1f, 0f);
			}

			bHome.setPosition(Gdx.graphics.getWidth()/2 - bHome.getWidth()/2, Gdx.graphics.getHeight() + 3*adHeight/4);
			bRetry.setPosition(Gdx.graphics.getWidth()/2 - bRetry.getWidth()/2, Gdx.graphics.getHeight() + 3*adHeight/4);
			bShare.setPosition(Gdx.graphics.getWidth()/2 - bShare.getWidth()/2, Gdx.graphics.getHeight() + 3*adHeight/4);
			bExit.setPosition(Gdx.graphics.getWidth()/2 - bExit.getWidth()/2, Gdx.graphics.getHeight() + 3*adHeight/4);
			bPause.setPosition(Gdx.graphics.getWidth() - bPause.getWidth()*1.5f, Gdx.graphics.getHeight() - bPause.getHeight()*1.5f);
			bPauseCant.setPosition(Gdx.graphics.getWidth() - bPauseCant.getWidth()*1.5f, Gdx.graphics.getHeight() - bPauseCant.getHeight()*1.5f);
			bPlay.setPosition(Gdx.graphics.getWidth() - bPlay.getWidth()*1.5f, Gdx.graphics.getHeight() - bPlay.getHeight()*1.5f);
			bHome2.setPosition(Gdx.graphics.getWidth() + bHome2.getWidth()*2, Gdx.graphics.getHeight()/2 - bHome2.getHeight()/2 + 3*adHeight/4);
			bRetry2.setPosition(bHome2.getX(), bHome2.getY());
			bExit2.setPosition(bHome2.getX(), bHome2.getY());
			bVibrationOn.setPosition(bHome2.getX(), bHome2.getY());
			bVibrationOff.setPosition(bHome2.getX(), bHome2.getY());
			bControlsOn.setPosition(bHome2.getX(), bHome2.getY());
			bControlsOff.setPosition(bHome2.getX(), bHome2.getY());
			bSoundOff.setPosition(bHome2.getX(), bHome2.getY());
			bSoundOn.setPosition(bHome2.getX(), bHome2.getY());
			bHelp.setPosition(bHome2.getX(), bHome2.getY());
			arrowLeft.setPosition(-arrowLeft.getWidth(), Gdx.graphics.getHeight()/15 + adHeight/2);
			arrowRight.setPosition(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()/15 + adHeight/2);
			padVerticalLeft.setPosition(0, (Gdx.graphics.getHeight()/2  - padVerticalLeft.getHeight() - com.spaceship.handlers.FontUtil.bounds(redsFont, "0").height/2)/4 + adHeight);
			padVerticalRight.setPosition(Gdx.graphics.getWidth() - arrowRight.getWidth() - 2*Gdx.graphics.getWidth()/15, (Gdx.graphics.getHeight()/2  - padVerticalLeft.getHeight() - com.spaceship.handlers.FontUtil.bounds(redsFont, "0").height/2)/4 + adHeight);
			padHorizontalDown.setPosition(padVerticalLeft.getX() + padVerticalLeft.getWidth() + (Gdx.graphics.getWidth() - 2*padVerticalLeft.getWidth() - padHorizontalDown.getWidth())/2, 
					(Gdx.graphics.getHeight()/2  - padVerticalLeft.getHeight() - com.spaceship.handlers.FontUtil.bounds(redsFont, "0").height/2)/4 + adHeight);
			padHorizontalUp.setPosition(padVerticalLeft.getX() + padVerticalLeft.getWidth() + (Gdx.graphics.getWidth() - 2*padVerticalLeft.getWidth() - padHorizontalUp.getWidth())/2, 
					padHorizontalDown.getY() + padHorizontalDown.getHeight() + (padVerticalLeft.getHeight() - 2*padHorizontalUp.getHeight())/2);
			padVerticalLeftEsp.setPosition(padVerticalLeft.getX(), padVerticalLeft.getY());
			padVerticalRightEsp.setPosition(padVerticalRight.getX(), padVerticalRight.getY());
			padHorizontalDownEsp.setPosition(padHorizontalDown.getX(), padHorizontalDown.getY());
			padHorizontalUpEsp.setPosition(padHorizontalUp.getX(), padHorizontalUp.getY());
			for(int i = 0; i < objectsSprites1.length; i++){
				objectsSprites1[i].setColor(1f, 1f, 1f, 0f);
				objectsSprites2[i].setColor(1f, 1f, 1f, 0f);
				objectsSprites3[i].setColor(1f, 1f, 1f, 0f);
			}

			//tween play/pause buttons, fonts, background life bar and ship shield
			Timeline.createSequence().
				push(Tween.set(bPause, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0.8f)).
				push(Tween.set(bPauseCant, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0.8f)).
				push(Tween.set(bPlay, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0.8f)).
				push(Tween.set(bluesFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(redsFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(lifesFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 1f)).
				push(Tween.set(greysFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(redsFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 1f)).
				push(Tween.set(greysFont2, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(redsFont2, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(bluesFont2, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(redsFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(bluesFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(blueCounter, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(redCounter, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(bgs1, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(bgs2, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(lifeSprites[ship.getLifes()], SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				push(Tween.set(lifeBarSprite, SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f)).
				beginParallel().
					push(Tween.to(bHome, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(bRetry, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(bShare, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(bExit, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(bgs1, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(bgs2, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(lifeSprites[ship.getLifes()], SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(lifeBarSprite, SpriteAccessor.COLOR, 0.75f).target(1f, 1f, 1f, 1f)).
					push(Tween.to(arrowLeft, SpriteAccessor.POS_XY, 0.75f).target(Gdx.graphics.getWidth()/15, arrowRight.getHeight() * 1.5f + adHeight/2)).
					push(Tween.to(arrowRight, SpriteAccessor.POS_XY, 0.75f).target(Gdx.graphics.getWidth() - arrowRight.getWidth() - Gdx.graphics.getWidth()/15, arrowRight.getHeight() * 1.5f + adHeight/2)).
				end().
			start(tweenManager);
			Tween.call(lifeMeter1Callback).start(tweenManager);
			ship.effects();

			for(int j = 0; j < balls.length; j ++){
				balls[j].setPosition(MathUtils.random((fx(20) + fy(20))/2, Gdx.graphics.getWidth() - (fx(20) + fy(20))/2),
						Gdx.graphics.getHeight() + fxy(20));
				balls[j].taken = false;
				balls[j].setVelocity(velocityBall);
			}

			ballToAdd = 0;

			ship.startTrace = true;

			//set objects
			if(upObjectStart() >= 1){
				object1 = randomObject();
				objectsSprites1[object1].setColor(1f, 1f, 1f, 1f); 
			}else
				object1 = -1;
			if(upObjectStart() >= 2){
				object2 = randomObject();
				objectsSprites2[object2].setColor(1f, 1f, 1f, 1f); 
			}else
				object2 = -1;
			if(upObjectStart() == 3){
				object3 = randomObject();
				objectsSprites3[object3].setColor(1f, 1f, 1f, 1f); 
			}else
				object3 = -1;
			if(debugItems != null && tutorial == null){
				// dev driver: start holding these power-up types
				int[] slots = { object1, object2, object3 };
				Sprite[][] sp = { objectsSprites1, objectsSprites2, objectsSprites3 };
				for(int k = 0; k < 3; k++){
					if(slots[k] != -1) sp[k][slots[k]].setColor(1f, 1f, 1f, 0f);
					slots[k] = k < debugItems.length ? debugItems[k] : -1;
					if(slots[k] != -1) sp[k][slots[k]].setColor(1f, 1f, 1f, 1f);
				}
				object1 = slots[0]; object2 = slots[1]; object3 = slots[2];
			}
			ring1.setColor(1f, 1f, 1f, 1f);
			ring2.setColor(1f, 1f, 1f, 1f);
			ring3.setColor(1f, 1f, 1f, 1f);
			
			setUpHelpMenu();
			stageHelp.addAction(moveTo(0, stageHelp.getHeight()));	
		}	
	}

	@Override
	public void render(float delta){

		if(firstMMS){
			firstMMS = false;
			game.setScreen(game.getMMS());

			Gdx.gl.glClearColor(0, 0, 0, 0);
			Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
			camera.update();
			game.batch.setProjectionMatrix(camera.combined);


		}else{

			Gdx.gl.glClearColor(0, 0, 0, 0);
			Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

			// game over: time runs slow for a moment after the final hit, then eases back
			if(deathTime < DEATH_SLOW) deathTime += delta;
			tweenManager.update(delta*deathSlow());

			// screen shake after losing energy: a short, quickly fading jolt
			float shakeX = 0f, shakeY = 0f;
			if(shakeTime < SHAKE_LIFE){
				shakeTime += Math.min(delta, 0.05f);
				float k = Math.max(0f, 1f - shakeTime/SHAKE_LIFE);
				float amp = fxy(9f)*shakePower*k*k;
				shakeX = amp*MathUtils.sin(shakeTime*71f);
				shakeY = amp*MathUtils.cos(shakeTime*57f);
			}
			camera.position.set(Gdx.graphics.getWidth()/2f + shakeX, Gdx.graphics.getHeight()/2f + shakeY, 0f);
			// tell the camera to update its matrices.
			camera.update();
			// tell the SpriteBatch to render in the coordinate system specified by the camera.
			game.batch.setProjectionMatrix(camera.combined);

			//tween death
			if(state == DEAD){
				if(firstDeath){
					deathFx();
					if(Main.isMobile()){
						// an interstitial every few game overs (skipped once the ads are removed): the launcher decides
						Timer.schedule(new Task(){
							@Override
							public void run(){
								game.getActionResolver().showInterstital();
							}
						}, 1.70f);
					}	

					Timer.schedule(new Task(){
						@Override
						public void run(){
							canTouch = true;
						}
					}, 2f);

					dBalls.clear();
					tweenEnd = true;

					if(reds > blues){ 
						finalScore = blues;
						Timer.schedule(new Task(){
							@Override
							public void run(){
								upBlue = true;
								changeBlueScore = true;
								totalBlues = totalBlues + blues;
								if(blues % 2 == 0){
									totalReds = totalReds + blues;
									totalOrbs = totalOrbs + reds + blues + lifesCounter + objCounter;
								}else{
									totalReds = totalReds + blues;
									totalOrbs = totalOrbs + reds + blues + lifesCounter + objCounter;
								}
							}
						}, 1.46f);
					}else if(blues > reds){ 
						finalScore = reds;
						Timer.schedule(new Task(){
							@Override
							public void run(){
								upRed = true;
								changeRedScore = true;
								totalReds = totalReds + reds;
								if(reds % 2 == 0){
									totalBlues = totalBlues + reds;
									totalOrbs = totalOrbs + reds + blues + lifesCounter + objCounter;
								}else{
									totalBlues = totalBlues + reds;
									totalOrbs = totalOrbs + reds + blues + lifesCounter + objCounter;
								}
							}
						}, 1.46f);
					}else{
						finalScore = reds;
						Timer.schedule(new Task(){
							@Override
							public void run(){
								upBoth = true;
								changeBothScore = true;
								totalBlues = totalBlues + blues;
								totalReds = totalReds + reds;
								totalOrbs = totalOrbs + reds + blues + lifesCounter + objCounter;
							}
						}, 1.46f);
					}
					if(finalScore > bestScore){
						bestScore = finalScore;
						Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0.5f).delay(0.30f).start(tweenManager);
						Tween.call(newHighScoreCallback).delay(0.40f).start(tweenManager);
					}

					games++;
					totalPoints = totalPoints + finalScore;
					avgPoints = totalPoints/games;
					totalLifes = totalLifes + lifesCounter;
					totalObjects = totalObjects + objCounter;

					if(Main.isMobile() && finalScore >= 15)
							game.getActionResolver().giftizMission();
					
					if(Main.isMobile() && game.getActionResolver().getSignedIn()){
						game.getActionResolver().submitScore(finalScore);
						if (finalScore >= 25) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQCQ");
						if (finalScore >= 50) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQCg");
						if (finalScore >= 75) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQCw");
						if (finalScore >= 100) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQDA");
						if (finalScore >= 200) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQDQ");
						if (finalScore >= 300) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQDg");
						if (games >= 1) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQEQ");
						if (games >= 10) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQEg");
						if (games >= 25) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQEw");
						if (games >= 50) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQFA");
						if (games >= 100) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQFQ");
						if (games >= 500) game.getActionResolver().unlockAchievement("CgkIrLf9wZgEEAIQFg");
					}

					// tween death arrows, bestScore and life bar
					Tween.to(arrowLeft, SpriteAccessor.POS_XY, 0.75f).target(arrowLeft.getX() - Gdx.graphics.getWidth(), arrowRight.getHeight() * 1.5f + adHeight/2).start(tweenManager);
					Tween.to(arrowRight, SpriteAccessor.POS_XY, 0.75f).target(arrowRight.getX() + Gdx.graphics.getWidth(), arrowRight.getHeight() * 1.5f + adHeight/2).start(tweenManager);
					Tween.to(lifeBarSprite, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(greysFont2, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).delay(1.45f).start(tweenManager);
					Tween.to(redsFont2, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).delay(1.45f).start(tweenManager);
					Tween.set(redsFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0.75f).delay(1.45f).start(tweenManager);
					Tween.set(bluesFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 0.75f).delay(1.45f).start(tweenManager);
					Tween.to(bluesFont2, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).delay(1.45f).start(tweenManager);
					Tween.to(blueCounter, SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).delay(1.45f).start(tweenManager);
					Tween.to(redCounter, SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).delay(1.45f).start(tweenManager);
					// tween death buttons
					Tween.to(bExit, SpriteAccessor.POS_XY, 1.15f).target(bExit.getX(), Gdx.graphics.getHeight()/2 - 2.5f*bExit.getHeight() + 3*adHeight/4).start(tweenManager);
					Tween.to(bRetry, SpriteAccessor.POS_XY, 1.15f).target(bRetry.getX(), Gdx.graphics.getHeight()/2 - 1.25f*bRetry.getHeight() + 3*adHeight/4).delay(0.25f).start(tweenManager);
					Tween.to(bShare, SpriteAccessor.POS_XY, 1.15f).target(bShare.getX(), Gdx.graphics.getHeight()/2 + 0f*bShare.getHeight() + 3*adHeight/4).delay(0.5f).start(tweenManager);
					Tween.to(bHome, SpriteAccessor.POS_XY, 1.15f).target(bHome.getX(), Gdx.graphics.getHeight()/2 + 1.25f*bRetry.getHeight() + 3*adHeight/4).delay(0.75f).start(tweenManager);
					// tween death counters
					if(reds < blues) 
						Tween.call(winningRedCounterCallback).start(tweenManager);
					else if(blues < reds) 
						Tween.call(winningBlueCounterCallback).start(tweenManager);
					else{
						Tween.call(winningRedCounterCallback).start(tweenManager);
						Tween.call(winningBlueCounterCallback).start(tweenManager);
					}
					//Tween death objects
					Tween.to(ring1, SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(ring2, SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(ring3, SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);
					if(redToBlue || blueToRed || blueX2 || redX2 || slow || blueShield || redShield || blueX3 || redX3 || goldShield)
						Tween.to(objectsSprites1[auxObj], SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);
					else if(object1 != -1)
						Tween.to(objectsSprites1[object1], SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);
					if(object2 != -1)
						Tween.to(objectsSprites2[object2], SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);
					if(object3 != -1)
						Tween.to(objectsSprites3[object3], SpriteAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 0f).start(tweenManager);

					firstDeath = false;
				}
				ship.effectsDeath();

				if(Gdx.input.justTouched() && canTouch){
					if(Gdx.input.getX() > bHome.getX() && Gdx.input.getX() < bHome.getX() + bHome.getWidth() && 
							Gdx.graphics.getHeight() - Gdx.input.getY() > bHome.getY() && Gdx.graphics.getHeight() - 
							Gdx.input.getY() < bHome.getY() + bHome.getHeight() && !clicked){
						//home	
						clicked = true;
						if(game.getMMS().sound == game.getMMS().ON)
							buttonLarge.play(0.75f);
						tweenEnd = false;
						Timeline.createSequence().
						push(Tween.to(bHome, SpriteAccessor.COLOR, 0.10f).target(0.25f, 0.25f, 0.25f, 1f).repeatYoyo(1, 0)).
						beginParallel().
						push(Tween.to(bgs1, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f).ease(TweenEquations.easeNone)).
						push(Tween.to(bgs2, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f).ease(TweenEquations.easeNone)).
						push(Tween.to(bHome, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bRetry, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bShare, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bExit, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(greysFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(redsFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bluesFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(blueCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(redCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						end().
						start(tweenManager);

						Timer.schedule(new Task(){
							@Override
							public void run(){
								if(!updatedDB){
									updateDatabase();
									updateTime();
									updatedDB = true;
								}
								game.setScreen(game.getMMS());
							}
						}, 1.45f);
						dispose();

					}else if(Gdx.input.getX() > bRetry.getX() && Gdx.input.getX() < bRetry.getX() + bRetry.getWidth() && 
							Gdx.graphics.getHeight() - Gdx.input.getY() > bRetry.getY() && Gdx.graphics.getHeight() - 
							Gdx.input.getY() < bRetry.getY() + bRetry.getHeight() && !clicked){
						//Retry
						clicked = true;
						if(game.getMMS().sound == game.getMMS().ON)
							buttonLarge.play(0.75f);
						tweenEnd = false;
						Timeline.createSequence().
						push(Tween.to(bRetry, SpriteAccessor.COLOR, 0.10f).target(0.25f, 0.25f, 0.25f, 1f).repeatYoyo(1, 0)).
						beginParallel().
						push(Tween.to(bgs1, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
						push(Tween.to(bgs2, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
						push(Tween.to(bHome, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bRetry, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bShare, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bExit, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(greysFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(redsFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(bluesFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(blueCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						push(Tween.to(redCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
						end().
						start(tweenManager);

						Timer.schedule(new Task(){
							@Override
							public void run(){
								if(!updatedDB){
									updateDatabase();
									updateTime();
									updatedDB = true;
								}
								if(blues > reds){
									game.getMMS().redBalls = game.getMMS().redBalls + reds; 
									game.getMMS().blueBalls = game.getMMS().blueBalls + reds;
								}else if(reds > blues){
									game.getMMS().blueBalls = game.getMMS().blueBalls + blues; 
									game.getMMS().redBalls = game.getMMS().redBalls + blues;
								}else{
									game.getMMS().redBalls = game.getMMS().redBalls + reds; 
									game.getMMS().blueBalls = game.getMMS().blueBalls + blues; 
								}
								game.setScreen(game.getPS());
							}
						}, 1.45f);
						dispose();
					}else if(Gdx.input.getX() > bShare.getX() && Gdx.input.getX() < bShare.getX() + bShare.getWidth() && 
							Gdx.graphics.getHeight() - Gdx.input.getY() > bShare.getY() && Gdx.graphics.getHeight() - 
							Gdx.input.getY() < bShare.getY() + bShare.getHeight() && !clicked){
						//Share
						if(game.getMMS().sound == game.getMMS().ON)
							buttonLarge.play(0.75f);
						String msg;
						if(game.getMMS().language == game.getMMS().ON)
							msg = "Check it out! I scored " + finalScore +" points in Collect The Orbs! \n " + game.getActionResolver().storeUrl();
						else
							msg = "Mira! Conseguí " + finalScore +" puntos en Collect The Orbs! \n " + game.getActionResolver().storeUrl();
						game.getActionResolver().share(msg);
					}else if(Main.canExit() && Gdx.input.getX() > bExit.getX() && Gdx.input.getX() < bExit.getX() + bExit.getWidth() && 
							Gdx.graphics.getHeight() - Gdx.input.getY() > bExit.getY() && Gdx.graphics.getHeight() - 
							Gdx.input.getY() < bExit.getY() + bExit.getHeight() && !clicked){
						//Exit
						if(game.getMMS().sound == game.getMMS().ON)
							buttonLarge.play(0.75f);
						state = DEADLEAVING;
					}	
				}	
			}

			if(Gdx.input.justTouched() && state == PAUSE){
				if(Main.canExit() && Gdx.input.getX() > bExit2.getX() && Gdx.input.getX() < bExit2.getX() + bExit2.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bExit2.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bExit2.getY() + bExit2.getHeight() && !clicked){
					//exit2
					if(game.getMMS().sound == game.getMMS().ON)
						buttonLarge.play(0.75f);
					state = PAUSELEAVING;
				}else if(Gdx.input.getX() > bRetry2.getX() && Gdx.input.getX() < bRetry2.getX() + bRetry2.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bRetry2.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bRetry2.getY() + bRetry2.getHeight() && !clicked){
					//retry2
					dBalls.clear();
					clicked = true;
					if(game.getMMS().sound == game.getMMS().ON)
						buttonLarge.play(0.75f);
					Timeline.createSequence().
					push(Tween.to(bRetry2, SpriteAccessor.COLOR, 0.10f).target(0.25f, 0.25f, 0.25f, 1f).repeatYoyo(1, 0)).
					beginParallel().
					push(Tween.to(bgs1, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
					push(Tween.to(bgs2, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
					push(Tween.to(bHome2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bRetry2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bExit2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bVibrationOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bVibrationOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bControlsOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bControlsOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bSoundOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bSoundOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bHelp, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(greysFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redsFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bluesFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(blueCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					end().
					start(tweenManager);
					Timer.schedule(new Task(){
						@Override
						public void run(){
							updateTime();
							game.setScreen(game.getPS());
						}
					}, 0.60f);
				}else if(Gdx.input.getX() > bHome2.getX() && Gdx.input.getX() < bHome2.getX() + bHome2.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bHome2.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bHome2.getY() + bHome2.getHeight() && !clicked){
					//home2
					clicked = true;
					dBalls.clear();
					if(game.getMMS().sound == game.getMMS().ON)
						buttonLarge.play(0.75f);
					Timeline.createSequence().
					push(Tween.to(bHome2, SpriteAccessor.COLOR, 0.10f).target(0.25f, 0.25f, 0.25f, 1f).repeatYoyo(1, 0)).
					beginParallel().
					push(Tween.to(bgs1, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
					push(Tween.to(bgs2, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
					push(Tween.to(bHome2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bRetry2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bExit2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bVibrationOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bVibrationOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bControlsOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bControlsOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bSoundOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bSoundOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bHelp, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(greysFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redsFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bluesFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(blueCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					end().
					start(tweenManager);

					Timer.schedule(new Task(){
						@Override
						public void run(){
							updateTime();
							game.setScreen(game.getMMS());
						}
					}, 0.60f);
				}else if(Gdx.input.getX() > bSoundOn.getX() && Gdx.input.getX() < bSoundOn.getX() + bSoundOn.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bSoundOn.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bSoundOn.getY() + bSoundOn.getHeight()){
					//Sound
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().sound = game.getMMS().OFF;
					else if(game.getMMS().sound == game.getMMS().OFF){
						game.getMMS().buttonSmall.play();
						game.getMMS().sound = game.getMMS().ON;
					}
					game.getMMS().updateMusicVolume();
				}else if(Gdx.input.getX() > bVibrationOn.getX() && Gdx.input.getX() < bVibrationOn.getX() + bVibrationOn.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bVibrationOn.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bVibrationOn.getY() + bVibrationOn.getHeight()){
					//Vibration
					if(game.getMMS().vibration == game.getMMS().ON){
						if(game.getMMS().sound == game.getMMS().ON)
							game.getMMS().buttonSmall.play();
						game.getMMS().vibration = game.getMMS().OFF;
					}else if(game.getMMS().vibration == game.getMMS().OFF){
						if(game.getMMS().sound == game.getMMS().ON)
							game.getMMS().buttonSmall.play();
						Gdx.input.vibrate(75);
						game.getMMS().vibration = game.getMMS().ON;
					}
				}else if(Gdx.input.getX() > bControlsOn.getX() && Gdx.input.getX() < bControlsOn.getX() + bControlsOn.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bControlsOn.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bControlsOn.getY() + bControlsOn.getHeight()){
					//Controls
					if(game.getMMS().controls == game.getMMS().ON){
						if(game.getMMS().sound == game.getMMS().ON)
							game.getMMS().buttonSmall.play();
						game.getMMS().controls = game.getMMS().OFF;
					}else if(game.getMMS().controls == game.getMMS().OFF){
						if(game.getMMS().sound == game.getMMS().ON)
							game.getMMS().buttonSmall.play();
						game.getMMS().controls = game.getMMS().ON;
					}
				}else if(Gdx.input.getX() > bHelp.getX() && Gdx.input.getX() < bHelp.getX() + bHelp.getWidth() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > bHelp.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bHelp.getY() + bHelp.getHeight()){
					//Help
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().buttonSmall.play();
					Timer.schedule(new Task(){
							@Override
							public void run(){
								state = HELP;;
							}
						}, 0.1f);
					stageHelp.addAction(moveTo(0, 0, 0.5f));
					Gdx.input.setInputProcessor(stageHelp);
					
				}
			}

			if(Gdx.input.justTouched()){
				if(Gdx.input.getX() > bYes.getX() && Gdx.input.getX() < bYes.getX() + bYes.getWidth() &&
						Gdx.graphics.getHeight() - Gdx.input.getY() > bYes.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bYes.getY() + bYes.getHeight() && state == PAUSELEAVING){
					//Exit pause
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().buttonSmall.play();
					Tween.to(bYes, SpriteAccessor.COLOR, 0.25f).target(0.25f, 0.25f, 0.25f, 1f).repeatYoyo(1, 0).start(tweenManager);
					Timer.schedule(new Task(){
						@Override
						public void run(){
							updateTime();
							Gdx.app.exit();
						}
					}, 0.5f);
					dispose();	
				}else if(Gdx.input.getX() > bYes.getX() && Gdx.input.getX() < bYes.getX() + bYes.getWidth() &&
						Gdx.graphics.getHeight() - Gdx.input.getY() > bYes.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bYes.getY() + bYes.getHeight() && state == DEADLEAVING){
					//Exit dead
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().buttonSmall.play();
					tweenEnd = false;
					Timeline.createSequence().
					push(Tween.to(bExit, SpriteAccessor.COLOR, 0.10f).target(0.25f, 0.25f, 0.25f, 1f).repeatYoyo(1, 0)).
					beginParallel().
					push(Tween.to(bgs1, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
					push(Tween.to(bgs2, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f).delay(0.30f)).
					push(Tween.to(bHome, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bRetry, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bShare, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bExit, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(greysFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redsFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(bluesFont2, BitmapFontAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(blueCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					push(Tween.to(redCounter, SpriteAccessor.COLOR, 0.50f).target(1f, 1f, 1f, 0f)).
					end().
					start(tweenManager);
	
					Timer.schedule(new Task(){
						@Override
						public void run(){
							if(!updatedDB){
								updateDatabase();
								updateTime();
								updatedDB = true;
							}
							Gdx.app.exit();
						}
					}, 1.45f);
					dispose();		
				}else if(Gdx.input.getX() > bNo.getX() && Gdx.input.getX() < bNo.getX() + bNo.getWidth() &&
						Gdx.graphics.getHeight() - Gdx.input.getY() > bNo.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bNo.getY() + bNo.getHeight() && state == DEADLEAVING){
					state = DEAD;
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().buttonSmall.play();
				}else if(Gdx.input.getX() > bNo.getX() && Gdx.input.getX() < bNo.getX() + bNo.getWidth() &&
						Gdx.graphics.getHeight() - Gdx.input.getY() > bNo.getY() && Gdx.graphics.getHeight() - 
						Gdx.input.getY() < bNo.getY() + bNo.getHeight() && state == PAUSELEAVING){
					state = PAUSE;
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().buttonSmall.play();
				}
			}	

			if(Gdx.input.justTouched() && (!objectClockEnable || state == PAUSE)){
				// the tutorial and an active power-up cannot be paused by hand, but a call or switching apps pauses them: it must be possible to go on
				if(Gdx.input.getX() > bPause.getX() && Gdx.graphics.getHeight() - Gdx.input.getY() > bPause.getY() && !clicked && ship.canPlay && (tutorial == null || state == PAUSE)){
					clicked = true;
					if(game.getMMS().sound == game.getMMS().ON)
						game.getMMS().buttonSmall.play();
					if(state == PLAY){
						state = PAUSE;
						Tween.to(bRetry2, SpriteAccessor.POS_XY, 0.25f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v1.x, game.getMMS().v1.y).start(tweenManager);
						Tween.to(bHome2, SpriteAccessor.POS_XY, 0.25f).delay(0.15f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v2.x, game.getMMS().v2.y).start(tweenManager);
						Tween.to(bExit2, SpriteAccessor.POS_XY, 0.25f).delay(0.30f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v3.x, game.getMMS().v3.y).start(tweenManager);
						Tween.to(bVibrationOn, SpriteAccessor.POS_XY, 0.25f).delay(0.45f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v4.x, game.getMMS().v4.y).start(tweenManager);
						Tween.to(bVibrationOff, SpriteAccessor.POS_XY, 0.25f).delay(0.45f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v4.x, game.getMMS().v4.y).start(tweenManager);
						Tween.to(bControlsOn, SpriteAccessor.POS_XY, 0.25f).delay(0.60f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v5.x, game.getMMS().v5.y).start(tweenManager);
						Tween.to(bControlsOff, SpriteAccessor.POS_XY, 0.25f).delay(0.60f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v5.x, game.getMMS().v5.y).start(tweenManager);
						Tween.to(bSoundOn, SpriteAccessor.POS_XY, 0.25f).delay(0.75f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v6.x, game.getMMS().v6.y).start(tweenManager);
						Tween.to(bSoundOff, SpriteAccessor.POS_XY, 0.25f).delay(0.75f).ease(TweenEquations.easeInOutSine).target(game.getMMS().v6.x, game.getMMS().v6.y).start(tweenManager);				
						Tween.to(bHelp, SpriteAccessor.POS_XY, 0.25f).delay(0.90f).ease(TweenEquations.easeInOutSine).target(pauseHelpX(), pauseHelpY()).start(tweenManager);				

						Timer.schedule(new Task(){
							@Override
							public void run(){
								clicked = false;
							}
						}, 1.15f);
					}else if(state == PAUSE){
						float x = Gdx.graphics.getWidth() + bHome2.getWidth()*2;
						float y = Gdx.graphics.getHeight()/2 - bHome2.getHeight()/2 + 3*adHeight/4;
						Tween.to(bSoundOn, SpriteAccessor.POS_XY, 0.25f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bSoundOff, SpriteAccessor.POS_XY, 0.25f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);				
						Tween.to(bControlsOn, SpriteAccessor.POS_XY, 0.25f).delay(0.15f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bControlsOff, SpriteAccessor.POS_XY, 0.25f).delay(0.15f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bVibrationOn, SpriteAccessor.POS_XY, 0.25f).delay(0.30f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bVibrationOff, SpriteAccessor.POS_XY, 0.25f).delay(0.30f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bExit2, SpriteAccessor.POS_XY, 0.25f).delay(0.45f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bHome2, SpriteAccessor.POS_XY, 0.25f).delay(0.60f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bRetry2, SpriteAccessor.POS_XY, 0.25f).delay(0.75f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);
						Tween.to(bHelp, SpriteAccessor.POS_XY, 0.25f).delay(0.90f).ease(TweenEquations.easeInOutSine).target(x, y).start(tweenManager);

						Timer.schedule(new Task(){
							@Override
							public void run(){
								clicked = false;
								state = PLAY;
							}
						}, 1.15f);
					}
				}
			}	

			if(redToBlue){
				for(Ball ball : dBalls){
					ball.changeBlue();
				}	
			}if(blueToRed){
				for(Ball ball : dBalls){
					ball.changeRed();
				}	
			}
			if(object1 != -1 && state == PLAY){
				if(Gdx.input.justTouched() && (Gdx.input.getX() >= PlayScreen.padVerticalLeft.getX() + PlayScreen.padVerticalLeft.getWidth()) && (Gdx.input.getX() <= PlayScreen.padVerticalRight.getX() && 
						Gdx.graphics.getHeight() - Gdx.input.getY() > PlayScreen.padHorizontalDown.getY() + PlayScreen.padHorizontalDown.getHeight()) && 
						Gdx.graphics.getHeight() - Gdx.input.getY() < PlayScreen.padHorizontalUp.getY() + PlayScreen.padHorizontalUp.getHeight() && !clicked 
						|| (Gdx.input.getX(1) >= PlayScreen.padVerticalLeft.getX() + PlayScreen.padVerticalLeft.getWidth()) && (Gdx.input.getX(1) <= PlayScreen.padVerticalRight.getX() && 
						Gdx.graphics.getHeight() - Gdx.input.getY(1) > PlayScreen.padHorizontalDown.getY() + PlayScreen.padHorizontalDown.getHeight()) && 
						Gdx.graphics.getHeight() - Gdx.input.getY(1) < PlayScreen.padHorizontalUp.getY() + PlayScreen.padHorizontalUp.getHeight() && !clicked){
					if(object1 == 0){
						if(game.getMMS().sound == game.getMMS().ON)
							swap.play(0.9f);
						blueToRed = true;
					}else if(object1 == 1){
						if(game.getMMS().sound == game.getMMS().ON)
							swap.play(0.65f);
						redToBlue = true;
					}else if(object1 == 2){
						if(game.getMMS().sound == game.getMMS().ON)
							mult.play(0.65f);
						blueX2 = true;
						bluesValue = 2;
					}else if(object1 == 3){
						if(game.getMMS().sound == game.getMMS().ON)
							mult.play(0.65f);
						redX2 = true;
						redsValue = 2;
					}else if(object1 == 4){
						slow = true;
						if(game.getMMS().sound == game.getMMS().ON)
							slowDown.play(0.75f);
						ballSpawnSpeed = 2;
						for(Ball ball : balls){
							ball.setVelocity(currentBallVelocity());
							ball.setVelocityChanged(true);
						}	
					}else if(object1 == 5){
						if(game.getMMS().sound == game.getMMS().ON)
							sword.play(0.80f);
						blueShield = true;
						ship.forceFieldSelected = 3;
					}else if(object1 == 6){
						if(game.getMMS().sound == game.getMMS().ON)
							sword.play(0.80f);
						redShield = true;
						ship.forceFieldSelected = 2;
					}else if(object1 == 7){
						if(game.getMMS().sound == game.getMMS().ON)
							mult.play(0.65f);
						blueX3 = true;
						bluesValue = 3;
					}else if(object1 == 8){
						if(game.getMMS().sound == game.getMMS().ON)
							mult.play(0.65f);
						redX3 = true;
						redsValue = 3;
					}else if(object1 == 9){
						if(game.getMMS().sound == game.getMMS().ON)
							sword.play(0.80f);
						goldShield = true;
						ship.forceFieldSelected = 4;
					}
//					obj[object1]++;
					auxObj = object1;
					object1 = -1;
					objectClock = clock();
					objectClockEnable = true;
					canPlayRetreat = true;
					Tween.call(objectCallback).start(tweenManager);
				}
			}
			
			if(canPlayRetreat && clock() - objectClock > 2000000000f*upObjectsDuration()){
				canPlayRetreat = false;
				if(slow)
					Timer.schedule(new Task(){
						@Override
						public void run(){
							if(game.getMMS().sound == game.getMMS().ON && state != DEAD )
								slowDownReverse.play(0.70f);
						}
					}, 2.20f);
				else if(redShield || blueShield || goldShield)
					Timer.schedule(new Task(){
						@Override
						public void run(){
							if(game.getMMS().sound == game.getMMS().ON && state != DEAD )
								swordReverse.play(0.80f);
						}
					}, 2.475f);
				else if(redToBlue || blueToRed)
					Timer.schedule(new Task(){
						@Override
						public void run(){
							if(game.getMMS().sound == game.getMMS().ON && state != DEAD )
								swapReverse.play(0.9f);
						}
					}, 2.425f);
				else if(blueX2 || blueX3 || redX2 || redX3)
					Timer.schedule(new Task(){
						@Override
						public void run(){
							if(game.getMMS().sound == game.getMMS().ON && state != DEAD )
								multReverse.play(0.65f);
						}
					}, 2.75f);
			}

			if(objectClockEnable && clock() - objectClock > 3000000000f + 2000000000f*upObjectsDuration()){
				redToBlue = false;
				blueToRed = false;
				if(slow){
					slow = false;
					for(Ball ball : balls){
						ball.setVelocity(currentBallVelocity());
						ball.setVelocityChanged(false);
					}
					ballSpawnSpeed = 1;
				}
				if(redShield){
					redShield = false;
					ship.forceFieldSelected = 0;								
				}
				if(blueShield){
					blueShield = false;
					ship.forceFieldSelected = 1;								
				}
				if(goldShield){
					goldShield = false;
					ship.forceFieldSelected = ship.forceFieldSelected2;								
				}
				if(blueX2 || blueX3){
					bluesValue = 1;
					blueX2 = false;
					blueX3 = false;
				}	
				if(redX2 || redX3){
					redsValue = 1;
					redX2 = false;
					redX3 = false;
				}	
				objectClockEnable = false;
			}

			game.batch.begin();

			drawBackground();

			if(state != HELP){
				// draw arrows
				if(first){
					Timer.schedule(new Task(){
						@Override
						public void run(){
							arrowLeft.setPosition(Gdx.graphics.getWidth() / 15, arrowRight.getHeight() * 1.5f + adHeight/2);
							arrowRight.setPosition(Gdx.graphics.getWidth() - arrowRight.getWidth() - Gdx.graphics.getWidth() / 15, arrowRight.getHeight() * 1.5f + adHeight/2);
							first = false;
						}
					}, 0.75f);
				}else if (state != PlayScreen.DEAD && state != DEADLEAVING){
					arrowLeft.setPosition(Gdx.graphics.getWidth() / 15, arrowRight.getHeight() * 1.5f + adHeight/2);
					arrowRight.setPosition(Gdx.graphics.getWidth() - arrowRight.getWidth() - Gdx.graphics.getWidth() / 15, arrowRight.getHeight() * 1.5f + adHeight/2);
				}
				// the bottom arrows give way to the control overlays when those are shown
				if(game.getMMS().controls != game.getMMS().ON && tutorial == null && !debugHideControls){
					arrowLeft.draw(game.batch);
					arrowRight.draw(game.batch);
				}
	
				// once the run is over, the lower counter (the final score) pulses like the GO button
				float blueA = 1f, redA = 1f;
				if(state == DEAD){
					scorePulse += delta;
					float k = 0.5f + 0.5f * MathUtils.sin(scorePulse * 6.0f);
					float a = 0.4f + 0.6f * k;
					if(blues <= reds) blueA = a;
					if(reds <= blues) redA = a;
				}else{
					scorePulse = 0f;
				}
				if(state == DEAD){ redsFont.setColor(1f, 1f, 1f, redA); bluesFont.setColor(1f, 1f, 1f, blueA); }
				//draw score counters
				redsFont.draw(game.batch, Integer.toString(reds),Gdx.graphics.getWidth() - sideInset() - com.spaceship.handlers.FontUtil.bounds(redsFont, Integer.toString(reds)).width, Gdx.graphics.getHeight()/2 + com.spaceship.handlers.FontUtil.bounds(redsFont, Integer.toString(reds)).height/2 + 3*adHeight/4);		
				bluesFont.draw(game.batch, Integer.toString(blues), sideInset(), Gdx.graphics.getHeight()/2 + com.spaceship.handlers.FontUtil.bounds(bluesFont, Integer.toString(blues)).height/2 + 3*adHeight/4);
				if(state == DEAD){ redsFont.setColor(1f, 1f, 1f, 1f); bluesFont.setColor(1f, 1f, 1f, 1f); }
				redsFont.getData().setScale(x, y);
				bluesFont.getData().setScale(x, y);
				if(upRed && reds > 0){
					redsFont3.draw(game.batch, "+" + Integer.toString(reds),redCounter.getX() + 1.25f*redCounter.getWidth() + com.spaceship.handlers.FontUtil.bounds(redsFont3, Integer.toString(game.getMMS().redBalls/10)).width - com.spaceship.handlers.FontUtil.bounds(redsFont3, "+").width, redFont3Height);		
					redsFont3.getData().setScale(x, y);
					if(redsFont3.getColor().a > 0){
						redFont3Height = redFont3Height + 2.25f;
						Tween.set(redsFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, redsFont3.getColor().a - 0.01f).start(tweenManager);
						if(canTweenRedScore){
							if(game.getMMS().sound == game.getMMS().ON)
								addScore.play();
							canTweenRedScore = false;
						}	
					}
					if(reds > 0){
						bluesFont3.draw(game.batch, "+" + Integer.toString(reds), blueCounter.getX() - com.spaceship.handlers.FontUtil.bounds(bluesFont3, "+" + Integer.toString(reds)).width - blueCounter.getWidth()/4, blueFont3Height);		
						bluesFont3.getData().setScale(x, y);
						if(bluesFont3.getColor().a > 0){
							blueFont3Height = blueFont3Height + 2.25f;
							Tween.set(bluesFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, bluesFont3.getColor().a - 0.01f).start(tweenManager);
							if(canTweenBlueScore){
								if(game.getMMS().sound == game.getMMS().ON)
									addScore.play();	
								canTweenBlueScore = false;
							}	
						}
					}
				}
				if(upBlue && blues > 0){
					bluesFont3.draw(game.batch, "+" + Integer.toString(blues), blueCounter.getX() - com.spaceship.handlers.FontUtil.bounds(bluesFont3, "+" + Integer.toString(blues)).width - blueCounter.getWidth()/4, blueFont3Height);		
					bluesFont3.getData().setScale(x, y);
					if(bluesFont3.getColor().a > 0){
						blueFont3Height = blueFont3Height + 2.25f;
						Tween.set(bluesFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, bluesFont3.getColor().a - 0.01f).start(tweenManager);
						if(canTweenBlueScore){
							if(game.getMMS().sound == game.getMMS().ON)
								addScore.play();	
							canTweenBlueScore = false;
						}	
					}
					if(blues > 0){
						redsFont3.draw(game.batch, "+" + Integer.toString(blues),redCounter.getX() + 1.25f*redCounter.getWidth() + com.spaceship.handlers.FontUtil.bounds(redsFont3, Integer.toString(game.getMMS().redBalls/10)).width - com.spaceship.handlers.FontUtil.bounds(redsFont3, "+").width, redFont3Height);		
						redsFont3.getData().setScale(x, y);
						if(redsFont3.getColor().a > 0){
							redFont3Height = redFont3Height + 2.25f;
							Tween.set(redsFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, redsFont3.getColor().a - 0.01f).start(tweenManager);
							if(canTweenRedScore){
								if(game.getMMS().sound == game.getMMS().ON)
									addScore.play();
								canTweenRedScore = false;
							}	
						}
					}
				}
				if(upBoth && reds > 0){
					redsFont3.draw(game.batch, "+" + Integer.toString(reds),redCounter.getX() + 1.25f*redCounter.getWidth() + com.spaceship.handlers.FontUtil.bounds(redsFont3, Integer.toString(game.getMMS().redBalls/10)).width - com.spaceship.handlers.FontUtil.bounds(redsFont3, "+").width, redFont3Height);		
					redsFont3.getData().setScale(x, y);
					if(redsFont3.getColor().a > 0){
						redFont3Height = redFont3Height + 2.25f;
						Tween.set(redsFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, redsFont3.getColor().a - 0.01f).start(tweenManager);
						if(canTweenRedScore){
							if(game.getMMS().sound == game.getMMS().ON)
								addScore.play();
							canTweenRedScore = false;
						}	
					}
					bluesFont3.draw(game.batch, "+" + Integer.toString(blues), blueCounter.getX() - com.spaceship.handlers.FontUtil.bounds(bluesFont3, "+" + Integer.toString(blues)).width - blueCounter.getWidth()/4, blueFont3Height);		
					bluesFont3.getData().setScale(x, y);
					if(bluesFont3.getColor().a > 0){
						blueFont3Height = blueFont3Height + 2.25f;
						Tween.set(bluesFont3, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, bluesFont3.getColor().a - 0.01f).start(tweenManager);
						if(canTweenBlueScore){
							if(game.getMMS().sound == game.getMMS().ON)
								addScore.play();	
							canTweenBlueScore = false;
						}	
					}
				}
	
				drawCatchPopups();
				if(drawLife){
					if(goldShield)
						lifesFont.draw(game.batch, "+2", life1x, life1y);
					else
						lifesFont.draw(game.batch, "+1", life1x, life1y);
					lifesFont.getData().setScale(x, y);
					if(lifesFont.getColor().a > 0){
						life1y = (int) (life1y + 2.5f);
						Tween.set(lifesFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, lifesFont.getColor().a - 0.025f).start(tweenManager);
					}else{
						drawLife = false;
						Tween.set(lifesFont, BitmapFontAccessor.COLOR).target(1f, 1f, 1f, 1f).start(tweenManager);	
					}
				}
	
				// draw pads (behind the ship, so they never cover it)
				if(!debugHideControls && (game.getMMS().controls == game.getMMS().ON || tutorial != null) && state != DEAD && state != DEADLEAVING){
					if(game.getMMS().language == game.getMMS().ON){
						padVerticalLeft.draw(game.batch);
						padVerticalRight.draw(game.batch);
						padHorizontalUp.draw(game.batch);
						padHorizontalDown.draw(game.batch);
					}else{
						padVerticalLeftEsp.draw(game.batch);
						padVerticalRightEsp.draw(game.batch);
						padHorizontalUpEsp.draw(game.batch);
						padHorizontalDownEsp.draw(game.batch);
					}
				}	

				// draw ship
				if(state == PLAY){
					ship.update();
					Fx.update(Gdx.graphics.getDeltaTime());
				}
				ship.render(game.batch);
				{
					float[] sc = shieldColor();
					Sprite shs = ship.shipsSprites[ship.shipSelected];
					Fx.additiveOn(game.batch);
					speedFx.draw(game.batch, shipCenterX(), shipCenterY(), shs.getWidth()*shs.getScaleX(), director.getChargeTime(), sc[0], sc[1], sc[2]);
					Fx.additiveOff(game.batch);
				}
	
				// draw balls
				if(state != PlayScreen.DEAD){
					Fx.additiveOn(game.batch);
					for(Ball ball : dBalls){
						ball.renderTail(game.batch);
					}
					Fx.additiveOff(game.batch);
					for(Ball ball : dBalls){
						ball.render(game.batch);
					}			
					Fx.additiveOn(game.batch);
					for(int h = 0; h < 20; h++){
						redParticles[h].draw(game.batch);
						blueParticles[h].draw(game.batch);
						lifeParticles[h].draw(game.batch);
						objectsParticles[h].draw(game.batch);
					}
					Fx.draw(game.batch);
					drawHitRings(Gdx.graphics.getDeltaTime());
					Fx.additiveOff(game.batch);
					for(int h = 0; h < 5; h++){
						redWrong[h].draw(game.batch);
						blueWrong[h].draw(game.batch);
					}
				}else{
					// game over: the ship's pieces, the burst of embers, shockwaves and a flash where the ship was
					float ddt = Gdx.graphics.getDeltaTime()*deathSlow();
					drawShipPieces(ddt);
					Fx.additiveOn(game.batch);
					Fx.draw(game.batch);
					drawHitRings(ddt);
					if(deathTime < 0.7f){
						float ft = deathTime/0.7f, fa = (1f - ft)*(1f - ft);
						float fs = fxy(1500f)*(0.35f + 0.65f*ft);
						game.batch.setColor(deathColor[0], deathColor[1], deathColor[2], fa*0.8f);
						game.batch.draw(Fx.glow(), deathX - fs/2, deathY - fs/2, fs, fs);
						fs *= 0.55f;
						game.batch.setColor(1f, 1f, 1f, fa);
						game.batch.draw(Fx.glow(), deathX - fs/2, deathY - fs/2, fs, fs);
					}
					Fx.additiveOff(game.batch);
				}
	
				drawLifeMeter();
	
				// held power-ups: badges that travel with the ship (they used to sit in rings in the top-left corner)
				drawPowerBadges(Gdx.graphics.getDeltaTime());
	
				if(state == PlayScreen.DEAD){
					bHome.draw(game.batch);
					bRetry.draw(game.batch);
					bShare.draw(game.batch);
					if(Main.canExit())
						bExit.draw(game.batch);
					if(game.getMMS().language == game.getMMS().ON){
						greysFont.draw(game.batch, "    New    \nHighScore!", (Gdx.graphics.getWidth()/2 - com.spaceship.handlers.FontUtil.bounds(greysFont, "HighScore!").width/2),
							Gdx.graphics.getHeight() - (Gdx.graphics.getHeight()/2 - 2f*bExit.getHeight() - Gdx.graphics.getHeight()/10)/2 + 3*adHeight/4);
					
						greysFont2.draw(game.batch, "Best Score: " + bestScore, (Gdx.graphics.getWidth() - com.spaceship.handlers.FontUtil.bounds(greysFont2, "Best Score: " + bestScore).width)/2, 
								Gdx.graphics.getHeight()/10 + 3*adHeight/4);
					}else{
						greysFont.draw(game.batch, "     Nueva   \nMejor Marca!", (Gdx.graphics.getWidth()/2 - com.spaceship.handlers.FontUtil.bounds(greysFont, "Mejor Marca!").width/2),
								Gdx.graphics.getHeight() - (Gdx.graphics.getHeight()/2 - 2f*bExit.getHeight() - Gdx.graphics.getHeight()/10)/2 + 3*adHeight/4);
						greysFont2.draw(game.batch, "Mejor Marca: " + bestScore, (Gdx.graphics.getWidth() - com.spaceship.handlers.FontUtil.bounds(greysFont2, "Mejor Marca: " + bestScore).width)/2, 
								Gdx.graphics.getHeight()/10 + 3*adHeight/4);
					}
					greysFont.getData().setScale(x, y);
					// the counter row is the main menu's own (same orbs, same animation, same spacing); the animation clock only runs by itself while playing
					if(state == DEAD || state == DEADLEAVING)
						Fx.update(Gdx.graphics.getDeltaTime()*deathSlow());
					MainMenuScreen mm = game.getMMS();
					String blueText = null, redText = null;
					if(changeRedScore){
						redText = String.valueOf(mm.redBalls + reds);
						blueText = String.valueOf(mm.blueBalls + reds);
					}
					if(changeBlueScore){
						blueText = String.valueOf(mm.blueBalls + blues);
						redText = String.valueOf(mm.redBalls + blues);
					}
					if(changeBothScore){
						blueText = String.valueOf(mm.blueBalls + blues);
						redText = String.valueOf(mm.redBalls + reds);
					}
					mm.drawBlueRedRow(game.batch, blueText, redText, mm.getCounterBaseY(), blueCounter.getColor().a);
				}
	
			}
			//draw play/pause
			if(state == PLAY){
				if(!objectClockEnable && tutorial == null)
					bPause.draw(game.batch);
				else
					bPauseCant.draw(game.batch);
			}else if(state == PAUSE){
				cover.draw(game.batch);
				bPlay.draw(game.batch);
				bHome2.draw(game.batch);
				bRetry2.draw(game.batch);
				if(Main.canExit())
					bExit2.draw(game.batch);
				bHelp.draw(game.batch);
				if(game.getMMS().vibration == game.getMMS().ON)
					bVibrationOn.draw(game.batch);
				else
					bVibrationOff.draw(game.batch);
				if(game.getMMS().controls == game.getMMS().ON)
					bControlsOn.draw(game.batch);
				else
					bControlsOff.draw(game.batch);
				if(game.getMMS().sound == game.getMMS().ON)
					bSoundOn.draw(game.batch);
				else
					bSoundOff.draw(game.batch);
			}	
			
			if(state == DEADLEAVING){
				bNo.draw(game.batch);
				bYes.draw(game.batch);
				if(game.getMMS().language == game.getMMS().ON)
					bQuestionEN.draw(game.batch);
				else
					bQuestionES.draw(game.batch);
			}else if(state == PAUSELEAVING){
				cover.draw(game.batch);
				bNo.draw(game.batch);
				bYes.draw(game.batch);
				if(game.getMMS().language == game.getMMS().ON)
					bQuestionEN.draw(game.batch);
				else
					bQuestionES.draw(game.batch);
			}
			
//			effect.draw(game.batch, delta);

			if(tutorial != null && state == PLAY)
				tutorial.draw(game.batch, greysFont);

			game.batch.end();

			stageHelp.act(delta);
			stageHelp.draw();

			if(state == PLAY){
				// the speed director owns the run's speed, the spawn rate and the charge-up before each speed tier
				if(tutorial != null)
					tutorial.update(Gdx.graphics.getDeltaTime());
				else
					updateSpeedDirector();

				// move the balls, remove any that hit the ship
				Iterator<Ball> iter = dBalls.iterator();
				while (iter.hasNext()){
					Ball ball = iter.next();
					ball.moveBall();
					if(shouldRemoveBall(ball)){
						iter.remove();
						ball.setPosition(MathUtils.random((fx(20) + fy(20))/2, Gdx.graphics.getWidth() - (fx(20) + fy(20))/2),
								Gdx.graphics.getHeight() + fxy(20));
						ball.reset();
					}	
				}
			}

		}
	}

	@Override
	public void resize(int width, int height) {
	}

	private void spawnBall(){
		if(firstBall){
			if(firstBallHelper){
				firstBallHelper = false;
				Timer.schedule(new Task(){
					@Override
					public void run(){
						if(!balls[ballToAdd].taken){
							balls[ballToAdd].setVelocity(currentBallVelocity());
							dBalls.add(balls[ballToAdd]);
							balls[ballToAdd].taken = true;
						}	
						ballToAdd++;
						lastBallTime = clock();
						firstBall = false;
					}
				}, 0.80f);
			}else {}
		}else{
			if(!balls[ballToAdd].taken){
				balls[ballToAdd].setVelocity(currentBallVelocity());
				dBalls.add(balls[ballToAdd]);
				balls[ballToAdd].taken = true;
			}	
			if(ballToAdd < balls.length-1)
				ballToAdd++;
			else{
				ballToAdd = 0;
			}	
			lastBallTime = clock();
		}
	}

	// ---- upgrades as this run sees them ----
	// The guided first run is scripted around a new player's ship (3 energy cells with 2 filled, one power-up slot, no
	// starting power-ups, the shortest power-up time, the slowest ship), so a run that starts with the tutorial ignores
	// every upgrade, from its first frame to its game over.
	private boolean freshInstallRun;
	private int upObjectStart(){ return freshInstallRun ? 0 : game.getMMS().objectStart; }
	private int upObjectsSlots(){ return freshInstallRun ? 1 : game.getMMS().objectsSlots; }
	private int upEnergyStart(){ return freshInstallRun ? 2 : game.getMMS().energyStart; }
	private int upEnergyMeter(){ return freshInstallRun ? 3 : game.getMMS().energyMeter; }
	private int upObjectsDuration(){ return freshInstallRun ? 1 : game.getMMS().objectsDuration; }

	// ---- held power-ups, shown as badges that travel with the ship ----
	// They sit in a row just under the shield: slot 1 (the next one to use, or the one in use) at its lower right, the
	// largest, and any others side by side to its right (the row slides left when the ship is near the right edge). Close to where the player is looking, and clear of the orbs,
	// which arrive from above.
	private static final float PU_FLY = 0.75f, PU_LAND = 0.28f, PU_LABEL = 1.4f;
	/** badge centres relative to the ship's centre, and badge sizes, all in shield radii */
	private static final float[] PU_DX = { 0.85f, 1.58f, 2.24f }, PU_DY = { -1.45f, -1.45f, -1.45f }, PU_SIZE = { 0.7f, 0.56f, 0.56f };
	private static final float[] PU_PURPLE = { 0.8f, 0.5f, 1f };
	private static final String[] PU_NAMES_EN = { "Blue to red", "Red to blue", "Blue x2", "Red x2", "Slow motion", "Blue shield", "Red shield", "Blue x3", "Red x3", "Gold shield" };
	private static final String[] PU_NAMES_ES = { "Azul a rojo", "Rojo a azul", "Azul x2", "Rojo x2", "C\u00e1mara lenta", "Escudo azul", "Escudo rojo", "Azul x3", "Rojo x3", "Escudo dorado" };
	private final float[] puFlyT = { 9f, 9f, 9f }, puLandT = { 9f, 9f, 9f }, puFromX = new float[3], puFromY = new float[3], puSwing = new float[3];
	private final boolean[] puCaught = new boolean[3];
	private float puLabelT = 9f, puClock;
	/** 0..1: how far the waiting badges have moved aside for the countdown lights */
	private float puGap;
	private int puLabelType, puPrevSlot1 = -1;
	private Sprite puTutBox;

	/** a power-up orb was caught: its icon flies from the orb to its badge and its name pops up */
	private void powerPickup(int slot, int type, Ball ball){
		puFlyT[slot] = 0f;
		puCaught[slot] = true;
		puFromX[slot] = ball.getPosition().x;
		puFromY[slot] = ball.getPosition().y;
		// it swings out to one side on its way down (away from the ship's middle, so it sweeps around the shield)
		puSwing[slot] = (ball.getPosition().x >= shipCenterX() ? 1f : -1f)*MathUtils.random(1.6f, 2.3f);
		puLabelT = 0f;
		puLabelType = type;
	}

	private float puDockX(int slot){
		float R = ship.getRadius();
		// keep the whole row on screen: when the last held badge would cross the right edge, the row slides left
		int last = object3 != -1 ? 2 : object2 != -1 ? 1 : 0;
		float right = shipCenterX() + (PU_DX[last] + PU_SIZE[last]*0.7f)*R;
		// while a power-up is in use its countdown lights circle it: the waiting badges move over to make room
		float gap = puGap*PU_SIZE[0]*0.34f*R;
		float slide = Math.min(0f, Gdx.graphics.getWidth() - fxy(6f) - right - gap);
		return shipCenterX() + PU_DX[slot]*R + slide + (slot > 0 ? gap : 0f);
	}
	private float puDockY(int slot){ return shipCenterY() + PU_DY[slot]*ship.getRadius(); }

	/**
	 * A power-up's icon with a small animation that says what it does:
	 *   0, 1    colour change: a spark travels from the first orb to the second, changing colour on the way
	 *   2, 3    x2: the orbs beat twice, with two sparks circling          7, 8    x3: three beats, three sparks
	 *   4       slow motion: the hourglass turns over, then sand trickles down
	 *   5, 6, 9 shields: the shield spins once on its vertical axis every few seconds, over a breathing halo
	 * (cx, cy) is the centre, size the side of the icon's square, t a clock in seconds; not animated = the plain icon.
	 */
	private void drawPowerIcon(com.badlogic.gdx.graphics.g2d.TextureRegion icon, int type, float cx, float cy, float size, float a, float t, boolean animated){
		float[] blue = HIT_COLORS[0], red = HIT_COLORS[1], gold = HIT_COLORS[2];
		boolean multiplier = type == 2 || type == 3 || type == 7 || type == 8;
		float rot = 0f, sc = 1f, scX = 1f;
		float turnCycle = t % 2.6f;
		boolean shield = type == 5 || type == 6 || type == 9;
		// the shield's point makes it look as if it sat high in its ring: it is drawn a little lower
		if(shield) cy -= size*0.035f;
		if(!animated){
			game.batch.setColor(1f, 1f, 1f, a);
			game.batch.draw(icon, cx - size/2, cy - size/2, size, size);
			return;
		}
		if(type == 4){
			float k = Math.min(1f, turnCycle/0.5f);
			k = k*k*(3f - 2f*k);
			rot = 180f*((int)(t/2.6f) + k);
		}else if(shield){
			// one full turn, easing in and out, then a rest (the shield is symmetric, so its back looks like its front)
			float k = Math.min(1f, turnCycle/0.8f);
			k = k*k*(3f - 2f*k);
			scX = MathUtils.cos(k*MathUtils.PI2);
		}else if(multiplier){
			int beats = type <= 3 ? 2 : 3;
			float bt = (t % 1.9f)/0.2f;
			if(bt < beats) sc = 1f + 0.17f*MathUtils.sin((bt - (int)bt)*MathUtils.PI);
		}
		game.batch.setColor(1f, 1f, 1f, a);
		game.batch.draw(icon, cx - size/2, cy - size/2, size/2, size/2, size, size, sc*scX, sc, rot);
		Fx.additiveOn(game.batch);
		if(type == 0 || type == 1){
			float[] from = type == 0 ? blue : red, to = type == 0 ? red : blue;
			float p = (t*0.85f) % 1f, bell = MathUtils.sin(p*MathUtils.PI);
			float gs = size*(0.10f + 0.10f*bell);
			game.batch.setColor(from[0] + (to[0] - from[0])*p, from[1] + (to[1] - from[1])*p, from[2] + (to[2] - from[2])*p, a*bell);
			game.batch.draw(Fx.glow(), cx + (-0.17f + 0.34f*p)*size - gs/2, cy - gs/2, gs, gs);
			// the orb it leaves dims as the one it reaches lights up
			float hs = size*0.30f;
			game.batch.setColor(from[0], from[1], from[2], a*0.4f*(1f - p));
			game.batch.draw(Fx.glow(), cx - 0.17f*size - hs/2, cy - hs/2, hs, hs);
			game.batch.setColor(to[0], to[1], to[2], a*0.4f*p);
			game.batch.draw(Fx.glow(), cx + 0.17f*size - hs/2, cy - hs/2, hs, hs);
		}else if(multiplier){
			float[] c = (type == 2 || type == 7) ? blue : red;
			int n = type <= 3 ? 2 : 3;
			float gs = size*0.085f;
			for(int i = 0; i < n; i++){
				float ang = t*150f + i*360f/n;
				game.batch.setColor(c[0] + (1f - c[0])*0.5f, c[1] + (1f - c[1])*0.5f, c[2] + (1f - c[2])*0.5f, a*0.95f);
				game.batch.draw(Fx.glow(), cx + MathUtils.cosDeg(ang)*size*0.27f - gs/2, cy + size*0.03f + MathUtils.sinDeg(ang)*size*0.23f - gs/2, gs, gs);
			}
		}else if(type == 4){
			if(turnCycle > 0.55f){
				// grains falling through the neck
				float gs = size*0.045f;
				for(int i = 0; i < 3; i++){
					float q = ((turnCycle - 0.55f)*1.6f + i/3f) % 1f;
					game.batch.setColor(1f, 0.95f, 0.8f, a*0.9f*(1f - q));
					game.batch.draw(Fx.glow(), cx - gs/2, cy + size*(0.02f - 0.13f*q) - gs/2, gs, gs);
				}
			}
		}else{
			float[] c = type == 5 ? blue : type == 6 ? red : gold;
			float hs = size*0.72f;
			game.batch.setColor(c[0], c[1], c[2], a*(0.14f + 0.14f*MathUtils.sin(t*3f)));
			game.batch.draw(Fx.glow(), cx - hs/2, cy - hs/2, hs, hs);
		}
		Fx.additiveOff(game.batch);
	}

	private void drawPowerBadges(float dt){
		if(puTutBox == null) puTutBox = new Sprite(ring1);
		float R = ship.getRadius();
		// where the tutorial points when it says "use it"
		float tb = PU_SIZE[0]*R*1.3f;
		puTutBox.setBounds(puDockX(0) - tb/2, puDockY(0) - tb/2, tb, tb);
		if(state == DEAD || state == DEADLEAVING) return;
		boolean running = state == PLAY;
		if(dt > 0.05f) dt = 0.05f;
		if(running) puClock += dt;
		boolean active = objectClockEnable;
		puGap += ((active ? 1f : 0f) - puGap)*Math.min(1f, dt*10f);
		int[] type = { active ? auxObj : object1, object2, object3 };
		Sprite[][] icons = { objectsSprites1, objectsSprites2, objectsSprites3 };

		// slot 1 just got a usable power-up without a pickup (the next one moved up): it slides over from slot 2
		if(object1 != -1 && puPrevSlot1 == -1){
			if(puFlyT[0] >= PU_FLY){
				puFlyT[0] = PU_FLY*0.55f;		// a short hop, not the long flight of a catch
				puCaught[0] = false;
				puSwing[0] = 0f;
				puFromX[0] = puDockX(1);
				puFromY[0] = puDockY(1);
			}
		}
		puPrevSlot1 = object1;
		for(int sl = 2; sl >= 0; sl--){
			int ty = type[sl];
			if(ty < 0 || ty >= icons[sl].length) continue;
			float a = icons[sl][ty].getColor().a;
			boolean inUse = sl == 0 && active;
			if(inUse) a = 0.6f + 0.4f*a;		// the icon keeps the beat of the countdown ticks without ever vanishing
			if(a <= 0.02f) continue;
			float d = PU_SIZE[sl]*R;
			float px = puDockX(sl), py = puDockY(sl);
			boolean flying = puFlyT[sl] < PU_FLY;
			if(flying){
				if(running) puFlyT[sl] += dt;
				float t = Math.min(1f, puFlyT[sl]/PU_FLY);
				// the catch: the icon bursts out of the orb large and bright, swings out around the shield on a curve and
				// dives into its place, shedding sparks all the way
				float e = t*t*(3f - 2f*t);
				float cxp = (puFromX[sl] + px)/2 + puSwing[sl]*R, cyp = Math.max(puFromY[sl], py) + (puCaught[sl] ? 0.9f*R : 0f);
				float u1 = 1f - e;
				float bx = u1*u1*puFromX[sl] + 2f*u1*e*cxp + e*e*px, by = u1*u1*puFromY[sl] + 2f*u1*e*cyp + e*e*py;
				px = bx; py = by;
				if(puCaught[sl]){
					d *= 1f + 1.1f*(1f - e) + 0.25f*MathUtils.sin(t*MathUtils.PI);
					if(running){
						float u = fxy(1);
						for(int k = 0; k < 2; k++){
							float white = MathUtils.random(0f, 0.6f);
							Fx.emit(px + MathUtils.random(-d, d)*0.25f, py + MathUtils.random(-d, d)*0.25f, MathUtils.random(-60f, 60f)*u, MathUtils.random(-60f, 60f)*u,
									MathUtils.random(0.3f, 0.6f), MathUtils.random(9f, 18f)*u,
									PU_PURPLE[0] + (1f - PU_PURPLE[0])*white, PU_PURPLE[1] + (1f - PU_PURPLE[1])*white, PU_PURPLE[2] + (1f - PU_PURPLE[2])*white);
						}
					}
				}
				if(puFlyT[sl] >= PU_FLY){
					// it lands: a ring and a puff of sparks, and the badge bounces
					puLandT[sl] = 0f;
					if(puCaught[sl]){
						hitRing(puDockX(sl), puDockY(sl), fxy(150f), PU_PURPLE);
						embers(puDockX(sl), puDockY(sl), 12, 330f, PU_PURPLE, 0.6f);
					}
				}
			}else if(puLandT[sl] < PU_LAND){
				if(running) puLandT[sl] += dt;
				d *= 1f + 0.35f*MathUtils.sin(Math.min(1f, puLandT[sl]/PU_LAND)*MathUtils.PI);
			}
			{
				// the badge glows, brighter in slow pulses (and strongly while it flies in)
				float gl = 0.5f + 0.5f*MathUtils.sin(puClock*3.2f + sl*2f);
				Fx.additiveOn(game.batch);
				game.batch.setColor(0.8f, 0.5f, 1f, a*(flying && puCaught[sl] ? 0.75f : sl == 0 ? 0.2f + 0.18f*gl : 0.14f));
				game.batch.draw(Fx.glow(), px - d*1.05f, py - d*1.05f, d*2.1f, d*2.1f);
				Fx.additiveOff(game.batch);
			}
			// a dark cushion so the icon reads over any galaxy, then its ring and the icon
			game.batch.setColor(0f, 0f, 0f, 0.6f*a);
			game.batch.draw(Fx.glow(), px - d*0.85f, py - d*0.85f, d*1.7f, d*1.7f);
			game.batch.setColor(1f, 1f, 1f, 0.9f*a);
			game.batch.draw(ring1, px - d*0.62f, py - d*0.62f, d*1.24f, d*1.24f);
			// the icon, alive in its own way (see drawPowerIcon); the art has a wide empty margin, so it is drawn larger
			// than the ring
			// only the first badge (the one in use, or the next to be used) is animated; the others wait still
			drawPowerIcon(icons[sl][ty], ty, px, py, d*1.6f, a, puClock, sl == 0);
			if(inUse){
				// time left: a ring of lights around the badge going out one by one, turning red near the end
				float total = 3f + 2f*upObjectsDuration();
				float left = MathUtils.clamp(1f - (clock() - objectClock)/1e9f/total, 0f, 1f);
				int n = 26, lit = MathUtils.ceil(left*n);
				boolean ending = left < 0.3f;
				float ds = d*0.17f;
				Fx.additiveOn(game.batch);
				for(int i = 0; i < lit; i++){
					float ang = 90f - i*360f/n;
					float dx = MathUtils.cosDeg(ang)*d*0.72f, dy = MathUtils.sinDeg(ang)*d*0.72f;
					if(ending) game.batch.setColor(1f, 0.3f, 0.3f, 0.95f);
					else game.batch.setColor(0.85f, 0.6f, 1f, 0.95f);
					game.batch.draw(Fx.glow(), px + dx - ds/2, py + dy - ds/2, ds, ds);
				}
				Fx.additiveOff(game.batch);
			}else if(sl == 0 && tutorial == null){
				// ready to use: a soft breathing halo
				float br = 0.5f + 0.5f*MathUtils.sin(puClock*4f);
				Fx.additiveOn(game.batch);
				game.batch.setColor(0.8f, 0.5f, 1f, (0.18f + 0.22f*br)*a);
				game.batch.draw(Fx.glow(), px - d*0.9f, py - d*0.9f, d*1.8f, d*1.8f);
				Fx.additiveOff(game.batch);
			}
		}
		game.batch.setColor(1f, 1f, 1f, 1f);

		// the name of the power-up just caught, rising above the ship
		if(puLabelT < PU_LABEL && tutorial == null){
			if(running) puLabelT += dt;
			float t = Math.min(1f, puLabelT/PU_LABEL);
			String name = (english() ? PU_NAMES_EN : PU_NAMES_ES)[puLabelType];
			float sx = greysFont.getData().scaleX, sy = greysFont.getData().scaleY;
			greysFont.getData().setScale(x*0.42f, y*0.42f);
			float tw = com.spaceship.handlers.FontUtil.bounds(greysFont, name).width;
			float lx = MathUtils.clamp(shipCenterX() - tw/2, fxy(12f), Gdx.graphics.getWidth() - tw - fxy(12f));
			float fade = t < 0.12f ? t/0.12f : t > 0.7f ? (1f - t)/0.3f : 1f;
			// this font's own alpha is what hides and shows "New HighScore!" at game over: put it back exactly as it was
			com.badlogic.gdx.graphics.Color fc = greysFont.getColor();
			float fr = fc.r, fg = fc.g, fb = fc.b, fa = fc.a;
			greysFont.setColor(1f, 1f, 1f, fade);
			// just above the shield, under the tap area's own label
			greysFont.draw(game.batch, name, lx, shipCenterY() + R*(1.42f + 0.2f*t));
			greysFont.setColor(fr, fg, fb, fa);
			greysFont.getData().setScale(sx, sy);
		}
	}

	// catch and miss feedback: shockwave rings at the hit point, bursts of embers in the orb's colour, and a screen shake
	private static final int HIT_RINGS = 8;
	private static final float HIT_RING_LIFE = 0.5f, SHAKE_LIFE = 0.32f;
	private static final float[][] HIT_COLORS = { { 0.25f, 0.85f, 1f }, { 1f, 0.25f, 0.4f }, { 1f, 0.8f, 0.25f }, { 0.75f, 0.4f, 1f } };
	private final float[] hrX = new float[HIT_RINGS], hrY = new float[HIT_RINGS], hrT = new float[HIT_RINGS], hrSize = new float[HIT_RINGS];
	private final float[][] hrColor = new float[HIT_RINGS][];
	private int hrNext;
	private float shakeTime = 9f, shakePower;

	private void hitRing(float x, float y, float size, float[] c){
		hrX[hrNext] = x; hrY[hrNext] = y; hrT[hrNext] = 0f; hrSize[hrNext] = size; hrColor[hrNext] = c;
		hrNext = (hrNext + 1) % HIT_RINGS;
	}

	private void embers(float x, float y, int n, float speed, float[] c, float whiteMax){
		float u = fxy(1);
		for(int i = 0; i < n; i++){
			float ang = MathUtils.random(MathUtils.PI2), sp = MathUtils.random(0.3f, 1f)*speed*u;
			float white = MathUtils.random(0f, whiteMax);
			Fx.emit(x, y, MathUtils.cos(ang)*sp, MathUtils.sin(ang)*sp, MathUtils.random(0.3f, 0.6f), MathUtils.random(8f, 17f)*u,
					c[0] + (1f - c[0])*white, c[1] + (1f - c[1])*white, c[2] + (1f - c[2])*white);
		}
	}

	/**
	 * An orb was caught (kind 0 = blue, 1 = red, 2 = gold energy, 3 = purple power-up): the shield takes it in like water
	 * takes a drop. Ripples run around the shield from where it landed while its light sinks in (drawn by the ship), and
	 * a small crown of droplets splashes up from the surface.
	 */
	private void catchFx(Ball ball, int kind){
		float bx = ball.getPosition().x, by = ball.getPosition().y;
		float[] c = HIT_COLORS[kind];
		ship.shieldAbsorb(bx, by, c[0], c[1], c[2]);
		// the splash: droplets thrown up and out along the surface on both sides of the landing point
		float sx = shipCenterX(), sy = shipCenterY();
		float nx = bx - sx, ny = by - sy, len = (float)Math.sqrt(nx*nx + ny*ny) + 0.001f;
		nx /= len; ny /= len;
		float u = fxy(1);
		int n = kind >= 2 ? 12 : 8;
		for(int i = 0; i < n; i++){
			float side = (i % 2 == 0 ? 1f : -1f)*MathUtils.random(60f, 300f)*u;
			float up = MathUtils.random(90f, 330f)*u;
			float white = MathUtils.random(0.1f, 0.6f);
			Fx.emit(bx, by, nx*up - ny*side, ny*up + nx*side, MathUtils.random(0.28f, 0.5f), MathUtils.random(7f, 13f)*u,
					c[0] + (1f - c[0])*white, c[1] + (1f - c[1])*white, c[2] + (1f - c[2])*white);
		}
	}

	/** an orb of the wrong colour hit the shield: a harsher double ring in its colour and white-hot debris */
	private void missFx(Ball ball){
		float bx = ball.getPosition().x, by = ball.getPosition().y;
		float[] c = HIT_COLORS[ball.getType() == Ball.B_BLUE ? 0 : 1];
		hitRing(bx, by, fxy(110f), c);
		hitRing(bx, by, fxy(180f), c);
		embers(bx, by, 16, 600f, c, 1f);
	}

	private static final float DEATH_SLOW = 1.1f;
	private float deathTime = 9f, deathX, deathY;
	private float[] deathColor = { 1f, 1f, 1f };

	// the ship's pieces after the final hit: the ship picture cut into a grid, each piece thrown outward and spinning
	private static final int FRAG_COLS = 5, FRAG_ROWS = 7, FRAGS = FRAG_COLS*FRAG_ROWS;
	private static final float FRAG_LIFE = 1.5f;
	private final float[] fgX = new float[FRAGS], fgY = new float[FRAGS], fgVx = new float[FRAGS], fgVy = new float[FRAGS], fgRot = new float[FRAGS], fgSpin = new float[FRAGS];
	private float fragAge = 9f, fragW, fragH;
	private Texture fragTex;
	private int fragSrcX, fragSrcY, fragSrcW, fragSrcH;

	/** time scale after the final hit: a crawl at first, easing back to normal speed */
	private float deathSlow(){
		if(deathTime >= DEATH_SLOW) return 1f;
		if(deathTime < 0.35f) return 0.16f;
		float t = (deathTime - 0.35f)/(DEATH_SLOW - 0.35f);
		return 0.16f + 0.84f*t*t;
	}

	/** the final hit: the ship shatters into its pieces with a flash, embers and shockwaves, and every orb still on screen pops */
	private void deathFx(){
		deathTime = 0f;
		deathX = shipCenterX();
		deathY = shipCenterY();
		float u = fxy(1);
		float[] c = deathColor = shieldColor();
		hitRing(deathX, deathY, fxy(420f), c);
		hitRing(deathX, deathY, fxy(760f), new float[]{1f, 1f, 1f});
		hitRing(deathX, deathY, fxy(1150f), c);
		// hot embers in the shield's colour, then slower orange sparks
		for(int i = 0; i < 90; i++){
			float ang = MathUtils.random(MathUtils.PI2), sp = MathUtils.random(250f, 1500f)*u, white = MathUtils.random(0f, 0.8f);
			Fx.emit(deathX, deathY, MathUtils.cos(ang)*sp, MathUtils.sin(ang)*sp, MathUtils.random(0.5f, 1.1f), MathUtils.random(14f, 34f)*u,
					c[0] + (1f - c[0])*white, c[1] + (1f - c[1])*white, c[2] + (1f - c[2])*white);
		}
		for(int i = 0; i < 40; i++){
			float ang = MathUtils.random(MathUtils.PI2), sp = MathUtils.random(120f, 700f)*u;
			Fx.emit(deathX, deathY, MathUtils.cos(ang)*sp, MathUtils.sin(ang)*sp, MathUtils.random(0.7f, 1.4f), MathUtils.random(10f, 22f)*u, 1f, MathUtils.random(0.45f, 0.8f), 0.2f);
		}
		for(Ball ball : dBalls){
			float bx = ball.getPosition().x, by = ball.getPosition().y;
			if(bx < 0 || bx > Gdx.graphics.getWidth() || by < 0 || by > Gdx.graphics.getHeight()) continue;
			int t = ball.getType();
			float[] bc = HIT_COLORS[t == Ball.B_BLUE ? 0 : t == Ball.B_RED ? 1 : t == Ball.B_LIFE ? 2 : 3];
			hitRing(bx, by, fxy(70f), bc);
			embers(bx, by, 9, 380f, bc, 0.4f);
		}
		// cut the ship picture into pieces
		Sprite sp = ship.shipsSprites[ship.shipSelected];
		fragTex = sp.getTexture();
		fragSrcX = sp.getRegionX(); fragSrcY = sp.getRegionY(); fragSrcW = sp.getRegionWidth(); fragSrcH = sp.getRegionHeight();
		float w = sp.getWidth()*sp.getScaleX(), h = sp.getHeight()*sp.getScaleY();
		fragW = w/FRAG_COLS; fragH = h/FRAG_ROWS;
		for(int r = 0; r < FRAG_ROWS; r++){
			for(int col = 0; col < FRAG_COLS; col++){
				int i = r*FRAG_COLS + col;
				float ox = (col + 0.5f)*fragW - w/2, oy = h/2 - (r + 0.5f)*fragH;
				fgX[i] = deathX + ox; fgY[i] = deathY + oy;
				float len = (float)Math.sqrt(ox*ox + oy*oy) + 0.001f;
				float ang = MathUtils.atan2(oy, ox) + MathUtils.random(-0.5f, 0.5f), spd = MathUtils.random(160f, 620f)*u*(0.6f + len/(h/2));
				fgVx[i] = MathUtils.cos(ang)*spd; fgVy[i] = MathUtils.sin(ang)*spd;
				fgRot[i] = 0f; fgSpin[i] = MathUtils.random(180f, 720f)*(MathUtils.randomBoolean() ? 1f : -1f);
			}
		}
		fragAge = 0f;
	}

	/** the ship's pieces flying apart, tumbling and fading (normal blending, call outside additiveOn/Off) */
	private void drawShipPieces(float dt){
		if(fragAge >= FRAG_LIFE || fragTex == null) return;
		fragAge += dt;
		float t = Math.min(1f, fragAge/FRAG_LIFE);
		float alpha = 1f - t*t, drag = 1f - Math.min(1f, dt*1.1f);
		int sw = fragSrcW/FRAG_COLS, sh = fragSrcH/FRAG_ROWS;
		for(int pass = 0; pass < 2; pass++){
			// second pass: the pieces glow white-hot for the first moments
			if(pass == 1){
				if(fragAge > 0.5f) break;
				Fx.additiveOn(game.batch);
				game.batch.setColor(1f, 1f, 1f, (1f - fragAge/0.5f)*0.9f);
			}else
				game.batch.setColor(1f, 1f, 1f, alpha);
			for(int i = 0; i < FRAGS; i++){
				if(pass == 0){
					fgX[i] += fgVx[i]*dt; fgY[i] += fgVy[i]*dt;
					fgVx[i] *= drag; fgVy[i] *= drag;
					fgRot[i] += fgSpin[i]*dt;
				}
				game.batch.draw(fragTex, fgX[i] - fragW/2, fgY[i] - fragH/2, fragW/2, fragH/2, fragW, fragH, 1f, 1f, fgRot[i],
						fragSrcX + (i % FRAG_COLS)*sw, fragSrcY + (i/FRAG_COLS)*sh, sw, sh, false, false);
			}
			if(pass == 1) Fx.additiveOff(game.batch);
		}
		game.batch.setColor(1f, 1f, 1f, 1f);
	}

	private void hitShake(float power){
		if(shakeTime < SHAKE_LIFE) power = Math.max(power, shakePower*(1f - shakeTime/SHAKE_LIFE));
		shakePower = power;
		shakeTime = 0f;
	}

	/** call between Fx.additiveOn/Off */
	private void drawHitRings(float dt){
		for(int i = 0; i < HIT_RINGS; i++){
			if(hrColor[i] == null || hrT[i] >= HIT_RING_LIFE) continue;
			if(state == PLAY || state == DEAD) hrT[i] += dt;
			float t = Math.min(1f, hrT[i]/HIT_RING_LIFE);
			float grow = 1f - (1f - t)*(1f - t);		// fast out, easing to a stop
			float size = hrSize[i]*(0.35f + 0.9f*grow);
			float[] c = hrColor[i];
			game.batch.setColor(c[0], c[1], c[2], (1f - t)*(1f - t)*0.85f);
			game.batch.draw(Fx.ring(), hrX[i] - size/2, hrY[i] - size/2, size, size);
		}
	}

	public boolean shouldRemoveBall(Ball ball){
		boolean hit = false;
		if(ship.getCircle().overlaps(ball.getCircle())){	
			hit = true;
			ship.shieldImpact(ball.getPosition().x, ball.getPosition().y);
			if(ship.getState() == Spaceship.STATE_BLUE || ship.getState() == Spaceship.STATE_BLUERED){
				if (ball.getType() == Ball.B_BLUE){
					if(game.getMMS().sound == game.getMMS().ON)
						absorb.play(0.90f);
					if(ship.getState() == Spaceship.STATE_BLUE)
						ship.tweenBlueFF();
					else
						ship.tweenBlueRedFF();
					blues = blues + bluesValue;
						addCatchPopup(ball, bluesValue, true);
						catchFx(ball, 0);
					for(int h = 0; h < 5; h++){
						blueParticles[h + blueP].setPosition(ball.getPosition().x, ball.getPosition().y);
						blueParticles[h + blueP].setColor(1f, 1f, 1f, 1f);
						d = MathUtils.random(0, 1);
						if(d == 0) xx = MathUtils.random(-45, -25);
						else xx = MathUtils.random(25, 45);
						d = MathUtils.random(0, 1);
						if(d == 0) yy = MathUtils.random(-45, -25);
						else yy = MathUtils.random(25, 45);
						Tween.to(blueParticles[h + blueP], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
						Tween.to(blueParticles[h + blueP], SpriteAccessor.POS_XY, 0.35f).
						target(blueParticles[h + blueP].getX() + xx, blueParticles[h + blueP].getY() + yy).start(tweenManager);
					}
					if(blueP != 15)	blueP = blueP + 5;
					else blueP = 0;					
				}else if(ball.getType() == Ball.B_RED){
					if(game.getMMS().vibration == game.getMMS().ON)
						Gdx.input.vibrate(75);
					if(game.getMMS().sound == game.getMMS().ON)
						if(ship.getState() == Spaceship.STATE_BLUE)
							error.play(0.85f);
						else
							shield.play();
					ship.tweenBlackFF();
					missFx(ball);
					redWrong[redW].setPosition(ball.getPosition().x - 10, ball.getPosition().y);
					redWrong[redW].setColor(1f, 1f, 1f, 1f);
					Tween.to(redWrong[redW], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(redWrong[redW], SpriteAccessor.SCALE, 0.35f).target(2, 2).repeatYoyo(1, 0).start(tweenManager);
					if(redW != 4) redW++;
					else redW = 0;
					if(tutorial != null){ tutDrain(); hitShake(1f); } else if(!redShield){
						if(ship.getLifes() > 0){
							ship.setLifes(ship.getLifes() - 1);
							hitShake(1f);
							if(ship.getLifes() > 1) 
								Tween.call(lifeMeterChangeCallback).start(tweenManager);
						}else{ 
							state = PlayScreen.DEAD;
							hitShake(3f);
							if(game.getMMS().sound == game.getMMS().ON)
								dead.play(0.35f);
						}	
					}	
				}
			}else if(ship.getState() == Spaceship.STATE_RED || ship.getState() == Spaceship.STATE_REDBLUE){
				if(ball.getType() == Ball.B_RED){
					if(game.getMMS().sound == game.getMMS().ON)
						absorb.play(0.90f);
					if(ship.getState() == Spaceship.STATE_RED)
						ship.tweenRedFF();
					else
						ship.tweenRedBlueFF();
					reds = reds + redsValue;
						addCatchPopup(ball, redsValue, false);
						catchFx(ball, 1);
					for(int h = 0; h < 5; h++){
						redParticles[h + redP].setPosition(ball.getPosition().x, ball.getPosition().y);
						redParticles[h + redP].setColor(1f, 1f, 1f, 1f);
						d = MathUtils.random(0, 1);
						if(d == 0) xx = MathUtils.random(-45, -25);
						else xx = MathUtils.random(25, 45);
						d = MathUtils.random(0, 1);
						if(d == 0) yy = MathUtils.random(-45, -25);
						else yy = MathUtils.random(25, 45);
						Tween.to(redParticles[h + redP], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
						Tween.to(redParticles[h + redP], SpriteAccessor.POS_XY, 0.35f).
						target(redParticles[h + redP].getX() + xx, redParticles[h + redP].getY() + yy).start(tweenManager);
					}
					if(redP != 15)	redP = redP + 5;
					else redP = 0;
				}else if(ball.getType() == Ball.B_BLUE){
					if(game.getMMS().vibration == game.getMMS().ON)
						Gdx.input.vibrate(75);
					if(game.getMMS().sound == game.getMMS().ON)
						if(ship.getState() == Spaceship.STATE_RED)
							error.play(0.85f);
						else
							shield.play();
					ship.tweenBlackFF();
					missFx(ball);
					blueWrong[blueW].setPosition(ball.getPosition().x-10, ball.getPosition().y);
					blueWrong[blueW].setColor(1f, 1f, 1f, 1f);
					Tween.to(blueWrong[blueW], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(blueWrong[blueW], SpriteAccessor.SCALE, 0.35f).target(2, 2).repeatYoyo(1, 0).start(tweenManager);
					if(blueW != 4) blueW++;
					else blueW = 0;
					if(tutorial != null){ tutDrain(); hitShake(1f); } else if(!blueShield){
						if(ship.getLifes() > 0){
							ship.setLifes(ship.getLifes() - 1);
							hitShake(1f);
							if(ship.getLifes() > 1) 
								Tween.call(lifeMeterChangeCallback).start(tweenManager);
						}else{ 
							state = PlayScreen.DEAD;
							hitShake(3f);
							if(game.getMMS().sound == game.getMMS().ON)
								dead.play(0.35f);
						}	
					}
				}
			}else if(ship.getState() == Spaceship.STATE_GOLD){
				if(ball.getType() == Ball.B_RED){
					if(game.getMMS().sound == game.getMMS().ON)
						absorb.play(0.90f);
					ship.tweenGoldFF();
					reds = reds + redsValue;
						addCatchPopup(ball, redsValue, false);
						catchFx(ball, 1);
					for(int h = 0; h < 5; h++){
						redParticles[h + redP].setPosition(ball.getPosition().x, ball.getPosition().y);
						redParticles[h + redP].setColor(1f, 1f, 1f, 1f);
						d = MathUtils.random(0, 1);
						if(d == 0) xx = MathUtils.random(-45, -25);
						else xx = MathUtils.random(25, 45);
						d = MathUtils.random(0, 1);
						if(d == 0) yy = MathUtils.random(-45, -25);
						else yy = MathUtils.random(25, 45);
						Tween.to(redParticles[h + redP], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
						Tween.to(redParticles[h + redP], SpriteAccessor.POS_XY, 0.35f).
						target(redParticles[h + redP].getX() + xx, redParticles[h + redP].getY() + yy).start(tweenManager);
					}
					if(redP != 15)	redP = redP + 5;
					else redP = 0;
				}else if(ball.getType() == Ball.B_BLUE){
					if(game.getMMS().sound == game.getMMS().ON)
						absorb.play(0.90f);
					ship.tweenGoldFF();
					blues = blues + bluesValue;
						addCatchPopup(ball, bluesValue, true);
						catchFx(ball, 0);
					for(int h = 0; h < 5; h++){
						blueParticles[h + blueP].setPosition(ball.getPosition().x, ball.getPosition().y);
						blueParticles[h + blueP].setColor(1f, 1f, 1f, 1f);
						d = MathUtils.random(0, 1);
						if(d == 0) xx = MathUtils.random(-45, -25);
						else xx = MathUtils.random(25, 45);
						d = MathUtils.random(0, 1);
						if(d == 0) yy = MathUtils.random(-45, -25);
						else yy = MathUtils.random(25, 45);
						Tween.to(blueParticles[h + blueP], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
						Tween.to(blueParticles[h + blueP], SpriteAccessor.POS_XY, 0.35f).
						target(blueParticles[h + blueP].getX() + xx, blueParticles[h + blueP].getY() + yy).start(tweenManager);
					}
					if(blueP != 15)	blueP = blueP + 5;
					else blueP = 0;			
				}
			}
			if(ball.getType() == Ball.B_LIFE){
				if(game.getMMS().sound == game.getMMS().ON)
					life.play(0.75f);
				lifes++;
				lifesCounter++;
				ship.tweenYellowFF();
				ship.goldFlash();
				catchFx(ball, 2);
				if(ship.getLifes() < upEnergyMeter()) 
					ship.setLifes(ship.getLifes() + 1);
				if(ship.getLifes() > 1) 
					Tween.call(lifeMeterChangeCallback).start(tweenManager);	
				for(int h = 0; h < 5; h++){
					lifeParticles[lifeP].setPosition(ball.getPosition().x, ball.getPosition().y);
					lifeParticles[h + lifeP].setColor(1f, 1f, 1f, 1f);
					d = MathUtils.random(0, 1);
					if(d == 0) xx = MathUtils.random(-45, -25);
					else xx = MathUtils.random(25, 45);
					d = MathUtils.random(0, 1);
					if(d == 0) yy = MathUtils.random(-45, -25);
					else yy = MathUtils.random(25, 45);
					Tween.to(lifeParticles[h + lifeP], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(lifeParticles[h + lifeP], SpriteAccessor.POS_XY, 0.35f).
					target(lifeParticles[h + lifeP].getX() + xx, lifeParticles[h + lifeP].getY() + yy).start(tweenManager);
				}
				if(lifeP != 15)	lifeP = lifeP + 5;
				else lifeP = 0;				
				life1y = (int) (ball.getPosition().y + com.spaceship.handlers.FontUtil.bounds(lifesFont, "+1").height);
				life1x = (int) ball.getPosition().x;
				drawLife = true;
			}
			if(ball.getType() == Ball.B_OBJECT){
				if(game.getMMS().sound == game.getMMS().ON)
					object.play(0.75f);
				objCounter++;
				ship.tweenObjectFF();
				catchFx(ball, 3);	
				if(object1 == -1 && !(redToBlue || blueToRed || blueX2 || redX2 || slow || blueShield || redShield || blueX3 || redX3 || goldShield)){
					object1 = tutorial != null ? 2 : randomObject();
					obj[object1]++;
					objectsSprites1[object1].setColor(1f, 1f, 1f, 1f); 
					powerPickup(0, object1, ball);
				}else if(upObjectsSlots() > 1 && object2 == -1){
					object2 = randomObject();
					obj[object2]++;
					objectsSprites2[object2].setColor(1f, 1f, 1f, 1f); 
					powerPickup(1, object2, ball);
				}else if(upObjectsSlots() > 2 && object2 != -1 && object3 == -1){
					object3 = randomObject();
					obj[object3]++;
					objectsSprites3[object3].setColor(1f, 1f, 1f, 1f); 
					powerPickup(2, object3, ball);
				}
				for(int h = 0; h < 5; h++){
					objectsParticles[h + objectsP].setPosition(ball.getPosition().x, ball.getPosition().y);
					objectsParticles[h + objectsP].setColor(1f, 1f, 1f, 1f);
					d = MathUtils.random(0, 1);
					if(d == 0) xx = MathUtils.random(-45, -25);
					else xx = MathUtils.random(25, 45);
					d = MathUtils.random(0, 1);
					if(d == 0) yy = MathUtils.random(-45, -25);
					else yy = MathUtils.random(25, 45);
					Tween.to(objectsParticles[h + objectsP], SpriteAccessor.COLOR, 0.35f).target(1f, 1f, 1f, 0f).start(tweenManager);
					Tween.to(objectsParticles[h + objectsP], SpriteAccessor.POS_XY, 0.35f).
					target(objectsParticles[h + objectsP].getX() + xx, objectsParticles[h + objectsP].getY() + yy).start(tweenManager);
				}
				if(objectsP != 15)	objectsP = objectsP + 5;
				else objectsP = 0;
			}
		}
		return (hit || ball.getPosition().y + 20 <= 0);
	}

	public int randomObject(){
		int o = -1;
		int oAux = MathUtils.random(0, 49);
		if(oAux >= 0 && oAux <= 6)
			o = 0;
		else if(oAux >= 7 && oAux <= 13)
			o = 1;
		else if(oAux >= 14 && oAux <= 17)
			o = 2;
		else if(oAux >= 18 && oAux <= 21)
			o = 3;
		else if(oAux >= 22 && oAux <= 28)
			o = 4;
		else if(oAux >= 29 && oAux <= 34)
			o = 5;
		else if(oAux >= 35 && oAux <= 40)
			o = 6;
		else if(oAux >= 41 && oAux <= 43)
			o = 7;
		else if(oAux >= 44 && oAux <= 46)
			o = 8;
		else if(oAux >= 47 && oAux <= 49)
			o = 9;
		return o;
	}

	public void drawBackground(){
		// draw the second background
		bgs1.setPosition(-(bgs2.getWidth()-Gdx.graphics.getWidth())/2, currentBgY);
		bgs1.draw(game.batch);
		bgs2.setPosition(-(bgs2.getWidth()-Gdx.graphics.getWidth())/2, currentBgY - bgs2.getHeight());
		bgs2.draw(game.batch);
		// draw the first background
		bgs1.setPosition(-(bgs2.getWidth()-Gdx.graphics.getWidth())/2, 
				currentBgY - bgs1.getHeight() - bgs2.getHeight());
		bgs1.draw(game.batch);
		bgs2.setPosition(-(bgs2.getWidth()-Gdx.graphics.getWidth())/2, 
				currentBgY - bgs1.getHeight() - 2*bgs2.getHeight());
		bgs2.draw(game.batch);
		// twinkling star layers, dust and shooting stars over the picture; they keep drifting while it stands still
		float bgScroll = state == PLAY ? backgroundSpeed(velocityBg) : 0f;
		// planets and moons drift by in front of the stars
		starfield.setGalaxy(galaxySelected);
		starfield.update(Gdx.graphics.getDeltaTime(), bgScroll);
		starfield.warp = state == PLAY ? speedFx.backgroundBoost() : 0f;
		// lens strain: the colours pull apart toward the screen edges on a speed-up, a hard hit and the final hit
		float strain = state == PLAY ? 0.85f*speedFx.backgroundBoost() : 0f;
		if(shakeTime < SHAKE_LIFE) strain = Math.max(strain, Math.min(0.6f, 0.15f*shakePower)*(1f - shakeTime/SHAKE_LIFE));
		if(deathTime < 0.8f) strain = Math.max(strain, 1f - deathTime/0.8f);
		com.spaceship.handlers.Bloom.fringe = strain;
		starfield.draw(game.batch, bgs1.getColor().a);
		// their pace lies between the picture's and the orbs': the picture moves by pixels, which alone would be a crawl on a tall screen
		float orbShare = state == PLAY ? 0.09f*fxy(velocityBg)*(1f + 1.6f*speedFx.backgroundBoost()) : 0f;
		com.spaceship.handlers.SkyBodies.draw(game.batch, game.assetManager, galaxySelected,
				(bgScroll + orbShare)/Gdx.graphics.getHeight(), bgs1.getColor().a);
		if(state == PLAY){
			// move the separator: speed follows the orbs' speed, frame-rate independent
			currentBgY -= bgScroll*Gdx.graphics.getDeltaTime();
		}
		// if the separator reaches the screen edge, move it back to the first position
		if(currentBgY <= bgs1.getHeight() - Gdx.graphics.getDeltaTime()) currentBgY = bgs1.getHeight() + 2*bgs2.getHeight();
	}

	/** Orb fall speed right now: the run's speed, halved while the slow item is active. */
	public int currentBallVelocity(){
		return slow ? velocityBall/2 : velocityBall;
	}

	private float[] shieldColor(){
		int st = ship.getState();
		if(st == Spaceship.STATE_RED || st == Spaceship.STATE_REDBLUE)
			return new float[]{1f, 0.23f, 0.36f};
		if(st == Spaceship.STATE_GOLD)
			return new float[]{1f, 0.75f, 0.18f};
		return new float[]{0.13f, 0.83f, 0.93f};
	}

	private float shipCenterX(){
		Sprite sp = ship.shipsSprites[ship.shipSelected];
		return sp.getX() + sp.getWidth()/2;
	}

	private float shipCenterY(){
		Sprite sp = ship.shipsSprites[ship.shipSelected];
		return sp.getY() + sp.getHeight()/2;
	}

	// ---- guided first run hooks ----

	float tutShipX(){ return shipCenterX(); }
	int tutBlues(){ return blues; }
	int tutReds(){ return reds; }
	boolean tutAlive(Ball b){ return dBalls.contains(b, true); }
	void tutSetShield(int state){ ship.setShield(state); }
	Sprite tutPadLeft(){ return english() ? padVerticalLeft : padVerticalLeftEsp; }
	Sprite tutPadRight(){ return english() ? padVerticalRight : padVerticalRightEsp; }
	Sprite tutPadShield(){ return english() ? padHorizontalDown : padHorizontalDownEsp; }
	Sprite tutPadItem(){ return english() ? padHorizontalUp : padHorizontalUpEsp; }
	private boolean english(){ return game.getMMS().language == game.getMMS().ON; }
	boolean tutControlsOn(){ return true; }
	Sprite tutLifeBar(){ return lifeBarSprite; }
	Sprite tutBlueCounter(){ return blueCounter; }
	Sprite tutRedCounter(){ return redCounter; }
	/** x, y, width, height of the side number (blue on the left, red on the right) as drawn in play */
	/** gap between the screen edge and the blue/red numbers beside the playfield */
	private float sideInset(){ return 0.05f * Gdx.graphics.getWidth(); }

	float[] tutCounterRect(boolean blue){
		BitmapFont f = blue ? bluesFont : redsFont;
		String t = Integer.toString(blue ? blues : reds);
		float w = com.spaceship.handlers.FontUtil.bounds(f, t).width, h = com.spaceship.handlers.FontUtil.bounds(f, t).height;
		float x = blue ? sideInset() : Gdx.graphics.getWidth() - sideInset() - w;
		float y = Gdx.graphics.getHeight()/2 + 3*adHeight/4;
		return new float[]{x, y - h/2, w, h};
	}
	Sprite tutItemRing(){ return puTutBox; }
	Sprite tutItemPad(){ return padHorizontalUp; }
	int tutEnergy(){ return ship.getLifes(); }
	boolean tutItemHeld(){ return object1 != -1; }
	boolean tutBlueX2(){ return blueX2; }
	void tutKeepItem(){ objectClock = clock(); }
	void tutEndItem(){ objectClock = clock() - 20000000000L; }
	boolean tutShieldBlue(){ return ship.getState() == Spaceship.STATE_BLUE; }
	void tutLock(boolean on){ ship.tutLock = on; }
	void tutDrive(float tx, float dt){ ship.tutDrive(tx, dt); }
	void tutFillEnergy(){ ship.setLifes(barWidth); }
	/** the wrong colour in the guided run: a visible drain, never lethal */
	void tutDrain(){
		ship.setLifes(Math.max(1, barWidth / 2));
		Tween.call(lifeMeterChangeCallback).start(tweenManager);
	}

	/** drops one scripted orb of the given colour from the top at x */
	Ball tutSpawn(int type, float x, int velocity){
		Ball b = balls[ballToAdd];
		b.reset();
		b.forceType(type);
		b.setPosition(x, Gdx.graphics.getHeight() + fxy(20));
		b.setAngle(0);
		b.setAngle2(0);
		b.setVelocity(velocity);
		b.taken = true;
		dBalls.add(b);
		ballToAdd = (ballToAdd + 1) % balls.length;
		return b;
	}

	/** the tutorial is over (finished or skipped): clear its orbs and counters and start the real run */
	void tutFinished(){
		if(tutorial != null)
			tutorial.dispose();
		tutorial = null;
		ship.tutLock = false;
		dBalls.clear();
		for(Ball b : balls){
			b.setPosition(MathUtils.random((fx(20) + fy(20))/2, Gdx.graphics.getWidth() - (fx(20) + fy(20))/2), Gdx.graphics.getHeight() + fxy(20));
			b.taken = false;
		}
		blues = 0;
		reds = 0;
		blueX2 = false; redX2 = false; blueX3 = false; redX3 = false;
		bluesValue = 1; redsValue = 1;
		objectClockEnable = false;
		object1 = -1; object2 = -1; object3 = -1;
		for(int i = 0; i < objectsSprites1.length; i++){
			objectsSprites1[i].setColor(1f, 1f, 1f, 0f);
			objectsSprites2[i].setColor(1f, 1f, 1f, 0f);
			objectsSprites3[i].setColor(1f, 1f, 1f, 0f);
		}
		ship.setLifes(barWidth);
		director.reset();
		velocityBall = Math.round(350*speedScale);
		velocityBg = Math.round(350*speedScale);
		firstBall = true;
		firstBallHelper = true;
		lastBallTime = clock();
	}

	/** Advances the speed director (play state only) and reacts to its events: orb spawning, the charge-up and the burst. */
	private void updateSpeedDirector(){
		float dt = Gdx.graphics.getDeltaTime();
		if(debugKeepAlive && ship.getLifes() < barWidth)
			ship.setLifes(barWidth);
		director.update(dt);
		velocityBall = Math.round(director.speed()*speedScale);
		velocityBg = slow ? Math.round(velocityBall*0.6f) : velocityBall;

		float ct = director.getChargeTime();
		float[] c = shieldColor();
		Sprite sp = ship.shipsSprites[ship.shipSelected];
		float size = sp.getWidth()*sp.getScaleX();
		speedFx.update(dt, shipCenterX(), shipCenterY(), size, ct, c[0], c[1], c[2]);

		if(ct > 0f && !chargeSoundStarted){
			chargeSoundStarted = true;
			if(game.getMMS().sound == game.getMMS().ON)
				chargeSound.play(0.8f);
			if(game.getMMS().vibration == game.getMMS().ON)
				vibrateRamp();
		}
		if(director.consumeBurst()){
			speedFx.burst(shipCenterX(), shipCenterY(), director.getTier());
			for(Ball ball : balls)
				ball.setVelocity(currentBallVelocity());
			if(game.getMMS().sound == game.getMMS().ON)
				boostSound.play(0.9f);
			if(game.getMMS().vibration == game.getMMS().ON)
				Gdx.input.vibrate(140);
		}
		if(director.consumeResume())
			chargeSoundStarted = false;
		ship.setChargeFx(speedFx.plumeLength(ct), speedFx.plumeAlpha(ct), speedFx.plumeWhite(ct));

		// orbs spawn on the director's schedule (the charge-up doesn't interrupt it)
		if(clock() - lastBallTime > director.spawnGap()*ballSpawnSpeed*1000000000d)
			spawnBall();
	}

	/** Engine rumble that builds during the charge-up: short pulses that come faster and last longer. */
	private void vibrateRamp(){
		float t = 0f;
		float gap = 0.30f;
		int pulse = 22;
		while(t < com.spaceship.handlers.SpeedDirector.BURST_AT - 0.15f){
			final int ms = pulse;
			Timer.schedule(new Task(){
				@Override
				public void run(){
					if(state == PLAY && game.getMMS().vibration == game.getMMS().ON)
						Gdx.input.vibrate(ms);
				}
			}, t);
			t += gap;
			gap = Math.max(0.09f, gap*0.82f);
			pulse = Math.min(70, pulse + 5);
		}
	}

	/** dev driver: leave the control overlay (and the arrows that replace it) out of screenshots */
	public static boolean debugHideControls;
	private boolean debugKeepAlive;

	/** Test hook: keep the ship at full energy (dev driver). */
	public void debugKeepAlive(boolean on){
		debugKeepAlive = on;
	}

	/** Test hook: start the charge-up now (dev driver). */
	/** dev driver: power-up types to hold at the start of every game (null = normal) */
	public static int[] debugItems;
	/** dev driver: the time in nanoseconds that orbs and power-ups go by, instead of the real clock (0 = the real clock) */
	public static long debugClock;

	/** The clock that orb spawning and power-up timers go by. */
	private static long clock(){
		return debugClock != 0 ? debugClock : TimeUtils.nanoTime();
	}

	/** dev driver: drop a power-up orb straight onto the ship */
	public void debugItem(){
		tutSpawn(Ball.B_OBJECT, shipCenterX() + fxy(60f), 520);
	}

	public void debugCharge(){
		director.debugCharge();
	}

	/** Test hook: jump straight to a speed tier (dev driver). */
	public void debugSetTier(int t){
		director.debugSetTier(t);
	}

	/**
	 * Background scroll speed in px/s for an orb speed. This is the old step table (2..17 px per 25 ms tick up to orb speed
	 * 850) as a smooth curve, and past 850, where the table used to stop at 18, it keeps growing at the same rate, so the
	 * background keeps pace with the orbs until they reach their top speed.
	 */
	/** Overall background speed relative to the orbs: 1 = the original table's curve (always well below the orbs' own speed). */
	private static final float BACKGROUND_SPEED_MULTIPLIER = 1f;

	public float backgroundSpeed(float v){
		float step;
		if(v <= 400) step = 2f;
		else if(v <= 700) step = 2f + (v - 400f)/25f;
		else step = 14f + (v - 700f)/50f;
		return step*40f*BACKGROUND_SPEED_MULTIPLIER*(1f + 1.6f*speedFx.backgroundBoost());
	}

	/** 0 at the starting orb speed, 1 at the top speed: how fast the run feels (drives the ship's engine trail). */
	public float getSpeedFactor(){
		return MathUtils.clamp((velocityBg/speedScale - 350f)/900f, 0f, 1f);
	}

	public void loadBgs(int t){
		switch(t){
		case 0:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgBlack1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgBlack2.jpg", Texture.class));
			break;
		case 1:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgBrownDark1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgBrownDark2.jpg", Texture.class));
			break;
		case 2:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgPurple1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgPurple2.jpg", Texture.class));
			break;
		case 3:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgBlackRedDark1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgBlackRedDark2.jpg", Texture.class));
			break;
		case 4:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgAquaDark1.jpg", Texture.class));
			bgs2= new Sprite(game.assetManager.get("res/bgs/bgAquaDark2.jpg", Texture.class));
			break;
		case 5:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgPinkDark1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgPinkDark2.jpg", Texture.class));
			break;
		case 6:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgBlueDark1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgBlueDark2.jpg", Texture.class));
			break;
		case 7:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgDark1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgDark2.jpg", Texture.class));
			break;
		case 8:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgBlue1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgBlue2.jpg", Texture.class));
			break;
		case 9:
			bgs1 = new Sprite(game.assetManager.get("res/bgs/bgGreenBlue1.jpg", Texture.class));
			bgs2 = new Sprite(game.assetManager.get("res/bgs/bgGreenBlue2.jpg", Texture.class));
			break;
		}
		bgs1.setSize(Gdx.graphics.getWidth(), bgs1.getHeight()*y);
		bgs2.setSize(Gdx.graphics.getWidth(), bgs2.getHeight()*y);
	}

	private void addCatchPopup(Ball ball, int value, boolean blue){
		if(value <= 1) return;
		popX[popNext] = ball.getPosition().x;
		popY[popNext] = ball.getPosition().y + com.spaceship.handlers.FontUtil.bounds(lifesFont, "+1").height;
		popA[popNext] = 1f;
		popValue[popNext] = value;
		popBlue[popNext] = blue;
		popNext = (popNext + 1) % POPUPS;
	}

	private void drawCatchPopups(){
		for(int i = 0; i < POPUPS; i++){
			if(popA[i] <= 0) continue;
			BitmapFont font = popBlue[i] ? bluesFont3 : redsFont3;
			float oldA = font.getColor().a;
			font.setColor(1f, 1f, 1f, popA[i]);
			font.getData().setScale(x, y);
			font.draw(game.batch, "+" + popValue[i], popX[i], popY[i]);
			font.setColor(1f, 1f, 1f, oldA);
			popY[i] += 2.5f;
			popA[i] -= 0.025f;
		}
	}

	public void drawLifeMeter(){
		// gold liquid in a glass tube: eases toward the current energy; the frame sprite (lifeBarSprite) draws on top
		energyBar.update(Gdx.graphics.getDeltaTime(), ship.getLifes()/(float)barWidth);
		energyBar.draw(game.batch, lifeBarSprite, lifeSprites[ship.getLifes()].getColor());
		lifeBarSprite.draw(game.batch);
		energyBar.drawGlass(game.batch, lifeBarSprite, lifeSprites[ship.getLifes()].getColor());
	}
	private final TweenCallback newHighScoreCallback = new TweenCallback() {
		public void onEvent(int type, BaseTween<?> source) {
			if(tweenEnd)
				Tween.to(greysFont, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).ease(Sine.INOUT)
				.repeatYoyo(1, 0).setCallback(newHighScoreCallback).start(tweenManager);
		}
	};

	private final TweenCallback winningRedCounterCallback = new TweenCallback() {
		public void onEvent(int type, BaseTween<?> source) {
			if(tweenEnd)
				Tween.to(redsFont, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).ease(Sine.INOUT)
				.repeatYoyo(1, 0).setCallback(winningRedCounterCallback).start(tweenManager);
		}
	};

	private final TweenCallback winningBlueCounterCallback = new TweenCallback() {
		public void onEvent(int type, BaseTween<?> source) {
			if(tweenEnd)
				Tween.to(bluesFont, BitmapFontAccessor.COLOR, 0.2f).target(1f, 1f, 1f, 1f).ease(Sine.INOUT)
				.repeatYoyo(1, 0).setCallback(winningBlueCounterCallback).start(tweenManager);
		}
	};

	private final TweenCallback lifeMeterChangeCallback = new TweenCallback() {
		public void onEvent(int type, BaseTween<?> source) {
			Tween.to(lifeSprites[ship.getLifes()], SpriteAccessor.COLOR, 0.15f).target(1f, 0.2f, 0.05f, 1f)
			.repeatYoyo(1, 0).ease(Sine.INOUT).start(tweenManager);
		}
	};

	private final TweenCallback lifeMeter1Callback = new TweenCallback() {
		public void onEvent(int type, BaseTween<?> source) {
			Tween.to(lifeSprites[1], SpriteAccessor.COLOR, 0.2f).target(1f, 0.05f, 0.05f, 1f).ease(Sine.INOUT)
			.repeatYoyo(1, 0).setCallback(lifeMeter1Callback).start(tweenManager);
		}
	};

	private final TweenCallback objectCallback = new TweenCallback() {
		public void onEvent(int type, BaseTween<?> source) {	
			if(objectClockEnable && clock() - objectClock < 2000000000f*upObjectsDuration()){
				Tween.to(objectsSprites1[auxObj], SpriteAccessor.COLOR, 0.4f).target(1f, 1f, 1f, 0f).repeatYoyo(1, 0).
				setCallback(objectCallback).start(tweenManager);
				if(game.getMMS().sound == game.getMMS().ON && state == PLAY)
					objectCount.play();
			}else if(objectClockEnable && clock() - objectClock > 2000000000f*upObjectsDuration()){
				Tween.to(objectsSprites1[auxObj], SpriteAccessor.COLOR, 0.15f).target(1f, 1f, 1f, 0f).repeatYoyo(1, 0).
				setCallback(objectCallback).start(tweenManager);
				if(game.getMMS().sound == game.getMMS().ON && state == PLAY)
					objectCount.play();
			}else{
				if(auxObj != object2)
					Tween.set(objectsSprites1[auxObj], SpriteAccessor.COLOR).target(1f, 1f, 1f, 0f).start(tweenManager);
				if(object2 != -1){
					object1 = object2;
					for(int i = 0; i < 10; i++){
						if(i == object1)
							objectsSprites1[i].setColor(1f, 1f, 1f, 1f);
						else
							objectsSprites1[i].setColor(1f, 1f, 1f, 0f);
					}
					objectsSprites2[object2].setColor(1f, 1f, 1f, 0f);
					object2 = -1;
				}
				if(object3 != -1){
					object2 = object3;
					objectsSprites2[object2].setColor(1f, 1f, 1f, 1f);
					objectsSprites3[object3].setColor(1f, 1f, 1f, 0f);
					object3 = -1;
				}
			}	
		}
	};

	public void updateDatabase(){
		int tempB = 0;
		int tempR = 0;
		try{
			if(finalScore == bestScore){
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET highScore=" + finalScore + ";");
			}
			cursor = game.getDataBase().rawQuery("SELECT blueBalls FROM seleccionsAndNumbers;");
			if(cursor != null && cursor.next())
				tempB = Integer.valueOf(cursor.getInt(0));
			cursor = game.getDataBase().rawQuery("SELECT redBalls FROM seleccionsAndNumbers;");
			if(cursor != null && cursor.next())
				tempR = Integer.valueOf(cursor.getInt(0));
		
			if(reds > blues){ 
				tempB += blues;
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET blueBalls=" + tempB + ";");
				tempR += blues;
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET redBalls=" + tempR + ";");
			}else if(blues > reds){
				tempR += reds;
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET redBalls=" + tempR + ";");
				tempB += reds;
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET blueBalls=" + tempB + ";");	
			}else{
				tempR += reds;
				tempB += blues;
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET blueBalls=" + tempB + ";");
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET redBalls=" + tempR + ";");
			}
			cursor = game.getDataBase().rawQuery("SELECT lifeBalls FROM seleccionsAndNumbers;");
			if(cursor != null && cursor.next()){
				int tempL = Integer.valueOf(cursor.getInt(0)) + lifes;
				game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET lifeBalls=" + tempL + ";");
			}	
			cursor.close();
			game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET sound=" + game.getMMS().sound + ";");
			game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET vibration=" + game.getMMS().vibration + ";");
			game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET controls=" + game.getMMS().controls + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET games=" + games + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET totalPoints=" + totalPoints + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET avgPoints=" + avgPoints + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET totalOrbs=" + totalOrbs + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET totalBlues=" + totalBlues + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET totalReds=" + totalReds + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET totalLifes=" + totalLifes + ";");
			game.getStatsDataBase().execSQL("UPDATE stats SET totalObjects=" + totalObjects + ";");
			for(int i = 0; i < 10; i++){
				game.getStatsDataBase().execSQL("UPDATE stats SET ob" + String.valueOf(i) + "=" + obj[i] + ";");
			}
		}catch (SQLiteGdxException e){
			e.printStackTrace();
		}
	}
	
	private void updateTime(){
		timePlaying = (int) (timePlaying + (TimeUtils.nanoTime() - time)/1000000000);
		try {
			game.getStatsDataBase().execSQL("UPDATE stats SET timePlaying=" + timePlaying + ";");
		} catch (SQLiteGdxException e) {
			e.printStackTrace();
		}
	}

	private void loadStats() {
		try {
			game.getDataBase().execSQL("UPDATE seleccionsAndNumbers SET ffSelected=" + ship.forceFieldSelected + ";");
			cursor = game.getStatsDataBase().rawQuery("SELECT games FROM stats");
			if(cursor != null && cursor.next()) 
				games = Integer.valueOf(cursor.getInt(0));
			cursor = game.getStatsDataBase().rawQuery("SELECT totalPoints FROM stats");
			if(cursor != null && cursor.next()) 
				totalPoints = Integer.valueOf(cursor.getInt(0));
			cursor = game.getStatsDataBase().rawQuery("SELECT totalOrbs FROM stats");
			if(cursor != null && cursor.next()) 
				totalOrbs = Integer.valueOf(cursor.getInt(0));
			cursor = game.getStatsDataBase().rawQuery("SELECT totalBlues FROM stats");
			if(cursor != null && cursor.next()) 
				totalBlues = Integer.valueOf(cursor.getInt(0));
			cursor = game.getStatsDataBase().rawQuery("SELECT totalReds FROM stats");
			if(cursor != null && cursor.next()) 
				totalReds = Integer.valueOf(cursor.getInt(0));
			cursor = game.getStatsDataBase().rawQuery("SELECT totalLifes FROM stats");
			if(cursor != null && cursor.next()) 
				totalLifes = Integer.valueOf(cursor.getInt(0));
			cursor = game.getStatsDataBase().rawQuery("SELECT totalObjects FROM stats");
			if(cursor != null && cursor.next()) 
				totalObjects = Integer.valueOf(cursor.getInt(0));
			for(int i = 0; i < 10; i++){
				cursor = game.getStatsDataBase().rawQuery("SELECT ob" + String.valueOf(i) + " FROM stats");
				if(cursor != null && cursor.next()) 
					obj[i] = Integer.valueOf(cursor.getInt(0));				
			}
			cursor = game.getStatsDataBase().rawQuery("SELECT timePlaying FROM stats");
			if(cursor != null && cursor.next()) 
				timePlaying = Integer.valueOf(cursor.getInt(0));
			cursor.close();
		}catch (SQLiteGdxException e1) {
			e1.printStackTrace();
		}
	}
	
	public void setUpHelpMenu(){
		stageHelp = new Stage();
		containerHelp = new Table();
		stageHelp.addActor(containerHelp);
		containerHelp.setBounds(Gdx.graphics.getWidth()/8 , game.getMMS().getCounterBaseY() + 1.5f*game.getMMS().blueCounter.getHeight(), 
				3*Gdx.graphics.getWidth()/4, Main.menuHeight(game.getMMS().getCounterBaseY() + 1.5f*game.getMMS().blueCounter.getHeight(), adHeight));
		imgsHelp = new Table();
		scrollHelp = new ScrollPane(imgsHelp);
		scrollHelp.setScrollingDisabled(true, false);
		
		if(game.getMMS().language == game.getMMS().ON)
			tutoLabel = new Label("Help", game.getMMS().skin);
		else
			tutoLabel = new Label("Ayuda", game.getMMS().skin);
		tutoLabel.setFontScale(x, y);
		tutoLabel.setSize(fx(tutoLabel.getWidth()), fy(tutoLabel.getHeight()));

		if(game.getMMS().language == game.getMMS().ON)
			padsTitleLabel = new Label("Controls", game.getMMS().skin);
		else 
			padsTitleLabel = new Label("Controles", game.getMMS().skin);
		padsTitleLabel.setFontScale(x/1.5f, y/1.5f);
		padsTitleLabel.setSize(fx(padsTitleLabel.getWidth()/1.5f), fy(padsTitleLabel.getHeight()/1.5f));

		if(game.getMMS().language == game.getMMS().ON)
			orbsLabel = new Label("Orbs",game.getMMS(). skin);
		else
			orbsLabel = new Label("Orbes", game.getMMS().skin);
		orbsLabel.setFontScale(x/1.5f, y/1.5f);
		orbsLabel.setSize(fx(orbsLabel.getWidth()/1.5f), fy(orbsLabel.getHeight()/1.5f));

		if(game.getMMS().language == game.getMMS().ON)
			itemsLabel = new Label("Items", game.getMMS().skin);
		else
			itemsLabel = new Label("Objetos", game.getMMS().skin);
		itemsLabel.setFontScale(x/1.5f, y/1.5f);
		itemsLabel.setSize(fx(itemsLabel.getWidth()/1.5f), fy(itemsLabel.getHeight()/1.5f));

		float helpPad = padsTitleLabel.getHeight()/2.25f;
		
		if(game.getMMS().language == game.getMMS().ON)
			imgsHelp.add(instEN).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*instEN.getHeight())/instEN.getWidth());
		else
			imgsHelp.add(instES).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*instES.getHeight())/instES.getWidth());
		imgsHelp.row();
		
		imgsHelp.add(padsTitleLabel).height(padsTitleLabel.getHeight()).padBottom(helpPad/2);
		imgsHelp.row();
		if(game.getMMS().language == game.getMMS().ON)
			imgsHelp.add(padsControlsEN).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*padsControlsEN.getHeight())/padsControlsEN.getWidth());
		else
			imgsHelp.add(padsControlsES).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*padsControlsES.getHeight())/padsControlsES.getWidth());
		imgsHelp.row();
		
		imgsHelp.add(orbsLabel).height(orbsLabel.getHeight()).padBottom(helpPad/2);
		imgsHelp.row();
		if(game.getMMS().language == game.getMMS().ON)
			imgsHelp.add(orbsEN).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*orbsEN.getHeight())/orbsEN.getWidth());
		else
			imgsHelp.add(orbsES).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*orbsES.getHeight())/orbsES.getWidth());
			imgsHelp.row();
		
		imgsHelp.add(itemsLabel).height(itemsLabel.getHeight()).padBottom(helpPad/2);
		imgsHelp.row();
		if(game.getMMS().language == game.getMMS().ON)
			imgsHelp.add(itemsEN).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*itemsEN.getHeight())/itemsEN.getWidth());
		else
			imgsHelp.add(itemsES).padBottom(helpPad).width(containerHelp.getWidth() - helpPad).height(((containerHelp.getWidth() - helpPad)*itemsES.getHeight())/itemsES.getWidth());
		imgsHelp.row();
		
		Image bBackITuto = new Image(bBack);
		containerHelp.add(bBackITuto).width(bBack.getWidth()).height(bBack.getHeight()).left();
		containerHelp.add(tutoLabel).width(tutoLabel.getWidth()).height(tutoLabel.getHeight()).left().expandX().padLeft(helpPad);
		containerHelp.row();
		containerHelp.add(scrollHelp).width(3*Gdx.graphics.getWidth()/4).height(containerHelp.getHeight() - bBack.getHeight() - 2*helpPad).padTop(helpPad).colspan(2);
	
		bBackITuto.addListener(new ClickListener(){
			public void clicked(InputEvent event, float x, float y){
				Timer.schedule(new Task(){
					@Override
					public void run(){
						state = PAUSE;
					}
				}, 0.35f);
				if(game.getMMS().sound == game.getMMS().ON)
					game.getMMS().buttonSmall.play();
				stageHelp.addAction(moveTo(0, stageHelp.getHeight(), 0.5f));
				Tween.to(bExit2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bRetry2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bHome2, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bSoundOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bSoundOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bVibrationOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bVibrationOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bControlsOn, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bControlsOff, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
				Tween.to(bHelp, SpriteAccessor.COLOR, 0.25f).target(1f, 1f, 1f, 1f).start(tweenManager);
			}
		});	
		
//		containerHelp.debug();
//		imgsHelp.debug();
	}

	public int getState() {
		return state;
	}

	public float fx(float v){
		return x*v;
	}

	public float fy(float v){
		return y*v;
	}

	public float fxy(float v){
		return (fx(v) + fy(v))/2;
	}

	@Override
	public void hide(){
		tweenManager.killTarget(ship.shipsSprites[game.getMMS().shipSelected]);
		tweenManager.killTarget(ship.ffSprites[ship.forceFieldSelected]);
		if(lifeSprites != null){
			tweenManager.killTarget(lifeSprites[1]);
			tweenManager.killTarget(lifeSprites[2]);
			lifeSprites[1].setColor(1f, 1f, 1f, 1f);
			lifeSprites[2].setColor(1f, 1f, 1f, 1f);
		}	
		ship.Restore();
	}

	/** Android Back: pause the run; ignored on the other states so a stray press cannot lose a game. */
	public void onBack(){
		if(state == PLAY && tutorial == null)
			pause();
	}

	/** Help sits in the middle of the pause ring, or in the exit button's place where there is none. */
	private float pauseHelpX(){
		return Main.canExit() ? Gdx.graphics.getWidth()/2 - bHelp.getWidth()/2 : game.getMMS().v3.x;
	}

	private float pauseHelpY(){
		return Main.canExit() ? game.getMMS().v2.y : game.getMMS().v3.y;
	}

	@Override
	public void pause(){
		if(state == DEAD && !updatedDB){
			updateDatabase();
			updateTime();
			updatedDB = true;
		}
		if(state != DEAD){
			state = PAUSE;
			Tween.set(bRetry2, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v1.x, game.getMMS().v1.y).start(tweenManager);
			Tween.set(bHome2, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v2.x, game.getMMS().v2.y).start(tweenManager);
			Tween.set(bExit2, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v3.x, game.getMMS().v3.y).start(tweenManager);
			Tween.set(bVibrationOn, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v4.x, game.getMMS().v4.y).start(tweenManager);
			Tween.set(bVibrationOff, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v4.x, game.getMMS().v4.y).start(tweenManager);
			Tween.set(bControlsOn, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v5.x, game.getMMS().v5.y).start(tweenManager);
			Tween.set(bControlsOff, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v5.x, game.getMMS().v5.y).start(tweenManager);
			Tween.set(bSoundOn, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v6.x, game.getMMS().v6.y).start(tweenManager);
			Tween.set(bSoundOff, SpriteAccessor.POS_XY).ease(TweenEquations.easeInOutSine).target(game.getMMS().v6.x, game.getMMS().v6.y).start(tweenManager);				
			Tween.set(bHelp, SpriteAccessor.POS_XY).target(pauseHelpX(), pauseHelpY()).start(tweenManager);
		}	
		if(Main.isMobile())
			game.getActionResolver().giftizOnPause();
	}

	@Override
	public void resume() {
		if(Main.isMobile())
			game.getActionResolver().giftizOnResume();
	}

	@Override
	public void dispose(){

		//		absorb.dispose();
		//		error.dispose();
		//		life.dispose();
		//		button.dispose();
		//		ship.dispose();
		//		for (Ball ball : balls)
		//			ball.dispose();
		//
		//		bluesFont.dispose();
		//		redsFont.dispose();
		//		greysFont.dispose();
		//		greysFont2.dispose();

	} 

}
