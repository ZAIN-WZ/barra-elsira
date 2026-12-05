package com.sira.menbarra.data;

import org.json.JSONObject;

public class Category {
    public String name;
    public String description;
    public String emoji;
    public String color;

    public Category() {}

    public Category(String name, String description, String emoji, String color) {
        this.name = name;
        this.description = description;
        this.emoji = emoji;
        this.color = color;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("name", name);
            o.put("description", description);
            o.put("emoji", emoji);
            o.put("color", color);
        } catch (Exception ignored) {}
        return o;
    }

    public static Category fromJson(JSONObject o) {
        Category c = new Category();
        c.name = o.optString("name");
        c.description = o.optString("description");
        c.emoji = o.optString("emoji", "✨");
        c.color = o.optString("color", "#7C5CFF");
        return c;
    }
}
