package com.sira.menbarra.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Db extends SQLiteOpenHelper {
    private static final String NAME = "barra_elsira.db";
    private static final int VERSION = 1;
    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) { super(c, NAME, null, VERSION); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE categories(name TEXT PRIMARY KEY, description TEXT, emoji TEXT, color TEXT)");
        d.execSQL("CREATE TABLE siras(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, body TEXT, category TEXT NOT NULL, image TEXT, keywords TEXT, custom INTEGER, created_at INTEGER)");
        d.execSQL("CREATE INDEX idx_siras_cat ON siras(category)");
        d.execSQL("CREATE TABLE players(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT UNIQUE NOT NULL, points INTEGER DEFAULT 0, collectables TEXT DEFAULT '{}')");
        d.execSQL("CREATE TABLE hokm(id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, mood TEXT NOT NULL DEFAULT 'عادية', custom INTEGER DEFAULT 0)");
        d.execSQL("CREATE TABLE rounds(id INTEGER PRIMARY KEY AUTOINCREMENT, date INTEGER, category TEXT, sira_title TEXT, mode TEXT, outsider TEXT, hokm TEXT, players TEXT, votes TEXT, points TEXT, penalties TEXT, favorite INTEGER DEFAULT 0)");
        d.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT)");
    }

    @Override public void onUpgrade(SQLiteDatabase d, int oldV, int newV) { }

    // ---------- categories ----------
    public List<Category> categories() {
        List<Category> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT name,description,emoji,color FROM categories ORDER BY rowid", null);
        while (c.moveToNext()) out.add(new Category(c.getString(0), c.getString(1), c.getString(2), c.getString(3)));
        c.close();
        return out;
    }

    public Category category(String name) {
        Cursor c = getReadableDatabase().rawQuery("SELECT name,description,emoji,color FROM categories WHERE name=?", new String[]{name});
        Category cat = null;
        if (c.moveToFirst()) cat = new Category(c.getString(0), c.getString(1), c.getString(2), c.getString(3));
        c.close();
        return cat;
    }

    public void upsertCategory(Category cat) {
        ContentValues v = new ContentValues();
        v.put("name", cat.name);
        v.put("description", cat.description);
        v.put("emoji", cat.emoji);
        v.put("color", cat.color);
        getWritableDatabase().insertWithOnConflict("categories", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Renames a category and moves all of its siras to the new name. */
    public void updateCategory(String oldName, String newName, String description, String emoji, String color) {
        ContentValues v = new ContentValues();
        v.put("name", newName);
        v.put("description", description);
        v.put("emoji", emoji);
        v.put("color", color);
        getWritableDatabase().update("categories", v, "name=?", new String[]{oldName});
        ContentValues s = new ContentValues();
        s.put("category", newName);
        getWritableDatabase().update("siras", s, "category=?", new String[]{oldName});
    }

    // ---------- siras ----------
    public List<Sira> siras(String category) {
        List<Sira> out = new ArrayList<>();
        Cursor c;
        if (category == null || category.isEmpty()) {
            c = getReadableDatabase().rawQuery("SELECT id,title,body,category,image,keywords,custom,created_at FROM siras ORDER BY custom DESC, id DESC", null);
        } else {
            c = getReadableDatabase().rawQuery("SELECT id,title,body,category,image,keywords,custom,created_at FROM siras WHERE category=? ORDER BY custom DESC, id DESC", new String[]{category});
        }
        while (c.moveToNext()) out.add(readSira(c));
        c.close();
        return out;
    }

    public List<Sira> allSiras() { return siras(null); }
    public int countSiras(String category) { return siras(category).size(); }

    public Sira sira(int id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id,title,body,category,image,keywords,custom,created_at FROM siras WHERE id=?", new String[]{String.valueOf(id)});
        Sira s = null;
        if (c.moveToFirst()) s = readSira(c);
        c.close();
        return s;
    }

    private Sira readSira(Cursor c) {
        Sira s = new Sira();
        s.id = c.getInt(0);
        s.title = c.getString(1);
        s.body = c.getString(2);
        s.category = c.getString(3);
        s.image = c.getString(4);
        s.keywords = c.getString(5);
        s.custom = c.getInt(6) != 0;
        s.createdAt = c.getLong(7);
        return s;
    }

    public long addSira(Sira s) {
        ContentValues v = new ContentValues();
        v.put("title", s.title);
        v.put("body", s.body == null ? "" : s.body);
        v.put("category", s.category);
        v.put("image", s.image == null ? "" : s.image);
        v.put("keywords", s.keywords == null ? "[]" : s.keywords);
        v.put("custom", s.custom ? 1 : 0);
        v.put("created_at", s.createdAt == 0 ? System.currentTimeMillis() : s.createdAt);
        long id = getWritableDatabase().insert("siras", null, v);
        s.id = (int) id;
        return id;
    }

    public void updateSira(Sira s) {
        ContentValues v = new ContentValues();
        v.put("title", s.title);
        v.put("body", s.body == null ? "" : s.body);
        v.put("category", s.category);
        v.put("image", s.image == null ? "" : s.image);
        v.put("keywords", s.keywords == null ? "[]" : s.keywords);
        v.put("custom", s.custom ? 1 : 0);
        getWritableDatabase().update("siras", v, "id=?", new String[]{String.valueOf(s.id)});
    }

    public void deleteSira(int id) { getWritableDatabase().delete("siras", "id=?", new String[]{String.valueOf(id)}); }

    /** حذف النوع نفسه مع كل السير التابعة له. */
    public void deleteCategory(String name) {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
            d.delete("siras", "category=?", new String[]{name});
            d.delete("categories", "name=?", new String[]{name});
            d.setTransactionSuccessful();
        } finally {
            d.endTransaction();
        }
    }

    public List<Sira> randomSiras(String category, int limit, Set<Integer> exclude) {
        List<Sira> all = siras(category);
        if (exclude != null && !exclude.isEmpty()) {
            List<Sira> filtered = new ArrayList<>();
            for (Sira s : all) if (!exclude.contains(s.id)) filtered.add(s);
            all = filtered;
        }
        Collections.shuffle(all);
        if (all.size() > limit) all = new ArrayList<>(all.subList(0, limit));
        return all;
    }

    // ---------- players ----------
    public List<Player> players() {
        List<Player> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id,name,points,collectables FROM players ORDER BY id", null);
        while (c.moveToNext()) {
            Player p = new Player();
            p.id = c.getInt(0); p.name = c.getString(1); p.points = c.getInt(2); p.collectables = c.getString(3);
            out.add(p);
        }
        c.close();
        return out;
    }

    public Player player(int id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id,name,points,collectables FROM players WHERE id=?", new String[]{String.valueOf(id)});
        Player p = null;
        if (c.moveToFirst()) { p = new Player(); p.id = c.getInt(0); p.name = c.getString(1); p.points = c.getInt(2); p.collectables = c.getString(3); }
        c.close();
        return p;
    }

    public Player playerByName(String name) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id,name,points,collectables FROM players WHERE name=?", new String[]{name});
        Player p = null;
        if (c.moveToFirst()) { p = new Player(); p.id = c.getInt(0); p.name = c.getString(1); p.points = c.getInt(2); p.collectables = c.getString(3); }
        c.close();
        return p;
    }

    public long addPlayer(String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("points", 0);
        v.put("collectables", "{}");
        return getWritableDatabase().insert("players", null, v);
    }

    public void deletePlayer(int id) { getWritableDatabase().delete("players", "id=?", new String[]{String.valueOf(id)}); }

    public void addPoints(int id, int delta) {
        getWritableDatabase().execSQL("UPDATE players SET points=points+? WHERE id=?", new Object[]{delta, id});
    }

    public void setPoints(int id, int points) {
        ContentValues v = new ContentValues(); v.put("points", points);
        getWritableDatabase().update("players", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void resetPoints() { getWritableDatabase().execSQL("UPDATE players SET points=0"); }

    public void savePlayer(Player p) {
        ContentValues v = new ContentValues();
        v.put("name", p.name);
        v.put("points", p.points);
        v.put("collectables", p.collectables == null ? "{}" : p.collectables);
        getWritableDatabase().update("players", v, "id=?", new String[]{String.valueOf(p.id)});
    }

    // ---------- hokm ----------
    public List<Hokm> hokm(String mood) {
        List<Hokm> out = new ArrayList<>();
        Cursor c;
        if (mood == null || mood.isEmpty()) c = getReadableDatabase().rawQuery("SELECT id,text,mood,custom FROM hokm ORDER BY id", null);
        else c = getReadableDatabase().rawQuery("SELECT id,text,mood,custom FROM hokm WHERE mood=? ORDER BY id", new String[]{mood});
        while (c.moveToNext()) {
            Hokm h = new Hokm(); h.id = c.getInt(0); h.text = c.getString(1); h.mood = c.getString(2); h.custom = c.getInt(3) != 0;
            out.add(h);
        }
        c.close();
        return out;
    }

    public long addHokm(Hokm h) {
        ContentValues v = new ContentValues();
        v.put("text", h.text); v.put("mood", h.mood == null ? "عادية" : h.mood); v.put("custom", h.custom ? 1 : 0);
        return getWritableDatabase().insert("hokm", null, v);
    }

    public void updateHokm(Hokm h) {
        ContentValues v = new ContentValues();
        v.put("text", h.text); v.put("mood", h.mood); v.put("custom", h.custom ? 1 : 0);
        getWritableDatabase().update("hokm", v, "id=?", new String[]{String.valueOf(h.id)});
    }

    public void deleteHokm(int id) { getWritableDatabase().delete("hokm", "id=?", new String[]{String.valueOf(id)}); }

    // ---------- rounds ----------
    public long addRound(RoundRecord r) {
        ContentValues v = new ContentValues();
        v.put("date", r.date == 0 ? System.currentTimeMillis() : r.date);
        v.put("category", r.category);
        v.put("sira_title", r.siraTitle);
        v.put("mode", r.mode);
        v.put("outsider", r.outsider);
        v.put("hokm", r.hokm == null ? "" : r.hokm);
        v.put("players", r.players);
        v.put("votes", r.votes);
        v.put("points", r.points);
        v.put("penalties", r.penalties == null ? "{}" : r.penalties);
        v.put("favorite", r.favorite ? 1 : 0);
        return getWritableDatabase().insert("rounds", null, v);
    }

    public List<RoundRecord> rounds(boolean favOnly) {
        List<RoundRecord> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id,date,category,sira_title,mode,outsider,hokm,players,votes,points,penalties,favorite FROM rounds" + (favOnly ? " WHERE favorite=1" : "") + " ORDER BY date DESC", null);
        while (c.moveToNext()) {
            RoundRecord r = new RoundRecord();
            r.id = c.getInt(0); r.date = c.getLong(1); r.category = c.getString(2); r.siraTitle = c.getString(3);
            r.mode = c.getString(4); r.outsider = c.getString(5); r.hokm = c.getString(6);
            r.players = c.getString(7); r.votes = c.getString(8); r.points = c.getString(9);
            r.penalties = c.getString(10); r.favorite = c.getInt(11) != 0;
            out.add(r);
        }
        c.close();
        return out;
    }

    public void setFavorite(int id, boolean fav) {
        ContentValues v = new ContentValues(); v.put("favorite", fav ? 1 : 0);
        getWritableDatabase().update("rounds", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteRound(int id) { getWritableDatabase().delete("rounds", "id=?", new String[]{String.valueOf(id)}); }
    public void clearRounds() { getWritableDatabase().delete("rounds", null, null); }

    // ---------- settings ----------
    public String getSetting(String key, String def) {
        Cursor c = getReadableDatabase().rawQuery("SELECT value FROM settings WHERE key=?", new String[]{key});
        String v = def;
        if (c.moveToFirst()) v = c.getString(0);
        c.close();
        return v;
    }

    public void setSetting(String key, String value) {
        ContentValues v = new ContentValues(); v.put("key", key); v.put("value", value);
        getWritableDatabase().insertWithOnConflict("settings", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void clearAll() {
        SQLiteDatabase d = getWritableDatabase();
        // Keep the seed marker so a full restore is not followed by re-seeding
        // the built-in content (which looked like a merge to the user).
        String seedVersion = getSetting("seed_version", "");
        d.delete("siras", null, null);
        d.delete("categories", null, null);
        d.delete("players", null, null);
        d.delete("hokm", null, null);
        d.delete("rounds", null, null);
        d.delete("settings", null, null);
        if (!seedVersion.isEmpty()) setSetting("seed_version", seedVersion);
    }

    /** Deletes every row but keeps the seed marker, used by full replace restore. */
    public void clearContentKeepSeed(String seedVersion) {
        SQLiteDatabase d = getWritableDatabase();
        d.delete("siras", null, null);
        d.delete("categories", null, null);
        d.delete("players", null, null);
        d.delete("hokm", null, null);
        d.delete("rounds", null, null);
        setSetting("seed_version", seedVersion);
    }
}
