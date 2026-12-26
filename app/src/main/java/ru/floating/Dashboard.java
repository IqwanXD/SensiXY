package ru.floating;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.widget.*;

class Dashboard {
    static boolean connected;

    static void show(LinearLayout card) {
        final Context c = card.getContext();
        TextView device = new TextView(c);
        device.setTextColor(MainActivity.TXT);
        device.setTextSize(18);
        device.setText(connected ? Build.MANUFACTURER + " " + Build.MODEL + "  \u2022  Android " + Build.VERSION.RELEASE
            : MainActivity.L("Anonim", "Anonymous"));
        card.addView(device);
        final Graph cpu = add(card, "CPU (clock)", 0xFF34C759);
        final Graph gpu = add(card, "GPU", 0xFFFF9F0A);
        final Graph ram = add(card, "RAM", 0xFF4AA8FF);
        final Context app = c.getApplicationContext();
        card.post(new Runnable() {
            boolean busy;
            int tick;
            public void run() {
                if (!cpu.isAttachedToWindow()) return;
                cpu.push(number(MainActivity.cpu()));
                ActivityManager.MemoryInfo m = MainActivity.memory(app);
                ram.push((int) (100 - m.availMem * 100 / m.totalMem));
                if (connected && !busy && tick++ % 3 == 0) {
                    busy = true;
                    new Thread(new Runnable() { public void run() {
                        final InoService.Result r = InoService.shell(app, "cat /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage");
                        gpu.post(new Runnable() { public void run() {
                            busy = false;
                            gpu.push(r.ok ? number(String.valueOf(r.output)) : -1);
                        } });
                    } }).start();
                }
                cpu.postDelayed(this, 1000);
            }
        });
    }

    // -1 = tidak terbaca
    static int number(String s) {
        try { return Math.min(100, Integer.parseInt(s.replace("%", "").trim())); }
        catch (Exception e) { return -1; }
    }

    static Graph add(LinearLayout card, String name, int color) {
        Graph g = new Graph(card.getContext(), name, color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, AturPanel.dp(card.getContext(), 90));
        lp.topMargin = AturPanel.dp(card.getContext(), 12);
        card.addView(g, lp);
        return g;
    }

    static class Graph extends View {
        final String name;
        final int color;
        final int[] data = new int[40];
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int count;

        Graph(Context c, String name, int color) { super(c); this.name = name; this.color = color; }

        void push(int v) {
            if (v < 0) return;
            if (count == data.length) System.arraycopy(data, 1, data, 0, --count);
            data[count++] = v;
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), top = AturPanel.dp(getContext(), 22);
            p.setStyle(Paint.Style.FILL);
            p.setColor(MainActivity.TXT);
            p.setTextSize(AturPanel.dp(getContext(), 13));
            String value = "-";
            if (count > 0) {
                int last = data[count - 1], before = count > 1 ? data[count - 2] : last;
                value = last + "% " + (last > before ? "\u25B2" : last < before ? "\u25BC" : "");
            }
            c.drawText(name + "  " + value, 0, p.getTextSize(), p);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(AturPanel.dp(getContext(), 2));
            Path line = new Path();
            for (int i = 0; i < count; i++) {
                float x = w * i / (data.length - 1), y = h - (h - top) * data[i] / 100f;
                if (i == 0) line.moveTo(x, y); else line.lineTo(x, y);
            }
            c.drawPath(line, p);
        }
    }
}
