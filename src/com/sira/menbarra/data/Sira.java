package com.sira.menbarra.data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Sira {
    public int id;
    public String title;
    public String body;
    public String category;
    public String image;
    public String keywords;
    public boolean custom;
    public long createdAt;

    public Sira() {}

    public Sira(String title, String body, String category, String image, String keywords, boolean custom) {
        this.title = title;
        this.body = body;
        this.category = category;
        this.image = image;
        this.keywords = keywords;
        this.custom = custom;
        this.createdAt = System.currentTimeMillis();
    }

    public List<String> keywordList() {
        List<String> out = new ArrayList<>();
        if (keywords == null || keywords.trim().isEmpty()) return out;
        try {
            JSONArray a = new JSONArray(keywords);
            for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        } catch (Exception e) {
            for (String s : keywords.split(",")) if (!s.trim().isEmpty()) out.add(s.trim());
        }
        return out;
    }

    public void setKeywordList(List<String> list) {
        JSONArray a = new JSONArray();
        for (String s : list) if (s != null && !s.trim().isEmpty()) a.put(s.trim());
        keywords = a.toString();
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("title", title);
            o.put("body", body == null ? "" : body);
            o.put("category", category);
            o.put("image", image == null ? "" : image);
            o.put("keywords", keywords == null ? "[]" : keywords);
            o.put("custom", custom);
            o.put("createdAt", createdAt);
        } catch (Exception ignored) {}
        return o;
    }

    public static Sira fromJson(JSONObject o) {
        Sira s = new Sira();
        s.id = o.optInt("id");
        s.title = o.optString("title");
        s.body = o.optString("body");
        s.category = o.optString("category");
        s.image = o.optString("image");
        s.keywords = o.optString("keywords", "[]");
        s.custom = o.optBoolean("custom");
        s.createdAt = o.optLong("createdAt");
        return s;
    }
}
