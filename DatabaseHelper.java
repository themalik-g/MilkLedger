package com.milkledger;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Environment;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "MilkLedgerPro.db";
    private static final int DB_VERSION = 2;

    private static final String TABLE_SELLERS = "sellers";
    private static final String TABLE_OLD_SELLERS = "old_sellers";
    private static final String TABLE_ENTRIES = "entries";
    private static final String TABLE_CASH_PAYMENTS = "cash_payments";
    private static final String TABLE_CASH_RECEIVED = "cash_received";
    private static final String TABLE_SESSIONS = "sessions";
    private static final String TABLE_USERS = "users";
    private static final String TABLE_APP_SETTINGS = "app_settings";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_SELLERS +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "seller_number TEXT, name TEXT NOT NULL, phone TEXT, remarks TEXT, " +
            "price_per_liter REAL DEFAULT 0, " +
            "session TEXT, created_date TEXT, is_active INTEGER DEFAULT 1)");

        db.execSQL("CREATE TABLE " + TABLE_OLD_SELLERS +
            "(id INTEGER PRIMARY KEY, " +
            "seller_number TEXT, name TEXT, phone TEXT, remarks TEXT, " +
            "price_per_liter REAL, session TEXT, " +
            "removed_date TEXT, final_balance REAL)");

        db.execSQL("CREATE TABLE " + TABLE_ENTRIES +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "seller_id INTEGER, session TEXT, date TEXT, " +
            "liters REAL, amount REAL)");

        db.execSQL("CREATE TABLE " + TABLE_CASH_PAYMENTS +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "seller_id INTEGER, session TEXT, date TEXT, " +
            "amount REAL, notes TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_CASH_RECEIVED +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "seller_id INTEGER, session TEXT, date TEXT, " +
            "amount REAL, notes TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_SESSIONS +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "session_name TEXT, month TEXT, year INTEGER, " +
            "start_date TEXT, end_date TEXT, status TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_USERS +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "username TEXT UNIQUE, password TEXT, " +
            "is_active INTEGER DEFAULT 1)");

        db.execSQL("CREATE TABLE " + TABLE_APP_SETTINGS +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "key TEXT UNIQUE, value TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SELLERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_OLD_SELLERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CASH_PAYMENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CASH_RECEIVED);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_APP_SETTINGS);
        onCreate(db);
    }

    // ==================== SELLER NUMBER ====================

    public String generateSellerNumber() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SELLERS, null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return "S" + String.format("%04d", count + 1);
    }

    // ==================== SELLERS ====================

    public long addSeller(String sellerNumber, String name, String phone, String remarks,
                         double pricePerLiter, String session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("seller_number", sellerNumber);
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("remarks", remarks);
        cv.put("price_per_liter", pricePerLiter);
        cv.put("session", session);
        cv.put("created_date", getCurrentDate());
        cv.put("is_active", 1);
        return db.insert(TABLE_SELLERS, null, cv);
    }

    public List<Seller> getAllSellers(String session) {
        List<Seller> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_SELLERS, null,
            "session=? AND is_active=1", new String[]{session},
            null, null, "seller_number ASC");
        while (c.moveToNext()) {
            list.add(cursorToSeller(c));
        }
        c.close();
        return list;
    }

    public Seller getSeller(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_SELLERS, null,
            "id=?", new String[]{String.valueOf(id)}, null, null, null);
        Seller seller = null;
        if (c.moveToFirst()) {
            seller = cursorToSeller(c);
        }
        c.close();
        return seller;
    }

    public void updateSellerPrice(int sellerId, double price) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("price_per_liter", price);
        db.update(TABLE_SELLERS, cv, "id=?",
            new String[]{String.valueOf(sellerId)});
    }

    // ==================== REACTIVATE OLD SELLER ====================

    public void reactivateSeller(int oldSellerId) {
        SQLiteDatabase db = this.getWritableDatabase();
        OldSeller old = getOldSeller(oldSellerId);
        if (old == null) return;

        ContentValues cv = new ContentValues();
        cv.put("seller_number", old.getSellerNumber());
        cv.put("name", old.getName());
        cv.put("phone", old.getPhone());
        cv.put("remarks", old.getRemarks());
        cv.put("price_per_liter", old.getPricePerLiter());
        cv.put("session", old.getSession());
        cv.put("created_date", getCurrentDate());
        cv.put("is_active", 1);
        db.insert(TABLE_SELLERS, null, cv);

        db.delete(TABLE_OLD_SELLERS, "id=?",
            new String[]{String.valueOf(oldSellerId)});
    }

    // ==================== REMOVE / DISABLE ====================

    public void removeSeller(int sellerId, String session) {
        SQLiteDatabase db = this.getWritableDatabase();

        double totalLiters = getTotalLiters(sellerId, session);
        double totalCashPaid = getTotalCashPayments(sellerId, session);
        double totalCashReceived = getTotalCashReceived(sellerId, session);
        Seller seller = getSeller(sellerId);
        double pricePerLiter = seller != null ? seller.getPricePerLiter() : 0;
        double milkAmount = totalLiters * pricePerLiter;
        double finalBalance = milkAmount - totalCashPaid + totalCashReceived;

        ContentValues cv = new ContentValues();
        cv.put("id", sellerId);
        cv.put("seller_number", seller.getSellerNumber());
        cv.put("name", seller.getName());
        cv.put("phone", seller.getPhone());
        cv.put("remarks", seller.getRemarks());
        cv.put("price_per_liter", pricePerLiter);
        cv.put("session", session);
        cv.put("removed_date", getCurrentDate());
        cv.put("final_balance", finalBalance);
        db.insert(TABLE_OLD_SELLERS, null, cv);

        ContentValues updateCv = new ContentValues();
        updateCv.put("is_active", 0);
        db.update(TABLE_SELLERS, updateCv, "id=?",
            new String[]{String.valueOf(sellerId)});
    }

    public void permanentlyDeleteSeller(int sellerId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ENTRIES, "seller_id=?",
            new String[]{String.valueOf(sellerId)});
        db.delete(TABLE_CASH_PAYMENTS, "seller_id=?",
            new String[]{String.valueOf(sellerId)});
        db.delete(TABLE_CASH_RECEIVED, "seller_id=?",
            new String[]{String.valueOf(sellerId)});
        db.delete(TABLE_SELLERS, "id=?",
            new String[]{String.valueOf(sellerId)});
    }

    public List<OldSeller> getOldSellers() {
        List<OldSeller> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_OLD_SELLERS, null, null, null,
            null, null, "removed_date DESC");
        while (c.moveToNext()) {
            list.add(new OldSeller(
                c.getInt(0), c.getString(1), c.getString(2), c.getString(3),
                c.getString(4), c.getDouble(5), c.getString(6),
                c.getString(7), c.getDouble(8)
            ));
        }
        c.close();
        return list;
    }

    public OldSeller getOldSeller(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_OLD_SELLERS, null,
            "id=?", new String[]{String.valueOf(id)}, null, null, null);
        OldSeller seller = null;
        if (c.moveToFirst()) {
            seller = new OldSeller(
                c.getInt(0), c.getString(1), c.getString(2), c.getString(3),
                c.getString(4), c.getDouble(5), c.getString(6),
                c.getString(7), c.getDouble(8)
            );
        }
        c.close();
        return seller;
    }

    // ==================== ENTRIES ====================

    public boolean hasEntryForDate(String session, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ENTRIES +
            " WHERE session=? AND date=?", new String[]{session, date});
        boolean has = false;
        if (c.moveToFirst()) {
            has = c.getInt(0) > 0;
        }
        c.close();
        return has;
    }

    public void deleteEntriesForDate(String session, String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ENTRIES, "session=? AND date=?",
            new String[]{session, date});
    }

    public long addEntry(int sellerId, String session, String date,
                        double liters, double pricePerLiter) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("seller_id", sellerId);
        cv.put("session", session);
        cv.put("date", date);
        cv.put("liters", liters);
        cv.put("amount", liters * pricePerLiter);
        return db.insert(TABLE_ENTRIES, null, cv);
    }

    public void updateEntry(int entryId, double liters, double pricePerLiter) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("liters", liters);
        cv.put("amount", liters * pricePerLiter);
        db.update(TABLE_ENTRIES, cv, "id=?",
            new String[]{String.valueOf(entryId)});
    }

    public void deleteEntry(int entryId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ENTRIES, "id=?",
            new String[]{String.valueOf(entryId)});
    }

    public List<Entry> getEntriesByDate(String session, String date) {
        List<Entry> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT e.*, s.name, s.seller_number FROM " + TABLE_ENTRIES + " e " +
            "JOIN " + TABLE_SELLERS + " s ON e.seller_id = s.id " +
            "WHERE e.session=? AND e.date=? ORDER BY s.seller_number",
            new String[]{session, date});
        while (c.moveToNext()) {
            list.add(new Entry(
                c.getInt(0), c.getInt(1), c.getString(3),
                c.getDouble(4), c.getDouble(5), c.getString(6), c.getString(7)
            ));
        }
        c.close();
        return list;
    }

    public List<Entry> getEntriesBySeller(int sellerId, String session) {
        List<Entry> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_ENTRIES, null,
            "seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session},
            null, null, "date ASC");
        while (c.moveToNext()) {
            list.add(new Entry(
                c.getInt(0), c.getInt(1), c.getString(3),
                c.getDouble(4), c.getDouble(5), null, null
            ));
        }
        c.close();
        return list;
    }

    public double getLastDayLiters(int sellerId, String session, String currentDate) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT liters FROM " + TABLE_ENTRIES +
            " WHERE seller_id=? AND session=? AND date < ?" +
            " ORDER BY date DESC LIMIT 1",
            new String[]{String.valueOf(sellerId), session, currentDate});
        double liters = 0;
        if (c.moveToFirst()) liters = c.getDouble(0);
        c.close();
        return liters;
    }

    public double getTotalLiters(int sellerId, String session) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT SUM(liters) FROM " + TABLE_ENTRIES +
            " WHERE seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session});
        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    public double getTotalAmount(int sellerId, String session) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT SUM(amount) FROM " + TABLE_ENTRIES +
            " WHERE seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session});
        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    // ==================== CASH PAYMENTS (You give to seller) ====================

    public long addCashPayment(int sellerId, String session, String date,
                               double amount, String notes) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("seller_id", sellerId);
        cv.put("session", session);
        cv.put("date", date);
        cv.put("amount", amount);
        cv.put("notes", notes);
        return db.insert(TABLE_CASH_PAYMENTS, null, cv);
    }

    public List<CashPayment> getCashPayments(int sellerId, String session) {
        List<CashPayment> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_CASH_PAYMENTS, null,
            "seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session},
            null, null, "date ASC");
        while (c.moveToNext()) {
            list.add(new CashPayment(
                c.getInt(0), c.getInt(1), c.getString(3),
                c.getDouble(4), c.getString(5)
            ));
        }
        c.close();
        return list;
    }

    public double getTotalCashPayments(int sellerId, String session) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT SUM(amount) FROM " + TABLE_CASH_PAYMENTS +
            " WHERE seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session});
        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    // ==================== CASH RECEIVED (From seller) ====================

    public long addCashReceived(int sellerId, String session, String date,
                                double amount, String notes) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("seller_id", sellerId);
        cv.put("session", session);
        cv.put("date", date);
        cv.put("amount", amount);
        cv.put("notes", notes);
        return db.insert(TABLE_CASH_RECEIVED, null, cv);
    }

    public List<CashReceived> getCashReceived(int sellerId, String session) {
        List<CashReceived> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_CASH_RECEIVED, null,
            "seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session},
            null, null, "date ASC");
        while (c.moveToNext()) {
            list.add(new CashReceived(
                c.getInt(0), c.getInt(1), c.getString(3),
                c.getDouble(4), c.getString(5)
            ));
        }
        c.close();
        return list;
    }

    public double getTotalCashReceived(int sellerId, String session) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
            "SELECT SUM(amount) FROM " + TABLE_CASH_RECEIVED +
            " WHERE seller_id=? AND session=?",
            new String[]{String.valueOf(sellerId), session});
        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    // ==================== SESSIONS ====================

    public void startSession(String sessionName, String month, int year) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("session_name", sessionName);
        cv.put("month", month);
        cv.put("year", year);
        cv.put("start_date", getCurrentDate());
        cv.put("status", "ACTIVE");
        db.insert(TABLE_SESSIONS, null, cv);
    }

    public void endSession(String sessionName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("end_date", getCurrentDate());
        cv.put("status", "COMPLETED");
        db.update(TABLE_SESSIONS, cv, "session_name=?",
            new String[]{sessionName});
    }

    public List<Session> getAllSessions() {
        List<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_SESSIONS, null, null, null,
            null, null, "id DESC");
        while (c.moveToNext()) {
            list.add(new Session(
                c.getInt(0), c.getString(1), c.getString(2),
                c.getInt(3), c.getString(4), c.getString(5), c.getString(6)
            ));
        }
        c.close();
        return list;
    }

    // ==================== COPY SELLERS FROM PREVIOUS ====================

    public void copySellersFromSession(String fromSession, String toSession) {
        List<Seller> sellers = getAllSellers(fromSession);
        for (Seller s : sellers) {
            addSeller(s.getSellerNumber(), s.getName(), s.getPhone(), s.getRemarks(),
                     s.getPricePerLiter(), toSession);
        }
    }

    // ==================== USER MANAGEMENT ====================

    public long addUser(String username, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("password", password);
        cv.put("is_active", 1);
        return db.insert(TABLE_USERS, null, cv);
    }

    public boolean validateUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_USERS, null,
            "username=? AND password=? AND is_active=1",
            new String[]{username, password}, null, null, null);
        boolean valid = c.moveToFirst();
        c.close();
        return valid;
    }

    public boolean hasUsers() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_USERS, null);
        boolean has = false;
        if (c.moveToFirst()) has = c.getInt(0) > 0;
        c.close();
        return has;
    }

    // ==================== APP SETTINGS ====================

    public void setSetting(String key, String value) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("key", key);
        cv.put("value", value);
        db.replace(TABLE_APP_SETTINGS, null, cv);
    }

    public String getSetting(String key) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_APP_SETTINGS, null,
            "key=?", new String[]{key}, null, null, null);
        String value = null;
        if (c.moveToFirst()) value = c.getString(2);
        c.close();
        return value;
    }

    // ==================== BACKUP & RESTORE ====================

    public boolean exportDatabase(String backupPath) {
        try {
            File src = new File(getDatabasePath(DB_NAME).getAbsolutePath());
            File dst = new File(backupPath);
            FileChannel source = new FileInputStream(src).getChannel();
            FileChannel destination = new FileOutputStream(dst).getChannel();
            destination.transferFrom(source, 0, source.size());
            source.close();
            destination.close();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean importDatabase(String backupPath) {
        try {
            File src = new File(backupPath);
            File dst = new File(getDatabasePath(DB_NAME).getAbsolutePath());
            FileChannel source = new FileInputStream(src).getChannel();
            FileChannel destination = new FileOutputStream(dst).getChannel();
            destination.transferFrom(source, 0, source.size());
            source.close();
            destination.close();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== HELPERS ====================

    private Seller cursorToSeller(Cursor c) {
        return new Seller(
            c.getInt(0), c.getString(1), c.getString(2), c.getString(3),
            c.getString(4), c.getDouble(5), c.getString(6),
            c.getString(7), c.getInt(8) == 1
        );
    }

    private String getCurrentDate() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd",
            java.util.Locale.getDefault()).format(new java.util.Date());
    }

    // ==================== MODEL CLASSES ====================

    public static class Entry {
        public int id, sellerId;
        public String date;
        public double liters, amount;
        public String sellerName;
        public String sellerNumber;

        public Entry(int id, int sid, String d, double l, double a, String sn, String snum) {
            this.id = id; this.sellerId = sid; this.date = d;
            this.liters = l; this.amount = a; this.sellerName = sn; this.sellerNumber = snum;
        }
    }

    public static class CashPayment {
        public int id, sellerId;
        public String date, notes;
        public double amount;

        public CashPayment(int id, int sid, String d, double a, String n) {
            this.id = id; this.sellerId = sid; this.date = d;
            this.amount = a; this.notes = n;
        }
    }

    public static class CashReceived {
        public int id, sellerId;
        public String date, notes;
        public double amount;

        public CashReceived(int id, int sid, String d, double a, String n) {
            this.id = id; this.sellerId = sid; this.date = d;
            this.amount = a; this.notes = n;
        }
    }

    public static class Session {
        public int id;
        public String sessionName, month;
        public int year;
        public String startDate, endDate, status;

        public Session(int id, String sn, String m, int y, String sd, String ed, String st) {
            this.id = id; this.sessionName = sn; this.month = m;
            this.year = y; this.startDate = sd; this.endDate = ed; this.status = st;
        }
    }
}
