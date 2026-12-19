package com.vehicle.deviceManager;

import android.content.Context;

/* JADX INFO: loaded from: classes.dex */
public final class Theme {
    public static final int MODE_DARK = 2;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_SYSTEM = 0;
    public final int accent;
    public final int accentSoft;

    /* JADX INFO: renamed from: bg */
    public final int bg;
    public final int danger;
    public final boolean dark;
    public final int divider;

    /* JADX INFO: renamed from: ok */
    public final int ok;
    public final int onAccent;
    public final int sidebar;
    public final int stroke;
    public final int surface;
    public final int surfaceAlt;
    public final int text;
    public final int textSub;
    public static final Theme LIGHT = new Theme(false);
    public static final Theme DARK = new Theme(true);

    private Theme(boolean z) {
        this.dark = z;
        if (z) {
            this.bg = -15855854;
            this.sidebar = -15395045;
            this.surface = -15065822;
            this.surfaceAlt = -14539220;
            this.text = -855051;
            this.textSub = -6643286;
            this.divider = -14012618;
            this.stroke = -14012618;
            this.accent = -11760129;
            this.accentSoft = -14998474;
            this.onAccent = -16051680;
            this.danger = -495247;
            this.ok = -11870592;
            return;
        }
        this.bg = -526086;
        this.sidebar = -1;
        this.surface = -1;
        this.surfaceAlt = -920586;
        this.text = -15460838;
        this.textSub = -9735552;
        this.divider = -1841429;
        this.stroke = -1841429;
        this.accent = -14326805;
        this.accentSoft = -1642753;
        this.onAccent = -1;
        this.danger = -2349530;
        this.ok = -15293622;
    }

    public static boolean systemDark(Context context) {
        return (context.getResources().getConfiguration().uiMode & 48) == 32;
    }

    /* JADX INFO: renamed from: of */
    public static Theme of(Context context, int i) {
        if (i == 1) {
            return LIGHT;
        }
        if (i != 2 && !systemDark(context)) {
            return LIGHT;
        }
        return DARK;
    }

    public int modeLabelRes(int i) {
        return 0;
    }

    public static String modeName(int i) {
        if (i == 1) {
            return "浅色";
        }
        return i == 2 ? "深色" : "跟随系统";
    }
}
