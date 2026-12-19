package com.vehicle.deviceManager;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/* JADX INFO: renamed from: com.vehicle.deviceManager.Ui */
/* JADX INFO: loaded from: classes.dex */
public final class Ui {
    private Ui() {
    }

    /* JADX INFO: renamed from: dp */
    public static int dp(Context context, float f) {
        return (int) TypedValue.applyDimension(1, f, context.getResources().getDisplayMetrics());
    }

    public static GradientDrawable round(int i, float f, Context context) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static GradientDrawable round(int i, int i2, float f, float f2, Context context) {
        GradientDrawable gradientDrawableRound = round(i, f2, context);
        if (f > 0.0f) {
            gradientDrawableRound.setStroke(dp(context, f), i2);
        }
        return gradientDrawableRound;
    }

    public static RippleDrawable ripple(int i, int i2, float f, Context context) {
        return new RippleDrawable(ColorStateList.valueOf(i2), round(i, f, context), round(-1, f, context));
    }

    /* JADX INFO: renamed from: tv */
    public static TextView tv(Context context, CharSequence charSequence, float f, int i) {
        TextView textView = new TextView(context);
        textView.setText(charSequence);
        textView.setTextSize(f);
        textView.setTextColor(i);
        return textView;
    }

    public static TextView tvBold(Context context, CharSequence charSequence, float f, int i) {
        TextView textViewM4tv = tv(context, charSequence, f, i);
        textViewM4tv.setTypeface(Typeface.DEFAULT_BOLD);
        return textViewM4tv;
    }

    public static TextView btn(Context context, Theme theme, CharSequence charSequence, float f, int i, int i2, float f2) {
        TextView textViewM4tv = tv(context, charSequence, f, i2);
        textViewM4tv.setGravity(17);
        textViewM4tv.setBackground(ripple(i, theme.dark ? 872415231 : 570425344, f2, context));
        textViewM4tv.setPadding(dp(context, 14.0f), dp(context, 9.0f), dp(context, 14.0f), dp(context, 9.0f));
        textViewM4tv.setClickable(true);
        textViewM4tv.setFocusable(true);
        return textViewM4tv;
    }

    public static TextView primaryBtn(Context context, Theme theme, CharSequence charSequence, float f) {
        return btn(context, theme, charSequence, f, theme.accent, theme.onAccent, 10.0f);
    }

    public static TextView ghostBtn(Context context, Theme theme, CharSequence charSequence, float f) {
        TextView textViewBtn = btn(context, theme, charSequence, f, theme.surfaceAlt, theme.text, 10.0f);
        textViewBtn.setBackground(ripple(theme.surfaceAlt, theme.dark ? 587202559 : 335544320, 10.0f, context));
        return textViewBtn;
    }

    public static LinearLayout row(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    public static LinearLayout col(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        return linearLayout;
    }

    /* JADX INFO: renamed from: lp */
    public static LinearLayout.LayoutParams lp(int i, int i2) {
        return new LinearLayout.LayoutParams(i, i2);
    }

    /* JADX INFO: renamed from: lp */
    public static LinearLayout.LayoutParams lp(int i, int i2, float f) {
        return new LinearLayout.LayoutParams(i, i2, f);
    }

    public static View divider(Context context, int i) {
        View view = new View(context);
        view.setBackgroundColor(i);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, 1));
        return view;
    }

    public static View vDivider(Context context, int i) {
        View view = new View(context);
        view.setBackgroundColor(i);
        view.setLayoutParams(new LinearLayout.LayoutParams(1, -1));
        return view;
    }

    public static View space(Context context, float f) {
        View view = new View(context);
        view.setLayoutParams(new LinearLayout.LayoutParams(1, dp(context, f)));
        return view;
    }

    public static View hspace(Context context, float f) {
        View view = new View(context);
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(context, f), 1));
        return view;
    }

    public static void pad(View view, Context context, float f, float f2, float f3, float f4) {
        view.setPadding(dp(context, f), dp(context, f2), dp(context, f3), dp(context, f4));
    }
}
