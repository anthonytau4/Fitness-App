package nz.fitness.tracker;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

final class Wellness {
    static final int PAGE = FitnessRoutes.TRENDS;
    private static final int WATER = 0xffadd8fa, TRACK = 0xff383137;
    private static final int WATER_CAP = 50000;
    private final MainActivity a;
    private TextView stepsText;
    private Rings rings;
    private int range = 7, metric = 0;
    private LocalDate day = LocalDate.now();
    private final String[] metrics = {"Steps", "Workout time", "Water", "Sleep", "Protein"};

    Wellness(MainActivity activity) { a = activity; }
    private SharedPreferences p() { return a.p(); }
    int water(LocalDate d) { return p().getInt("water_ml_" + d, 0); }
    int sleep(LocalDate d) { return p().getInt("sleep_minutes_" + d, 0); }
    private int moveGoal() { return p().getInt("wellness_move_goal", 20); }
    private int waterGoal() { return p().getInt("wellness_water_goal", 0); }
    void unmount() { stepsText = null; rings = null; }
    private String n(long value) { return String.format(Locale.getDefault(), "%,d", value); }
    private String date(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()));
    }
    private static String duration(int minutes) {
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + " hr" + (minutes % 60 == 0 ? "" : " " + minutes % 60 + " min");
    }
    private int[] workoutDays(LocalDate first, int length) {
        int[] seconds = new int[length];
        JSONArray logs = Store.logs(a);
        for (int i = 0; i < logs.length(); i++) {
            JSONObject row = logs.optJSONObject(i);
            if (row == null) continue;
            int index;
            try { index = WellnessMath.dayIndex(first, LocalDate.parse(row.optString("date")), length); }
            catch (java.time.format.DateTimeParseException ex) { continue; }
            if (index < 0) continue;
            seconds[index] = WellnessMath.addCapped(seconds[index], WellnessMath.workoutSeconds(
                row.optString("kind"), row.optInt("minutes"), row.optLong("seconds")), 86400);
        }
        return seconds;
    }
    void today() {
        LocalDate now = LocalDate.now();
        int minutes = workoutDays(now, 1)[0] / 60, ml = water(now), goal = waterGoal();
        LinearLayout card = a.panel(a.root, 0xff66516b);
        card.setBackground(a.bg(0xff211a24, 0xff66516b, 22));
        card.addView(a.text("TODAY  ·  " + date(now).toUpperCase(Locale.getDefault()), 12, a.LILAC));
        a.space(card, 10);
        TextView title = a.text("Daily activity", 26, a.WHITE);
        title.setTypeface(null, Typeface.BOLD); card.addView(title);
        rings = new Rings(minutes, ml, goal);
        LinearLayout.LayoutParams art = new LinearLayout.LayoutParams(a.dp(144), a.dp(144));
        art.gravity = Gravity.CENTER; card.addView(rings, art);
        stepsText = a.text("", 16, a.MINT); card.addView(stepsText);
        a.space(card, 6);
        card.addView(a.text(duration(minutes) + " / " + moveGoal() + " min · Logged workouts", 15, a.PINK));
        a.space(card, 6);
        card.addView(a.text((ml == 0 ? "No water logged" : n(ml) + " mL water")
                + (goal > 0 ? " · Goal " + n(goal) + " mL" : ""), 15, WATER));
        a.trackingControls(card);
        a.button(card, "View activity trends", () -> { day = LocalDate.now(); a.show(PAGE); });
        a.button(card, "Edit daily goals", this::goals);
        a.space(a.root, 4);
        LinearLayout quick = a.panel(a.root, 0);
        quick.addView(a.text("QUICK LOG", 12, a.LILAC));
        pair(quick, a.button(quick, "+250 mL water", () -> addWater(250, FitnessRoutes.HEALTH)),
             a.button(quick, "Log sleep", () -> editSleep(LocalDate.now(), FitnessRoutes.HEALTH)));
        if (sleep(now) > 0) {
            a.space(quick, 8);
            quick.addView(a.text("Last night · " + duration(sleep(now)) + " reported", 14, a.MUTED));
        }
        refresh();
    }
    private void pair(LinearLayout container, View first, View second) {
        container.removeView(first); container.removeView(second);
        LinearLayout row = a.row();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.topMargin = a.dp(7); lp.setMarginEnd(a.dp(6));
        row.addView(first, lp);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
        right.topMargin = a.dp(7);
        row.addView(second, right); container.addView(row);
    }
    void refresh() {
        if (stepsText == null || rings == null) return;
        int count = Store.steps(a), goal = Store.goal(a);
        String s = n(count) + " / " + n(goal) + " · Steps";
        if (!s.contentEquals(stepsText.getText())) stepsText.setText(s);
        float next = WellnessMath.progress(count, goal);
        if (next != rings.step) { rings.step = next; rings.invalidate(); }
    }
    private void goals() {
        LinearLayout form = a.form();
        EditText steps = a.field(form, "Steps per day", "" + Store.goal(a), true);
        EditText move = a.field(form, "Logged workout minutes per day", "" + moveGoal(), true);
        int goal = waterGoal();
        EditText water = a.field(form, "Water goal in mL (optional)", goal == 0 ? "" : "" + goal, true);
        form.addView(a.text("These are your own tracking goals, not health recommendations.", 14, a.MUTED));
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Daily goals").setView(a.wrap(form))
                .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
        dialog.setOnShowListener(v -> dialog.getButton(-1).setOnClickListener(w -> {
            int st = checked(steps, 1, 100000), mt = checked(move, 1, 1440);
            int wt = water.getText().toString().trim().isEmpty() ? 0 : checked(water, 1, WATER_CAP);
            if (st < 0 || mt < 0 || wt < 0) return;
            p().edit().putInt("goal", st).putInt("wellness_move_goal", mt).putInt("wellness_water_goal", wt).apply();
            dialog.dismiss(); a.show(FitnessRoutes.HEALTH);
        }));
        dialog.show();
    }
    private int checked(EditText f, int min, int max) {
        try { return a.number(f, min, max); }
        catch (Exception ex) { f.setError("Enter " + min + " to " + max); return -1; }
    }
    void addWater(int amount, int page) {
        LocalDate today = LocalDate.now();
        int old = water(today), total = WellnessMath.addCapped(old, amount, WATER_CAP);
        if (total == old) { a.toast("Daily log limit reached. You can edit the total in Trends."); return; }
        p().edit().putInt("water_ml_" + today, total).putLong("last_water_at", System.currentTimeMillis()).apply();
        a.show(page); a.sparkles.play(SparkleGoals.crossed(old,total,waterGoal())?Sparkles.GOAL:Sparkles.WATER);
        a.toast("Water logged · " + n(total) + " mL today");
    }
    private void editWater(LocalDate d) {
        LinearLayout form = a.form();
        EditText total = a.field(form, "Total water logged (mL)", "" + water(d), true);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Water · " + date(d)).setView(form)
                .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
        dialog.setOnShowListener(v -> dialog.getButton(-1).setOnClickListener(w -> {
            int amount = checked(total, 0, WATER_CAP);
            if (amount < 0) return;
            int old = water(d); SharedPreferences.Editor edit = p().edit();
            if (amount == 0) edit.remove("water_ml_" + d); else edit.putInt("water_ml_" + d, amount);
            if (d.equals(LocalDate.now())) {
                if (amount == 0) edit.remove("last_water_at");
                else if (amount > old) edit.putLong("last_water_at", System.currentTimeMillis());
            }
            edit.apply(); dialog.dismiss(); a.show(PAGE);
        }));
        dialog.show();
    }
    private void editSleep(LocalDate d, int page) {
        LinearLayout form = a.form();
        form.addView(a.text("Estimate the sleep that ended on " + date(d) + ". This is a manual log, not a sensor reading.", 14, a.MUTED));
        a.space(form, 8);
        int saved = sleep(d);
        EditText hours = a.field(form, "Hours", saved > 0 ? "" + saved / 60 : "", true);
        EditText mins = a.field(form, "Extra minutes", "" + saved % 60, true);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Log sleep").setView(a.wrap(form)).setNegativeButton("Cancel", null)
            .setNeutralButton("Clear entry", (v,w) -> { p().edit().remove("sleep_minutes_" + d).apply(); a.show(page); })
            .setPositiveButton("Save", null).create();
        dialog.setOnShowListener(v -> dialog.getButton(-1).setOnClickListener(w -> {
            int h = checked(hours, 0, 24), m = checked(mins, 0, 59);
            if (h < 0 || m < 0) return;
            if (h * 60 + m < 1 || h * 60 + m > 1440) { hours.setError("Enter a duration up to 24 hours"); return; }
            p().edit().putInt("sleep_minutes_" + d, h * 60 + m).apply(); dialog.dismiss(); a.show(page);
        }));
        dialog.show();
    }
    void trends() {
        LocalDate today = LocalDate.now(), first = today.minusDays(range - 1L);
        int selected = WellnessMath.dayIndex(first, day, range);
        if (selected < 0) { day = today; selected = range - 1; }
        int[] seconds = workoutDays(first, range);
        a.heading("Activity trends");
        LinearLayout selectors = a.panel(a.root, 0);
        pair(selectors, a.button(selectors, (range == 7 ? "✓ " : "") + "7 days", () -> { range = 7; a.show(PAGE); }),
            a.button(selectors, (range == 28 ? "✓ " : "") + "28 days", () -> { range = 28; a.show(PAGE); }));
        android.widget.Spinner picker = a.soundSpinner();
        picker.setContentDescription("Choose a trend");
        picker.setMinimumHeight(a.dp(48));
        picker.setAdapter(new android.widget.ArrayAdapter<String>(a, android.R.layout.simple_spinner_dropdown_item, metrics));
        picker.setSelection(metric);
        selectors.addView(picker);
        picker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(android.widget.AdapterView<?> v) {}
            @Override public void onItemSelected(android.widget.AdapterView<?> v, View row, int pos, long id) {
                if (v.isAttachedToWindow() && a.page == PAGE && metric != pos) { metric = pos; a.show(PAGE); }
            }
        });
        double[] values = new double[range]; int days = 0; double sum = 0;
        for (int i = 0; i < range; i++) {
            LocalDate d = first.plusDays(i);
            JSONArray food = metric == 4 ? a.food.entries(d) : null;
            values[i] = switch (metric) {
                case 0 -> p().contains("steps_" + d) ? p().getInt("steps_" + d, 0) : -1;
                case 1 -> seconds[i] > 0 ? seconds[i] / 60.0 : -1;
                case 2 -> water(d) > 0 ? water(d) : -1;
                case 3 -> sleep(d) > 0 ? sleep(d) : -1;
                default -> a.food.known(food, "protein") > 0 ? a.food.protein(food) : -1;
            };
            if (values[i] >= 0) { days++; sum += values[i]; }
        }
        int color = switch(metric) { case 1 -> a.PINK; case 2 -> WATER; case 3 -> a.LILAC; case 4 -> a.PEACH; default -> a.MINT; };
        LinearLayout chart = a.panel(a.root, 0xff645370);
        chart.addView(a.text(metrics[metric], 18, color));
        a.space(chart, 7);
        chart.addView(a.text(days == 0 ? "Nothing recorded in this range" : "Average on " + days + " recorded " + (days == 1 ? "day" : "days") + " · " + display(sum / days), 15, a.WHITE));
        chart.addView(new Bars(values, selected, color, first), new LinearLayout.LayoutParams(-1, a.dp(106)));
        chart.addView(a.text(date(first) + " to " + date(today) + " · Dashes mean no entry", 13, a.MUTED));
        a.space(chart, 10);
        chart.addView(a.text(date(day) + " · " + (values[selected] < 0 ? "Not recorded" : display(values[selected])), 17, color));
        TextView back = a.button(chart, "‹ Earlier day", () -> { day = day.minusDays(1); a.show(PAGE); });
        TextView next = a.button(chart, "Later day ›", () -> { day = day.plusDays(1); a.show(PAGE); });
        pair(chart, back, next); back.setEnabled(!day.equals(first)); next.setEnabled(!day.equals(today));
        back.setAlpha(back.isEnabled() ? 1f : .42f); next.setAlpha(next.isEnabled() ? 1f : .42f);
        LinearLayout detail = a.panel(a.root, 0);
        detail.addView(a.text("DAY LOG  ·  " + date(day), 13, a.LILAC));
        a.space(detail, 8);
        JSONArray food = a.food.entries(day);
        detail.addView(a.text(
                (p().contains("steps_" + day) ? n(p().getInt("steps_" + day, 0)) + " steps" : "No steps recorded") + "\n" +
                (seconds[selected] > 0 ? duration(seconds[selected] / 60) + " logged workout time" : "No workout time recorded") + "\n" +
                (water(day) > 0 ? n(water(day)) + " mL water" : "No water logged") + "\n" +
                (sleep(day) > 0 ? duration(sleep(day)) + " sleep · Self-reported" : "No sleep logged") + "\n" +
                (a.food.known(food, "protein") > 0 ? Shakes.grams(a.food.protein(food)) + " protein" : "No protein logged"), 15, a.WHITE));
        pair(detail, a.button(detail, "Edit water", () -> editWater(day)), a.button(detail, "Edit sleep", () -> editSleep(day, PAGE)));
        a.button(detail, "Open workout history", () -> a.show(2));
    }
    private String display(double value) {
        return switch (metric) {
            case 0 -> n(Math.round(value)) + " steps";
            case 1 -> value > 0 && value < 1 ? "Under 1 min" : duration((int)Math.round(value));
            case 2 -> n(Math.round(value)) + " mL";
            case 3 -> duration((int)Math.round(value));
            default -> Shakes.grams(value);
        };
    }
    private final class Rings extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float move, waterProgress; final boolean hasWaterGoal; float step = -1;
        Rings(int minutes, int ml, int goal) {
            super(a); move = WellnessMath.progress(minutes, moveGoal());
            hasWaterGoal = goal > 0; waterProgress = WellnessMath.progress(ml, goal);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c) {
            float x = getWidth()/2f, y = getHeight()/2f, r = Math.min(x,y)-a.dp(8);
            paint.setStrokeCap(Paint.Cap.ROUND); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(a.dp(9));
            arc(c,x,y,r,a.MINT,step); arc(c,x,y,r-a.dp(14),a.PINK,move);
            if (hasWaterGoal) arc(c,x,y,r-a.dp(28),WATER,waterProgress);
            paint.setStyle(Paint.Style.FILL); paint.setColor(a.WHITE);
            paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(a.dp(11)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText(hasWaterGoal ? "DAILY" : "MOVE",x,y-(paint.ascent()+paint.descent())/2f,paint);
        }
        private void arc(Canvas c,float x,float y,float r,int color,float progress) {
            if (r <= 0) return;
            paint.setColor(TRACK); c.drawCircle(x,y,r,paint);
            if (progress > 0) { paint.setColor(color); c.drawArc(x-r,y-r,x+r,y+r,-90,progress*360,false,paint); }
        }
    }
    private final class Bars extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final double[] values; final int selected, color; final double peak;
        Bars(double[] v, int s, int col, LocalDate first) {
            super(a); values = v; selected = s; color = col; double max = 1;
            int count = 0; for (double x : v) { max = Math.max(max, x); if(x >= 0) count++; }
            peak = max; setContentDescription(metrics[metric] + " chart, " + count + " recorded days since " + date(first) + ". Use Earlier day or Later day to read each value.");
        }
        @Override protected void onDraw(Canvas c) {
            float col = getWidth() / (float)values.length, floor = getHeight()-a.dp(8);
            for (int i = 0; i < values.length; i++) {
                float x = col*(i+.5f), w = Math.min(a.dp(24), col*.62f);
                if (i == selected) { paint.setColor(0xff3b303f); c.drawRoundRect(x-col*.49f,a.dp(5),x+col*.49f,getHeight(),a.dp(6),a.dp(6),paint); }
                float top = floor - (float)Math.max(a.dp(3),(floor-a.dp(12))*values[i]/peak);
                paint.setColor(values[i] < 0 ? 0xff716675 : color);
                c.drawRoundRect(x-w/2,top,x+w/2,floor,a.dp(3),a.dp(3),paint);
            }
        }
    }
}
