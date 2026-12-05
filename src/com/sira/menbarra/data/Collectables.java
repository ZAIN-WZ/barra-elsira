package com.sira.menbarra.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Collectables {
    public static final String SHOW_OUT = "SHOW_OUT_PLAYER";
    public static final String SHOW_SIRA = "SHOW_SALFA";
    public static final String SKIP_ROUND = "SKIP_ROUND";
    public static final String CHANGE_HOKM = "CHANGE_HOKOM_FOR_GAMEMODE";
    public static final String PREVENT_HOKM = "PREVENT_PLAYER_TO_GIVE_HOKOM";
    public static final String REMOVE_TWO = "REMOVE_TWO_SAWALEF";
    public static final String REMOVE_FOUR = "REMOVE_FOUR_SAWALEF";
    public static final String REMOVE_FIVE = "REMOVE_FIVE_SAWALEF";
    public static final String UP_100 = "UP_100_POINTS_FOR_PLAYER";
    public static final String DOWN_100 = "DOWN_100_POINTS_FOR_ALL";

    public static final String R_NORMAL = "NORMAL_RANK";
    public static final String R_EPIC = "EPIC_RANK";
    public static final String R_LEGENDARY = "LEGENDARY_RANK";
    public static final String R_METH = "METH_RANK";

    private static final Random RND = new Random();

    public static String[] types() {
        return new String[]{SHOW_OUT, SHOW_SIRA, SKIP_ROUND,
                CHANGE_HOKM, PREVENT_HOKM, REMOVE_TWO, REMOVE_FOUR, REMOVE_FIVE, UP_100, DOWN_100};
    }

    public static String rankOf(String type) {
        switch (type) {
            case SHOW_OUT: return R_LEGENDARY;
            case SHOW_SIRA: return R_EPIC;
            case SKIP_ROUND: return R_METH;
            case CHANGE_HOKM: return R_EPIC;
            case PREVENT_HOKM: return R_NORMAL;
            case REMOVE_TWO: return R_NORMAL;
            case REMOVE_FOUR: return R_EPIC;
            case REMOVE_FIVE: return R_LEGENDARY;
            case UP_100: return R_METH;
            case DOWN_100: return R_METH;
            default: return R_NORMAL;
        }
    }

    public static String nameOf(String type) {
        switch (type) {
            case SHOW_OUT: return "كشف برا السيرة";
            case SHOW_SIRA: return "كشف السيرة";
            case SKIP_ROUND: return "تخطي الجولة";
            case CHANGE_HOKM: return "تغيير الحكم";
            case PREVENT_HOKM: return "منع من إعطاء حكم";
            case REMOVE_TWO: return "حذف خيارين";
            case REMOVE_FOUR: return "حذف أربعة خيارات";
            case REMOVE_FIVE: return "حذف خمسة خيارات";
            case UP_100: return "زيادة 100 نقطة";
            case DOWN_100: return "إنقاص 100 للجميع";
            default: return type;
        }
    }

    public static String emojiOf(String type) {
        switch (type) {
            case SHOW_OUT: return "🕵️";
            case SHOW_SIRA: return "🔎";
            case SKIP_ROUND: return "⏭️";
            case CHANGE_HOKM: return "🔁";
            case PREVENT_HOKM: return "🤐";
            case REMOVE_TWO: return "✂️";
            case REMOVE_FOUR: return "✂️";
            case REMOVE_FIVE: return "✂️";
            case UP_100: return "⬆️";
            case DOWN_100: return "⬇️";
            default: return "✨";
        }
    }

    public static String descOf(String type) {
        switch (type) {
            case SHOW_OUT: return "تظهر لأبناء السيرة (داخل السيرة) عند كشف البطاقة أو أثناء الأسئلة، وتكشف لك من هو برا السيرة.";
            case SHOW_SIRA: return "تظهر لبرا السيرة عند كشف بطاقته أو أثناء الأسئلة، وتكشف لك السيرة الحقيقية كاملة.";
            case SKIP_ROUND: return "تظهر لبرا السيرة. تُنهي الجولة الحالية وتبدأ جولة جديدة.";
            case CHANGE_HOKM: return "تظهر لبرا السيرة بعد التصويت. تفتح اختيار حكم جديد بدل الحكم الحالي.";
            case PREVENT_HOKM: return "تظهر لبرا السيرة بعد التصويت. تُلغي حكم هذه الجولة بالكامل.";
            case REMOVE_TWO: return "تظهر لبرا السيرة في مرحلة التخمين. تحذف خيارين خاطئين من خيارات السيرة.";
            case REMOVE_FOUR: return "تظهر لبرا السيرة في مرحلة التخمين. تحذف أربعة خيارات خاطئة من خيارات السيرة.";
            case REMOVE_FIVE: return "تظهر لبرا السيرة في مرحلة التخمين. تحذف خمسة خيارات خاطئة من خيارات السيرة.";
            case UP_100: return "تظهر بعد التصويت. تزيد لك 100 نقطة فوراً.";
            case DOWN_100: return "تظهر بعد التصويت. تنقص 100 نقطة من جميع اللاعبين الآخرين.";
            default: return "";
        }
    }

    public static String rankName(String rank) {
        switch (rank) {
            case R_METH: return "أسطوري";
            case R_LEGENDARY: return "ملحمي+";
            case R_EPIC: return "ملحمي";
            default: return "عادي";
        }
    }

    public static String randomAward() {
        List<String> pool = new ArrayList<>();
        for (int i = 0; i < 7; i++) pool.add(R_NORMAL);
        if (RND.nextDouble() < 2.0 / 3.0) for (int i = 0; i < 3; i++) pool.add(R_EPIC);
        if (RND.nextDouble() < 0.5) pool.add(R_LEGENDARY);
        if (RND.nextDouble() < 1.0 / 3.0) pool.add(R_METH);
        String rank = pool.get(RND.nextInt(pool.size()));
        List<String> candidates = new ArrayList<>();
        for (String t : types()) if (rankOf(t).equals(rank)) candidates.add(t);
        if (candidates.isEmpty()) candidates.add(REMOVE_TWO);
        return candidates.get(RND.nextInt(candidates.size()));
    }
}
