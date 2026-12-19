package com.vehicle.deviceManager;

import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import java.lang.reflect.Method;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

/* JADX INFO: loaded from: classes.dex */
public final class WifiAdb {
    public static final int DEFAULT_PORT = 5555;
    private static Method mGet;
    private static Method mSet;

    public static final class Result {
        public boolean adbEnabled;
        public String error;
        public String hint;
        public String portReadback = "";
        public boolean portSet;
    }

    private WifiAdb() {
    }

    private static void initProps() {
        if (mSet != null) {
            return;
        }
        try {
            Class<?> cls = Class.forName("android.os.SystemProperties");
            mGet = cls.getMethod("get", String.class);
            mSet = cls.getMethod("set", String.class, String.class);
        } catch (Throwable th) {
        }
    }

    public static String getProp(String str, String str2) {
        Object objInvoke;
        initProps();
        try {
            if (mGet != null && (objInvoke = mGet.invoke(null, str)) != null && String.valueOf(objInvoke).length() > 0) {
                return String.valueOf(objInvoke);
            }
        } catch (Throwable th) {
        }
        return str2;
    }

    public static boolean setProp(String str, String str2) {
        initProps();
        try {
            if (mSet == null) {
                return false;
            }
            mSet.invoke(null, str, str2);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean isAdbEnabled(Context context) {
        try {
            return Settings.Global.getInt(context.getContentResolver(), "adb_enabled", 0) == 1;
        } catch (Throwable th) {
            return false;
        }
    }

    private static boolean putAdbEnabled(Context context, int i) {
        try {
            return Settings.Global.putInt(context.getContentResolver(), "adb_enabled", i);
        } catch (Throwable th) {
            return false;
        }
    }

    public static Result apply(Context context, boolean z, int i) {
        Result result = new Result();
        if (i <= 0) {
            i = DEFAULT_PORT;
        }
        String strValueOf = String.valueOf(i);
        boolean prop = setProp("service.adb.tcp.port", z ? strValueOf : "-1");
        result.portReadback = getProp("service.adb.tcp.port", "(can not read");
        if (!z) {
            strValueOf = "-1";
        }
        result.portSet = strValueOf.equals(result.portReadback);
        if (!prop || (z && !result.portSet)) {
            result.error = "Writing in 'service.adb.tcp.port' failed (status = " + result.portReadback + ")";
        }
        putAdbEnabled(context, 0);
        try {
            Thread.sleep(250L);
        } catch (InterruptedException e) {
        }
        if (!putAdbEnabled(context, z ? 1 : 0) && result.error == null) {
            result.error = "Writing in 'Settings.Global.ADB_ENABLED' failed (Needs 'WRITE_SECURE_SETTINGS?')";
        }
        if (z) {
            setProp("ctl.restart", "adbd");
        }
        try {
            Thread.sleep(250L);
        } catch (InterruptedException e2) {
        }
        result.adbEnabled = isAdbEnabled(context);
        if (z && !result.adbEnabled && result.error == null) {
            result.error = "ADB_ENABLED is still '0'";
        }
        if (!z) {
            result.error = null;
        }
        if (result.error != null) {
            result.hint = "you can excecute the following cmds in a adb shell or other CLI:\n  setprop service.adb.tcp.port " + i + "\n  setprop ctl.restart adbd";
        }
        return result;
    }

    /* JADX INFO: renamed from: ip */
    public static String m5ip(Context context) {
        String name;
        boolean zStartsWith;
        WifiInfo connectionInfo;
        int ipAddress;
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager != null && (connectionInfo = wifiManager.getConnectionInfo()) != null && (ipAddress = connectionInfo.getIpAddress()) != 0) {
                return (ipAddress & 255) + "." + ((ipAddress >> 8) & 255) + "." + ((ipAddress >> 16) & 255) + "." + ((ipAddress >> 24) & 255);
            }
        } catch (Throwable th) {
        }
        try {
            String hostAddress = null;
            for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (networkInterface != null && networkInterface.isUp() && !networkInterface.isLoopback() && ((zStartsWith = (name = networkInterface.getName()).startsWith("wlan")) || name.startsWith("eth"))) {
                    for (InetAddress inetAddress : Collections.list(networkInterface.getInetAddresses())) {
                        if ((inetAddress instanceof Inet4Address) && !inetAddress.isLoopbackAddress()) {
                            if (zStartsWith) {
                                return inetAddress.getHostAddress();
                            }
                            if (hostAddress == null) {
                                hostAddress = inetAddress.getHostAddress();
                            }
                        }
                    }
                }
            }
            if (hostAddress != null) {
                return hostAddress;
            }
            return null;
        } catch (Throwable th2) {
        }
        return null;
    }

    public static int currentPort() {
        int i;
        try {
            String prop = getProp("service.adb.tcp.port", "");
            return (prop.length() <= 0 || (i = Integer.parseInt(prop.trim())) <= 0) ? DEFAULT_PORT : i;
        } catch (Throwable th) {
            return DEFAULT_PORT;
        }
    }

    public static String deviceName() {
        return getProp("ro.product.model", getProp("ro.product.device", "unknown"));
    }
}
