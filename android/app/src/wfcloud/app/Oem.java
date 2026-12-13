package wfcloud.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

public class Oem {
    public static String brand() {
        String b = (Build.MANUFACTURER == null ? "" : Build.MANUFACTURER).toLowerCase();
        String m = (Build.BRAND == null ? "" : Build.BRAND).toLowerCase();
        if (b.contains("oppo") || m.contains("oppo") || m.contains("realme") || m.contains("oneplus")) return "oppo";
        if (b.contains("vivo") || m.contains("vivo") || m.contains("iqoo")) return "vivo";
        if (b.contains("xiaomi") || m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) return "xiaomi";
        if (b.contains("honor") || m.contains("honor")) return "honor";
        if (b.contains("huawei") || m.contains("huawei")) return "huawei";
        if (b.contains("samsung")) return "samsung";
        return "other";
    }

    public static String name() {
        switch (brand()) {
            case "oppo": return "OPPO / 一加 / realme";
            case "vivo": return "vivo / iQOO";
            case "xiaomi": return "小米 / Redmi / POCO";
            case "honor": return "荣耀";
            case "huawei": return "华为";
            case "samsung": return "三星";
            default: return Build.MANUFACTURER;
        }
    }

    public static String steps() {
        switch (brand()) {
            case "oppo":
                return "1) 设置 → 电池 → 应用耗电管理 → 文凡云：允许「后台运行」「自启动」「关联启动」\n"
                        + "2) 设置 → 应用管理 → 文凡云 → 省电策略 → 不限制\n"
                        + "3) 最近任务里长按文凡云卡片 → 加锁（锁图标）";
            case "vivo":
                return "1) i管家 → 应用管理 → 权限管理 → 自启动 → 文凡云：打开\n"
                        + "2) 设置 → 电池 → 后台高耗电 → 文凡云：允许\n"
                        + "3) 最近任务里下拉文凡云卡片 → 锁定";
            case "xiaomi":
                return "1) 安全中心 → 应用管理 → 权限 → 自启动管理 → 文凡云：打开\n"
                        + "2) 设置 → 应用设置 → 文凡云 → 省电策略 → 无限制；顺带打开「后台弹出界面」\n"
                        + "3) 最近任务里长按卡片 → 锁定";
            case "honor":
            case "huawei":
                return "1) 设置 → 应用 → 应用启动管理 → 文凡云：关闭「自动管理」，把三项都勾上\n"
                        + "2) 设置 → 电池 → 更多电池设置 → 休眠时始终保持网络连接：开\n"
                        + "3) 最近任务里下拉卡片加锁";
            case "samsung":
                return "1) 设置 → 电池 → 后台使用限制 → 把文凡云加入「永不休眠的应用」\n"
                        + "2) 设置 → 应用 → 文凡云 → 电池 → 不受限制";
            default:
                return "把文凡云加入「电池优化白名单」「自启动白名单」，并在最近任务里锁住卡片。";
        }
    }

    public static boolean ignoringBattery(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    public static void askBattery(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                i.setData(Uri.parse("package:" + c.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return;
            }
        } catch (Exception ignored) {}
        openBatteryList(c);
    }

    public static void openBatteryList(Context c) {
        try {
            Intent i = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            openAppDetail(c);
        }
    }

    public static void openAppDetail(Context c) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + c.getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void openAutoStart(Context c) {
        String b = brand();
        String[][] cand;
        switch (b) {
            case "oppo":
                cand = new String[][]{
                        {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                        {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                        {"com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"},
                        {"com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"}};
                break;
            case "vivo":
                cand = new String[][]{
                        {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                        {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"},
                        {"com.vivo.abe", "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity"}};
                break;
            case "xiaomi":
                cand = new String[][]{
                        {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                        {"com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"}};
                break;
            case "honor":
            case "huawei":
                cand = new String[][]{
                        {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                        {"com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                        {"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"}};
                break;
            case "samsung":
                cand = new String[][]{
                        {"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"},
                        {"com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity"}};
                break;
            default:
                cand = new String[0][];
        }
        for (String[] c2 : cand) {
            try {
                Intent i = new Intent();
                i.setComponent(new ComponentName(c2[0], c2[1]));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return;
            } catch (Exception ignored) {}
        }
        openAppDetail(c);
    }
}