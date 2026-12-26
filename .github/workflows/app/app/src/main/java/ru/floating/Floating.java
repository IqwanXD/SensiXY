package ru.floating;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
//import android.content.Intent;
//import android.os.Process;
//import android.util.Log;

public class Floating extends Application {

    private static Context mApplicationContext;

    public static Context getContext() {
        return mApplicationContext;
    }

    @Override
    public void onCreate() {
        mApplicationContext = getApplicationContext();

//        Thread.setDefaultUncaughtExceptionHandler(
//                new Thread.UncaughtExceptionHandler() {
//                    @Override
//                    public void uncaughtException(Thread thread,
//                                                   Throwable throwable) {
//                        Intent intent = new
//                                Intent(getApplicationContext(), DebugActivity.class);
//                        intent.setFlags(Intent.
//                                FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
//                        intent.putExtra("error", Log.
//                                getStackTraceString(throwable));
//                        startActivity(intent);
//                        SketchLogger.broadcastLog(Log.
//                                getStackTraceString(throwable));
//                        Process.killProcess(Process.myPid());
//                        System.exit(1);
//                    }
//                });
//        SketchLogger.startLogging();
        super.onCreate();
    }

    public static void execMcGraphic(int mcPercent) {
        int clamped = Math.max(1, Math.min(50, mcPercent));
        int lod = 4 - (clamped * 4 / 50);
        String cmd = "settings put global angle_gl_driver_selection_pkgs com.dts.freefiremax"
                + " && settings put global angle_gl_driver_selection_values angle"
                + " && setprop debug.angle.feature_overrides_enabled forceNearestFiltering:disableAnisotropicFiltering:forceTextureLodOffset" + lod
                + " && am force-stop com.dts.freefiremax";
        runAdbShell(cmd);
    }

    public static void resetMcGraphic() {
        String cmd = "settings delete global angle_gl_driver_selection_pkgs"
                + " && settings delete global angle_gl_driver_selection_values"
                + " && setprop debug.angle.feature_overrides_enabled ''"
                + " && am force-stop com.dts.freefiremax";
        runAdbShell(cmd);
    }

    public static void runAdbShell(String cmd) {
        SharedPreferences p = getContext().getSharedPreferences("adb_cfg", Context.MODE_PRIVATE);
        String host = p.getString("host", "");
        String port = p.getString("port", "5555");
        if (host.isEmpty()) return;
        try {
            Process proc = Runtime.getRuntime().exec(new String[]{
                    "sh", "-c", "adb -s " + host + ":" + port + " shell \"" + cmd + "\""
            });
            proc.waitFor();
        } catch (Exception ignored) {
        }
    }
}