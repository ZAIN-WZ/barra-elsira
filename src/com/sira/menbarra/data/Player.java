package com.sira.menbarra.data;

import org.json.JSONObject;

public class Player {
    public int id;
    public String name;
    public int points;
    public String collectables;

    public Player() {}

    public Player(String name) {
        this.name = name;
        this.points = 0;
        this.collectables = "{}";
    }

    public JSONObject collectablesJson() {
        try { return new JSONObject(collectables == null ? "{}" : collectables); }
        catch (Exception e) { return new JSONObject(); }
    }

    public int collectableCount() {
        JSONObject o = collectablesJson();
        int n = 0;
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) n += o.optInt(it.next());
        return n;
    }

    public int countOf(String type) {
        return collectablesJson().optInt(type, 0);
    }

    public void addCollectable(String type, int qty) {
        try {
            JSONObject o = collectablesJson();
            o.put(type, o.optInt(type, 0) + qty);
            collectables = o.toString();
        } catch (Exception ignored) {}
    }

    public boolean useCollectable(String type) {
        try {
            JSONObject o = collectablesJson();
            int c = o.optInt(type, 0);
            if (c <= 0) return false;
            if (c == 1) o.remove(type); else o.put(type, c - 1);
            collectables = o.toString();
            return true;
        } catch (Exception e) { return false; }
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("points", points);
            o.put("collectables", collectables == null ? "{}" : collectables);
        } catch (Exception ignored) {}
        return o;
    }

    public static Player fromJson(JSONObject o) {
        Player p = new Player();
        p.id = o.optInt("id");
        p.name = o.optString("name");
        p.points = o.optInt("points");
        p.collectables = o.optString("collectables", "{}");
        return p;
    }
}
