package com.sira.menbarra.util;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("barra_prefs", Context.MODE_PRIVATE);
    }
    public static boolean haptics(Context c) { return p(c).getBoolean("haptics", true); }
    public static void setHaptics(Context c, boolean v) { p(c).edit().putBoolean("haptics", v).apply(); }
    public static boolean sound(Context c) { return p(c).getBoolean("sound", true); }
    public static void setSound(Context c, boolean v) { p(c).edit().putBoolean("sound", v).apply(); }
    public static boolean tutorialSeen(Context c) { return p(c).getBoolean("tutorial", false); }
    public static void setTutorialSeen(Context c) { p(c).edit().putBoolean("tutorial", true).apply(); }
    public static String lastMode(Context c) { return p(c).getString("last_mode", "pointsMode"); }
    public static void setLastMode(Context c, String v) { p(c).edit().putString("last_mode", v).apply(); }
    public static boolean penalty(Context c) { return p(c).getBoolean("penalty", true); }
    public static void setPenalty(Context c, boolean v) { p(c).edit().putBoolean("penalty", v).apply(); }
    public static boolean changeCategory(Context c) { return p(c).getBoolean("change_category", false); }
    public static void setChangeCategory(Context c, boolean v) { p(c).edit().putBoolean("change_category", v).apply(); }
    public static boolean collectables(Context c) { return p(c).getBoolean("collectables", true); }
    public static void setCollectables(Context c, boolean v) { p(c).edit().putBoolean("collectables", v).apply(); }
    public static String hokmMode(Context c) { return p(c).getString("hokm_mode", "wheel"); }
    public static void setHokmMode(Context c, String v) { p(c).edit().putString("hokm_mode", v).apply(); }
    public static int rounds(Context c) { return p(c).getInt("rounds", 5); }
    public static void setRounds(Context c, int v) { p(c).edit().putInt("rounds", v).apply(); }
}
