package com.milkledger;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "MilkSession";
    private static final String KEY_SESSION = "current_session";
    private static final String KEY_MONTH = "month";
    private static final String KEY_YEAR = "year";
    private static final String KEY_ACTIVE = "is_active";
    private static final String KEY_USER = "current_user";

    private SharedPreferences pref;
    private SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    public void createSession(String month, int year) {
        editor.putString(KEY_SESSION, month + "_" + year);
        editor.putString(KEY_MONTH, month);
        editor.putInt(KEY_YEAR, year);
        editor.putBoolean(KEY_ACTIVE, true);
        editor.apply();
    }

    public String getCurrentSession() {
        return pref.getString(KEY_SESSION, null);
    }

    public String getMonth() {
        return pref.getString(KEY_MONTH, "");
    }

    public int getYear() {
        return pref.getInt(KEY_YEAR, 0);
    }

    public boolean isSessionActive() {
        return pref.getBoolean(KEY_ACTIVE, false);
    }

    public void endSession() {
        editor.putBoolean(KEY_ACTIVE, false);
        editor.apply();
    }

    public void setCurrentUser(String username) {
        editor.putString(KEY_USER, username);
        editor.apply();
    }

    public String getCurrentUser() {
        return pref.getString(KEY_USER, "");
    }

    public boolean hasPreviousSession() {
        return pref.getAll().size() > 0 && getCurrentSession() != null;
    }
}
