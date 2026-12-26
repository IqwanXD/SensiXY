package ru.floating;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    static int BG = 0xFF090D0C, CARD = 0xFF151C1A, MINT = 0xFFA9CBFF, GRAY = 0xFF8D9996, TXT = 0xFFFFFFFF, SOFT = 0xFF1B2436;
    static boolean english;
    static String L(String id, String en) { return english ? en : id; }
    static TextView monitor;
    static boolean menuReady;
    private SharedPreferences p;
    private LinearLayout page;
    private int tab = 0;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        p = getSharedPreferences("danx_main", MODE_PRIVATE);
        SeaCorner.init(getApplicationContext());
        if (b == null && p.getBoolean("paired", false)) {
            final Context app = getApplicationContext();
            new Thread(new Runnable() { public void run() {
                final InoService.Result r = InoService.shell(app, "id");
                runOnUiThread(new Runnable() { public void run() {
                    Dashboard.connected = r.ok;
                    if (r.ok && !isFinishing()) { toast("ADB terhubung"); render(); }
                } });
            } }).start();
        }
        if (!menuReady) {
            menuReady = true;
            SeaCorner.setTitle("Blue Space");
            SeaCorner.addItem(0, "Monitor Info", true, false, new Runnable() { public void run() {
                new Handler(Looper.getMainLooper()).post(new Runnable() { public void run() { toggleMonitor(getApplicationContext()); } });
            } });
        }
    }

    @Override protected void onResume() { super.onResume(); render(); }

    // ---------- halaman ----------
    private void render() {
        boolean light = p.getBoolean("light", false);
        english = p.getBoolean("english", false);
        BG = light ? 0xFFF4F6FB : 0xFF090D0C;
        CARD = light ? 0xFFFFFFFF : 0xFF151C1A;
        MINT = light ? 0xFF2F6BE0 : 0xFFA9CBFF;
        GRAY = light ? 0xFF5D6673 : 0xFF8D9996;
        TXT = light ? 0xFF111418 : 0xFFFFFFFF;
        SOFT = light ? 0xFFE3ECFF : 0xFF1B2436;
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(light ? 0x2010 : 0);
        LinearLayout shell = column();
        shell.setBackgroundColor(BG);
        shell.setFitsSystemWindows(true);
        ScrollView scroll = new ScrollView(this);
        page = column();
        page.setPadding(dp(18), dp(18), dp(18), dp(18));
        scroll.setFillViewport(true);
        page.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(page);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(shell);

        if (Build.VERSION.SDK_INT >= 33) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("ino_adb", "Wireless ADB pairing", NotificationManager.IMPORTANCE_HIGH));
            if (!nm.areNotificationsEnabled()) {
                LinearLayout c = card(L("Izin notifikasi diperlukan", "Notification permission needed"));
                button(c, L("Berikan Izin", "Grant Permission"), true, new Runnable() { public void run() {
                    open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
                } });
                return;
            }
        }
        if (!Settings.canDrawOverlays(this)) { permission(L("Izin overlay diperlukan", "Overlay permission needed"), Settings.ACTION_MANAGE_OVERLAY_PERMISSION); return; }
        if (!Settings.System.canWrite(this)) { permission(L("Izin write settings diperlukan", "Write settings permission needed"), Settings.ACTION_MANAGE_WRITE_SETTINGS); return; }

        page.setGravity(Gravity.TOP);
        String[] names = {"Home", L("Aktivasi", "Activate"), L("Atur", "Settings")};

        TextView head = text(names[tab], 28, TXT);
        Drawable pp = getApplicationInfo().loadIcon(getPackageManager());
        pp.setBounds(0, 0, dp(46), dp(46));
        head.setCompoundDrawables(null, null, pp, null);
        head.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(head, new LinearLayout.LayoutParams(-1, -2));
         if (tab == 0) games(); else if (tab == 1) activation(); else if (tab == 2) atur(); else settings();
        

        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(dp(18), dp(6), dp(18), dp(10));
        for (int i = 0; i < 3; i++) {
            final int n = i;
            Button x = button(null, names[i], tab == i, new Runnable() { public void run() { tab = n; render(); } });
            x.setCompoundDrawables(null, navIcon(i, tab == i ? BG : MINT), null, null);
            x.setTextSize(12);
            x.setPadding(0, dp(8), 0, dp(4));
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, dp(64), 1);
            np.setMargins(dp(6), 0, dp(6), 0);
            nav.addView(x, np);
        }
        shell.addView(nav);
    }

    private void atur() {
        choice(L("Tema", "Theme"), "light", L("Gelap", "Dark"), L("Terang", "Light"));
        choice(L("Bahasa", "Language"), "english", "Indonesia", "English");
        card(L("Grafik MC", "MC Graphics"));
        AturPanel.show(this, page, p);
    }

    private void choice(String title, final String key, String first, String second) {
        LinearLayout row = new LinearLayout(this);
        card(title).addView(row);
        for (int i = 0; i < 2; i++) {
            final boolean value = i == 1;
            Button b = button(null, i == 0 ? first : second, p.getBoolean(key, false) == value,
                new Runnable() { public void run() { p.edit().putBoolean(key, value).apply(); render(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
            lp.setMargins(dp(4), dp(10), dp(4), 0);
            row.addView(b, lp);
        }
    }

    private void permission(String title, final String action) {
        LinearLayout c = card(title);
        button(c, L("Berikan Izin", "Grant Permission"), true, new Runnable() { public void run() {
            open(new Intent(action, Uri.parse("package:" + getPackageName())));
        } });
    }

    private void games() {
        Dashboard.show(card(null));
        int banner = getResources().getIdentifier("banner", "drawable", getPackageName());
        if (banner != 0) {
            ImageView img = new ImageView(this);
            img.setImageResource(banner);
            img.setAdjustViewBounds(true);
            page.addView(img, new LinearLayout.LayoutParams(-1, -2));
        }
        button(page, L("+ Tambah Game", "+ Add Game"), false, new Runnable() { public void run() { pickGame(); } });
        Set<String> saved = p.getStringSet("games", new HashSet<String>());
        if (saved.isEmpty()) card(L("Belum ada game. Tambahkan game favoritmu.", "No games yet. Add your favorite game."));
        PackageManager pm = getPackageManager();
        for (final String pkg : saved) {
            try {
                ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                LinearLayout c = card(null);
                TextView t = text(pm.getApplicationLabel(info).toString(), 17, TXT);
                Drawable icon = pm.getApplicationIcon(info);
                icon.setBounds(0, 0, dp(48), dp(48));
                t.setCompoundDrawables(icon, null, null, null);
                t.setCompoundDrawablePadding(dp(12));
                t.setGravity(Gravity.CENTER_VERTICAL);
                c.addView(t);
                final TextView hint = text("Geser ke kanan untuk masuk  \u25B6\u25B6\u25B6", 13, MINT);
                c.addView(hint);
                final SeekBar slide = new SeekBar(this);
                slide.getThumb().setTint(MINT);
                slide.getProgressDrawable().setTint(MINT);
                slide.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    public void onProgressChanged(SeekBar b, int v, boolean user) { }
                    public void onStartTrackingTouch(SeekBar b) { }
                    public void onStopTrackingTouch(SeekBar b) {
                        if (b.getProgress() > 90) {
                            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                            if (!adbOn()) { toast(L("Aktifkan debugging dulu", "Turn on debugging first")); tab = 1; render(); }
                            else if (i != null) { SeaCorner.show(); open(i); }
                        }
                        b.setProgress(0);
                    }
                });
                SeaCorner.gThick(slide, 36);
                c.addView(slide, new LinearLayout.LayoutParams(-1, dp(80)));
                hint.setVisibility(View.GONE);
                slide.setVisibility(View.GONE);
                button(c, L("Masuk ke ", "Log in to ") + pm.getApplicationLabel(info), true, new Runnable() { public void run() {
                    Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                    if (!adbOn()) { toast(L("Aktifkan debugging dulu", "Turn on debugging first")); tab = 1; render(); }
                    else if (i != null) { p.edit().putString("mc_pkg", pkg).apply(); SeaCorner.show(); open(i); }
                } });
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
    }

    private boolean adbOn() {
        try {
            return Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0) == 1
                || Settings.Global.getInt(getContentResolver(), "adb_wifi_enabled", 0) == 1;
        } catch (SecurityException e) { return false; }
    }

    private void pickGame() {
        final PackageManager pm = getPackageManager();
        final List<ResolveInfo> apps = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        final Set<String> set = new HashSet<String>(p.getStringSet("games", new HashSet<String>()));
        LinearLayout list = column();
        list.setPadding(dp(16), dp(8), dp(16), dp(8));
        for (ResolveInfo ri : apps) {
            final String pkg = ri.activityInfo.packageName;
            Switch sw = new Switch(this);
            sw.setText(ri.loadLabel(pm));
            sw.setTextColor(TXT);
            Drawable icon = ri.loadIcon(pm);
            icon.setBounds(0, 0, dp(40), dp(40));
            sw.setCompoundDrawables(icon, null, null, null);
            sw.setCompoundDrawablePadding(dp(12));
            sw.setChecked(set.contains(pkg));
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean on) { if (on) set.add(pkg); else set.remove(pkg); }
            });
            list.addView(sw, new LinearLayout.LayoutParams(-1, dp(58)));
        }
        ScrollView sc = new ScrollView(this);
        sc.addView(list);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(L("Tambah Game", "Add Game")).setView(sc)
            .setPositiveButton(L("Simpan", "Save"), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) { p.edit().putStringSet("games", set).apply(); render(); }
            }).show();
    }

    private void activation() {
        LinearLayout a = card(L("ADB manual (Wireless Debugging)", "Manual ADB (Wireless Debugging)"));
        button(a, L("Mulai Pairing", "Start Pairing"), true, new Runnable() { public void run() {
            if (Build.VERSION.SDK_INT < 30) { toast("Butuh Android 11 ke atas"); return; }
            InoService.startPairing(MainActivity.this);
            open(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        } });
        button(a, L("Tes Koneksi", "Test Connection"), false, new Runnable() { public void run() { runAdb("id"); } });
        button(a, L("Opsi Pengembang", "Developer Options"), false, new Runnable() { public void run() { open(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); } });
        button(a, L("Aktifkan Mode TCP/IP", "Enable TCP/IP Mode"), false, new Runnable() { public void run() {
            toast(L("Menjalankan...", "Running..."));
            final Context app = getApplicationContext();
            new Thread(new Runnable() { public void run() {
                final InoService.Result r = InoService.tcpip(app, 5555);
                runOnUiThread(new Runnable() { public void run() {
                    if (isFinishing()) return;
                    if (r.ok) p.edit().putBoolean("paired", true).apply();
                    new AlertDialog.Builder(MainActivity.this).setTitle(r.ok ? "TCP/IP 5555" : L("Gagal", "Failed"))
                        .setMessage(r.output).setPositiveButton("OK", null).show();
                } });
            } }).start();
        } });
        LinearLayout s = card("Pairing Shizuku");
        button(s, L("Buka Shizuku", "Open Shizuku"), false, new Runnable() { public void run() {
            Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (i != null) open(i); else toast("Shizuku belum terpasang");
        } });
    }

    private void runAdb(final String cmd) {
        toast("Menjalankan...");
        final Context app = getApplicationContext();
        new Thread(new Runnable() { public void run() {
            final InoService.Result r = InoService.shell(app, cmd);
            runOnUiThread(new Runnable() { public void run() {
                if (r.ok && "id".equals(cmd)) { Dashboard.connected = true; p.edit().putBoolean("paired", true).apply(); }
                if (isFinishing()) return;
                new AlertDialog.Builder(MainActivity.this).setTitle(r.ok ? "Berhasil" : "Gagal")
                    .setMessage(r.output).setPositiveButton("OK", null).show();
            } });
        } }).start();
    }

    private void settings() {
        LinearLayout c = card("Monitor Info");
        Switch sw = new Switch(this);
        sw.setText("Tampilkan monitor melayang");
        sw.setTextColor(TXT);
        sw.setChecked(monitor != null);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) { if (on != (monitor != null)) toggleMonitor(getApplicationContext()); }
        });
        c.addView(sw);
        card("Support terus Blue Space agar aplikasinya makin berkembang. Terima kasih sudah memakai!");
        LinearLayout d = card("Developer: Danzy Support");
        d.addView(text("WhatsApp +62 883-6906-7775", 14, GRAY));
        button(d, "Hubungi lewat WhatsApp", true, new Runnable() { public void run() {
            open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/6288369067775?text=" + Uri.encode("Bang, aplikasi Blue Space ada kendala"))));
        } });
    }

    static ActivityManager.MemoryInfo memory(Context c) {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        ((ActivityManager) c.getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
        return m;
    }

    static String cpu() {
        try {
            String dir = "/sys/devices/system/cpu/cpu0/cpufreq/";
            BufferedReader a = new BufferedReader(new FileReader(dir + "scaling_cur_freq"));
            BufferedReader b = new BufferedReader(new FileReader(dir + "cpuinfo_max_freq"));
            long now = Long.parseLong(a.readLine().trim()), top = Long.parseLong(b.readLine().trim());
            a.close(); b.close();
            return (now * 100 / top) + "%";
        } catch (Exception e) { return "-"; }
    }

    static void toggleMonitor(final Context c) {
        final WindowManager wm = (WindowManager) c.getSystemService(WINDOW_SERVICE);
        if (monitor != null) { wm.removeView(monitor); monitor = null; return; }
        if (!Settings.canDrawOverlays(c)) return;
        final TextView v = new TextView(c);
        monitor = v;
        v.setTextColor(MINT);
        v.setTextSize(12);
        v.setPadding(20, 12, 20, 12);
        v.setBackgroundColor(0xCC000000);
        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2, -2,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        v.setOnTouchListener(new View.OnTouchListener() {
            float x, y;
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    lp.x += (int) (e.getRawX() - x);
                    lp.y += (int) (e.getRawY() - y);
                    wm.updateViewLayout(v, lp);
                }
                x = e.getRawX(); y = e.getRawY();
                return true;
            }
        });
        wm.addView(v, lp);
        final int[] frames = {0};
        final long[] last = {SystemClock.elapsedRealtime()};
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            public void doFrame(long ns) {
                if (monitor != v) return;
                frames[0]++;
                long now = SystemClock.elapsedRealtime();
                if (now - last[0] >= 1000) {
                    ActivityManager.MemoryInfo m = memory(c);
                    int bat = ((BatteryManager) c.getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                    v.setText("Layar " + frames[0] * 1000 / (now - last[0]) + " fps  RAM " + (100 - m.availMem * 100 / m.totalMem)
                        + "%  Baterai " + bat + "%  CPU " + cpu());
                    frames[0] = 0; last[0] = now;
                }
                Choreographer.getInstance().postFrameCallback(this);
            }
        });
    }

    private Drawable navIcon(int kind, int color) {
        int n = dp(22);
        Bitmap bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(n / 24f, n / 24f);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setColor(color);
        q.setStyle(Paint.Style.STROKE);
        q.setStrokeWidth(2);
        q.setStrokeJoin(Paint.Join.ROUND);
        android.graphics.Path h = new android.graphics.Path();
        if (kind == 0) {
            h.moveTo(3, 11); h.lineTo(12, 3); h.lineTo(21, 11);
            h.moveTo(5, 10); h.lineTo(5, 21); h.lineTo(19, 21); h.lineTo(19, 10);
        } else if (kind == 1) {
            h.moveTo(13, 2); h.lineTo(5, 14); h.lineTo(11, 14); h.lineTo(10, 22); h.lineTo(19, 9); h.lineTo(13, 9); h.close();
        } else {
            c.drawCircle(12, 12, 3, q); c.drawCircle(12, 12, 8, q);
            for (int a = 0; a < 8; a++) { c.drawLine(12, 1, 12, 4, q); c.rotate(45, 12, 12); }
        }
        c.drawPath(h, q);
        Drawable d = new BitmapDrawable(getResources(), bmp);
        d.setBounds(0, 0, n, n);
        return d;
    }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private TextView text(String s, int size, int color) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t; }
    private GradientDrawable round(int color) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(16)); return g; }
    private LinearLayout card(String title) {
        LinearLayout c = column();
        c.setBackground(round(CARD));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        if (title != null) c.addView(text(title, 16, TXT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(14);
        page.addView(c, lp);
        return c;
    }
    private Button button(LinearLayout parent, String label, boolean primary, final Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(primary ? BG : MINT);
        b.setBackground(round(primary ? MINT : SOFT));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { action.run(); } });
        if (parent != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(46));
            lp.topMargin = dp(12);
            parent.addView(b, lp);
        }
        return b;
    }
    private void open(Intent i) { try { startActivity(i); } catch (Exception e) { toast("Tidak bisa dibuka di HP ini"); } }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
}