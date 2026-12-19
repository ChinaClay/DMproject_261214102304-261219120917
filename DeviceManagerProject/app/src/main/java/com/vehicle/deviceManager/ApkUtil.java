package com.vehicle.deviceManager;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

/* JADX INFO: loaded from: classes.dex */
public final class ApkUtil {
    public static final String ACTION_RESULT = "com.vehicle.deviceManager.INSTALL_RESULT";
    public static final String EXTRA_KIND = "kind";
    public static final String EXTRA_MSG = "msg";
    public static final String EXTRA_OK = "ok";
    public static final String EXTRA_PKG = "pkg";
    public static final String KIND_INSTALL = "install";
    public static final String KIND_UNINSTALL = "uninstall";

    public static final class Meta {
        public Drawable icon;
        public String label = "";
        public String pkg = "";
        public String version = "";
        public int versionCode = 0;
        public long size = 0;
        public boolean valid = false;
        public boolean installed = false;
        public String installedVersion = "";
    }

    private ApkUtil() {
    }

    public static Meta read(Context context, File file) {
        Meta meta = new Meta();
        meta.size = file.length();
        try {
            PackageManager packageManager = context.getPackageManager();
            PackageInfo packageArchiveInfo = packageManager.getPackageArchiveInfo(file.getAbsolutePath(), 0);
            if (packageArchiveInfo != null && packageArchiveInfo.applicationInfo != null) {
                ApplicationInfo applicationInfo = packageArchiveInfo.applicationInfo;
                applicationInfo.sourceDir = file.getAbsolutePath();
                applicationInfo.publicSourceDir = file.getAbsolutePath();
                try {
                    CharSequence applicationLabel = packageManager.getApplicationLabel(applicationInfo);
                    if (applicationLabel != null) {
                        meta.label = applicationLabel.toString();
                    }
                } catch (Throwable th) {
                }
                if (meta.label == null || meta.label.length() == 0) {
                    meta.label = file.getName();
                }
                try {
                    meta.icon = packageManager.getApplicationIcon(applicationInfo);
                } catch (Throwable th2) {
                }
                meta.pkg = packageArchiveInfo.packageName;
                meta.version = packageArchiveInfo.versionName == null ? "" : packageArchiveInfo.versionName;
                meta.versionCode = packageArchiveInfo.versionCode;
                meta.valid = true;
                try {
                    PackageInfo packageInfo = packageManager.getPackageInfo(packageArchiveInfo.packageName, 0);
                    meta.installed = true;
                    meta.installedVersion = packageInfo.versionName == null ? "" : packageInfo.versionName;
                } catch (Throwable th3) {
                }
                return meta;
            }
            meta.label = file.getName();
            return meta;
        } catch (Throwable th4) {
            meta.label = file.getName();
        }
        return meta;
    }

    public static void install(Context context, File file) {
        PackageInstaller.Session sessionOpenSession;
        FileInputStream fileInputStream;
        PackageInstaller packageInstaller = context.getPackageManager().getPackageInstaller();
        OutputStream outputStream = null;
        try {
            sessionOpenSession = packageInstaller.openSession(packageInstaller.createSession(new PackageInstaller.SessionParams(1)));
            try {
                OutputStream outputStreamOpenWrite = sessionOpenSession.openWrite("base.apk", 0L, file.length());
                try {
                    fileInputStream = new FileInputStream(file);
                    try {
                        byte[] bArr = new byte[131072];
                        while (true) {
                            int i = fileInputStream.read(bArr);
                            if (i > 0) {
                                outputStreamOpenWrite.write(bArr, 0, i);
                            } else {
                                sessionOpenSession.fsync(outputStreamOpenWrite);
                                outputStreamOpenWrite.close();
                                try {
                                    fileInputStream.close();
                                    Intent intent = new Intent(context, (Class<?>) InstallReceiver.class);
                                    intent.setAction(ACTION_RESULT);
                                    intent.putExtra(EXTRA_PKG, file.getName());
                                    intent.putExtra(EXTRA_KIND, KIND_INSTALL);
                                    sessionOpenSession.commit(PendingIntent.getBroadcast(context, (int) (System.currentTimeMillis() & 2147483647L), intent, 134217728).getIntentSender());
                                    sessionOpenSession.close();
                                    return;
                                } catch (Throwable th) {
                                }
                            }
                            if (outputStream != null) {
                                try {
                                    outputStream.close();
                                } catch (Throwable th2) {
                                }
                            }
                            if (fileInputStream != null) {
                                try {
                                    fileInputStream.close();
                                } catch (Throwable th3) {
                                }
                            }
                            if (sessionOpenSession != null) {
                                try {
                                    sessionOpenSession.close();
                                } catch (Throwable th4) {
                                }
                            }
                            fallbackInstall(context, file);
                            return;
                        }
                    } catch (Throwable th5) {
                        outputStream = outputStreamOpenWrite;
                    }
                } catch (Throwable th6) {
                    fileInputStream = null;
                }
            } catch (Throwable th7) {
                fileInputStream = null;
            }
        } catch (Throwable th8) {
            sessionOpenSession = null;
            fileInputStream = null;
        }
    }

    public static void fallbackInstall(Context context, File file) {
        try {
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setDataAndType(Uri.fromFile(file), "application/vnd.android.package-archive");
            intent.addFlags(268435457);
            context.startActivity(intent);
        } catch (Throwable th) {
            try {
                Intent intent2 = new Intent("android.intent.action.INSTALL_PACKAGE");
                intent2.setData(Uri.fromFile(file));
                intent2.addFlags(268435457);
                context.startActivity(intent2);
            } catch (Throwable th2) {
            }
        }
    }

    public static boolean uninstall(Context context, String str) {
        try {
            Intent intent = new Intent(context, (Class<?>) InstallReceiver.class);
            intent.setAction(ACTION_RESULT);
            intent.putExtra(EXTRA_PKG, str);
            intent.putExtra(EXTRA_KIND, KIND_UNINSTALL);
            context.getPackageManager().getPackageInstaller().uninstall(str, PendingIntent.getBroadcast(context, (int) (System.currentTimeMillis() & 2147483647L), intent, 134217728).getIntentSender());
            return true;
        } catch (Throwable th) {
            return fallbackUninstall(context, str);
        }
    }

    public static boolean fallbackUninstall(Context context, String str) {
        try {
            Intent intent = new Intent("android.intent.action.DELETE");
            intent.setData(Uri.parse("package:" + str));
            intent.addFlags(268435456);
            context.startActivity(intent);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static void openAppInfo(Context context, String str) {
        try {
            Intent intent = new Intent("android.settings.APPLICATION_DETAILS_SETTINGS");
            intent.setData(Uri.parse("package:" + str));
            intent.addFlags(268435456);
            context.startActivity(intent);
        } catch (Throwable th) {
        }
    }
}
