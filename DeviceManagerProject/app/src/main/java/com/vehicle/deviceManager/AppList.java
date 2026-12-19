package com.vehicle.deviceManager;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import java.io.File;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public final class AppList {
    public static final String SELF = "com.vehicle.deviceManager";

    public static final class App {
        public Drawable icon;
        public long size;
        public boolean system;
        public boolean updatedSystem;
        public int versionCode;
        public String label = "";
        public String pkg = "";
        public String version = "";
        public boolean enabled = true;
        public String sourceDir = "";
    }

    private AppList() {
    }

    public static List<App> load(Context context, boolean z) {
        ArrayList arrayList = new ArrayList();
        PackageManager packageManager = context.getPackageManager();
        try {
            List<PackageInfo> installedPackages = packageManager.getInstalledPackages(0);
            if (installedPackages == null) {
                return arrayList;
            }
            for (PackageInfo packageInfo : installedPackages) {
                if (packageInfo != null && packageInfo.applicationInfo != null) {
                    ApplicationInfo applicationInfo = packageInfo.applicationInfo;
                    boolean z2 = (applicationInfo.flags & 1) != 0;
                    if (!z2 || z) {
                        App app = new App();
                        app.pkg = packageInfo.packageName;
                        app.system = z2;
                        app.updatedSystem = (applicationInfo.flags & 128) != 0;
                        app.version = packageInfo.versionName == null ? "" : packageInfo.versionName;
                        app.versionCode = packageInfo.versionCode;
                        app.enabled = applicationInfo.enabled;
                        app.sourceDir = applicationInfo.sourceDir == null ? "" : applicationInfo.sourceDir;
                        try {
                            CharSequence applicationLabel = packageManager.getApplicationLabel(applicationInfo);
                            app.label = applicationLabel == null ? app.pkg : applicationLabel.toString();
                        } catch (Throwable th) {
                            app.label = app.pkg;
                        }
                        try {
                            app.icon = packageManager.getApplicationIcon(applicationInfo);
                        } catch (Throwable th2) {
                        }
                        try {
                            if (app.sourceDir.length() > 0) {
                                app.size = new File(app.sourceDir).length();
                            }
                        } catch (Throwable th3) {
                        }
                        arrayList.add(app);
                    }
                }
            }
            final Collator collator = Collator.getInstance(Locale.CHINA);
            Collections.sort(arrayList, new Comparator<App>() { // from class: com.vehicle.deviceManager.AppList.1
                @Override // java.util.Comparator
                public int compare(App app2, App app3) {
                    if (app2.system != app3.system) {
                        return app2.system ? 1 : -1;
                    }
                    return collator.compare(app2.label, app3.label);
                }
            });
            return arrayList;
        } catch (Throwable th4) {
            return arrayList;
        }
    }

    public static List<App> filter(List<App> list, String str) {
        if (str == null || str.trim().length() == 0) {
            return list;
        }
        String lowerCase = str.trim().toLowerCase(Locale.ROOT);
        ArrayList arrayList = new ArrayList();
        for (App app : list) {
            if (app.label.toLowerCase(Locale.ROOT).contains(lowerCase) || app.pkg.toLowerCase(Locale.ROOT).contains(lowerCase)) {
                arrayList.add(app);
            }
        }
        return arrayList;
    }

    public static boolean isProtected(App app) {
        return app.system && !app.updatedSystem;
    }
}
