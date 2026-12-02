package com.example.envizagephotostudio;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Stores customers on the device so the dashboard works offline. */
public class CustomerDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "envizage.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "customers";
    private static final String COL_ID = "_id";
    private static final String COL_NAME = "name";
    private static final String COL_PHONE = "phone";
    private static final String COL_TYPE = "session_type";
    private static final String COL_DATE = "session_date";
    private static final String COL_PHOTOS = "photos";
    private static final String COL_TOTAL = "total_price";
    private static final String COL_PAID = "amount_paid";
    private static final String COL_CREATED = "created_at";
    private static final String COL_SYNCED = "synced";

    private static CustomerDbHelper instance;

    public static synchronized CustomerDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new CustomerDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private CustomerDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_PHONE + " TEXT, "
                + COL_TYPE + " TEXT, "
                + COL_DATE + " TEXT, "
                + COL_PHOTOS + " INTEGER DEFAULT 0, "
                + COL_TOTAL + " REAL DEFAULT 0, "
                + COL_PAID + " REAL DEFAULT 0, "
                + COL_CREATED + " INTEGER, "
                + COL_SYNCED + " INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Only one version so far.
    }

    public long insert(Customer c) {
        ContentValues v = new ContentValues();
        v.put(COL_NAME, c.name);
        v.put(COL_PHONE, c.phone);
        v.put(COL_TYPE, c.sessionType);
        v.put(COL_DATE, c.sessionDate);
        v.put(COL_PHOTOS, c.photos);
        v.put(COL_TOTAL, c.totalPrice);
        v.put(COL_PAID, c.amountPaid);
        v.put(COL_CREATED, c.createdAt);
        v.put(COL_SYNCED, c.synced ? 1 : 0);
        return getWritableDatabase().insert(TABLE, null, v);
    }

    public void markSynced(long id) {
        ContentValues v = new ContentValues();
        v.put(COL_SYNCED, 1);
        getWritableDatabase().update(TABLE, v, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    /** All customers, newest first. */
    public List<Customer> getAll() {
        List<Customer> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(TABLE, null, null, null, null, null,
                COL_CREATED + " DESC, " + COL_ID + " DESC");
        try {
            while (c.moveToNext()) {
                Customer x = new Customer();
                x.id = c.getLong(c.getColumnIndexOrThrow(COL_ID));
                x.name = c.getString(c.getColumnIndexOrThrow(COL_NAME));
                x.phone = c.getString(c.getColumnIndexOrThrow(COL_PHONE));
                x.sessionType = c.getString(c.getColumnIndexOrThrow(COL_TYPE));
                x.sessionDate = c.getString(c.getColumnIndexOrThrow(COL_DATE));
                x.photos = c.getInt(c.getColumnIndexOrThrow(COL_PHOTOS));
                x.totalPrice = c.getDouble(c.getColumnIndexOrThrow(COL_TOTAL));
                x.amountPaid = c.getDouble(c.getColumnIndexOrThrow(COL_PAID));
                x.createdAt = c.getLong(c.getColumnIndexOrThrow(COL_CREATED));
                x.synced = c.getInt(c.getColumnIndexOrThrow(COL_SYNCED)) == 1;
                list.add(x);
            }
        } finally {
            c.close();
        }
        return list;
    }
}
