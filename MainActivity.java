package com.boxters.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.VpnService;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    static final int RED = 0xFFE5484D;

    SharedPreferences sp;
    List<String> man = new ArrayList<>();
    Map<String, List<String>> subs = new LinkedHashMap<>();
    String selLink = "";
    boolean inSettings = false;
    float d;
    PowerView power;
    TextView stTitle, stSub;
    LinearLayout list;

    // ---------- power button ----------
    static class PowerView extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int fill = 0xFF3B6CF6, ic = Color.WHITE;
        boolean busy;

        PowerView(Context c) { super(c); }

        void set(int f, int i, boolean b) { fill = f; ic = i; busy = b; invalidate(); }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2, r = Math.min(w, h) / 2;
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill); p.setAlpha(32); c.drawCircle(cx, cy, r, p);
            p.setColor(fill); p.setAlpha(64); c.drawCircle(cx, cy, r * 0.87f, p);
            p.setColor(fill); c.drawCircle(cx, cy, r * 0.72f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(r * 0.085f);
            p.setColor(ic);
            if (busy) p.setAlpha(110);
            float a = r * 0.27f, off = r * 0.03f;
            c.drawArc(new RectF(cx - a, cy - a + off, cx + a, cy + a + off), -60, 300, false, p);
            c.drawLine(cx, cy - r * 0.33f, cx, cy - r * 0.04f, p);
            if (busy) {
                p.setColor(fill);
                p.setStrokeWidth(r * 0.05f);
                float q = r * 0.87f;
                float ang = (System.currentTimeMillis() % 1100) / 1100f * 360f;
                c.drawArc(new RectF(cx - q, cy - q, cx + q, cy + q), ang, 100, false, p);
                postInvalidateOnAnimation();
            }
        }
    }

    // ---------- helpers ----------
    int dp(int v) { return (int) (v * d + 0.5f); }
    int dir() { return Ui.fa() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR; }

    int onAcc(int c) {
        double lum = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c);
        return lum > 170 ? 0xFF111111 : Color.WHITE;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    TextView tv(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    GradientDrawable box(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radiusDp));
        g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    TextView button(String s, int fill, int color) {
        TextView b = tv(s, 15, color, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setBackground(box(fill, 0, 14));
        return b;
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout.LayoutParams wl(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, l, t, r, b);
        p.weight = 1f;
        return p;
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    Dialog dlg(View content) {
        Dialog dg = new Dialog(this);
        dg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout wrap = col();
        wrap.setBackground(box(Ui.th.card, 0, 22));
        wrap.setPadding(dp(20), dp(20), dp(20), dp(16));
        wrap.setLayoutDirection(dir());
        wrap.addView(content);
        dg.setContentView(wrap);
        if (dg.getWindow() != null) dg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        return dg;
    }

    void showDlg(Dialog dg) {
        dg.show();
        if (dg.getWindow() != null)
            dg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    // ---------- lifecycle ----------
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        sp = getSharedPreferences("b", 0);
        Ui.lang = sp.getString("lang", "fa");
        Ui.th = Ui.byId(sp.getString("theme", "midnight"));
        load();
        show();
    }

    @Override protected void onResume() {
        super.onResume();
        VpnSvc.cb = this::refresh;
        refresh();
    }

    @Override protected void onPause() {
        VpnSvc.cb = null;
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (inSettings) { inSettings = false; show(); }
        else super.onBackPressed();
    }

    void show() {
        Ui.Th t = Ui.th;
        Window w = getWindow();
        w.setStatusBarColor(t.bg);
        w.setNavigationBarColor(t.bg);
        w.setBackgroundDrawable(new ColorDrawable(t.bg));
        w.getDecorView().setSystemUiVisibility(t.light ? (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : 0);
        if (inSettings) {
            power = null; list = null;
            setContentView(settingsPage());
        } else {
            setContentView(mainPage());
            refresh();
            rebuildList();
        }
    }

    // ---------- data ----------
    List<String> all() {
        LinkedHashSet<String> s = new LinkedHashSet<>(man);
        for (List<String> l : subs.values()) s.addAll(l);
        return new ArrayList<>(s);
    }

    void load() {
        man.clear();
        subs.clear();
        try {
            JSONArray a = new JSONArray(sp.getString("man", "[]"));
            for (int i = 0; i < a.length(); i++) man.add(a.getString(i));
        } catch (Exception e) { }
        try {
            JSONArray a = new JSONArray(sp.getString("l", "[]"));
            for (int i = 0; i < a.length(); i++) if (!man.contains(a.getString(i))) man.add(a.getString(i));
        } catch (Exception e) { }
        try {
            JSONObject o = new JSONObject(sp.getString("subs", "{}"));
            Iterator<String> k = o.keys();
            while (k.hasNext()) {
                String u = k.next();
                JSONArray a = o.getJSONArray(u);
                List<String> l = new ArrayList<>();
                for (int i = 0; i < a.length(); i++) l.add(a.getString(i));
                subs.put(u, l);
            }
        } catch (Exception e) { }
        selLink = sp.getString("sel", "");
        fixSel();
    }

    void fixSel() {
        List<String> a = all();
        if (!a.contains(selLink)) selLink = a.isEmpty() ? "" : a.get(0);
    }

    void save() {
        try {
            JSONObject o = new JSONObject();
            for (Map.Entry<String, List<String>> e : subs.entrySet()) o.put(e.getKey(), new JSONArray(e.getValue()));
            sp.edit().putString("man", new JSONArray(man).toString()).putString("subs", o.toString()).putString("sel", selLink).apply();
        } catch (Exception e) { }
    }

    // ---------- main page ----------
    View mainPage() {
        Ui.Th t = Ui.th;
        LinearLayout root = col();
        root.setBackgroundColor(t.bg);
        root.setPadding(dp(20), dp(18), dp(20), dp(16));
        root.setLayoutDirection(dir());

        LinearLayout head = row();
        head.addView(tv("Boxters", 24, t.txt, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView gear = tv("⚙", 24, t.sub, false);
        gear.setPadding(dp(10), dp(4), dp(10), dp(4));
        gear.setOnClickListener(v -> { inSettings = true; show(); });
        head.addView(gear);
        root.addView(head);

        power = new PowerView(this);
        power.setOnClickListener(v -> toggle());
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(190), dp(190));
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        pl.topMargin = dp(16);
        root.addView(power, pl);

        stTitle = tv("", 20, t.txt, true);
        stTitle.setGravity(Gravity.CENTER);
        root.addView(stTitle, lp(-1, -2, 0, 8, 0, 0));
        stSub = tv("", 13, t.sub, false);
        stSub.setGravity(Gravity.CENTER);
        stSub.setMaxLines(3);
        stSub.setEllipsize(TextUtils.TruncateAt.END);
        root.addView(stSub, lp(-1, -2, 8, 4, 8, 0));

        LinearLayout lh = row();
        lh.addView(tv(Ui.t("servers"), 14, t.sub, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView upd = tv(Ui.t("update"), 13, t.acc, true);
        upd.setPadding(dp(10), dp(6), dp(10), dp(6));
        upd.setOnClickListener(v -> updateSubs());
        lh.addView(upd);
        root.addView(lh, lp(-1, -2, 0, 14, 0, 4));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        list = col();
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView add = button("+  " + Ui.t("add"), t.acc, onAcc(t.acc));
        add.setOnClickListener(v -> addDialog());
        root.addView(add, lp(-1, -2, 0, 10, 0, 0));
        return root;
    }

    void refresh() {
        if (power == null || stTitle == null) return;
        Ui.Th t = Ui.th;
        boolean on = VpnSvc.running, busy = VpnSvc.busy;
        int f = on ? t.ok : t.acc;
        power.set(f, onAcc(f), busy);
        String nm = selLink.isEmpty() ? "" : Cfg.name(selLink);
        if (busy) {
            stTitle.setText(Ui.t("st_busy"));
            stTitle.setTextColor(t.txt);
            stSub.setText(nm);
            stSub.setTextColor(t.sub);
        } else if (on) {
            stTitle.setText(Ui.t("st_on"));
            stTitle.setTextColor(t.ok);
            stSub.setText(nm);
            stSub.setTextColor(t.sub);
        } else {
            stTitle.setText(Ui.t("st_off"));
            stTitle.setTextColor(t.txt);
            boolean e = !VpnSvc.err.isEmpty();
            stSub.setText(e ? VpnSvc.err : Ui.t("tap_hint"));
            stSub.setTextColor(e ? RED : t.sub);
        }
    }

    void rebuildList() {
        if (list == null) return;
        Ui.Th t = Ui.th;
        list.removeAllViews();
        List<String> all = all();
        if (all.isEmpty()) {
            TextView e = tv(Ui.t("empty"), 14, t.sub, false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(16), dp(28), dp(16), dp(28));
            e.setBackground(box(t.card, 0, 16));
            list.addView(e, lp(-1, -2, 0, 0, 0, 0));
            return;
        }
        for (final String l : all) {
            boolean on = l.equals(selLink);
            LinearLayout r = row();
            r.setPadding(dp(16), dp(13), dp(16), dp(13));
            r.setBackground(box(t.card, on ? t.acc : 0, 16));
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(on ? t.acc : Color.TRANSPARENT);
            g.setStroke(dp(2), on ? t.acc : t.sub);
            dot.setBackground(g);
            r.addView(dot, new LinearLayout.LayoutParams(dp(14), dp(14)));
            LinearLayout c = col();
            TextView n = tv(Cfg.name(l), 15, t.txt, true);
            n.setSingleLine(true);
            n.setEllipsize(TextUtils.TruncateAt.END);
            c.addView(n);
            c.addView(tv(Cfg.info(l), 11, t.sub, false));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cl.setMarginStart(dp(12));
            r.addView(c, cl);
            r.setOnClickListener(v -> { selLink = l; save(); rebuildList(); refresh(); });
            r.setOnLongClickListener(v -> { confirmDelete(l); return true; });
            list.addView(r, lp(-1, -2, 0, 0, 0, 8));
        }
        TextView h = tv(Ui.t("hint_del"), 11, t.sub, false);
        h.setGravity(Gravity.CENTER);
        list.addView(h, lp(-1, -2, 0, 4, 0, 8));
    }

    // ---------- connect ----------
    void toggle() {
        if (VpnSvc.running || VpnSvc.busy) {
            startService(new Intent(this, VpnSvc.class).setAction("stop"));
            return;
        }
        fixSel();
        if (selLink.isEmpty()) { toast(Ui.t("need_server")); return; }
        Intent p = VpnService.prepare(this);
        if (p != null) startActivityForResult(p, 1);
        else go();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && res == RESULT_OK) go();
    }

    void go() {
        startService(new Intent(this, VpnSvc.class).putExtra("link", selLink));
    }

    // ---------- add / update / delete ----------
    String clip() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence s = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                return s == null ? "" : s.toString().trim();
            }
        } catch (Exception e) { }
        return "";
    }

    void addDialog() {
        Ui.Th t = Ui.th;
        LinearLayout c = col();
        c.addView(tv(Ui.t("add_title"), 18, t.txt, true));
        c.addView(tv(Ui.t("add_hint"), 12, t.sub, false), lp(-1, -2, 0, 4, 0, 12));
        final EditText et = new EditText(this);
        et.setHint(Ui.t("add_hint2"));
        et.setHintTextColor(t.sub);
        et.setTextColor(t.txt);
        et.setTextSize(13);
        et.setMinLines(4);
        et.setMaxLines(8);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setBackground(box(t.bg, 0, 12));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        String cl = clip();
        if (cl.contains("://")) et.setText(cl);
        c.addView(et);
        LinearLayout br = row();
        TextView paste = button(Ui.t("paste"), t.bg, t.acc);
        TextView ok = button(Ui.t("add"), t.acc, onAcc(t.acc));
        br.addView(paste, wl(0, 0, 6, 0));
        br.addView(ok, wl(6, 0, 0, 0));
        c.addView(br, lp(-1, -2, 0, 14, 0, 0));
        final Dialog dg = dlg(c);
        paste.setOnClickListener(v -> {
            String s = clip();
            if (s.isEmpty()) toast(Ui.t("clip_empty"));
            else et.setText(s);
        });
        ok.setOnClickListener(v -> {
            String s = et.getText().toString().trim();
            dg.dismiss();
            if (!s.isEmpty()) process(s);
        });
        showDlg(dg);
    }

    void process(final String s) {
        toast(Ui.t("checking"));
        new Thread(() -> {
            List<String> found = new ArrayList<>();
            String url = null;
            boolean fail = false;
            try {
                if (s.matches("(?i)https?://\\S+")) {
                    url = s;
                    found = Cfg.extract(fetch(s));
                } else {
                    found = Cfg.extract(s);
                }
            } catch (Exception e) {
                fail = true;
            }
            final List<String> f = found;
            final String u = url;
            final boolean fl = fail;
            runOnUiThread(() -> {
                int n = 0;
                if (u != null) {
                    if (!fl && !f.isEmpty()) { subs.put(u, new ArrayList<>(f)); n = f.size(); }
                } else {
                    for (String x : f) if (!all().contains(x)) { man.add(x); n++; }
                }
                fixSel();
                save();
                rebuildList();
                refresh();
                toast(fl ? Ui.t("fetch_fail") : n > 0 ? String.format(Ui.t("added"), n) : Ui.t("none"));
            });
        }).start();
    }

    void updateSubs() {
        if (subs.isEmpty()) { toast(Ui.t("no_subs")); return; }
        toast(Ui.t("checking"));
        final List<String> urls = new ArrayList<>(subs.keySet());
        new Thread(() -> {
            final Map<String, List<String>> res = new LinkedHashMap<>();
            boolean fail = false;
            for (String u : urls) {
                try {
                    List<String> f = Cfg.extract(fetch(u));
                    if (!f.isEmpty()) res.put(u, f); else fail = true;
                } catch (Exception e) {
                    fail = true;
                }
            }
            final boolean fl = fail;
            runOnUiThread(() -> {
                int n = 0;
                for (Map.Entry<String, List<String>> e : res.entrySet()) {
                    subs.put(e.getKey(), new ArrayList<>(e.getValue()));
                    n += e.getValue().size();
                }
                fixSel();
                save();
                rebuildList();
                refresh();
                toast(res.isEmpty() && fl ? Ui.t("fetch_fail") : String.format(Ui.t("updated"), n));
            });
        }).start();
    }

    static String fetch(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "v2rayNG/1.8.0");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return o.toString("UTF-8");
        }
    }

    void confirmDelete(final String l) {
        Ui.Th t = Ui.th;
        LinearLayout c = col();
        c.addView(tv(Ui.t("delete_q"), 17, t.txt, true));
        TextView nm = tv(Cfg.name(l), 13, t.sub, false);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(nm, lp(-1, -2, 0, 4, 0, 0));
        LinearLayout br = row();
        TextView no = button(Ui.t("no"), t.bg, t.txt);
        TextView del = button(Ui.t("delete"), RED, Color.WHITE);
        br.addView(no, wl(0, 0, 6, 0));
        br.addView(del, wl(6, 0, 0, 0));
        c.addView(br, lp(-1, -2, 0, 16, 0, 0));
        final Dialog dg = dlg(c);
        no.setOnClickListener(v -> dg.dismiss());
        del.setOnClickListener(v -> {
            dg.dismiss();
            man.remove(l);
            for (List<String> x : subs.values()) x.remove(l);
            fixSel();
            save();
            rebuildList();
            refresh();
        });
        showDlg(dg);
    }

    // ---------- settings page ----------
    void sec(LinearLayout p, String s) {
        p.addView(tv(s, 13, Ui.th.sub, true), lp(-1, -2, 4, 22, 4, 8));
    }

    View chip(String s, boolean on, View.OnClickListener cl) {
        Ui.Th t = Ui.th;
        TextView b = button(s, on ? t.acc : t.card, on ? onAcc(t.acc) : t.txt);
        b.setOnClickListener(cl);
        return b;
    }

    View settingsPage() {
        final Ui.Th t = Ui.th;
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(t.bg);
        sv.setLayoutDirection(dir());
        LinearLayout root = col();
        root.setPadding(dp(20), dp(18), dp(20), dp(24));
        sv.addView(root);

        LinearLayout head = row();
        head.addView(tv(Ui.t("settings"), 22, t.txt, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView x = tv("×", 30, t.sub, false);
        x.setPadding(dp(12), 0, dp(12), 0);
        x.setOnClickListener(v -> { inSettings = false; show(); });
        head.addView(x);
        root.addView(head);

        sec(root, Ui.t("language"));
        LinearLayout lr = row();
        lr.addView(chip("فارسی", Ui.fa(), v -> setLang("fa")), wl(0, 0, 6, 0));
        lr.addView(chip("English", !Ui.fa(), v -> setLang("en")), wl(6, 0, 0, 0));
        root.addView(lr);

        sec(root, Ui.t("th_light"));
        root.addView(themeRow(true));
        sec(root, Ui.t("th_dark"));
        root.addView(themeRow(false));

        TextView lg = button(Ui.t("log"), t.card, t.txt);
        lg.setOnClickListener(v -> showLog());
        root.addView(lg, lp(-1, -2, 0, 26, 0, 0));

        TextView ver = tv("Boxters 1.1  ·  Xray", 12, t.sub, false);
        ver.setGravity(Gravity.CENTER);
        root.addView(ver, lp(-1, -2, 0, 18, 0, 0));
        return sv;
    }

    void setLang(String l) {
        Ui.lang = l;
        sp.edit().putString("lang", l).apply();
        show();
    }

    View themeRow(boolean light) {
        LinearLayout r = row();
        for (final Ui.Th x : Ui.T) {
            if (x.light != light) continue;
            Ui.Th t = Ui.th;
            LinearLayout c = col();
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(8), dp(12), dp(8), dp(10));
            c.setBackground(box(t.card, x == t ? t.acc : 0, 16));
            GradientDrawable o1 = new GradientDrawable();
            o1.setShape(GradientDrawable.OVAL);
            o1.setColor(x.bg);
            o1.setStroke(dp(2), 0x55808080);
            GradientDrawable o2 = new GradientDrawable();
            o2.setShape(GradientDrawable.OVAL);
            o2.setColor(x.acc);
            LayerDrawable ld = new LayerDrawable(new Drawable[]{o1, o2});
            ld.setLayerInset(1, dp(14), dp(14), dp(14), dp(14));
            View sw = new View(this);
            sw.setBackground(ld);
            c.addView(sw, new LinearLayout.LayoutParams(dp(52), dp(52)));
            c.addView(tv(Ui.name(x), 12, t.txt, false), lp(-2, -2, 0, 6, 0, 0));
            c.setOnClickListener(v -> {
                Ui.th = x;
                sp.edit().putString("theme", x.id).apply();
                show();
            });
            r.addView(c, wl(4, 0, 4, 0));
        }
        return r;
    }

    void showLog() {
        Ui.Th t = Ui.th;
        String raw = VpnSvc.logText();
        final String txt = raw.isEmpty() ? Ui.t("log_empty") : raw;
        LinearLayout c = col();
        c.addView(tv(Ui.t("log"), 18, t.txt, true));
        TextView lg = tv(txt, 11, t.sub, false);
        lg.setTypeface(Typeface.MONOSPACE);
        lg.setTextIsSelectable(true);
        lg.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        lg.setPadding(dp(2), dp(10), dp(2), dp(10));
        ScrollView s = new ScrollView(this);
        s.addView(lg);
        c.addView(s, new LinearLayout.LayoutParams(-1, dp(260)));
        LinearLayout br = row();
        TextView cp = button(Ui.t("copy"), t.bg, t.acc);
        TextView cl = button(Ui.t("close"), t.acc, onAcc(t.acc));
        br.addView(cp, wl(0, 0, 6, 0));
        br.addView(cl, wl(6, 0, 0, 0));
        c.addView(br, lp(-1, -2, 0, 12, 0, 0));
        final Dialog dg = dlg(c);
        cp.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("log", txt));
            toast(Ui.t("copied"));
        });
        cl.setOnClickListener(v -> dg.dismiss());
        showDlg(dg);
    }
}
