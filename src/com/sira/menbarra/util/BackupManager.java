package com.sira.menbarra.util;

import android.content.Context;

import com.sira.menbarra.data.Category;
import com.sira.menbarra.data.Db;
import com.sira.menbarra.data.Hokm;
import com.sira.menbarra.data.Player;
import com.sira.menbarra.data.RoundRecord;
import com.sira.menbarra.data.SeedData;
import com.sira.menbarra.data.Sira;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class BackupManager {
    public static void export(Context c, OutputStream os) throws Exception {
        Db db = Db.get(c);
        JSONObject root = new JSONObject();
        root.put("app", "barra-elsira");
        root.put("version", 1);

        JSONArray cats = new JSONArray();
        for (Category cat : db.categories()) cats.put(cat.toJson());
        root.put("categories", cats);

        JSONArray siras = new JSONArray();
        Map<String, File> images = new HashMap<>();
        for (Sira s : db.allSiras()) {
            JSONObject o = s.toJson();
            if (s.image != null && !s.image.isEmpty()) {
                File f = new File(s.image);
                if (f.exists()) {
                    String name = "images/" + f.getName();
                    images.put(name, f);
                    o.put("image", name);
                } else o.put("image", "");
            }
            siras.put(o);
        }
        root.put("siras", siras);

        JSONArray players = new JSONArray();
        for (Player p : db.players()) players.put(p.toJson());
        root.put("players", players);

        JSONArray hokm = new JSONArray();
        for (Hokm h : db.hokm(null)) hokm.put(h.toJson());
        root.put("hokm", hokm);

        JSONArray rounds = new JSONArray();
        for (RoundRecord r : db.rounds(false)) rounds.put(r.toJson());
        root.put("rounds", rounds);

        ZipOutputStream zos = new ZipOutputStream(os);
        for (Map.Entry<String, File> e : images.entrySet()) {
            zos.putNextEntry(new ZipEntry(e.getKey()));
            FileInputStream in = new FileInputStream(e.getValue());
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
            in.close();
            zos.closeEntry();
        }
        zos.putNextEntry(new ZipEntry("data.json"));
        zos.write(root.toString().getBytes("UTF-8"));
        zos.closeEntry();
        zos.finish();
        zos.flush();
    }

    public static int[] importFrom(Context c, InputStream is, boolean replace) throws Exception {
        byte[] all = readAll(is);
        Db db = Db.get(c);
        Map<String, byte[]> images = new HashMap<>();
        String json = null;
        if (all.length >= 2 && all[0] == 'P' && all[1] == 'K') {
            ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(all));
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                byte[] data = readAll(zis);
                if ("data.json".equals(e.getName())) json = new String(data, "UTF-8");
                else if (e.getName().startsWith("images/")) images.put(e.getName(), data);
            }
            zis.close();
        } else {
            json = new String(all, "UTF-8");
        }
        if (json == null) throw new Exception("لم يتم العثور على data.json");
        JSONObject root = new JSONObject(json);

        int nSiras = 0, nPlayers = 0, nHokm = 0, nRounds = 0;
        android.database.sqlite.SQLiteDatabase tx = db.getWritableDatabase();
        String seedVersion = db.getSetting("seed_version", String.valueOf(SeedData.SEED_VERSION));
        boolean ownTx = !tx.inTransaction();
        if (ownTx) tx.beginTransaction();
        try {
            // Full replace must wipe everything first, then import only the
            // backup. The seed marker is kept so the built-in content is not
            // re-added later (that was the "merge" the user saw).
            if (replace) db.clearContentKeepSeed(seedVersion);

            JSONArray cats = root.optJSONArray("categories");
            if (cats != null) for (int i = 0; i < cats.length(); i++) db.upsertCategory(Category.fromJson(cats.getJSONObject(i)));

            List<Sira> existing = db.allSiras();
            JSONArray siras = root.optJSONArray("siras");
            if (siras != null) for (int i = 0; i < siras.length(); i++) {
                JSONObject o = siras.getJSONObject(i);
                String title = o.optString("title");
                String category = o.optString("category");
                if (!replace && containsSira(existing, title, category)) continue;
                Sira s = Sira.fromJson(o);
                s.id = 0;
                String image = o.optString("image");
                if (image.startsWith("images/") && images.containsKey(image)) {
                    s.image = saveImage(c, images.get(image));
                } else if (!image.startsWith("images/")) {
                    s.image = image;
                } else s.image = "";
                db.addSira(s);
                existing.add(s);
                nSiras++;
            }

            JSONArray players = root.optJSONArray("players");
            if (players != null) for (int i = 0; i < players.length(); i++) {
                Player p = Player.fromJson(players.getJSONObject(i));
                if (!replace && db.playerByName(p.name) != null) continue;
                long id = db.addPlayer(p.name);
                Player saved = db.player((int) id);
                if (saved != null) { saved.points = p.points; saved.collectables = p.collectables; db.savePlayer(saved); }
                nPlayers++;
            }

            JSONArray hokm = root.optJSONArray("hokm");
            if (hokm != null) {
                List<Hokm> existingH = db.hokm(null);
                for (int i = 0; i < hokm.length(); i++) {
                    Hokm h = Hokm.fromJson(hokm.getJSONObject(i));
                    if (!replace && containsHokm(existingH, h.text)) continue;
                    db.addHokm(h);
                    existingH.add(h);
                    nHokm++;
                }
            }

            JSONArray rounds = root.optJSONArray("rounds");
            if (rounds != null) for (int i = 0; i < rounds.length(); i++) {
                RoundRecord r = RoundRecord.fromJson(rounds.getJSONObject(i));
                r.id = 0;
                db.addRound(r);
                nRounds++;
            }

            if (ownTx) tx.setTransactionSuccessful();
        } finally {
            if (ownTx) tx.endTransaction();
        }

        if (replace) cleanupImages(c, db);
        return new int[]{nSiras, nPlayers, nHokm, nRounds};
    }

    /** Removes image files that are no longer referenced after a full replace. */
    private static void cleanupImages(Context c, Db db) {
        try {
            File dir = new File(c.getFilesDir(), "siras");
            File[] files = dir.listFiles();
            if (files == null) return;
            java.util.Set<String> used = new java.util.HashSet<>();
            for (Sira s : db.allSiras()) {
                if (s.image != null && !s.image.isEmpty()) used.add(new File(s.image).getName());
            }
            for (File f : files) if (!used.contains(f.getName())) f.delete();
        } catch (Exception ignored) {}
    }

    private static boolean containsSira(List<Sira> list, String title, String category) {
        for (Sira s : list) if (s.title.equals(title) && s.category.equals(category)) return true;
        return false;
    }

    private static boolean containsHokm(List<Hokm> list, String text) {
        for (Hokm h : list) if (h.text.equals(text)) return true;
        return false;
    }

    private static String saveImage(Context c, byte[] data) {
        try {
            File dir = new File(c.getFilesDir(), "siras");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "import_" + UUID.randomUUID().toString().replace("-", "") + ".jpg");
            FileOutputStream out = new FileOutputStream(f);
            out.write(data); out.close();
            return f.getAbsolutePath();
        } catch (Exception e) { return ""; }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }
}
