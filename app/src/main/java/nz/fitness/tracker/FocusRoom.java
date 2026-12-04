package nz.fitness.tracker;

import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONException;
import org.json.JSONObject;

final class FocusRoom {
    private final MainActivity a;
    private MainActivity.Ring ring;
    private TextView timer, status, action, reset;
    private int minutes = 5;
    private long storedLeft, started;
    private boolean active;
    private TextView[] presets;
    FocusRoom(MainActivity a) { this.a = a; }

    void unmount() { timer = status = action = reset = null; ring = null; presets = null; }

    private int boot() { return Settings.Global.getInt(a.getContentResolver(), Settings.Global.BOOT_COUNT, -1); }

    private void restore() {
        SharedPreferences p = a.p();
        minutes = p.getInt("focus_length", 5);
        active = p.contains("focus_left") && p.getInt("focus_boot", -2) == boot();
        storedLeft = active ? p.getLong("focus_left", 0) : FocusClock.total(minutes);
        started = active ? p.getLong("focus_started", 0) : 0;
    }
    private long remaining() {
        return FocusClock.remaining(FocusClock.total(minutes), storedLeft, started, SystemClock.elapsedRealtime());
    }
    private void save() {
        a.p().edit().putInt("focus_length", minutes).putInt("focus_boot", boot())
                .putLong("focus_left", storedLeft).putLong("focus_started", started).apply();
    }
    private void clear() {
        a.p().edit().putInt("focus_length", minutes).remove("focus_left").remove("focus_started").remove("focus_boot").apply();
        active = false; started = 0; storedLeft = FocusClock.total(minutes); refresh();
    }
    void render() {
        restore();
        a.heading("Focus");
        LinearLayout card = a.panel(a.root, 0xff655570);
        a.sectionBackdrop(card, 0xff262130, 0xff181620, 0xff655570);
        card.addView(a.text("QUIET SPACE", 11, a.LILAC));
        a.space(card, 9);
        TextView intro = a.text("Take a moment", 24, a.WHITE);intro.setTypeface(null, android.graphics.Typeface.BOLD);card.addView(intro);
        a.space(card, 7);
        card.addView(a.text("Sit comfortably. Let your breathing settle on its own. There’s nothing to score.", 15, a.MUTED));
        ring = a.new Ring(a.LILAC, 0, "◉");
        ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams art = new LinearLayout.LayoutParams(a.dp(122), a.dp(122));
        art.gravity = android.view.Gravity.CENTER;
        art.topMargin = a.dp(15); card.addView(ring, art);
        timer = a.text("", 40, a.WHITE); timer.setTypeface(android.graphics.Typeface.MONOSPACE);
        timer.setGravity(android.view.Gravity.CENTER); card.addView(timer);
        a.space(card, 5);
        status = a.text("", 14, a.MUTED); status.setGravity(android.view.Gravity.CENTER); card.addView(status);
        a.space(card, 12);
        LinearLayout row = a.row();card.addView(row);presets = new TextView[FocusClock.MINUTES.length];
        for (int i=0;i<presets.length;i++) {
            final int duration=FocusClock.MINUTES[i];
            TextView t=a.text(duration+" min",14,a.WHITE);t.setGravity(android.view.Gravity.CENTER);
            t.setMinHeight(a.dp(48)); t.setSoundEffectsEnabled(false);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            if(i>0)lp.setMarginStart(a.dp(6)); row.addView(t,lp); presets[i]=t;
            t.setOnClickListener(v->{ if(active)return; minutes=duration;clear(); });
        }
        action=a.button(card,"Begin",this::toggle);action.setSoundEffectsEnabled(false);
        reset=a.button(card,"Reset",this::clear);reset.setSoundEffectsEnabled(false);
        a.space(card, 8);
        card.addView(a.text("Silent timer. Nothing is logged unless you save it.", 13, a.MUTED));
        refresh();
    }
    private void toggle() {
        long left=remaining();
        if (active && left == 0) {
            try {
                JSONObject j=new JSONObject().put("kind","Focus").put("exercise","Quiet meditation")
                    .put("date",Store.day()).put("minutes",minutes).put("seconds",minutes*60);
                Store.log(a,j); clear(); a.toast("Focus session saved");
            } catch (JSONException ignored) { a.toast("Couldn’t save the session."); }
            return;
        }
        storedLeft=left;
        started=started>0?0:SystemClock.elapsedRealtime();
        active=true;save();refresh();
    }
    void refresh() {
        if (timer==null) return;
        long left=remaining();change(timer,FocusClock.display(left));
        change(status,!active?"Choose a length":left==0?"Session complete":started>0?"Quiet timer is running":"Paused");
        change(action,!active?"Begin":left==0?"Save to history":started>0?"Pause":"Resume");
        reset.setVisibility(active?View.VISIBLE:View.GONE);
        for(int i=0;i<presets.length;i++){
            TextView v=presets[i];boolean selected=minutes==FocusClock.MINUTES[i];
            if(v.getBackground()==null||v.isSelected()!=selected){
                v.setSelected(selected);v.setBackground(a.bg(selected?0xff3d314b:0xff251f2d,selected?0xff776187:0xff4c4055,12));
            }
            v.setEnabled(!active);
        }
        float progress=active?1f-left/(float)FocusClock.total(minutes):0;
        if (ring.progress!=progress) { ring.progress=progress;ring.invalidate(); }
    }
    private static void change(TextView v,String s){ if(!s.contentEquals(v.getText()))v.setText(s); }
}
