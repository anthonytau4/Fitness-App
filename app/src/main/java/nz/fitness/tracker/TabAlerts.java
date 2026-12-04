package nz.fitness.tracker;

import android.app.AlertDialog;
import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class TabAlerts {
    private static final String PREFIX = "tab_alerts_";
    private static final int MAX = 6;
    final MainActivity a;
    private final TextView[] labels = new TextView[7];
    private final View[] dots = new View[7];
    private LinearLayout host;
    private int page = -1;

    TabAlerts(MainActivity a) { this.a = a; }
    static boolean key(String key) { return key != null && key.startsWith(PREFIX); }

    private static JSONArray live(Context c, int page) {
        JSONArray out = new JSONArray();
        try {
            JSONArray stored = new JSONArray(Store.p(c).getString(PREFIX + page, "[]"));
            long now = System.currentTimeMillis();
            for (int i = 0; i < stored.length() && out.length() < MAX; i++) {
                JSONObject item = stored.optJSONObject(i);
                if (item != null && TabAlertRules.visible(now, item.optLong("at"), item.optLong("ttl"))) out.put(item);
            }
        } catch (JSONException ignored) { }
        return out;
    }
    private static void save(Context c, int page, JSONArray list) {
        android.content.SharedPreferences.Editor edit = Store.p(c).edit();
        if (list.length() == 0) edit.remove(PREFIX + page);
        else edit.putString(PREFIX + page, list.toString());
        edit.apply();
    }
    static void notice(Context c, int id, AlertCopy copy) { notice(c, id, copy.title, copy.body); }
    static void notice(Context c, int id, String title, String body) {
        int page = TabAlertRules.tabForNotice(id);
        if (page >= 0) post(c, page, id, title, body, TabAlertRules.lifetime(id));
    }
    static void workoutSaved(Context c, JSONObject log) {
        String kind = log.optString("kind");
        if (kind.isEmpty() || kind.equals("Stamina")) return;
        String exercise = log.optString("exercise").trim();
        post(c, TabAlertRules.HISTORY, 1, "Workout saved",
                exercise.isEmpty() ? kind : exercise, 72 * TabAlertRules.HOUR);
    }
    private static void post(Context c, int page, int id, String title, String body, long ttl) {
        try {
            JSONArray latest = new JSONArray().put(new JSONObject().put("id", id)
                    .put("title", title).put("body", body).put("seen", false)
                    .put("at", System.currentTimeMillis()).put("ttl", ttl));
            JSONArray old = live(c, page);
            for (int i = 0; i < old.length() && latest.length() < MAX; i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null && item.optInt("id") != id) latest.put(item);
            }
            save(c, page, latest);
        } catch (JSONException ignored) { }
    }
    static void removeNotice(Context c, int id) {
        int page = TabAlertRules.tabForNotice(id);
        if (page < 0) return;
        JSONArray old = live(c, page), result = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && item.optInt("id") != id) result.put(item);
        }
        if (result.length() != old.length()) save(c, page, result);
    }
    private static void read(Context c, int page) {
        if (!TabAlertRules.tab(page)) return;
        JSONArray list = live(c, page);
        boolean changed = false;
        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.optJSONObject(i);
            if (item == null || item.optBoolean("seen")) continue;
            try { item.put("seen", true); changed = true; } catch (JSONException ignored) { }
        }
        if (changed) save(c, page, list);
    }
    private static int unread(JSONArray items) {
        int count = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item != null && !item.optBoolean("seen")) count++;
        }
        return count;
    }
    void unmount() {
        java.util.Arrays.fill(labels, null); java.util.Arrays.fill(dots, null);
        host = null; page = -1;
    }
    void register(int tab, TextView label, View dot) {
        labels[tab] = label; dots[tab] = dot;
        refreshBadge(tab);
    }
    private void refreshBadge(int tab) {
        TextView label = labels[tab];
        if (label == null) return;
        int count = unread(live(a, tab));
        dots[tab].setVisibility(count > 0 ? View.VISIBLE : View.INVISIBLE);
        label.setContentDescription(label.getText() + (count == 0 ? "" : ", " + count + (count == 1 ? " new alert" : " new alerts")));
    }
    boolean hasUnread(int tab) { return TabAlertRules.tab(tab) && unread(live(a, tab)) > 0; }
    void refresh() {
        for (int i = 0; i < labels.length; i++) refreshBadge(i);
        render();
    }
    void mount(LinearLayout parent, int tab) {
        if (!TabAlertRules.tab(tab)) return;
        page = tab;
        host = a.col(); parent.addView(host);
        render(); read(a, tab); refreshBadge(tab);
    }
    private void render() {
        if (host == null) return;
        host.removeAllViews();
        JSONArray items = live(a, page);
        JSONObject recent = items.optJSONObject(0);
        if (recent == null) return;
        TextView button = a.button(host, "", () -> open(page));
        button.setText("Alerts  ·  " + recent.optString("title") + "  ›");
        button.setSingleLine(true); button.setEllipsize(TextUtils.TruncateAt.END);
        button.setContentDescription("Open alerts. Latest: " + recent.optString("title"));
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setTextColor(a.LILAC);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams)button.getLayoutParams();
        lp.topMargin = 0; lp.bottomMargin = a.dp(8);
        button.setLayoutParams(lp);
    }
    private void open(int tab) {
        JSONArray items = live(a, tab);
        if (items.length() == 0) { refresh(); return; }
        read(a, tab); refreshBadge(tab);
        LinearLayout form = a.form();
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Recent alerts").setView(a.wrap(form))
                .setNegativeButton("Close", null).create();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            LinearLayout card = a.panel(form, 0xff645370);
            card.addView(a.text(item.optString("title"), 16, a.LILAC)); a.space(card, 5);
            card.addView(a.text(item.optString("body"), 14, a.WHITE));
            int id = item.optInt("id", -1);
            if (id == 970) {
                long token = a.p().getLong(WalkingNudge.ACTIVE, 0);
                if (WalkNudgeMath.valid(System.currentTimeMillis(), token, token)) {
                    a.button(card, "Yeah bruh", () -> { dialog.dismiss(); WalkingNudgeAction.choose(a, WalkingNudge.YES, token); });
                    a.button(card, "Nah cuh", () -> { dialog.dismiss(); WalkingNudgeAction.choose(a, WalkingNudge.NO, token); });
                }
            } else if (id == 964) {
                JSONObject walk = WalkPrompt.current(a);
                if (walk != null) a.button(card, "Review walk", () -> { dialog.dismiss(); WalkPrompt.review(a, walk.optLong("id")); });
            }
        }
        dialog.show();
    }
}
