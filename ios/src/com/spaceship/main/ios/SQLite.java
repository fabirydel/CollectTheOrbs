package com.spaceship.main.ios;

import org.robovm.rt.bro.Bro;
import org.robovm.rt.bro.annotation.Bridge;
import org.robovm.rt.bro.annotation.Library;
import org.robovm.rt.bro.annotation.Pointer;
import org.robovm.rt.bro.ptr.BytePtr;
import org.robovm.rt.bro.ptr.LongPtr;

/** The few functions of the SQLite C library that comes with iOS that the game needs. */
@Library("sqlite3")
final class SQLite {

	static final int OK = 0, ROW = 100, DONE = 101;
	static final int INTEGER = 1, FLOAT = 2, NULL = 5;

	static {
		Bro.bind(SQLite.class);
	}

	private SQLite() {}

	@Bridge(symbol = "sqlite3_open") static native int open(BytePtr path, LongPtr db);
	@Bridge(symbol = "sqlite3_close_v2") static native int close(@Pointer long db);
	@Bridge(symbol = "sqlite3_errmsg") static native BytePtr errmsg(@Pointer long db);
	@Bridge(symbol = "sqlite3_prepare_v2") static native int prepare(@Pointer long db, BytePtr sql, int bytes, LongPtr stmt, @Pointer long tail);
	@Bridge(symbol = "sqlite3_step") static native int step(@Pointer long stmt);
	@Bridge(symbol = "sqlite3_finalize") static native int finalizeStatement(@Pointer long stmt);
	@Bridge(symbol = "sqlite3_column_count") static native int columnCount(@Pointer long stmt);
	@Bridge(symbol = "sqlite3_column_type") static native int columnType(@Pointer long stmt, int col);
	@Bridge(symbol = "sqlite3_column_int64") static native long columnLong(@Pointer long stmt, int col);
	@Bridge(symbol = "sqlite3_column_double") static native double columnDouble(@Pointer long stmt, int col);
	@Bridge(symbol = "sqlite3_column_text") static native BytePtr columnText(@Pointer long stmt, int col);
}
