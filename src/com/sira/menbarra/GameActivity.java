package com.sira.menbarra;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.sira.menbarra.data.Collectables;
import com.sira.menbarra.data.Hokm;
import com.sira.menbarra.data.Player;
import com.sira.menbarra.data.Prompts;
import com.sira.menbarra.data.RoundRecord;
import com.sira.menbarra.data.Sira;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.ui.WheelView;
import com.sira.menbarra.util.ImageStore;
import com.sira.menbarra.util.SoundFx;
import com.sira.menbarra.util.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class GameActivity extends BaseActivity {
    private final Random rnd = new Random();

    private String category;        // "" = random each round
    private String mode;
    private String hokmMode;
    private boolean penaltyEnabled;
    private boolean changeCategoryEnabled;
    private boolean collectablesEnabled;

    private List<Player> players = new ArrayList<>();
    private final Set<Integer> usedSiras = new HashSet<>();
    private final Map<Integer, Integer> strikes = new HashMap<>();
    private final Set<Integer> eliminated = new HashSet<>();

    private int roundNo = 0;
    private String activeCategory = "";
    private Sira currentSira;
    private Player outsider;
    private List<Sira> guessOptions = new ArrayList<>();
    private int removedGuessOptions = 0;

    private int revealIndex = 0;
    private int voteIndex = 0;
    private final Map<Integer, Integer> votes = new LinkedHashMap<>();
    private final Set<Integer> voteExcluded = new HashSet<>();
    private Integer accusedId = null;
    private boolean guessCorrect = false;
    private boolean resultsComputed = false;
    private boolean roundSaved = false;
    private boolean categoryChangedThisRound = false;
    private boolean hokmDisabled = false;
    private boolean hokmRequested = false;
    private Hokm currentHokm;

    private final Map<Integer, Integer> roundPoints = new LinkedHashMap<>();
    private final Map<Integer, Integer> penalties = new LinkedHashMap<>();
    private final List<String> awards = new ArrayList<>();

    /** المرحلة الحالية للواجهة: role / ask / guess / results — تتحكم بأدوات اللاعب الصحيحة. */
    private String uiPhase = "role";

    private int basicAskIndex = 0;
    private int customAskerId = -1;
    private int customTargetId = -1;
    private int freeAskTurn = 0;
    private int freeTargetId = -1;
    private static final int BASIC_ASKS = 4;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        category = str(i, "category", "");
        mode = str(i, "mode", "pointsMode");
        hokmMode = str(i, "hokmMode", "wheel");
        penaltyEnabled = bool(i, "penalty", true);
        changeCategoryEnabled = bool(i, "changeCategory", false);
        collectablesEnabled = bool(i, "collectables", true);
        reloadPlayers();
        if (players.size() < 3) {
            toast("تحتاج ٣ لاعبين على الأقل");
            finish();
            return;
        }
        startNewRound();
    }

    @Override public void onBackPressed() {
        if (players == null || players.isEmpty()) { super.onBackPressed(); return; }
        new AlertDialog.Builder(this)
                .setTitle("إنهاء اللعبة؟")
                .setMessage("سيتم حفظ الجولة الحالية في السجل إن كانت مكتملة.")
                .setPositiveButton("إنهاء", (d, w) -> { saveRoundIfNeeded(); finish(); })
                .setNegativeButton("متابعة", null)
                .show();
    }

    private void reloadPlayers() {
        List<Player> fresh = db.players();
        for (Player p : fresh) {
            boolean found = false;
            for (Player old : players) if (old.id == p.id) { found = true; break; }
            if (!found) strikes.put(p.id, 0);
        }
        players = fresh;
    }

    private List<Player> activePlayers() {
        List<Player> out = new ArrayList<>();
        for (Player p : players) if (!eliminated.contains(p.id)) out.add(p);
        return out;
    }

    private Player byId(int id) {
        for (Player p : players) if (p.id == id) return p;
        return null;
    }

    private String nameOf(int id) {
        Player p = byId(id);
        return p == null ? "—" : p.name;
    }

    private boolean outsiderCaught() {
        return accusedId != null && outsider != null && accusedId == outsider.id;
    }

    // ======================= round start / roles =======================

    private void startNewRound() {
        reloadPlayers();
        if (activePlayers().size() < 3) { showLeaderboard(true); return; }
        roundNo++;
        SoundFx.start(this);
        resultsComputed = false;
        roundSaved = false;
        categoryChangedThisRound = false;
        guessCorrect = false;
        accusedId = null;
        votes.clear();
        roundPoints.clear();
        penalties.clear();
        awards.clear();
        voteExcluded.clear();
        removedGuessOptions = 0;
        hokmDisabled = false;
        hokmRequested = false;
        currentHokm = null;

        activeCategory = resolveCategory();
        List<Sira> opts = db.randomSiras(activeCategory, 12, usedSiras);
        if (opts.isEmpty()) {
            usedSiras.clear();
            opts = db.randomSiras(activeCategory, 12, null);
        }
        if (opts.isEmpty()) {
            toast("لا توجد سير في هذا النوع. أضف كلمات أولاً.");
            finish();
            return;
        }
        guessOptions = new ArrayList<>(opts);
        currentSira = opts.get(0);
        usedSiras.add(currentSira.id);
        // خلط الخيارات بعد اختيار السيرة الصحيحة، حتى لا تكون الإجابة الصحيحة دائماً أول خيار
        Collections.shuffle(guessOptions, rnd);

        List<Player> active = activePlayers();
        outsider = active.get(rnd.nextInt(active.size()));
        revealIndex = 0;
        voteIndex = 0;
        basicAskIndex = 0;
        customAskerId = -1;
        customTargetId = -1;
        freeAskTurn = 0;
        freeTargetId = -1;
        showPassScreen(0);
    }

    private String resolveCategory() {
        String chosen = category;
        if (chosen == null || chosen.isEmpty()) {
            List<String> pool = new ArrayList<>();
            for (com.sira.menbarra.data.Category c : db.categories()) if (db.countSiras(c.name) > 0) pool.add(c.name);
            if (pool.isEmpty()) return "عام";
            return pool.get(rnd.nextInt(pool.size()));
        }
        if (db.countSiras(chosen) == 0) {
            for (com.sira.menbarra.data.Category c : db.categories()) {
                if (db.countSiras(c.name) > 0) return c.name;
            }
        }
        return chosen;
    }

    private void showPassScreen(int index) {
        revealIndex = index;
        if (index >= players.size()) { startAskPhase(); return; }
        Player p = players.get(index);
        LinearLayout s = screen(true);

        LinearLayout head = row();
        TextView badge = tv("🎭", 22, 0xFFFFFFFF, false);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.bg_badge);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.addView(badge);
        head.addView(hspace(10));
        LinearLayout ht = column();
        ht.addView(label("توزيع الأدوار", 11, COL_MUTED));
        ht.addView(tv("الجولة " + roundNo + " • " + activeCategory, 16, COL_TEXT, true));
        head.addView(ht, weight());
        s.addView(head);
        s.addView(space(26));

        LinearLayout center = column();
        center.setGravity(Gravity.CENTER);
        center.setPadding(0, dp(20), 0, dp(20));

        TextView av = tv(initial(p.name), 34, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackgroundResource(R.drawable.bg_avatar);
        av.setLayoutParams(new LinearLayout.LayoutParams(dp(104), dp(104)));
        center.addView(av);
        center.addView(space(16));
        center.addView(tv(p.name, 26, COL_TEXT, true));
        center.addView(space(6));
        TextView hint = label("مرّر الجهاز إلى " + p.name + " فقط\nلا يُسمح للنظر إلى الشاشة الآن", 13, COL_MUTED);
        hint.setGravity(Gravity.CENTER);
        center.addView(hint);
        center.addView(space(24));
        TextView reveal = primaryButton("أنا " + p.name + " • اكشف بطاقتي");
        reveal.setTextSize(15);
        reveal.setOnClickListener(v -> { Ui.haptic(v); showRoleScreen(p); });
        center.addView(reveal, matchWrap());
        s.addView(center);

        s.addView(space(30));
        LinearLayout progress = row();
        for (int i = 0; i < players.size(); i++) {
            View bar = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(5), 1f);
            lp.leftMargin = dp(2); lp.rightMargin = dp(2);
            bar.setLayoutParams(lp);
            bar.setBackgroundColor(i < index ? COL_PRIMARY : (i == index ? COL_ACCENT : 0x33FFFFFF));
            progress.addView(bar);
        }
        s.addView(progress);
        TextView count = label((index + 1) + " من " + players.size(), 11, COL_MUTED);
        count.setGravity(Gravity.CENTER);
        count.setPadding(0, dp(8), 0, 0);
        s.addView(count);
    }

    private void showRoleScreen(Player p) {
        uiPhase = "role";
        LinearLayout s = screen(true);
        boolean isOut = p.id == outsider.id;
        s.addView(label("بطاقتك السرية", 12, COL_MUTED));
        s.addView(space(10));

        LinearLayout card = column();
        card.setBackgroundResource(isOut ? R.drawable.bg_role_out : R.drawable.bg_role_in);
        card.setPadding(dp(20), dp(22), dp(20), dp(22));

        LinearLayout top = row();
        TextView e = tv(isOut ? "🕵️" : "✅", 30, 0xFFFFFFFF, false);
        top.addView(e);
        top.addView(hspace(10));
        LinearLayout tt = column();
        tt.addView(label(isOut ? "أنت" : "أنت", 12, 0xFFD8D3F7));
        tt.addView(tv(isOut ? "برا السيرة!" : "داخل السيرة", 26, Color.WHITE, true));
        top.addView(tt, weight());
        card.addView(top);
        card.addView(space(16));

        if (isOut) {
            card.addView(tv("تظاهر أنك تعرف السيرة!", 17, Color.WHITE, true));
            card.addView(space(6));
            card.addView(label("استمع جيداً لإجابات الآخرين، اسأل أسئلة ذكية، ولا تكشف أنك لا تعرف. في نهاية الجولة ستخمّن السيرة الصحيحة لتربح ١٠٠ نقطة.", 13, 0xFFF3D6DE));
            card.addView(space(14));
            card.addView(label("النوع: " + activeCategory, 13, 0xFFFFFFFF));
        } else {
            card.addView(tv(currentSira.title, 24, Color.WHITE, true));
            card.addView(space(4));
            card.addView(label("النوع: " + activeCategory, 12, 0xFFBDF3E6));
            if (currentSira.body != null && !currentSira.body.trim().isEmpty()) {
                card.addView(space(10));
                card.addView(label(currentSira.body, 13, 0xFFE8FFF9));
            }
            List<String> kws = currentSira.keywordList();
            if (!kws.isEmpty()) {
                card.addView(space(10));
                card.addView(label("تلميحات: " + join(kws.toArray(new String[0]), " • ", 0), 12, 0xFFBDF3E6));
            }
            card.addView(space(12));
            card.addView(label("لا تذكر السيرة صراحة. صفها وتحدث عنها دون كشفها.", 12, 0xFFBDF3E6));
        }
        card.addView(space(16));
        card.addView(label("لا تُظهر هذه البطاقة لأي لاعب آخر.", 11, 0xCCFFFFFF));
        s.addView(card);
        s.addView(space(18));

        List<String> roleTools = validTools(p, "role");
        if (!roleTools.isEmpty()) {
            TextView ab = secondaryButton("🎒 استخدام أداة (" + roleTools.size() + ")");
            ab.setOnClickListener(v -> { Ui.haptic(v); showAbilities(p, "role"); });
            s.addView(ab, matchWrap());
            s.addView(space(8));
        }

        TextView next = primaryButton(revealIndex + 1 >= players.size() ? "تم • ابدأ النقاش" : "تم • اللاعب التالي");
        next.setOnClickListener(v -> {
            Ui.haptic(v);
            if (revealIndex + 1 >= players.size()) startAskPhase();
            else showPassScreen(revealIndex + 1);
        });
        s.addView(next, matchWrap());
        s.addView(space(8));
        TextView back = ghostButton("عرض البطاقة مرة أخرى");
        back.setOnClickListener(v -> showRoleScreen(p));
        s.addView(back, matchWrap());
        Ui.pop(card);
    }

    // ======================= turn-based questions =======================

    private void startAskPhase() {
        basicAskIndex = 0;
        customAskerId = -1;
        customTargetId = -1;
        freeAskTurn = 0;
        freeTargetId = -1;
        showBasicAskTurn(0);
    }

    // أربعة أسئلة أساسية بالدور، بدون فرض نص السؤال
    private void showBasicAskTurn(int index) {
        uiPhase = "ask";
        List<Player> active = activePlayers();
        if (active.size() < 2) { showVoteIntro(); return; }
        if (index >= BASIC_ASKS) { showFreeAskMenu(); return; }
        basicAskIndex = index;
        customAskerId = -1;
        customTargetId = -1;
        int activeCount = active.size();
        boolean lastBasic = index == BASIC_ASKS - 1;
        // آخر سؤال أساسي: آخر لاعب يسأل أول لاعب، فتكتمل الدائرة
        Player asker = lastBasic ? active.get(activeCount - 1) : active.get(index % activeCount);
        Player target = lastBasic ? active.get(0) : active.get((index + 1) % activeCount);

        LinearLayout s = screen(true);
        LinearLayout head = row();
        TextView badge = tv("💬", 22, 0xFFFFFFFF, false);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.bg_badge);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.addView(badge);
        head.addView(hspace(10));
        LinearLayout ht = column();
        ht.addView(label("الجولة " + roundNo + " • " + activeCategory, 11, COL_MUTED));
        ht.addView(tv("الأسئلة الأساسية", 19, COL_TEXT, true));
        head.addView(ht, weight());
        s.addView(head);
        s.addView(space(20));

        LinearLayout who = column();
        who.setGravity(Gravity.CENTER);
        TextView av = tv(initial(asker.name), 28, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackgroundResource(R.drawable.bg_avatar);
        av.setLayoutParams(new LinearLayout.LayoutParams(dp(86), dp(86)));
        who.addView(av);
        who.addView(space(10));
        TextView name = tv(asker.name, 24, COL_TEXT, true);
        name.setGravity(Gravity.CENTER);
        who.addView(name);
        TextView role = label("دورك تسأل " + target.name, 13, COL_MUTED);
        role.setGravity(Gravity.CENTER);
        who.addView(role);
        s.addView(who);
        s.addView(space(20));

        LinearLayout q = heroCard();
        q.addView(label("السؤال " + (index + 1) + " من " + BASIC_ASKS, 12, 0xFFD8D3F7));
        q.addView(space(8));
        q.addView(tv(asker.name + " يسأل " + target.name, 22, 0xFFFFFFFF, true));
        q.addView(space(8));
        q.addView(label("اسألوه أي سؤال عن السيرة… وخلّي الكل يسمع الجواب. لا تكشف السيرة صراحة.", 12, 0xFFD8D3F7));
        s.addView(q);
        s.addView(space(12));

        List<String> askerTools = validTools(asker, "ask");
        if (!askerTools.isEmpty()) {
            TextView cap = secondaryButton("🎒 أدوات " + asker.name + " (" + askerTools.size() + ")");
            cap.setOnClickListener(v -> { Ui.haptic(v); showAbilities(asker, "ask"); });
            s.addView(cap, matchWrap());
            s.addView(space(8));
        }

        TextView next = primaryButton(index + 1 >= BASIC_ASKS ? "بعد الأسئلة الأربعة • السؤال بالدور" : "السؤال التالي");
        next.setOnClickListener(v -> {
            Ui.haptic(v);
            if (index + 1 >= BASIC_ASKS) showFreeAskMenu();
            else showBasicAskTurn(index + 1);
        });
        s.addView(next, matchWrap());
        s.addView(space(10));

        TextView skip = ghostButton("تخطي هذه الجولة");
        skip.setOnClickListener(v -> confirmSkip());
        s.addView(skip, matchWrap());
        s.addView(space(14));

        LinearLayout progress = row();
        for (int i = 0; i < BASIC_ASKS; i++) {
            View bar = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(5), 1f);
            lp.leftMargin = dp(2); lp.rightMargin = dp(2);
            bar.setLayoutParams(lp);
            bar.setBackgroundColor(i < index ? COL_PRIMARY : (i == index ? COL_ACCENT : 0x33FFFFFF));
            progress.addView(bar);
        }
        s.addView(progress);
        TextView count = label((index + 1) + " من " + BASIC_ASKS + " • " + (lastBasic ? "آخر لاعب يسأل أول لاعب" : "كل واحد يسأل اللي بعده"), 11, COL_MUTED);
        count.setGravity(Gravity.CENTER);
        count.setPadding(0, dp(8), 0, 0);
        s.addView(count);
    }

    // بعد الأربعة الأساسية: السؤال بالبروتوكول — كل لاعب يسأل اللي بعده
    private void showFreeAskMenu() {
        uiPhase = "ask";
        List<Player> active = activePlayers();
        if (active.size() < 2) { showVoteIntro(); return; }
        customAskerId = -1;
        customTargetId = -1;
        freeTargetId = -1;
        Player asker = active.get((BASIC_ASKS + freeAskTurn) % active.size());

        LinearLayout s = screen(true);
        LinearLayout head = row();
        TextView badge = tv("🎤", 22, 0xFFFFFFFF, false);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.bg_badge);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.addView(badge);
        head.addView(hspace(10));
        LinearLayout ht = column();
        ht.addView(label("الجولة " + roundNo + " • " + activeCategory, 11, COL_MUTED));
        ht.addView(tv("دور " + asker.name + " ليسأل", 19, COL_TEXT, true));
        head.addView(ht, weight());
        s.addView(head);
        s.addView(space(16));

        LinearLayout info = cardAlt();
        info.addView(tv("بروتوكول السؤال", 15, COL_TEXT, true));
        info.addView(space(4));
        info.addView(label("بعد الأسئلة الأربعة الأساسية، السؤال يمشي بالدور: كل لاعب يسأل اللي بعده. السائل محدّد، وانتو بتختاروا مين يجاوب.", 12, COL_MUTED));
        s.addView(info);
        s.addView(space(16));

        LinearLayout who = column();
        who.setGravity(Gravity.CENTER);
        TextView av = tv(initial(asker.name), 28, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackgroundResource(R.drawable.bg_avatar);
        av.setLayoutParams(new LinearLayout.LayoutParams(dp(86), dp(86)));
        who.addView(av);
        who.addView(space(10));
        TextView name = tv(asker.name, 24, COL_TEXT, true);
        name.setGravity(Gravity.CENTER);
        who.addView(name);
        TextView role = label("دورك تسأل — اختار من يجاوب", 13, COL_MUTED);
        role.setGravity(Gravity.CENTER);
        who.addView(role);
        s.addView(who);
        s.addView(space(16));

        s.addView(label("مين يجاوب " + asker.name + "؟", 12, COL_MUTED));
        s.addView(space(6));

        final TextView preview = label("اختاروا المُجيب", 13, COL_MUTED);
        preview.setGravity(Gravity.CENTER);

        final LinearLayout targetBox = column();
        List<Player> others = new ArrayList<>();
        for (Player p : active) if (p.id != asker.id) others.add(p);
        PlayerPicker targetPicker = new PlayerPicker(others, freeTargetId, id -> {
            freeTargetId = id;
            Player t = byId(id);
            if (t != null) {
                preview.setText("🎤 " + asker.name + " يسأل " + t.name);
                preview.setTextColor(COL_ACCENT);
            }
        });
        targetBox.addView(targetPicker.view);
        s.addView(targetBox);
        s.addView(space(10));

        s.addView(preview);
        s.addView(space(10));

        TextView start = primaryButton("🎤 ابدأ السؤال");
        start.setOnClickListener(v -> {
            Ui.haptic(v);
            if (freeTargetId <= 0) { toast("اختاروا مين يجاوب أولاً"); return; }
            if (freeTargetId == asker.id) { toast("اختاروا لاعباً آخر"); return; }
            showCustomAsk(asker.id, freeTargetId);
        });
        s.addView(start, matchWrap());
        s.addView(space(8));

        TextView vote = secondaryButton("🗳️ إلى التصويت");
        vote.setOnClickListener(v -> { Ui.haptic(v); showVoteIntro(); });
        s.addView(vote, matchWrap());
        s.addView(space(10));

        TextView skip = ghostButton("تخطي هذه الجولة");
        skip.setOnClickListener(v -> confirmSkip());
        s.addView(skip, matchWrap());
    }

    /** شبكة بطاقات لاعبين قابلة للاختيار (بدل القوائم المنسدلة). */
    private final class PlayerPicker {
        final LinearLayout view = column();
        private final Map<Integer, TextView> chips = new HashMap<>();
        int selected = -1;

        PlayerPicker(List<Player> active, int initial, java.util.function.IntConsumer onPick) {
            LinearLayout r = null;
            for (int i = 0; i < active.size(); i++) {
                if (i % 3 == 0) {
                    r = row();
                    view.addView(r, matchWrap());
                    if (i > 0) view.addView(space(6));
                }
                final Player p = active.get(i);
                TextView c = chip(p.name, false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dp(3), 0, dp(3), 0);
                c.setLayoutParams(lp);
                c.setGravity(Gravity.CENTER);
                c.setOnClickListener(v -> {
                    Ui.haptic(v);
                    selected = p.id;
                    refresh();
                    onPick.accept(p.id);
                });
                chips.put(p.id, c);
                if (r != null) r.addView(c);
            }
            selected = initial;
            refresh();
        }

        void refresh() {
            for (Map.Entry<Integer, TextView> e : chips.entrySet()) {
                e.getValue().setBackgroundResource(
                        e.getKey() == selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            }
        }
    }

    // سؤال إضافي اختاره اللاعبون بأنفسهم
    private void showCustomAsk(int askerId, int targetId) {
        uiPhase = "ask";
        Player asker = byId(askerId);
        Player target = byId(targetId);
        if (asker == null || target == null || asker.id == target.id) { showFreeAskMenu(); return; }
        customAskerId = askerId;
        customTargetId = targetId;

        LinearLayout s = screen(true);
        LinearLayout head = row();
        TextView badge = tv("🎤", 22, 0xFFFFFFFF, false);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.bg_badge);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.addView(badge);
        head.addView(hspace(10));
        LinearLayout ht = column();
        ht.addView(label("الجولة " + roundNo + " • " + activeCategory, 11, COL_MUTED));
        ht.addView(tv("سؤال إضافي", 19, COL_TEXT, true));
        head.addView(ht, weight());
        s.addView(head);
        s.addView(space(20));

        LinearLayout who = column();
        who.setGravity(Gravity.CENTER);
        TextView av = tv(initial(asker.name), 28, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackgroundResource(R.drawable.bg_avatar);
        av.setLayoutParams(new LinearLayout.LayoutParams(dp(86), dp(86)));
        who.addView(av);
        who.addView(space(10));
        TextView name = tv(asker.name, 24, COL_TEXT, true);
        name.setGravity(Gravity.CENTER);
        who.addView(name);
        TextView role = label("دورك تسأل " + target.name, 13, COL_MUTED);
        role.setGravity(Gravity.CENTER);
        who.addView(role);
        s.addView(who);
        s.addView(space(20));

        LinearLayout q = heroCard();
        q.addView(label("سؤال من اختياركم", 12, 0xFFD8D3F7));
        q.addView(space(8));
        q.addView(tv(asker.name + " يسأل " + target.name, 22, 0xFFFFFFFF, true));
        q.addView(space(8));
        q.addView(label("اسألوه أي سؤال عن السيرة… وخلّي الكل يسمع الجواب. لا تكشف السيرة صراحة.", 12, 0xFFD8D3F7));
        s.addView(q);
        s.addView(space(12));

        List<String> askerTools = validTools(asker, "ask");
        if (!askerTools.isEmpty()) {
            TextView cap = secondaryButton("🎒 أدوات " + asker.name + " (" + askerTools.size() + ")");
            cap.setOnClickListener(v -> { Ui.haptic(v); showAbilities(asker, "ask"); });
            s.addView(cap, matchWrap());
            s.addView(space(8));
        }

        TextView vote = primaryButton("🗳️ إلى التصويت");
        vote.setOnClickListener(v -> { Ui.haptic(v); showVoteIntro(); });
        s.addView(vote, matchWrap());
        s.addView(space(8));

        TextView another = secondaryButton("🎲 السؤال التالي (بالدور)");
        another.setOnClickListener(v -> { Ui.haptic(v); freeAskTurn++; showFreeAskMenu(); });
        s.addView(another, matchWrap());
        s.addView(space(10));

        TextView skip = ghostButton("تخطي هذه الجولة");
        skip.setOnClickListener(v -> confirmSkip());
        s.addView(skip, matchWrap());
    }

    private void refreshAskScreen() {
        if (customAskerId > 0) showCustomAsk(customAskerId, customTargetId);
        else showBasicAskTurn(basicAskIndex);
    }

    private void showVoteIntro() {
        LinearLayout s = screen(true);
        LinearLayout center = column();
        center.setGravity(Gravity.CENTER);
        center.setPadding(0, dp(50), 0, 0);
        center.addView(tv("🗳️", 48, 0xFFFFFFFF, false));
        center.addView(space(10));
        center.addView(tv("خلصت الأسئلة", 26, COL_TEXT, true));
        center.addView(space(6));
        TextView hint = label("هل أنتوا جاهزين؟\nصوّتوا على اللاعب اللي بتشكوا إنه برا السيرة.\nالتصويت سري، والجهاز بيدور على كل لاعب.", 14, COL_MUTED);
        hint.setGravity(Gravity.CENTER);
        center.addView(hint);
        center.addView(space(24));
        TextView vote = primaryButton("🗳️ بدء التصويت");
        vote.setOnClickListener(v -> { Ui.haptic(v); SoundFx.whoosh(this); voteIndex = 0; showVoteTurn(); });
        center.addView(vote, matchWrap());
        center.addView(space(8));
        TextView back = ghostButton("رجوع للأسئلة الحرة");
        back.setOnClickListener(v -> showFreeAskMenu());
        center.addView(back, matchWrap());
        s.addView(center);
    }

    private void confirmSkip() {
        new AlertDialog.Builder(this)
                .setTitle("تخطي الجولة")
                .setMessage("ستُحفظ الجولة في السجل بدون نقاط وتُبدأ جولة جديدة.")
                .setPositiveButton("تخطي", (d, w) -> {
                    saveRoundIfNeeded();
                    roundSaved = true;
                    startNewRound();
                })
                .setNegativeButton("إلغاء", null).show();
    }

    // ======================= outsider guess =======================

    private void showGuessPass() {
        uiPhase = "guess";
        LinearLayout s = screen(true);
        LinearLayout center = column();
        center.setGravity(Gravity.CENTER);
        center.setPadding(0, dp(40), 0, 0);
        TextView av = tv(initial(outsider.name), 30, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackgroundResource(R.drawable.bg_role_out);
        av.setLayoutParams(new LinearLayout.LayoutParams(dp(96), dp(96)));
        center.addView(av);
        center.addView(space(16));
        center.addView(tv("حان وقت التخمين", 24, COL_TEXT, true));
        center.addView(space(6));
        TextView h = label("التصويت انتهى…\nمرّر الجهاز إلى " + outsider.name + " ليخمّن السيرة الصحيحة", 13, COL_MUTED);
        h.setGravity(Gravity.CENTER);
        center.addView(h);
        center.addView(space(24));
        TextView btn = primaryButton("أنا " + outsider.name + " • ابدأ التخمين");
        btn.setOnClickListener(v -> { Ui.haptic(v); showGuessOptions(); });
        center.addView(btn, matchWrap());
        s.addView(center);
    }

    private void showGuessOptions() {
        uiPhase = "guess";
        LinearLayout s = screen(true);
        s.addView(label("تخمين برا السيرة", 12, COL_MUTED));
        s.addView(space(6));
        s.addView(tv(outsider.name + "، اختر السيرة الصحيحة:", 20, COL_TEXT, true));
        s.addView(space(4));
        s.addView(label("الإجابة الصحيحة = +١٠٠ نقطة لك.", 12, COL_SUCCESS));
        s.addView(space(12));

        List<String> guessTools = validTools(outsider, "guess");
        if (!guessTools.isEmpty()) {
            TextView ab = secondaryButton("🎒 أدوات برا السيرة (" + guessTools.size() + ")");
            ab.setOnClickListener(v -> { Ui.haptic(v); showAbilities(outsider, "guess"); });
            s.addView(ab, matchWrap());
            s.addView(space(12));
        } else {
            s.addView(space(6));
        }

        List<Sira> shown = new ArrayList<>(guessOptions);
        int toRemove = removedGuessOptions;
        int idx = shown.size() - 1;
        while (toRemove > 0 && shown.size() > 2 && idx > 0) {
            if (shown.get(idx).id != currentSira.id) { shown.remove(idx); toRemove--; }
            idx--;
        }
        for (int i = 0; i < shown.size(); i++) {
            Sira option = shown.get(i);
            LinearLayout b = card();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            b.setLayoutParams(lp);
            LinearLayout r = row();
            TextView num = tv(String.valueOf(i + 1), 14, 0xFFFFFFFF, true);
            num.setGravity(Gravity.CENTER);
            num.setBackgroundResource(R.drawable.bg_avatar);
            num.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
            r.addView(num);
            r.addView(hspace(10));
            r.addView(tv(option.title, 16, COL_TEXT, true), weight());
            r.addView(tv("›", 22, COL_MUTED, false));
            b.addView(r);
            b.setClickable(true);
            b.setFocusable(true);
            b.setOnClickListener(v -> {
                Ui.haptic(v);
                guessCorrect = option.id == currentSira.id;
                if (guessCorrect) SoundFx.correct(this); else SoundFx.wrong(this);
                computeResults();
            });
            s.addView(b);
        }
        s.addView(space(8));
        TextView hint = label("لا يوجد عقاب على التخمين الخاطئ… فقط خسارة الفرصة.", 11, COL_MUTED);
        hint.setGravity(Gravity.CENTER);
        s.addView(hint, matchWrap());
    }

    // ======================= reveal before guess =======================

    private void showRevealScreen() {
        boolean caught = outsiderCaught();
        boolean tie = accusedId == null && !votes.isEmpty();
        LinearLayout s = screen(true);
        LinearLayout hero = heroCard();
        hero.setGravity(Gravity.CENTER);
        hero.setBackgroundResource(caught ? R.drawable.bg_role_in : R.drawable.bg_role_out);
        hero.addView(tv(caught ? "🎯" : (tie ? "⚖️" : "🕵️"), 44, 0xFFFFFFFF, false));
        hero.addView(space(8));
        hero.addView(tv(caught ? "تم كشف برا السيرة!" : (tie ? "تعادل في التصويت… ما في متهم رئيسي" : "برا السيرة هرب من التصويت!"), 21, 0xFFFFFFFF, true));
        hero.addView(space(8));
        hero.addView(label("برا السيرة كان: " + outsider.name, 15, 0xFFF5F7FF));
        if (accusedId != null) hero.addView(label("أكثر من صوّتوا عليه: " + nameOf(accusedId), 13, 0xFFF5F7FF));
        else if (tie) hero.addView(label("كل صوت محفوظ، والنقاط تُحسب للإجابة الصحيحة فقط.", 13, 0xFFF5F7FF));
        s.addView(hero);
        s.addView(space(16));

        LinearLayout note = card();
        note.addView(tv("🎯 قبل النقاط… نسأل برا السيرة", 15, COL_TEXT, true));
        note.addView(space(6));
        note.addView(label("التصويت خلص. هلق منمرّر الجهاز لـ " + outsider.name + " ليخمّن السيرة الصحيحة. إذا عرفها، بتربح ١٠٠ نقطة، وإذا ما عرفها… بتخسر فرصتها.", 13, COL_MUTED));
        s.addView(note);
        s.addView(space(16));

        TextView go = primaryButton("🎯 اسأل " + outsider.name + " عن السيرة");
        go.setOnClickListener(v -> { Ui.haptic(v); showGuessPass(); });
        s.addView(go, matchWrap());
    }

    // ======================= voting =======================

    private void showVoteTurn() {
        while (voteIndex < players.size() && eliminated.contains(players.get(voteIndex).id)) voteIndex++;
        if (voteIndex >= players.size()) { tallyVotes(); return; }
        Player voter = players.get(voteIndex);
        LinearLayout s = screen(true);

        LinearLayout head = row();
        TextView av = tv(initial(voter.name), 16, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackgroundResource(R.drawable.bg_avatar);
        av.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.addView(av);
        head.addView(hspace(10));
        LinearLayout ht = column();
        ht.addView(label("التصويت السري", 11, COL_MUTED));
        ht.addView(tv("دور " + voter.name, 18, COL_TEXT, true));
        head.addView(ht, weight());
        s.addView(head);
        s.addView(space(8));
        s.addView(tv("من تعتقد أنه برا السيرة؟", 20, COL_TEXT, true));
        s.addView(space(4));
        s.addView(label("لا يمكنك التصويت لنفسك. سيبقى اختيارك مخفياً.", 12, COL_MUTED));
        s.addView(space(14));

        List<Player> candidates = new ArrayList<>();
        for (Player p : players) {
            if (p.id == voter.id || eliminated.contains(p.id) || voteExcluded.contains(p.id)) continue;
            candidates.add(p);
        }
        for (Player p : candidates) {
            LinearLayout b = card();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            b.setLayoutParams(lp);
            LinearLayout r = row();
            TextView pav = tv(initial(p.name), 14, Color.WHITE, true);
            pav.setGravity(Gravity.CENTER);
            pav.setBackgroundResource(R.drawable.bg_avatar);
            pav.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
            r.addView(pav);
            r.addView(hspace(10));
            r.addView(tv(p.name, 16, COL_TEXT, true), weight());
            r.addView(label("اختيار", 11, COL_MUTED));
            b.addView(r);
            b.setClickable(true);
            b.setFocusable(true);
            b.setOnClickListener(v -> {
                Ui.haptic(v);
                votes.put(voter.id, p.id);
                SoundFx.vote(this);
                voteIndex++;
                showVoteTurn();
            });
            s.addView(b);
        }
        s.addView(space(10));
        TextView note = label(voter.name + "، لا تُظهر الشاشة لمن بعدك.", 11, COL_MUTED);
        note.setGravity(Gravity.CENTER);
        s.addView(note, matchWrap());
    }

    private void tallyVotes() {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Map.Entry<Integer, Integer> e : votes.entrySet()) {
            counts.put(e.getValue(), counts.getOrDefault(e.getValue(), 0) + 1);
        }
        int max = -1;
        List<Integer> tied = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            if (e.getValue() > max) { max = e.getValue(); tied.clear(); tied.add(e.getKey()); }
            else if (e.getValue() == max) tied.add(e.getKey());
        }
        if (tied.isEmpty()) { accusedId = null; showOutsiderRevealAnimation(); return; }
        if (tied.size() == 1) { accusedId = tied.get(0); showOutsiderRevealAnimation(); return; }
        // تعادل: لا يوجد متهم رئيسي ولا اختيار يدوي — يُحفظ اختيار كل لاعب وتُحسب نقاطه لاحقاً
        accusedId = null;
        showOutsiderRevealAnimation();
    }

    /**
     * حركة كشف برا السيرة: أسماء اللاعبين تتبدّل بسرعة (مثل اختيار الحكم)
     * ثم تثبت على اللاعب الذي هو برا السيرة.
     */
    private void showOutsiderRevealAnimation() {
        uiPhase = "reveal";
        LinearLayout s = screen(true);
        s.addView(label("النتيجة", 12, COL_MUTED));
        s.addView(space(6));
        s.addView(tv("مين برا السيرة؟", 24, COL_TEXT, true));
        s.addView(space(16));

        LinearLayout hero = heroCard();
        hero.setGravity(Gravity.CENTER);
        final TextView display = tv("…", 30, Color.WHITE, true);
        display.setGravity(Gravity.CENTER);
        display.setPadding(dp(16), dp(40), dp(16), dp(40));
        hero.addView(display, matchWrap());
        hero.addView(space(8));
        final TextView sub = label("جاري كشف اللاعب…", 12, 0xFFD8D3F7);
        sub.setGravity(Gravity.CENTER);
        hero.addView(sub);
        s.addView(hero);
        s.addView(space(16));

        final TextView next = primaryButton("متابعة");
        next.setEnabled(false);
        next.setAlpha(0.4f);
        s.addView(next, matchWrap());
        s.addView(space(8));
        TextView skip = ghostButton("تخطي الحركة");
        s.addView(skip, matchWrap());

        final List<Player> active = activePlayers();
        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] running = {true};
        final int[] step = {0};
        final int total = 16 + rnd.nextInt(7);
        final Runnable ticker = new Runnable() {
            @Override public void run() {
                if (!running[0]) return;
                if (step[0] < total) {
                    Player rp = active.get(rnd.nextInt(active.size()));
                    display.setText(rp.name);
                    display.setTextColor(Color.WHITE);
                    SoundFx.tick(GameActivity.this);
                    step[0]++;
                    handler.postDelayed(this, 50L + step[0] * 7L);
                } else {
                    display.setText(outsider.name);
                    display.setTextColor(COL_ACCENT);
                    sub.setText("هو برا السيرة! 🕵️");
                    running[0] = false;
                    next.setEnabled(true);
                    next.setAlpha(1f);
                    SoundFx.reveal(GameActivity.this);
                }
            }
        };
        handler.post(ticker);

        next.setOnClickListener(v -> {
            if (!next.isEnabled()) return;
            running[0] = false;
            handler.removeCallbacksAndMessages(null);
            Ui.haptic(v);
            showRevealScreen();
        });
        skip.setOnClickListener(v -> {
            running[0] = false;
            handler.removeCallbacksAndMessages(null);
            display.setText(outsider.name);
            display.setTextColor(COL_ACCENT);
            sub.setText("هو برا السيرة! 🕵️");
            next.setEnabled(true);
            next.setAlpha(1f);
            SoundFx.reveal(GameActivity.this);
        });
    }

    // ======================= results =======================

    private void computeResults() {
        if (resultsComputed) { showResults(); return; }
        resultsComputed = true;
        boolean caught = outsiderCaught();

        // correct voters
        List<Integer> correctVoters = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : votes.entrySet()) {
            if (e.getValue() == outsider.id) correctVoters.add(e.getKey());
        }
        // awards — ممكن أكثر من لاعب يكسب أداة، وليس دائماً:
        // المؤهلون هم من خمّن صح (صوّت لبرا السيرة) + برا السيرة إذا عرف السيرة.
        boolean anyAward = false;
        if (collectablesEnabled) {
            List<Integer> eligible = new ArrayList<>(correctVoters);
            if (guessCorrect && !eligible.contains(outsider.id)) eligible.add(outsider.id);
            Collections.shuffle(eligible, rnd);
            int given = 0;
            for (int id : eligible) {
                // أول فائز بفرصة 50%، وأي فائز إضافي بفرصة أقل (30%) حتى يكون التعدد ممكناً لا مؤكداً
                double chance = given == 0 ? 0.50 : 0.30;
                if (rnd.nextDouble() < chance) {
                    Player p = byId(id);
                    if (p != null) {
                        String type = Collectables.randomAward();
                        p.addCollectable(type, 1);
                        db.savePlayer(p);
                        awards.add(p.name + " حصل على " + Collectables.emojiOf(type) + " " + Collectables.nameOf(type));
                        given++;
                        anyAward = true;
                    }
                }
            }
        }
        if (anyAward) SoundFx.award(this);
        // points
        for (int id : correctVoters) award(id, 100);
        // برا السيرة: ١٠٠ نقطة كحد أقصى في الجولة (سواء عرف السيرة أو هرب)
        if (guessCorrect || !caught) award(outsider.id, 100);

        // member mode — من خمّن غلط يخسر قلباً
        if ("memberMode".equals(mode)) {
            Set<Integer> lostHeart = new HashSet<>();
            for (Map.Entry<Integer, Integer> e : votes.entrySet()) {
                if (e.getValue() != outsider.id) lostHeart.add(e.getKey());
            }
            if (caught) lostHeart.add(outsider.id);
            for (int id : lostHeart) addStrike(id);
        }
        reloadPlayers();
        showResults();
    }

    private void addStrike(int id) {
        int n = strikes.getOrDefault(id, 0) + 1;
        strikes.put(id, n);
        if (n >= 3) { eliminated.add(id); awards.add(nameOf(id) + " فقد كل قلوبه وخرج من اللعبة!"); }
    }

    private void award(int id, int delta) {
        if (id <= 0) return;
        db.addPoints(id, delta);
        roundPoints.put(id, roundPoints.getOrDefault(id, 0) + delta);
    }

    private boolean gameFinished() {
        if ("memberMode".equals(mode)) return activePlayers().size() <= 1;
        return false;
    }

    private void showResults() {
        uiPhase = "results";
        LinearLayout s = screen(true);
        boolean caught = outsiderCaught();

        TextView eyebrow = label("نتيجة الجولة " + roundNo, 12, COL_MUTED);
        s.addView(eyebrow);
        s.addView(space(6));

        LinearLayout verdict = heroCard();
        verdict.setGravity(Gravity.CENTER);
        verdict.setBackgroundResource(caught ? R.drawable.bg_role_in : R.drawable.bg_role_out);
        verdict.addView(tv(caught ? "🎯" : "🕵️", 34, 0xFFFFFFFF, false));
        verdict.addView(space(6));
        verdict.addView(tv(caught ? "تم كشف برا السيرة!" : "نجح برا السيرة في الهروب!", 20, 0xFFFFFFFF, true));
        verdict.addView(space(8));
        verdict.addView(label("برا السيرة كان: " + outsider.name, 14, 0xFFF5F7FF));
        verdict.addView(label("السيرة: " + currentSira.title, 13, 0xFFF5F7FF));
        if (accusedId != null) verdict.addView(label("اتهمتم: " + nameOf(accusedId), 12, 0xFFF5F7FF));
        else if (!votes.isEmpty()) verdict.addView(label("تعادل… ما في متهم رئيسي", 12, 0xFFF5F7FF));
        verdict.addView(label("تخمين السيرة: " + (guessCorrect ? "صحيح ✅" : "خاطئ ❌"), 12, 0xFFF5F7FF));
        s.addView(verdict);
        s.addView(space(12));

        if (collectablesEnabled) {
            List<Player> withTools = new ArrayList<>();
            for (Player p : activePlayers()) if (!validTools(p, "results").isEmpty()) withTools.add(p);
            if (!withTools.isEmpty()) {
                LinearLayout ab = cardAlt();
                ab.addView(tv("🎒 أداة بعد التصويت", 14, COL_ACCENT, true));
                ab.addView(space(4));
                ab.addView(label("تغيير/منع الحكم، أو زيادة/إنقاص النقاط — حسب الأداة التي يملكها اللاعب.", 12, COL_MUTED));
                ab.addView(space(8));
                TextView pickTool = secondaryButton("اختيار اللاعب والأداة");
                pickTool.setOnClickListener(v -> { Ui.haptic(v); showResultsToolPicker(withTools); });
                ab.addView(pickTool, matchWrap());
                s.addView(ab);
                s.addView(space(12));
            }
        }

        if (!votes.isEmpty()) {
            LinearLayout voteCard = card();
            voteCard.addView(tv("تصويت كل لاعب", 14, COL_TEXT, true));
            voteCard.addView(space(6));
            for (Map.Entry<Integer, Integer> e : votes.entrySet()) {
                int voterId = e.getKey();
                int targetId = e.getValue();
                boolean right = targetId == outsider.id;
                LinearLayout r = row();
                r.setPadding(0, dp(3), 0, dp(3));
                r.addView(tv(nameOf(voterId) + " ← " + nameOf(targetId), 13, COL_TEXT, false), weight());
                r.addView(tv(right ? "✓ +١٠٠" : "✗ ٠", 13, right ? COL_SUCCESS : COL_MUTED, true));
                voteCard.addView(r);
            }
            voteCard.addView(space(4));
            voteCard.addView(label("الإجابة الصحيحة = ١٠٠ نقطة، والإجابة الخاطئة = ٠.", 11, COL_MUTED));
            s.addView(voteCard);
            s.addView(space(12));
        }

        if (!roundPoints.isEmpty()) {
            LinearLayout pts = card();
            pts.addView(tv("تغيّر النقاط في هذه الجولة", 14, COL_TEXT, true));
            pts.addView(space(6));
            for (Map.Entry<Integer, Integer> e : roundPoints.entrySet()) {
                LinearLayout r = row();
                r.setPadding(0, dp(3), 0, dp(3));
                r.addView(tv(nameOf(e.getKey()), 13, COL_TEXT, false), weight());
                int v = e.getValue();
                r.addView(tv((v >= 0 ? "+" : "") + v, 14, v >= 0 ? COL_SUCCESS : COL_DANGER, true));
                pts.addView(r);
            }
            s.addView(pts);
            s.addView(space(12));
        }

        if ("pointsMode".equals(mode)) {
            LinearLayout totals = cardAlt();
            totals.addView(tv("مجموع النقاط التراكمي", 14, COL_TEXT, true));
            totals.addView(space(6));
            List<Player> sortedTotals = new ArrayList<>(players);
            Collections.sort(sortedTotals, (a, b) -> Integer.compare(b.points, a.points));
            for (Player p : sortedTotals) {
                LinearLayout r = row();
                r.setPadding(0, dp(3), 0, dp(3));
                r.addView(tv(p.name, 13, COL_TEXT, false), weight());
                r.addView(tv(String.valueOf(p.points), 15, COL_ACCENT, true));
                totals.addView(r);
            }
            s.addView(totals);
            s.addView(space(12));
        }

        if ("memberMode".equals(mode)) {
            LinearLayout hearts = cardAlt();
            hearts.addView(tv("القلوب المتبقية", 14, COL_TEXT, true));
            hearts.addView(space(6));
            for (Player p : players) {
                LinearLayout r = row();
                int left = Math.max(0, 3 - strikes.getOrDefault(p.id, 0));
                r.addView(tv(p.name, 12, eliminated.contains(p.id) ? COL_MUTED : COL_TEXT, false), weight());
                r.addView(tv(eliminated.contains(p.id) ? "خرج" : hearts(left), 12, COL_DANGER, false));
                hearts.addView(r);
            }
            s.addView(hearts);
            s.addView(space(12));
        }

        if (!awards.isEmpty()) {
            LinearLayout aw = card();
            aw.addView(tv("🎁 الجوائز", 14, COL_ACCENT, true));
            aw.addView(space(6));
            for (String a : awards) aw.addView(label("• " + a, 12, COL_MUTED));
            s.addView(aw);
            s.addView(space(12));
        }

        if (hokmMode != null && !"off".equals(hokmMode) && !hokmDisabled) {
            LinearLayout hk = card();
            hk.addView(tv("⚖️ حكم الجولة", 14, COL_TEXT, true));
            hk.addView(space(6));
            if (currentHokm != null) {
                hk.addView(tv(currentHokm.text, 15, COL_ACCENT, true));
                hk.addView(space(8));
                TextView ch = ghostButton("🔄 تغيير الحكم");
                ch.setOnClickListener(v -> { Ui.haptic(v); chooseHokm(); });
                hk.addView(ch, matchWrap());
            } else {
                hk.addView(label("لم يتم اختيار حكم لهذه الجولة بعد.", 12, COL_MUTED));
                hk.addView(space(8));
                TextView pick = primaryButton("wheel".equals(hokmMode) ? "🎲 اختيار حكم عشوائي" : "📝 اختر حكماً");
                pick.setOnClickListener(v -> { Ui.haptic(v); chooseHokm(); });
                hk.addView(pick, matchWrap());
            }
            s.addView(hk);
            s.addView(space(12));
        } else if (hokmDisabled) {
            s.addView(label("🚫 تم إلغاء حكم هذه الجولة بقدرة خاصة.", 12, COL_MUTED));
            s.addView(space(12));
        }

        if (penaltyEnabled) {
            LinearLayout pen = cardAlt();
            LinearLayout pr = row();
            LinearLayout pt = column();
            pt.addView(tv("⚠️ إجابة مضللة", 14, COL_TEXT, true));
            pt.addView(label("خصم ٥٠ نقطة من أي لاعب بعد الجولة", 11, COL_MUTED));
            pr.addView(pt, weight());
            TextView pb = secondaryButton("-٥٠");
            pb.setTextColor(COL_DANGER);
            pb.setOnClickListener(v -> { Ui.haptic(v); showPenaltyDialog(); });
            pr.addView(pb);
            pen.addView(pr);
            if (!penalties.isEmpty()) {
                pen.addView(space(6));
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<Integer, Integer> e : penalties.entrySet()) {
                    if (sb.length() > 0) sb.append("، ");
                    sb.append(nameOf(e.getKey())).append(" ").append(e.getValue());
                }
                pen.addView(label("تم خصم: " + sb, 11, COL_DANGER));
            }
            s.addView(pen);
            s.addView(space(12));
        }

        LinearLayout change = card();
        LinearLayout cr = row();
        LinearLayout ct = column();
        ct.addView(tv("📚 نوع السيرة", 13, COL_TEXT, true));
        ct.addView(label(category.isEmpty() ? "عشوائي كل جولة (الحالي: " + activeCategory + ")" : category, 11, COL_MUTED));
        cr.addView(ct, weight());
        TextView cb = ghostButton("تغيير النوع");
        cb.setOnClickListener(v -> { Ui.haptic(v); pickCategoryDialog(); });
        cr.addView(cb);
        change.addView(cr);
        s.addView(change);
        s.addView(space(16));

        TextView next = primaryButton(gameFinished() ? "🏆 عرض النتيجة النهائية" : "▶ الجولة التالية");
        next.setOnClickListener(v -> {
            Ui.haptic(v);
            if (gameFinished()) { saveRoundIfNeeded(); showLeaderboard(true); return; }
            // تغيير نوع السيرة له زر مخصص، فلا نُجبر اللاعب على اختياره عند «الجولة التالية»
            advanceRound();
        });
        s.addView(next, matchWrap());
        s.addView(space(8));
        TextView end = ghostButton("إنهاء اللعبة وعرض النتائج");
        end.setOnClickListener(v -> {
            Ui.haptic(v);
            saveRoundIfNeeded();
            showLeaderboard(true);
        });
        s.addView(end, matchWrap());
    }

    private void advanceRound() {
        saveRoundIfNeeded();
        startNewRound();
    }

    private void showResultsToolPicker(List<Player> withTools) {
        String[] names = new String[withTools.size()];
        for (int i = 0; i < withTools.size(); i++) names[i] = withTools.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("مين بيستخدم الأداة؟")
                .setItems(names, (d, w) -> showAbilities(withTools.get(w), "results"))
                .setNegativeButton("إلغاء", null).show();
    }

    private void showPenaltyDialog() {
        LinearLayout box = column();
        box.setPadding(dp(18), dp(10), dp(18), 0);
        box.addView(label("اختر اللاعبين الذين أعطوا إجابة مضللة. سيُخصم من كل لاعب ٥٠ نقطة.", 12, COL_MUTED));
        box.addView(space(8));
        List<CheckBox> boxes = new ArrayList<>();
        List<Player> active = activePlayers();
        for (Player p : active) {
            CheckBox cb = new CheckBox(this);
            cb.setText(p.name + "  (" + p.points + " نقطة)");
            cb.setTextColor(COL_TEXT);
            cb.setTextSize(14);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(COL_PRIMARY));
            cb.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            box.addView(cb);
            boxes.add(cb);
        }
        ScrollView sc = new ScrollView(this);
        sc.addView(box);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("عقوبة −٥٠ نقطة")
                .setView(sc)
                .setPositiveButton("تطبيق العقوبة", null)
                .setNegativeButton("إلغاء", null).create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int count = 0;
            for (int i = 0; i < boxes.size(); i++) {
                if (boxes.get(i).isChecked()) {
                    Player p = active.get(i);
                    award(p.id, -50);
                    penalties.put(p.id, penalties.getOrDefault(p.id, 0) - 50);
                    count++;
                }
            }
            if (count == 0) { toast("لم تختر أي لاعب"); return; }
            reloadPlayers();
            d.dismiss();
            toast("تم خصم ٥٠ نقطة من " + count + " لاعب");
            showResults();
        }));
        d.show();
    }

    private void pickCategoryDialog() {
        pickCategoryDialog(null);
    }

    private void pickCategoryDialog(Runnable after) {
        List<com.sira.menbarra.data.Category> cats = db.categories();
        String[] names = new String[cats.size() + 1];
        names[0] = "🎲 عشوائي كل جولة";
        for (int i = 0; i < cats.size(); i++) names[i + 1] = cats.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("نوع السيرة للجولة القادمة")
                .setItems(names, (d, w) -> {
                    category = w == 0 ? "" : names[w];
                    categoryChangedThisRound = true;
                    toast("نوع السيرة: " + (w == 0 ? "عشوائي" : names[w]));
                    if (after != null) after.run();
                    else showResults();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ======================= hokm =======================

    private void chooseHokm() {
        SoundFx.whoosh(this);
        if ("wheel".equals(hokmMode)) showWheelDialog();
        else showManualHokmDialog();
    }

    private void showWheelDialog() {
        List<Hokm> all = db.hokm(null);
        if (all.isEmpty()) {
            toast("لا توجد أحكام. أضف أحكاماً من الإدارة.");
            return;
        }
        Collections.shuffle(all);
        final List<Hokm> pool = new ArrayList<>(all.subList(0, Math.min(24, all.size())));

        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(18), dp(8), dp(18), dp(4));
        box.setGravity(Gravity.CENTER);
        box.addView(label("تتبدّل الأحكام بسرعة… ثم تثبت على حكم واحد عشوائياً.", 12, COL_MUTED));
        box.addView(space(10));

        final TextView display = tv("اضغط «ابدأ الاختيار»", 18, COL_MUTED, true);
        display.setGravity(Gravity.CENTER);
        display.setPadding(dp(16), dp(28), dp(16), dp(28));
        display.setBackgroundResource(R.drawable.bg_card);
        display.setMinHeight(dp(150));
        box.addView(display, matchWrap());
        box.addView(space(6));
        final TextView mood = label("", 11, COL_ACCENT);
        mood.setGravity(Gravity.CENTER);
        box.addView(mood);
        box.addView(space(12));

        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] running = {false};
        final Hokm[] chosen = {null};
        final Runnable[] ticker = new Runnable[1];
        final int[] step = {0};
        final int[] total = {0};
        final int[] delay = {50};

        final TextView start = primaryButton("🎲 ابدأ الاختيار");
        final TextView reroll = secondaryButton("🔁 إعادة الاختيار");
        reroll.setEnabled(false);
        reroll.setAlpha(0.5f);

        ticker[0] = () -> {
            if (!running[0]) return;
            if (step[0] < total[0]) {
                Hokm h = pool.get(rnd.nextInt(pool.size()));
                display.setText(h.text);
                display.setTextColor(COL_TEXT);
                mood.setText(h.mood);
                SoundFx.tick(this);
                step[0]++;
                delay[0] = Math.min(90, delay[0] + 5);
                handler.postDelayed(ticker[0], delay[0]);
            } else {
                chosen[0] = pool.get(rnd.nextInt(pool.size()));
                display.setText(chosen[0].text);
                display.setTextColor(COL_ACCENT);
                mood.setText(chosen[0].mood);
                running[0] = false;
                start.setEnabled(true);
                start.setAlpha(1f);
                reroll.setEnabled(true);
                reroll.setAlpha(1f);
                SoundFx.reveal(this);
            }
        };

        start.setOnClickListener(v -> {
            if (running[0]) return;
            running[0] = true;
            chosen[0] = null;
            step[0] = 0;
            total[0] = 10 + rnd.nextInt(6);
            delay[0] = 35;
            start.setEnabled(false);
            start.setAlpha(0.5f);
            reroll.setEnabled(false);
            reroll.setAlpha(0.5f);
            mood.setText("");
            handler.post(ticker[0]);
        });
        reroll.setOnClickListener(v -> {
            if (running[0]) return;
            running[0] = true;
            chosen[0] = null;
            step[0] = 0;
            total[0] = 8 + rnd.nextInt(4);
            delay[0] = 30;
            start.setEnabled(false);
            start.setAlpha(0.5f);
            reroll.setEnabled(false);
            reroll.setAlpha(0.5f);
            mood.setText("");
            handler.post(ticker[0]);
        });

        LinearLayout buttons = row();
        buttons.addView(start, weight());
        buttons.addView(hspace(8));
        buttons.addView(reroll, weight());
        box.addView(buttons, matchWrap());
        box.addView(space(8));
        TextView apply = ghostButton("✅ اعتماد هذا الحكم");
        apply.setTextColor(COL_SUCCESS);
        box.addView(apply, matchWrap());
        sc.addView(box);

        AlertDialog d = new AlertDialog.Builder(this)
                .setView(sc)
                .setNegativeButton("إغلاق", null)
                .create();
        apply.setOnClickListener(v -> {
            if (chosen[0] == null) { toast("ابدأ الاختيار أولاً"); return; }
            currentHokm = chosen[0];
            hokmRequested = true;
            handler.removeCallbacksAndMessages(null);
            d.dismiss();
            showResults();
        });
        d.setOnDismissListener(di -> handler.removeCallbacksAndMessages(null));
        d.show();
    }

    private void showManualHokmDialog() {
        LinearLayout box = column();
        box.setPadding(dp(18), dp(10), dp(18), 0);
        box.addView(label("اختر حكماً جاهزاً، أو اكتب حكماً من عندك.", 12, COL_MUTED));
        box.addView(space(10));

        List<Hokm> all = db.hokm(null);
        Collections.shuffle(all);
        int n = Math.min(8, all.size());
        for (int i = 0; i < n; i++) {
            Hokm h = all.get(i);
            LinearLayout b = cardAlt();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            b.setLayoutParams(lp);
            b.addView(tv(h.mood, 9, COL_ACCENT, true));
            b.addView(space(2));
            b.addView(tv(h.text, 13, COL_TEXT, false));
            box.addView(b);
            b.setOnClickListener(v -> {
                currentHokm = h;
                hokmRequested = true;
                dialogHolder[0].dismiss();
                showResults();
            });
        }

        EditText input = new EditText(this);
        input.setHint("أو اكتب حكماً يدوياً…");
        input.setTextColor(COL_TEXT);
        input.setHintTextColor(COL_MUTED);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(space(6));
        box.addView(input);
        box.addView(space(8));
        TextView add = primaryButton("اعتماد الحكم المكتوب");
        add.setOnClickListener(v -> {
            String t = input.getText().toString().trim();
            if (t.isEmpty()) { toast("اكتب نص الحكم"); return; }
            Hokm h = new Hokm(t, "عادية", true);
            long id = db.addHokm(h);
            h.id = (int) id;
            currentHokm = h;
            hokmRequested = true;
            dialogHolder[0].dismiss();
            showResults();
        });
        box.addView(add, matchWrap());

        ScrollView sc = new ScrollView(this);
        sc.addView(box);
        AlertDialog d = new AlertDialog.Builder(this).setView(sc).setNegativeButton("إغلاق", null).create();
        dialogHolder[0] = d;
        d.show();
    }

    private final AlertDialog[] dialogHolder = new AlertDialog[1];

    // ======================= abilities =======================

    private boolean isOutsider(Player p) {
        return outsider != null && p != null && p.id == outsider.id;
    }

    /** الأدوات المناسبة لهذا اللاعب في هذه المرحلة فقط. */
    private List<String> validTools(Player p, String phase) {
        List<String> out = new ArrayList<>();
        if (!collectablesEnabled || p == null) return out;
        JSONObject inv = p.collectablesJson();
        boolean isOut = isOutsider(p);
        for (String t : Collectables.types()) {
            if (inv.optInt(t, 0) <= 0) continue;
            if (toolValidAt(t, isOut, phase)) out.add(t);
        }
        return out;
    }

    private boolean toolValidAt(String t, boolean isOut, String phase) {
        switch (t) {
            case Collectables.SHOW_OUT:
                return !isOut && ("role".equals(phase) || "ask".equals(phase));
            case Collectables.SHOW_SIRA:
                return isOut && ("role".equals(phase) || "ask".equals(phase));
            case Collectables.SKIP_ROUND:
                return isOut && ("role".equals(phase) || "ask".equals(phase) || "guess".equals(phase));
            case Collectables.REMOVE_TWO:
            case Collectables.REMOVE_FOUR:
            case Collectables.REMOVE_FIVE:
                return isOut && "guess".equals(phase);
            case Collectables.CHANGE_HOKM:
            case Collectables.PREVENT_HOKM:
                return isOut && "results".equals(phase);
            case Collectables.UP_100:
            case Collectables.DOWN_100:
                return "results".equals(phase);
            default:
                return false;
        }
    }

    private void showAbilities(Player p, String phase) {
        if (!collectablesEnabled) { toast("القدرات معطّلة في هذه اللعبة"); return; }
        Player fresh = db.player(p.id);
        if (fresh == null) return;
        List<String> types = validTools(fresh, phase);
        if (types.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("🎒 الأدوات")
                    .setMessage("ما عندك أداة مناسبة بهذه المرحلة. كل أداة تظهر في وقتها الصحيح فقط.")
                    .setPositiveButton("تم", null).show();
            return;
        }
        showAbilityList(fresh, types);
    }

    private void showAbilityList(Player p, List<String> types) {
        JSONObject inv = p.collectablesJson();
        List<String> labels = new ArrayList<>();
        for (String t : types) {
            int count = inv.optInt(t, 0);
            if (count > 0) labels.add(Collectables.emojiOf(t) + " " + Collectables.nameOf(t) + "  ×" + count);
        }
        if (labels.isEmpty()) { toast("لا توجد أدوات مناسبة الآن"); return; }
        new AlertDialog.Builder(this)
                .setTitle(p.name + " — أدواتك")
                .setItems(labels.toArray(new String[0]), (d, w) -> confirmAbility(p, types.get(w)))
                .setNegativeButton("رجوع", null).show();
    }

    private void confirmAbility(Player p, String type) {
        new AlertDialog.Builder(this)
                .setTitle(Collectables.emojiOf(type) + " " + Collectables.nameOf(type))
                .setMessage(Collectables.descOf(type) + "\n\nهل تريد استخدامها الآن؟")
                .setPositiveButton("استخدام", (d, w) -> useAbility(p, type))
                .setNegativeButton("إلغاء", null).show();
    }

    private void useAbility(Player p, String type) {
        Player fresh = db.player(p.id);
        if (fresh == null || !fresh.useCollectable(type)) { toast("لم تعد تملك هذه القدرة"); return; }
        db.savePlayer(fresh);
        reloadPlayers();
        Player self = byId(p.id);
        SoundFx.ability(this);

        switch (type) {
            case Collectables.SHOW_OUT:
                new AlertDialog.Builder(this)
                        .setTitle("🕵️ كشف برا السيرة")
                        .setMessage("برا السيرة هو: " + outsider.name + "\n\nلا تُظهر هذه الشاشة لأحد!")
                        .setPositiveButton("فهمت", null).show();
                break;
            case Collectables.SHOW_SIRA:
                new AlertDialog.Builder(this)
                        .setTitle("🔎 السيرة الحقيقية")
                        .setMessage(currentSira.title + "\n\n" + (currentSira.body == null ? "" : currentSira.body))
                        .setPositiveButton("تم", null).show();
                break;
            case Collectables.SKIP_ROUND:
                saveRoundIfNeeded();
                roundSaved = true;
                startNewRound();
                break;
            case Collectables.CHANGE_HOKM:
                currentHokm = null;
                hokmRequested = true;
                chooseHokm();
                break;
            case Collectables.PREVENT_HOKM:
                hokmDisabled = true;
                toast("أُلغي حكم هذه الجولة");
                break;
            case Collectables.REMOVE_TWO:
                removedGuessOptions += 2;
                toast("سيُخفى خياران خاطئان في التخمين");
                break;
            case Collectables.REMOVE_FOUR:
                removedGuessOptions += 4;
                toast("ستُخفى أربعة خيارات خاطئة في التخمين");
                break;
            case Collectables.REMOVE_FIVE:
                removedGuessOptions += 5;
                toast("ستُخفى خمسة خيارات خاطئة في التخمين");
                break;
            case Collectables.UP_100:
                award(self.id, 100);
                reloadPlayers();
                toast("+١٠٠ نقطة لـ " + self.name);
                break;
            case Collectables.DOWN_100:
                for (Player other : activePlayers()) {
                    if (other.id != self.id) award(other.id, -100);
                }
                reloadPlayers();
                toast("−١٠٠ نقطة من جميع اللاعبين الآخرين");
                break;
            default:
                break;
        }
        if (Collectables.SKIP_ROUND.equals(type)) return;
        if ("ask".equals(uiPhase)) refreshAskScreen();
        else if ("role".equals(uiPhase)) showRoleScreen(self);
        else if ("guess".equals(uiPhase)) showGuessOptions();
        else if ("results".equals(uiPhase)) { reloadPlayers(); showResults(); }
    }

    private void chooseVoteExclusion() {
        List<Player> active = activePlayers();
        String[] names = new String[active.size()];
        for (int i = 0; i < active.size(); i++) names[i] = active.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("من تريد استبعاده من التصويت؟")
                .setItems(names, (d, w) -> {
                    voteExcluded.add(active.get(w).id);
                    toast("تم استبعاد " + active.get(w).name + " من خيارات التصويت");
                    refreshAskScreen();
                })
                .setNegativeButton("إلغاء", null).show();
    }

    // ======================= save / leaderboard =======================

    private void saveRoundIfNeeded() {
        if (roundSaved || currentSira == null || outsider == null) return;
        try {
            RoundRecord r = new RoundRecord();
            r.date = System.currentTimeMillis();
            r.category = activeCategory;
            r.siraTitle = currentSira.title;
            r.mode = mode;
            r.outsider = outsider.name;
            r.hokm = currentHokm == null ? "" : currentHokm.text;

            JSONArray ps = new JSONArray();
            for (Player p : players) ps.put(p.name);
            r.players = ps.toString();

            JSONObject v = new JSONObject();
            for (Map.Entry<Integer, Integer> e : votes.entrySet()) v.put(nameOf(e.getKey()), nameOf(e.getValue()));
            r.votes = v.toString();

            JSONObject pts = new JSONObject();
            for (Map.Entry<Integer, Integer> e : roundPoints.entrySet()) pts.put(nameOf(e.getKey()), e.getValue());
            r.points = pts.toString();

            JSONObject pen = new JSONObject();
            for (Map.Entry<Integer, Integer> e : penalties.entrySet()) pen.put(nameOf(e.getKey()), e.getValue());
            r.penalties = pen.toString();

            db.addRound(r);
            roundSaved = true;
        } catch (Exception ignored) {}
    }

    private void showLeaderboard(boolean finalScreen) {
        saveRoundIfNeeded();
        if (finalScreen) { SoundFx.win(this); }
        LinearLayout s = screen(true);

        List<Player> sorted = new ArrayList<>(players);
        Collections.sort(sorted, (a, b) -> Integer.compare(b.points, a.points));
        Player winner = null;
        if ("memberMode".equals(mode)) {
            List<Player> act = activePlayers();
            if (act.size() == 1) winner = act.get(0);
        }
        if (winner == null && !sorted.isEmpty()) winner = sorted.get(0);

        LinearLayout hero = heroCard();
        hero.setGravity(Gravity.CENTER);
        hero.addView(tv("🏆", 42, 0xFFFFFFFF, false));
        hero.addView(space(6));
        hero.addView(label("انتهت اللعبة", 12, 0xFFD8D3F7));
        hero.addView(tv(winner == null ? "—" : winner.name, 28, 0xFFFFFFFF, true));
        hero.addView(space(2));
        hero.addView(label(winner == null ? "" : winner.points + " نقطة", 15, 0xFFD8D3F7));
        hero.addView(space(6));
        hero.addView(label("الجولات الملعوبة: " + roundNo + " • الوضع: " + modeName(), 11, 0xFFD8D3F7));
        s.addView(hero);
        s.addView(space(16));

        s.addView(sectionHeader("الترتيب النهائي", "النقاط"));
        s.addView(space(8));

        String[] medals = {"🥇", "🥈", "🥉"};
        for (int i = 0; i < sorted.size(); i++) {
            Player p = sorted.get(i);
            LinearLayout c = i == 0 ? heroCard() : card();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            c.setLayoutParams(lp);
            LinearLayout r = row();
            TextView rank = tv(i < 3 ? medals[i] : String.valueOf(i + 1), 18, i < 3 ? COL_ACCENT : COL_MUTED, true);
            rank.setGravity(Gravity.CENTER);
            rank.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
            r.addView(rank);
            r.addView(hspace(8));
            TextView av = tv(initial(p.name), 13, Color.WHITE, true);
            av.setGravity(Gravity.CENTER);
            av.setBackgroundResource(R.drawable.bg_avatar);
            av.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
            r.addView(av);
            r.addView(hspace(10));
            LinearLayout t = column();
            t.addView(tv(p.name, 15, COL_TEXT, true));
            t.addView(label(eliminated.contains(p.id) ? "خرج من اللعبة" : p.collectableCount() + " قدرة", 10, COL_MUTED));
            r.addView(t, weight());
            r.addView(tv(String.valueOf(p.points), 18, COL_ACCENT, true));
            c.addView(r);
            s.addView(c);
        }
        s.addView(space(14));

        TextView again = primaryButton("🔁 لعبة جديدة بنفس الإعدادات");
        again.setOnClickListener(v -> {
            Intent i = new Intent(this, SetupActivity.class);
            i.putExtra("category", category);
            startActivity(i);
            finish();
        });
        s.addView(again, matchWrap());
        s.addView(space(8));
        TextView home = secondaryButton("🏠 العودة للرئيسية");
        home.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });
        s.addView(home, matchWrap());
        s.addView(space(8));
        TextView hist = ghostButton("🗂️ عرض السجل");
        hist.setOnClickListener(v -> go(HistoryActivity.class));
        s.addView(hist, matchWrap());

        if (finalScreen) s.post(this::celebrate);
    }

    private String modeName() {
        if ("memberMode".equals(mode)) return "الأعضاء";
        return "النقاط";
    }

    private String initial(String name) {
        if (name == null || name.isEmpty()) return "؟";
        return name.substring(0, 1);
    }

    private String hearts(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.max(0, n); i++) sb.append("❤️");
        return sb.length() == 0 ? "💔" : sb.toString();
    }
}
