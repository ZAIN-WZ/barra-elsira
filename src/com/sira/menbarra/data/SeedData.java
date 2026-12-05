package com.sira.menbarra.data;

import android.content.Context;
import android.content.res.AssetManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class SeedData {
    /** Bump this whenever the built-in content changes so old installs re-seed. */
    public static final int SEED_VERSION = 2;

    /**
     * Names of the built-in categories shipped in the previous version.
     * They are removed on migration, then re-created from the new Syrian seed.
     * Any category the user created with a different name is preserved.
     */
    private static final String[] OLD_BUILTIN = {
            "الجاسوس", "مأكولات", "وظائف", "ملابس", "كرتون", "ألعاب",
            "دُوَل وُمدن", "كورة", "أنمي", "سيارات", "حلويات", "فواكه وخضار",
            "حيوانات", "شخصيات مشهورة", "مشروبات", "مسلسلات"
    };

    public static void seedIfNeeded(Context ctx) {
        Db db = Db.get(ctx);
        int current = version(db);
        if (current <= 0) {
            // Fresh install (or a database written before the marker existed).
            // Only seed when there is truly nothing, so restoring an empty
            // backup never brings the built-in content back.
            if (db.categories().isEmpty() && db.hokm(null).isEmpty()) {
                seedSiras(ctx, db);
                seedHokm(ctx, db);
            }
            db.setSetting("seed_version", String.valueOf(SEED_VERSION));
            return;
        }
        if (current < SEED_VERSION) {
            migrateBuiltIn(db);
            seedSiras(ctx, db);
            if (db.hokm(null).isEmpty()) seedHokm(ctx, db);
            db.setSetting("seed_version", String.valueOf(SEED_VERSION));
        }
    }

    private static int version(Db db) {
        try { return Integer.parseInt(db.getSetting("seed_version", "0")); }
        catch (Exception e) { return 0; }
    }

    /**
     * Removes only the old built-in content:
     * - siras flagged custom=0 (user-added/edited siras have custom=1)
     * - the old built-in category rows (user categories with other names stay)
     */
    private static void migrateBuiltIn(Db db) {
        try {
            db.getWritableDatabase().delete("siras", "custom=0", null);
            for (String name : OLD_BUILTIN) {
                db.getWritableDatabase().delete("categories", "name=?", new String[]{name});
            }
        } catch (Exception ignored) {}
    }

    private static String readAsset(Context ctx, String name) {
        try {
            AssetManager am = ctx.getAssets();
            InputStream in = am.open(name);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) { return "{}"; }
    }

    private static void seedSiras(Context ctx, Db db) {
        try {
            JSONObject root = new JSONObject(readAsset(ctx, "seed_siras.json"));
            JSONArray cats = root.optJSONArray("categories");
            if (cats == null) return;
            db.getWritableDatabase().beginTransaction();
            try {
                for (int i = 0; i < cats.length(); i++) {
                    JSONObject c = cats.getJSONObject(i);
                    String name = c.optString("name");
                    if (name == null || name.trim().isEmpty()) continue;
                    Category cat = new Category(
                            name,
                            c.optString("description", "سير بطابع سوري"),
                            c.optString("emoji", "✨"),
                            c.optString("color", "#7C5CFF"));
                    db.upsertCategory(cat);
                    JSONArray items = c.optJSONArray("items");
                    if (items != null) {
                        for (int j = 0; j < items.length(); j++) {
                            String title = items.optString(j, "").trim();
                            if (!title.isEmpty()) {
                                db.addSira(new Sira(title, "", name, "", "[]", false));
                            }
                        }
                    }
                }
                db.getWritableDatabase().setTransactionSuccessful();
            } finally {
                db.getWritableDatabase().endTransaction();
            }
        } catch (Exception ignored) {}
    }

    private static void seedHokm(Context ctx, Db db) {
        try {
            JSONObject root = new JSONObject(readAsset(ctx, "seed_ahkam.json"));
            JSONArray arr = root.optJSONArray("ahkam");
            if (arr == null) return;
            db.getWritableDatabase().beginTransaction();
            try {
                for (int i = 0; i < arr.length(); i++) {
                    db.addHokm(new Hokm(arr.getString(i), "عادية", false));
                }
                db.getWritableDatabase().setTransactionSuccessful();
            } finally {
                db.getWritableDatabase().endTransaction();
            }
        } catch (Exception ignored) {}
    }
}
