package com.sira.menbarra.data;

import org.json.JSONObject;

public class Hokm {
    public int id;
    public String text;
    public String mood;
    public boolean custom;

    public Hokm() {}

    public Hokm(String text, String mood, boolean custom) {
        this.text = text;
        this.mood = mood;
        this.custom = custom;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("text", text);
            o.put("mood", mood);
            o.put("custom", custom);
        } catch (Exception ignored) {}
        return o;
    }

    public static Hokm fromJson(JSONObject o) {
        Hokm h = new Hokm();
        h.id = o.optInt("id");
        h.text = o.optString("text");
        h.mood = o.optString("mood", "عادية");
        h.custom = o.optBoolean("custom");
        return h;
    }
}
