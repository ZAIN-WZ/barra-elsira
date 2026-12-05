package com.sira.menbarra.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import com.sira.menbarra.R;

import java.util.HashMap;
import java.util.Map;

/**
 * مؤثرات صوتية احترافية (OGG 44.1kHz + Reverb) تُشغّل عبر SoundPool.
 * تحترم خيار «أصوات الواجهة» في الإعدادات.
 */
public final class SoundFx {
    private static SoundPool pool;
    private static final Map<Integer, Integer> IDS = new HashMap<>();
    private static final Map<Integer, Float> VOL = new HashMap<>();
    private static boolean started;

    private SoundFx() {}

    /** تحميل مسبق للأصوات (يُستدعى من BaseActivity). */
    public static void preload(Context c) {
        if (c != null) ensure(c);
    }

    private static synchronized void ensure(Context c) {
        if (started) return;
        started = true;
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            pool = new SoundPool.Builder().setMaxStreams(12).setAudioAttributes(attrs).build();
            load(c, R.raw.snd_click, 0.30f);
            load(c, R.raw.snd_tick, 0.24f);
            load(c, R.raw.snd_correct, 0.85f);
            load(c, R.raw.snd_wrong, 0.85f);
            load(c, R.raw.snd_reveal, 0.95f);
            load(c, R.raw.snd_start, 0.70f);
            load(c, R.raw.snd_award, 0.80f);
            load(c, R.raw.snd_win, 0.95f);
            load(c, R.raw.snd_ability, 0.80f);
            load(c, R.raw.snd_vote, 0.70f);
            load(c, R.raw.snd_whoosh, 0.55f);
        } catch (Exception e) {
            pool = null;
        }
    }

    private static void load(Context c, int res, float v) {
        try {
            IDS.put(res, pool.load(c, res, 1));
            VOL.put(res, v);
        } catch (Exception ignored) {}
    }

    private static void play(Context c, int res) {
        if (c == null || !Prefs.sound(c)) return;
        ensure(c);
        if (pool == null) return;
        Integer id = IDS.get(res);
        Float v = VOL.get(res);
        if (id == null || v == null || id == 0) return;
        try {
            pool.play(id, v, v, 1, 0, 1f);
        } catch (Exception ignored) {}
    }

    /** نقرة خفيفة لكل زر. */
    public static void click(Context c) { play(c, R.raw.snd_click); }

    /** تكّة سريعة أثناء تبديل الأسماء/الأحكام. */
    public static void tick(Context c) { play(c, R.raw.snd_tick); }

    /** إجابة صحيحة / نجاح. */
    public static void correct(Context c) { play(c, R.raw.snd_correct); }

    /** إجابة خاطئة / فشل. */
    public static void wrong(Context c) { play(c, R.raw.snd_wrong); }

    /** لحظة كشف برا السيرة أو ثبات الحكم. */
    public static void reveal(Context c) { play(c, R.raw.snd_reveal); }

    /** بداية جولة/لعبة. */
    public static void start(Context c) { play(c, R.raw.snd_start); }

    /** الحصول على أداة/جائزة. */
    public static void award(Context c) { play(c, R.raw.snd_award); }

    /** استخدام أداة. */
    public static void ability(Context c) { play(c, R.raw.snd_ability); }

    /** إرسال صوت في التصويت. */
    public static void vote(Context c) { play(c, R.raw.snd_vote); }

    /** انتقال/فتح نافذة. */
    public static void whoosh(Context c) { play(c, R.raw.snd_whoosh); }

    /** فوز/نهاية اللعبة. */
    public static void win(Context c) { play(c, R.raw.snd_win); }
}
