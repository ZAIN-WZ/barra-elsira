package com.sira.menbarra.data;

import org.json.JSONObject;

public class RoundRecord {
    public int id;
    public long date;
    public String category;
    public String siraTitle;
    public String mode;
    public String outsider;
    public String hokm;
    public String players;
    public String votes;
    public String points;
    public String penalties;
    public boolean favorite;

    public RoundRecord() {}

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("date", date);
            o.put("category", category);
            o.put("siraTitle", siraTitle);
            o.put("mode", mode);
            o.put("outsider", outsider);
            o.put("hokm", hokm == null ? "" : hokm);
            o.put("players", players == null ? "[]" : players);
            o.put("votes", votes == null ? "{}" : votes);
            o.put("points", points == null ? "{}" : points);
            o.put("penalties", penalties == null ? "{}" : penalties);
            o.put("favorite", favorite);
        } catch (Exception ignored) {}
        return o;
    }

    public static RoundRecord fromJson(JSONObject o) {
        RoundRecord r = new RoundRecord();
        r.id = o.optInt("id");
        r.date = o.optLong("date");
        r.category = o.optString("category");
        r.siraTitle = o.optString("siraTitle");
        r.mode = o.optString("mode");
        r.outsider = o.optString("outsider");
        r.hokm = o.optString("hokm");
        r.players = o.optString("players", "[]");
        r.votes = o.optString("votes", "{}");
        r.points = o.optString("points", "{}");
        r.penalties = o.optString("penalties", "{}");
        r.favorite = o.optBoolean("favorite");
        return r;
    }
}
