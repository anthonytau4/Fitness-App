package nz.fitness.tracker;

import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

final class Shakes {
    private final MainActivity a;
    private TextView timer;
    private MainActivity.Ring ring;
    private long shownShake;
    Shakes(MainActivity app) { a = app; }
    void unmount() { timer = null; ring = null; shownShake = 0; }
    static boolean isShake(JSONObject x) { return x != null && "shake".equals(x.optString("kind")); }
    static String grams(double n) { return String.format(Locale.getDefault(), "%.1f g", n).replaceFirst("[.,]0 g$", " g"); }
    static String elapsed(long now, long start) {
        long minutes = ShakeMath.elapsed(now, start) / 60_000;
        if (minutes < 1) return "just now";
        if (minutes < 60) return minutes + " min ago";
        long h = minutes / 60, m = minutes % 60;
        return h + " h" + (m == 0 ? "" : " " + m + " min") + " ago";
    }
    long latest() {
        LocalDate now = LocalDate.now();
        long last = 0;
        for (LocalDate day : new LocalDate[]{now, now.minusDays(1)}) {
            JSONArray list = a.food.entries(day);
            for (int i = 0; i < list.length(); i++) {
                JSONObject x = list.optJSONObject(i);
                if (isShake(x)) last = Math.max(last, x.optLong("logged_at"));
            }
        }
        return last;
    }
    double todayGrams() {
        JSONArray list = a.food.entries(LocalDate.now());
        double total = 0;
        for (int i = 0; i < list.length(); i++) {
            JSONObject x = list.optJSONObject(i);
            if (isShake(x)) total += x.optDouble("protein", 0);
        }
        return total;
    }
    void card(LinearLayout host) {
        LinearLayout card = a.panel(host, 0xff645370), row = a.row(), left = a.col();
        shownShake = latest();
        left.addView(a.text("Protein shakes", 17, a.LILAC));
        a.space(left, 6);
        left.addView(a.text(grams(todayGrams()) + " protein from shakes today", 15, a.WHITE));
        a.space(left, 6);
        timer = a.text("", 13, a.MUTED);
        left.addView(timer);
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        ring = a.new Ring(a.LILAC, 0f, "◷");
        ring.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(ring, new LinearLayout.LayoutParams(a.dp(66), a.dp(66)));
        card.addView(row);
        a.button(card, "Log a shake  +", () -> edit(LocalDate.now(), -1));
        if (shownShake > 0) a.button(card, "Shake check-in timer  ›", this::chooseTimer);
        refresh();
    }
    void refresh() {
        if (timer == null) return;
        long now = System.currentTimeMillis();
        long due = a.p().getLong("shake_due", 0);
        boolean hasTimer = shownShake > 0 && due > 0 && shownShake == a.p().getLong("shake_for", 0);
        String line = shownShake == 0 ? "No shake logged yet" : "Last shake: " + elapsed(now, shownShake);
        if (hasTimer) {
            long seconds = (ShakeMath.remaining(now, due) + 999) / 1000;
            line += seconds == 0 ? "\nCheck-in time" :
                    String.format(Locale.getDefault(), "\nCheck-in in %d:%02d", seconds / 60, seconds % 60);
        }
        if (!line.contentEquals(timer.getText())) timer.setText(line);
        long armed = a.p().getLong("shake_armed", due);
        float progress = hasTimer ? Math.max(0f, Math.min(1f, (now - armed) / (float)Math.max(1, due - armed))) : 0f;
        if (ring.progress != progress) { ring.progress = progress; ring.invalidate(); }
    }
    private void chooseTimer() {
        long reference = shownShake;
        new AlertDialog.Builder(a).setTitle("Shake check-in timer")
                .setItems(new String[]{"Remind me in 15 minutes", "Remind me in 30 minutes", "Remind me in 60 minutes", "Clear timer"}, (dialog, index) -> {
                    if (index == 3) ShakeReminder.cancel(a);
                    else {
                        boolean exact = ShakeReminder.set(a, reference, new int[]{15,30,60}[index]);
                        if (!Notices.enabled(a, CheckIns.CHANNEL))
                            a.toast("Timer is running. Allow Daily check-ins notifications for an alert.");
                        else if (!exact) a.toast("Timer is running. Android may deliver the alert late.");
                    }
                    refresh();
                }).setNegativeButton("Back", null).show();
    }
    void edit(LocalDate date, int index) { edit(date,index,a.page==0?0:FitnessRoutes.FOOD); }
    void edit(LocalDate date, int index, int destination) {
        JSONArray items = a.food.entries(date);
        JSONObject old = items.optJSONObject(index);
        LinearLayout form = a.form();
        form.addView(a.text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu",Locale.getDefault())),14,a.MINT));
        form.addView(a.text("Use the protein per serving from your label. Fractions are fine.", 14, a.MUTED));
        EditText name = a.field(form, "Shake name", old == null ? "Protein shake" : old.optString("name"), false);
        EditText per = a.field(form, "Protein per serving (g)", old == null ? "" : old.optString("per_serving"), true);
        EditText servings = a.field(form, "Servings taken", old == null ? "1" : old.optString("servings", "1"), true);
        per.setInputType(8194); servings.setInputType(8194);
        EditText cals = a.field(form, "Total calories if known (optional)", old == null || !old.has("kcal") ? "" : old.optString("kcal"), true);
        TextView estimate = a.text("Estimated protein: not entered", 15, a.LILAC);
        form.addView(estimate);
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {
                try { estimate.setText("Estimated protein: " + grams(ShakeMath.protein(per.getText().toString(), servings.getText().toString()))); }
                catch (IllegalArgumentException e) { estimate.setText("Estimated protein: check servings and grams"); }
            }
            public void afterTextChanged(android.text.Editable e) {}
        };
        per.addTextChangedListener(watcher); servings.addTextChangedListener(watcher);
        watcher.onTextChanged("",0,0,0);
        AlertDialog.Builder builder = new AlertDialog.Builder(a).setTitle(index < 0 ? "Log a shake" : "Edit shake")
                .setView(a.wrap(form)).setNegativeButton("Cancel", null).setPositiveButton("Save", null);
        if (old != null) builder.setNeutralButton("Delete", (view, button) -> {
            if (old.optLong("logged_at") == a.p().getLong("shake_for", -1)) ShakeReminder.cancel(a);
            items.remove(index); a.food.store(date, items); a.show(destination);
        });
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(view -> dialog.getButton(-1).setOnClickListener(button -> {
            double protein;
            String val = per.getText().toString().trim(), qty = servings.getText().toString().trim();
            try { protein = ShakeMath.protein(val, qty); }
            catch (IllegalArgumentException e) { per.setError("Check the grams per serving and servings taken."); return; }
            int calories = -1;
            if (!cals.getText().toString().trim().isEmpty()) {
                try { calories = a.number(cals, 0, 10000); }
                catch (Exception e) { cals.setError("Enter whole calories or leave blank."); return; }
            }
            try {
                JSONObject next = new JSONObject();
                String title = name.getText().toString().trim();
                next.put("kind", "shake").put("name", title.isEmpty() ? "Protein shake" : title.substring(0, Math.min(100, title.length())))
                    .put("protein", protein).put("per_serving", val).put("servings", qty)
                    .put("logged_at", ProteinMath.loggedAt(old!=null,old==null?0:old.optLong("logged_at"),date,LocalDate.now(),System.currentTimeMillis()));
                if (calories >= 0) next.put("kcal", calories);
                if (index < 0) items.put(next); else items.put(index, next);
                a.food.store(date, items); dialog.dismiss(); a.show(destination);
                if(destination==FitnessRoutes.PROTEIN_LOG)a.toast(old==null?"Shake logged":"Shake updated");
            } catch (org.json.JSONException e) { a.toast("Couldn’t save the shake."); }
        }));
        dialog.show();
    }
}
