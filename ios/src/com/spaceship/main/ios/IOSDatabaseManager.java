package com.spaceship.main.ios;

import com.badlogic.gdx.sql.Database;
import com.badlogic.gdx.sql.DatabaseCursor;
import com.badlogic.gdx.sql.DatabaseManager;
import com.badlogic.gdx.sql.SQLiteGdxException;

import org.robovm.rt.bro.ptr.BytePtr;
import org.robovm.rt.bro.ptr.LongPtr;

import java.io.File;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/** SQLite for the game's saves. The files live in Library/Application Support: private to the app and part of the device backup. */
class IOSDatabaseManager implements DatabaseManager {

	private static final Charset UTF8 = Charset.forName("UTF-8");

	@Override
	public Database getNewDatabase(String name, int version, String onCreate, String onUpgrade) {
		return new IOSDatabase(name, onCreate);
	}

	private static BytePtr cString(String s) {
		return BytePtr.toBytePtrZ(s, UTF8);
	}

	private static class IOSDatabase implements Database {
		private final String name, onCreate;
		private long db;

		IOSDatabase(String name, String onCreate) {
			this.name = name;
			this.onCreate = onCreate;
		}

		@Override public void setupDatabase() {}

		@Override
		public void openOrCreateDatabase() throws SQLiteGdxException {
			if (db != 0)
				return;
			File dir = new File(System.getenv("HOME"), "Library/Application Support");
			if (!dir.isDirectory() && !dir.mkdirs())
				throw new SQLiteGdxException("Cannot create " + dir);
			LongPtr out = new LongPtr();
			int rc = SQLite.open(cString(new File(dir, name).getPath()), out);
			db = out.get();
			if (rc != SQLite.OK) {
				String msg = error(name);
				SQLite.close(db);
				db = 0;
				throw new SQLiteGdxException(msg);
			}
			if (onCreate != null)
				execSQL(onCreate);
		}

		@Override
		public void closeDatabase() throws SQLiteGdxException {
			if (db != 0)
				SQLite.close(db);
			db = 0;
		}

		@Override
		public void execSQL(String sql) throws SQLiteGdxException {
			run(sql);
		}

		@Override
		public DatabaseCursor rawQuery(String sql) throws SQLiteGdxException {
			return new IOSCursor(run(sql));
		}

		@Override
		public DatabaseCursor rawQuery(DatabaseCursor cursor, String sql) throws SQLiteGdxException {
			return rawQuery(sql);
		}

		/** Runs one statement and reads all its rows at once (the tables are tiny), so nothing stays open if a cursor is not closed. */
		private List<Object[]> run(String sql) throws SQLiteGdxException {
			if (db == 0)
				throw new SQLiteGdxException(name + " is not open: " + sql);
			LongPtr out = new LongPtr();
			if (SQLite.prepare(db, cString(sql), -1, out, 0) != SQLite.OK)
				throw new SQLiteGdxException(error(sql));
			long stmt = out.get();
			List<Object[]> rows = new ArrayList<>();
			try {
				int rc;
				while ((rc = SQLite.step(stmt)) == SQLite.ROW) {
					Object[] row = new Object[SQLite.columnCount(stmt)];
					for (int i = 0; i < row.length; i++)
						row[i] = column(stmt, i);
					rows.add(row);
				}
				if (rc != SQLite.DONE)
					throw new SQLiteGdxException(error(sql));
			} finally {
				SQLite.finalizeStatement(stmt);
			}
			return rows;
		}

		private static Object column(long stmt, int i) {
			switch (SQLite.columnType(stmt, i)) {
				case SQLite.NULL: return null;
				case SQLite.INTEGER: return SQLite.columnLong(stmt, i);
				case SQLite.FLOAT: return SQLite.columnDouble(stmt, i);
				default: return SQLite.columnText(stmt, i).toStringZ(UTF8);
			}
		}

		private String error(String what) {
			BytePtr msg = SQLite.errmsg(db);
			return (msg == null ? "SQLite error" : msg.toStringZ(UTF8)) + " (" + what + ")";
		}
	}

	private static class IOSCursor implements DatabaseCursor {
		private final List<Object[]> rows;
		private int pos = -1;

		IOSCursor(List<Object[]> rows) {
			this.rows = rows;
		}

		private Number number(int col) {
			Object v = rows.get(pos)[col];
			if (v instanceof Number)
				return (Number) v;
			try {
				return v == null ? 0L : Double.valueOf(v.toString());
			} catch (NumberFormatException e) {
				return 0L;
			}
		}

		@Override public boolean next() { return ++pos < rows.size(); }
		@Override public int getCount() { return rows.size(); }
		@Override public void close() {}
		@Override public int getInt(int col) { return number(col).intValue(); }
		@Override public long getLong(int col) { return number(col).longValue(); }
		@Override public short getShort(int col) { return number(col).shortValue(); }
		@Override public float getFloat(int col) { return number(col).floatValue(); }
		@Override public double getDouble(int col) { return number(col).doubleValue(); }

		@Override
		public String getString(int col) {
			Object v = rows.get(pos)[col];
			return v == null ? null : v.toString();
		}

		@Override
		public byte[] getBlob(int col) {
			String s = getString(col);
			return s == null ? null : s.getBytes(UTF8);
		}
	}
}
