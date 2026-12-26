package ru.floating;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.util.*;

class AturPanel {
    static final int BLUE = 0xFF97B6FF, CARD = 0xFF151C26, BTN = 0xFF1B2436;

    static void show(final Activity a, final LinearLayout page, final SharedPreferences p) {
        final LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        page.addView(root, new LinearLayout.LayoutParams(-1, -2));
        build(a, root, p);
    }

    static void build(final Activity a, final LinearLayout root, final SharedPreferences p) {
        root.removeAllViews();
        final String pkg = p.getString("mc_pkg", null);
        final int scale = p.getInt("mc_scale_" + pkg, 100);
        final boolean extreme = p.getBoolean("mc_extreme", false);
        String name = MainActivity.L("Belum pilih game", "No game selected");
        try {
            if (pkg != null) name = a.getPackageManager().getApplicationLabel(a.getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception ignored) { }

        root.addView(button(a, name + "  \u25BE", false, new View.OnClickListener() {
            public void onClick(View v) { pick(a, root, p); }
        }), params(a, -1, 46));
        root.addView(new Preview(a, scale), params(a, -1, 170));

        LinearLayout modes = row(a);
        for (int i = 0; i < 2; i++) {
            final boolean x = i == 1;
            modes.addView(button(a, x ? MainActivity.L("Ekstrem", "Extreme") : MainActivity.L("Standar", "Standard"), x == extreme, new View.OnClickListener() {
                public void onClick(View v) { p.edit().putBoolean("mc_extreme", x).apply(); build(a, root, p); }
            }), new LinearLayout.LayoutParams(0, dp(a, 46), 1));
        }
        root.addView(modes, params(a, -1, 46));

        int[] values = extreme ? new int[]{65, 60, 55, 50, 45, 40} : new int[]{100, 90, 85, 80, 75, 70};
        LinearLayout line = null;
        for (int i = 0; i < values.length; i++) {
            if (i % 3 == 0) { line = row(a); root.addView(line, params(a, -1, 52)); }
            final int n = values[i];
            line.addView(button(a, n == 100 ? MainActivity.L("Asli", "Original") : n + "%", n == scale, new View.OnClickListener() {
                public void onClick(View v) { apply(a, root, p, pkg, n); }
            }), new LinearLayout.LayoutParams(0, dp(a, 52), 1));
        }

        root.addView(button(a, MainActivity.L("Kembali ke bawaan", "Restore default"), true, new View.OnClickListener() {
            public void onClick(View v) { apply(a, root, p, pkg, 100); }
        }), params(a, -1, 52));
        TextView info = new TextView(a);
        info.setText(MainActivity.L("Perlu ADB aktif (menu Aktivasi). Tutup game sebelum menerapkan. Game bisa mengabaikan skala Android.", "Requires ADB (Activate menu). Close the game before applying. Games may ignore Android scaling."));
        info.setTextColor(0xFF8D9996);
        root.addView(info, params(a, -1, -2));
    }

    static void apply(final Activity a, final LinearLayout root, final SharedPreferences p, final String pkg, final int n) {
        if (pkg == null) { toast(a, MainActivity.L("Pilih game dulu", "Select a game first")); return; }
        if (Build.VERSION.SDK_INT < 31) { toast(a, MainActivity.L("Butuh Android 12 ke atas", "Requires Android 12+")); return; }
        String value = n == 100 ? null : String.valueOf(n / 100f);
        final String cmd;
        if (Build.VERSION.SDK_INT >= 33) cmd = n == 100 ? "cmd game reset " + pkg : "cmd game set --downscale " + value + " " + pkg;
        else cmd = "cmd game downscale " + (n == 100 ? "disable" : value) + " " + pkg;
        final Context app = a.getApplicationContext();
        toast(a, MainActivity.L("Menerapkan...", "Applying..."));
        new Thread(new Runnable() { public void run() {
            final InoService.Result r = InoService.shell(app, cmd);
            a.runOnUiThread(new Runnable() { public void run() {
                if (a.isFinishing()) return;
                String out = String.valueOf(r.output);
                if (r.ok && !out.contains("Error") && !out.contains("Exception") && !out.contains("Unknown")) {
                    p.edit().putInt("mc_scale_" + pkg, n).apply();
                    build(a, root, p);
                    toast(a, MainActivity.L("Perintah diterima", "Command accepted"));
                } else {
                    new AlertDialog.Builder(a).setTitle(MainActivity.L("Gagal", "Failed")).setMessage(out).setPositiveButton("OK", null).show();
                }
            } });
        } }).start();
    }

    static void pick(final Activity a, final LinearLayout root, final SharedPreferences p) {
        final List<String> pkgs = new ArrayList<String>(p.getStringSet("games", new HashSet<String>()));
        if (pkgs.isEmpty()) { toast(a, MainActivity.L("Tambahkan game di Home dulu", "Add a game on Home first")); return; }
        String[] names = new String[pkgs.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = pkgs.get(i);
            try { names[i] = a.getPackageManager().getApplicationLabel(a.getPackageManager().getApplicationInfo(names[i], 0)).toString(); }
            catch (Exception ignored) { }
        }
        new AlertDialog.Builder(a).setTitle(MainActivity.L("Pilih game", "Select game")).setItems(names, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) { p.edit().putString("mc_pkg", pkgs.get(i)).apply(); build(a, root, p); }
        }).show();
    }

    static Button button(Context c, String label, boolean on, View.OnClickListener click) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(on ? MainActivity.BG : MainActivity.TXT);
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? MainActivity.MINT : MainActivity.SOFT);
        g.setCornerRadius(dp(c, 12));
        g.setStroke(dp(c, 3), MainActivity.BG);
        b.setBackground(g);
        b.setOnClickListener(click);
        return b;
    }

    static LinearLayout row(Context c) { return new LinearLayout(c); }
    static LinearLayout.LayoutParams params(Context c, int w, int h) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h < 0 ? h : dp(c, h));
        l.topMargin = dp(c, 10);
        return l;
    }
    static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }
    static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }

    // Pratinjau: kiri asli, kanan sesuai skala (hanya simulasi)
    static class Preview extends View {
        final Bitmap full, low;
        final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        final int scale;
        float split = 0.5f;

        Preview(Context c, int scale) {
            super(c);
            this.scale = scale;
            full = BitmapFactory.decodeResource(getResources(), R.drawable.mc_bg);
            low = Bitmap.createScaledBitmap(full, Math.max(1, full.getWidth() * scale / 200), Math.max(1, full.getHeight() * scale / 200), true);
            if (scale == 100) paint.setFilterBitmap(true);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), x = w * split;
            float k = Math.max(w / full.getWidth(), h / full.getHeight());
            float bw = full.getWidth() * k, bh = full.getHeight() * k;
            RectF dst = new RectF((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2);
            c.drawBitmap(full, null, dst, paint);
            c.save();
            c.clipRect(x, 0, w, h);
            c.drawBitmap(scale == 100 ? full : low, null, dst, paint);
            c.restore();
            Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
            t.setColor(Color.WHITE);
            t.setStrokeWidth(dp(getContext(), 2));
            t.setTextSize(dp(getContext(), 12));
            c.drawLine(x, 0, x, h, t);
            c.drawCircle(x, h / 2, dp(getContext(), 12), t);
            c.drawText("ASLI", dp(getContext(), 10), dp(getContext(), 20), t);
            t.setTextAlign(Paint.Align.RIGHT);
            c.drawText("RENDER " + scale + "%", w - dp(getContext(), 10), dp(getContext(), 20), t);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            split = Math.max(0, Math.min(1, e.getX() / getWidth()));
            invalidate();
            return true;
        }
    }
}
