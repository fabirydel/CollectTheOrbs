package com.spaceship.handlers;

import com.badlogic.gdx.sql.Database;
import com.badlogic.gdx.sql.DatabaseFactory;
import com.badlogic.gdx.sql.DatabaseManager;

/** Opens the game's SQLite databases. The gdx-sqlite library only knows Android and the desktop: on iOS the launcher sets its own manager. */
public class Databases {

	private static DatabaseManager manager;

	private Databases() {}

	/** Call before the game is created. */
	public static void setManager(DatabaseManager m){
		manager = m;
	}

	public static Database getNewDatabase(String name, int version, String onCreate, String onUpgrade){
		if(manager != null)
			return manager.getNewDatabase(name, version, onCreate, onUpgrade);
		return DatabaseFactory.getNewDatabase(name, version, onCreate, onUpgrade);
	}
}
