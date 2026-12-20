package com.boxters.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.VpnService;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    static final int BG = 0xFF0E1116, CARD = 0xFF171C25, ACC = 0xFF4F8CFF, OK = 0xFF2ECC71, TXT = 0xFFE8ECF2, SUB = 0xFF8A94A6;

    SharedPreferences sp;
    List<String> links = new ArrayList<>();
    int sel = 0;
    TextView btn, status;
    LinearLayout list;
    float d;

    int dp(int v) { return (int) (v * d + 0.5f); }

    TextView tv(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    GradientDrawable shape(int fill, int stroke, boolean oval) {
        GradientDrawable g = new GradientDrawable();
        if (oval) g.setShape(GradientDrawable.OVAL);
        else g.setCornerRadius(dp(14));
        g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        sp = getSharedPreferences("b", 0);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(28), dp(20), dp(20));

        TextView title = tv("Boxters", 26, TXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        btn = tv("", 20, Color.WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setOnClickListener(v -> toggle());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(150), dp(150));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(32);
        root.addView(btn, lp);

        status = tv("", 14, SUB);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(16);
        sl.bottomMargin = dp(20);
        root.addView(status, sl);

        root.addView(tv("سرورها", 14, SUB));

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-1, 0, 1f);
        vl.topMargin = dp(8);
        root.addView(sv, vl);

        TextView add = tv("＋  افزودن از کلیپ‌بورد", 15, ACC);
        add.setGravity(Gravity.CENTER);
        add.setPadding(dp(16), dp(14), dp(16), dp(14));
        add.setBackground(shape(CARD, 0, false));
        add.setOnClickListener(v -> addFromClip());
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = dp(12);
        root.addView(add, al);

        setContentView(root);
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

    void load() {
        links.clear();
        try {
            JSONArray a = new JSONArray(sp.getString("l", "[]"));
            for (int i = 0; i < a.length(); i++) links.add(a.getString(i));
        } catch (Exception e) { }
        sel = sp.getInt("s", 0);
        if (sel >= links.size()) sel = 0;
    }

    void save() {
        JSONArray a = new JSONArray();
        for (String s : links) a.put(s);
        sp.edit().putString("l", a.toString()).putInt("s", sel).apply();
    }

    void refresh() {
        boolean on = VpnSvc.running;
        btn.setBackground(shape(on ? OK : ACC, 0, true));
        btn.setText(VpnSvc.busy ? "..." : on ? "قطع" : "اتصال");
        if (VpnSvc.busy) status.setText("در حال اتصال…");
        else if (on) status.setText("متصل ✓\n" + (links.isEmpty() ? "" : Cfg.name(links.get(sel))));
        else if (!VpnSvc.err.isEmpty()) status.setText(VpnSvc.err);
        else status.setText("قطع شده");

        list.removeAllViews();
        for (int i = 0; i < links.size(); i++) {
            final int idx = i;
            TextView t = tv((i + 1) + ".  " + Cfg.name(links.get(i)), 15, TXT);
            t.setPadding(dp(16), dp(14), dp(16), dp(14));
            t.setSingleLine(true);
            t.setBackground(shape(CARD, i == sel ? ACC : 0, false));
            t.setOnClickListener(v -> { sel = idx; save(); refresh(); });
            t.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setMessage("این سرور حذف بشه؟")
                        .setPositiveButton("حذف", (x, y) -> {
                            links.remove(idx);
                            if (sel >= links.size()) sel = 0;
                            save();
                            refresh();
                        }).setNegativeButton("نه", null).show();
                return true;
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(8);
            list.addView(t, p);
        }
    }

    void toggle() {
        if (VpnSvc.running || VpnSvc.busy) {
            startService(new Intent(this, VpnSvc.class).setAction("stop"));
            return;
        }
        if (links.isEmpty()) {
            Toast.makeText(this, "اول یه سرور اضافه کن", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent p = VpnService.prepare(this);
        if (p != null) startActivityForResult(p, 1);
        else go();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && res == RESULT_OK) go();
    }

    void go() {
        startService(new Intent(this, VpnSvc.class).putExtra("link", links.get(sel)));
    }

    void addFromClip() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        CharSequence t = null;
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0)
            t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (t == null || t.toString().trim().isEmpty()) {
            Toast.makeText(this, "کلیپ‌بورد خالیه", Toast.LENGTH_SHORT).show();
            return;
        }
        final String s = t.toString().trim();
        Toast.makeText(this, "در حال بررسی…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            List<String> found = new ArrayList<>();
            String error = null;
            try {
                String body = s;
                if (s.startsWith("http") && !s.contains("\n") && !s.contains(" ")) body = fetch(s);
                found = Cfg.extract(body);
            } catch (Exception e) {
                error = "دریافت اشتراک ناموفق بود";
            }
            final List<String> f = found;
            final String er = error;
            runOnUiThread(() -> {
                int n = 0;
                for (String x : f) if (!links.contains(x)) { links.add(x); n++; }
                save();
                refresh();
                Toast.makeText(this, er != null ? er : n > 0 ? n + " سرور اضافه شد" : "لینک معتبری پیدا نشد", Toast.LENGTH_LONG).show();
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
}
