package com.vehicle.deviceManager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public class InstallReceiver extends BroadcastReceiver {
    private static volatile Listener listener;

    public interface Listener {
        void onResult(String str, String str2, boolean z, String str3);
    }

    public static void setListener(Listener listener2) {
        listener = listener2;
    }

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        boolean z;
        String str;
        String str2;
        if (intent == null) {
            return;
        }
        int intExtra = intent.getIntExtra("android.content.pm.extra.STATUS", 1);
        String stringExtra = intent.getStringExtra("android.content.pm.extra.STATUS_MESSAGE");
        String stringExtra2 = intent.getStringExtra(ApkUtil.EXTRA_PKG);
        String stringExtra3 = intent.getStringExtra(ApkUtil.EXTRA_KIND);
        if (stringExtra3 == null) {
            stringExtra3 = ApkUtil.KIND_INSTALL;
        }
        if (intExtra != 0) {
            z = false;
        } else {
            z = true;
        }
        if (stringExtra == null || stringExtra.length() == 0) {
            if (z) {
                str = "Successed";
            } else {
                str = "Failed(status=" + intExtra + ")";
            }
            stringExtra = str;
        }
        boolean zEquals = ApkUtil.KIND_UNINSTALL.equals(stringExtra3);
        Listener listener2 = listener;
        if (listener2 != null) {
            if (stringExtra2 == null) {
                stringExtra2 = "";
            }
            try {
                listener2.onResult(stringExtra3, stringExtra2, z, stringExtra);
                return;
            } catch (Throwable th) {
                return;
            }
        }
        try {
            StringBuilder sb = new StringBuilder();
            if (z) {
                str2 = zEquals ? "Uninstall Sucessfully: " : "Install Successfully: ";
            } else {
                str2 = zEquals ? "卸载失败: " : "Install Failed: ";
            }
            sb.append(str2);
            if (stringExtra2 == null) {
                stringExtra2 = "";
            }
            sb.append(stringExtra2);
            Toast.makeText(context, sb.toString(), 1).show();
        } catch (Throwable th2) {
        }
    }
}
