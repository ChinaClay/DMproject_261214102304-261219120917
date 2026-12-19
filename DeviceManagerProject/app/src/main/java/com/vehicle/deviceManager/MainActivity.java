package com.vehicle.deviceManager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import android.graphics.Color;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;



/* JADX INFO: loaded from: classes.dex */
public class MainActivity extends Activity {
    private static final String K_PORT = "adb_port";
    private static final String K_THEME = "theme_mode";
    private static final int NAV_COUNT = 4;
	
	private static final int NAV_ITEMS = 5;
	private static final int PAGE_TERMINAL = 4;

 
	private static final int PAGE_ADB = 3;
    private static final int PAGE_APPS = 2;
    private static final int PAGE_INTERNAL = 0;
    private static final int PAGE_USB = 1;
    private static final String PREF = "devicemgr";

	private View mainRoot;
	private LinearLayout terminalRoot;
	private TextView terminalOutput;
	private EditText terminalInput;
	private Process terminalProcess;
	private BufferedWriter terminalWriter;
	private boolean terminalActive;
	private int terminalReturnPage = PAGE_INTERNAL;
	private int savedSystemUiVisibility;


    private FileAdapter adapter;
    private TextView adbDetail;
    private TextView adbIp;
    private LinearLayout adbPage;
    private TextView adbPortTv;
    private TextView adbState;
    private Switch adbSwitch;
    private AppAdapter appAdapter;
    private TextView appCountLabel;
    private TextView appInfoBtn;
    private ListView appLv;
    private LinearLayout appPage;
    private EditText appSearch;
    private TextView appSelLabel;
    private TextView appUninstallBtn;
    private TextView btnClipCopy;
    private TextView btnClipCut;
    private TextView btnCopy;
    private TextView btnDelete;
    private TextView btnInstall;
    private TextView btnMove;
    private TextView btnPaste;
    private FrameLayout content;
    private Fs.Vol curVol;
    private File cwd;
    private View emptyView;
    private LinearLayout filePage;
    private ListView list;
    private LinearLayout navBox;
    private TextView pathLabel;
    private TextView selLabel;
    private CheckBox showSystemCb;

    /* JADX INFO: renamed from: th */
    private Theme f1th;
    private TextView volLabel;
    private int themeMode = PAGE_INTERNAL;
    private int adbPort = WifiAdb.DEFAULT_PORT;

    /* JADX INFO: renamed from: h */
    private final Handler f0h = new Handler(Looper.getMainLooper());
    private final TextView[] navText = new TextView[NAV_ITEMS];
    private final View[] navBar = new View[NAV_ITEMS];
    private int page = PAGE_INTERNAL;
    private final Set<File> sel = new LinkedHashSet();
    private final HashMap<String, ApkUtil.Meta> metaCache = new HashMap<>();
    private final List<File> clip = new ArrayList();
    private boolean clipCut = false;
    private boolean suppressSwitchCb = false;
    private List<AppList.App> allApps = new ArrayList();
    private final Set<String> appSel = new LinkedHashSet();
    private boolean showSystem = false;
    private String appQuery = "";

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        SharedPreferences sharedPreferences = getSharedPreferences(PREF, PAGE_INTERNAL);
        this.themeMode = sharedPreferences.getInt(K_THEME, PAGE_INTERNAL);
        this.adbPort = sharedPreferences.getInt(K_PORT, WifiAdb.DEFAULT_PORT);
        this.f1th = Theme.of(this, this.themeMode);
        applyWindow();
        buildUi();
        goPage(PAGE_INTERNAL);
        InstallReceiver.setListener(new InstallReceiver.Listener() { // from class: com.vehicle.deviceManager.MainActivity.1
            @Override // com.vehicle.deviceManager.InstallReceiver.Listener
            public void onResult(String str, String str2, boolean z, String str3) {
                String str4;
                boolean zEquals = ApkUtil.KIND_UNINSTALL.equals(str);
                MainActivity mainActivity = MainActivity.this;
                StringBuilder sb = new StringBuilder();
                sb.append(z ? "✔ " : "✘ ");
                sb.append(zEquals ? "uninstall" : "install");
                sb.append(z ? "successed: " : "failed: ");
                sb.append(str2);
                if (z) {
                    str4 = "";
                } else {
                    str4 = "  " + str3;
                }
                sb.append(str4);
                mainActivity.toast(sb.toString());
                if (zEquals) {
                    MainActivity.this.appSel.clear();
                    MainActivity.this.refreshApps();
                } else {
                    MainActivity.this.sel.clear();
                    MainActivity.this.refreshSel();
                    MainActivity.this.refresh();
                }
            }
        });
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.page == PAGE_ADB) {
            refreshAdb();
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        super.onDestroy();
		stopTerminalShell();
        InstallReceiver.setListener(null);
    }

    @Override // android.app.Activity, android.content.ComponentCallbacks
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
		if (terminalActive) {
 		   return;
		}


        Theme themeM0of = Theme.of(this, this.themeMode);
        if (themeM0of.dark != this.f1th.dark) {
            this.f1th = themeM0of;
            applyWindow();
            File file = this.cwd;
            int i = this.page;
            buildUi();
            this.page = -1;
            goPage(i);
            if (i == PAGE_ADB || file == null) {
                return;
            }
            openDir(file);
        }
    }

	@Override
public boolean dispatchKeyEvent(KeyEvent event) {
    if (event.getAction() == KeyEvent.ACTION_DOWN
            && event.getRepeatCount() == 0
            && event.isCtrlPressed()
            && event.isAltPressed()) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_F1) {
            enterTerminal();
            return true;
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_F2 && terminalActive) {
            finishTerminal(false);
            return true;
        }
    }
    return super.dispatchKeyEvent(event);
}

@Override
public void onBackPressed() {
    if (terminalActive) {
        return;
    }
    super.onBackPressed();
}




    private void applyWindow() {
        try {
            getWindow().setStatusBarColor(this.f1th.bg);
            getWindow().setNavigationBarColor(this.f1th.bg);
        } catch (Throwable th) {
        }
    }

    private void buildUi() {
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(this.f1th.bg);
        LinearLayout linearLayoutCol = Ui.col(this);
        linearLayoutCol.setBackgroundColor(this.f1th.sidebar);
        linearLayoutRow.addView(linearLayoutCol, Ui.lp(Ui.dp(this, 236.0f), -1));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Ui.pad(linearLayoutRow2, this, 20.0f, 18.0f, 16.0f, 18.0f);
        ImageView imageView = new ImageView(this);
        try {
            imageView.setImageResource(R.mipmap.ic_launcher);
        } catch (Throwable th) {
        }
        linearLayoutRow2.addView(imageView, Ui.lp(Ui.dp(this, 32.0f), Ui.dp(this, 32.0f)));
        linearLayoutRow2.addView(Ui.hspace(this, 12.0f));
        linearLayoutRow2.addView(Ui.tvBold(this, "deviceManager", 17.0f, this.f1th.text));
        linearLayoutCol.addView(linearLayoutRow2, Ui.lp(-1, -2));
        linearLayoutCol.addView(Ui.divider(this, this.f1th.divider));
        this.navBox = Ui.col(this);
        linearLayoutCol.addView(this.navBox, Ui.lp(-1, -2));
        linearLayoutCol.addView(new View(this), Ui.lp(1, 1, 1.0f));
        linearLayoutCol.addView(Ui.divider(this, this.f1th.divider));
        LinearLayout linearLayoutCol2 = Ui.col(this);
        Ui.pad(linearLayoutCol2, this, 16.0f, 12.0f, 16.0f, 16.0f);
        TextView textViewGhostBtn = Ui.ghostBtn(this, this.f1th, "Theme:" + Theme.modeName(this.themeMode), 13.0f);
        textViewGhostBtn.setGravity(17);
        textViewGhostBtn.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.cycleTheme();
            }
        });
        linearLayoutCol2.addView(textViewGhostBtn, Ui.lp(-1, -2));
        TextView textViewM4tv = Ui.tv(this, "Preface", 11.0f, this.f1th.textSub);
        textViewM4tv.setGravity(17);
        Ui.pad(textViewM4tv, this, 0.0f, 8.0f, 0.0f, 0.0f);
        linearLayoutCol2.addView(textViewM4tv, Ui.lp(-1, -2));
        linearLayoutCol.addView(linearLayoutCol2, Ui.lp(-1, -2));
        this.content = new FrameLayout(this);
        linearLayoutRow.addView(this.content, Ui.lp(PAGE_INTERNAL, -1, 1.0f));
        buildFilePage();
        buildAppPage();
        buildAdbPage();
		this.mainRoot = linearLayoutRow;
		setContentView(linearLayoutRow);
        //setContentView(linearLayoutRow);
        buildNav();
        highlightNav();
    }

    private void buildNav() {
        this.navBox.removeAllViews();
        //String[] strArr = {"🚗", "💾", "🧩", "📶"};
        String[] strArr2 = {"Internal Storage", "USB Storage", "App List", "ADB Switch", "Terminal"};
        for (int i = PAGE_INTERNAL; i < NAV_ITEMS; i++) {
            final int page = i;
            LinearLayout linearLayoutRow = Ui.row(this);
            linearLayoutRow.setClickable(true);
            linearLayoutRow.setFocusable(true);
            View view = new View(this);
            view.setBackgroundColor(PAGE_INTERNAL);
            linearLayoutRow.addView(view, Ui.lp(Ui.dp(this, 3.0f), -1));
            this.navBar[i] = view;
            TextView textViewM4tv2 = Ui.tv(this, strArr2[i], 15.0f, this.f1th.textSub);
            Ui.pad(textViewM4tv2, this, 17.0f, 0.0f, 10.0f, 0.0f);
            //linearLayoutRow.addView(textViewM4tv, Ui.lp(-2, -1));
            //TextView textViewM4tv2 = Ui.tv(this, strArr2[i], 15.0f, this.f1th.textSub);
            linearLayoutRow.addView(textViewM4tv2, Ui.lp(PAGE_INTERNAL, -1, 1.0f));
            this.navText[i] = textViewM4tv2;
            linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.3
                @Override // android.view.View.OnClickListener
                public void onClick(View view2) {
                    if (page == PAGE_TERMINAL) {
					    MainActivity.this.enterTerminal();
					} else {
					    MainActivity.this.goPage(page);
					}
				}
            });
            this.navBox.addView(linearLayoutRow, Ui.lp(-1, Ui.dp(this, 52.0f)));
        }
    }

    private void highlightNav() {
        if (this.navText[PAGE_INTERNAL] == null) {
            return;
        }
        int i = PAGE_INTERNAL;
        while (i < NAV_ITEMS) {
            boolean z = i == this.page;
            this.navText[i].setTextColor(z ? this.f1th.accent : this.f1th.textSub);
            this.navText[i].setTypeface(z ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            this.navBar[i].setBackgroundColor(z ? this.f1th.accent : PAGE_INTERNAL);
            ((View) this.navText[i].getParent()).setBackgroundColor(z ? this.f1th.accentSoft : PAGE_INTERNAL);
            i++;
        }
    }

	private void enterTerminal() {
    if (terminalActive) {
        return;
    }

    terminalReturnPage = page;
    terminalActive = true;
    page = PAGE_TERMINAL;
    savedSystemUiVisibility = getWindow().getDecorView().getSystemUiVisibility();

    terminalRoot = new LinearLayout(this);
    terminalRoot.setOrientation(LinearLayout.VERTICAL);
    terminalRoot.setBackgroundColor(Color.BLACK);

    ScrollView scrollView = new ScrollView(this);
    terminalOutput = new TextView(this);
    terminalOutput.setTextColor(Color.GREEN);
    terminalOutput.setTextSize(14.0f);
    terminalOutput.setTypeface(Typeface.MONOSPACE);
    terminalOutput.setText("Android Toybox shell\n");
    Ui.pad(terminalOutput, this, 12.0f, 12.0f, 12.0f, 12.0f);
    scrollView.addView(terminalOutput);

    terminalInput = new EditText(this);
    terminalInput.setSingleLine(true);
    terminalInput.setTextColor(Color.WHITE);
    terminalInput.setHintTextColor(Color.GRAY);
    terminalInput.setHint("Enter shell command");
    terminalInput.setTextSize(14.0f);
    terminalInput.setTypeface(Typeface.MONOSPACE);
    terminalInput.setImeOptions(EditorInfo.IME_ACTION_SEND);

    terminalRoot.addView(
            scrollView,
            new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f));
    terminalRoot.addView(
            terminalInput,
            new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

    terminalInput.setOnEditorActionListener((view, actionId, event) -> {
        boolean enterPressed = event != null
                && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                && event.getAction() == KeyEvent.ACTION_DOWN;
        if (actionId == EditorInfo.IME_ACTION_SEND || enterPressed) {
            sendTerminalCommand();
            return true;
        }
        return false;
    });

    setContentView(terminalRoot);

    int flags = View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
    getWindow().getDecorView().setSystemUiVisibility(flags);

    try {
        terminalProcess = new ProcessBuilder("/system/bin/sh")
                .redirectErrorStream(true)
                .start();
        terminalWriter = new BufferedWriter(
                new OutputStreamWriter(terminalProcess.getOutputStream(), "UTF-8"));

        final BufferedReader reader = new BufferedReader(
                new InputStreamReader(terminalProcess.getInputStream(), "UTF-8"));

        new Thread(() -> {
            char[] buffer = new char[2048];
            try {
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    final String text = new String(buffer, 0, count);
                    f0h.post(() -> {
                        if (terminalActive && terminalOutput != null) {
                        	appendTerminalOutput(text);                            
			}
                    });
                }
            } catch (IOException e) {
                if (terminalActive) {
                    f0h.post(() -> appendTerminalOutput(
                            "\nTerminal read error: " + e.getMessage() + "\n"));
                }
            }

            f0h.post(() -> finishTerminal(true));
        }).start();

        terminalInput.requestFocus();
    } catch (IOException e) {
        appendTerminalOutput("Unable to start /system/bin/sh: "
                + e.getMessage() + "\n");
        finishTerminal(false);
    }
}

private void sendTerminalCommand() {
    if (!terminalActive || terminalWriter == null || terminalInput == null) {
        return;
    }

    String command = terminalInput.getText().toString();
    terminalInput.setText("");
    appendTerminalOutput("$ " + command + "\n");

    try {
        terminalWriter.write(command);
        terminalWriter.newLine();
        terminalWriter.flush();
    } catch (IOException e) {
        appendTerminalOutput("Command write failed: " + e.getMessage() + "\n");
    }
}

private void appendTerminalOutput(String text) {
    if (terminalOutput == null) {
        return;
    }
    terminalOutput.append(text);
    if (terminalOutput.getParent() instanceof ScrollView) {        
		ScrollView scrollView = (ScrollView) terminalOutput.getParent();
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }
}

private void finishTerminal(boolean shellExited) {
    if (!terminalActive) {
        return;
    }

    terminalActive = false;
    stopTerminalShell();

    if (mainRoot != null) {
        setContentView(mainRoot);
        getWindow().getDecorView()
                .setSystemUiVisibility(savedSystemUiVisibility);
        goPage(terminalReturnPage);
    }

    if (shellExited) {
        toast("Terminal exited.");
    }
}

private void stopTerminalShell() {
    if (terminalWriter != null) {
        try {
            terminalWriter.close();
        } catch (IOException ignored) {
        }
        terminalWriter = null;
    }

    if (terminalProcess != null) {
        terminalProcess.destroy();
        terminalProcess = null;
    }
}



    private void buildFilePage() {
        this.filePage = Ui.col(this);
        this.filePage.setBackgroundColor(this.f1th.bg);
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(this.f1th.surface);
        Ui.pad(linearLayoutRow, this, 16.0f, 12.0f, 16.0f, 12.0f);
        LinearLayout linearLayoutCol = Ui.col(this);
        this.volLabel = Ui.tvBold(this, "", 15.0f, this.f1th.text);
        this.pathLabel = Ui.tv(this, "/", 12.0f, this.f1th.textSub);
        this.pathLabel.setSingleLine(true);
        this.pathLabel.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        linearLayoutCol.addView(this.volLabel, Ui.lp(-1, -2));
        linearLayoutCol.addView(this.pathLabel, Ui.lp(-1, -2));
        linearLayoutRow.addView(linearLayoutCol, Ui.lp(PAGE_INTERNAL, -2, 1.0f));
        TextView textViewGhostBtn = Ui.ghostBtn(this, this.f1th, "↑ ..", 13.0f);
        textViewGhostBtn.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.goUp();
            }
        });
        linearLayoutRow.addView(textViewGhostBtn);
        linearLayoutRow.addView(Ui.hspace(this, 8.0f));
        TextView textViewGhostBtn2 = Ui.ghostBtn(this, this.f1th, "New Folder", 13.0f);
        textViewGhostBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.newFolder();
            }
        });
        linearLayoutRow.addView(textViewGhostBtn2);
        linearLayoutRow.addView(Ui.hspace(this, 8.0f));
        TextView textViewGhostBtn3 = Ui.ghostBtn(this, this.f1th, "Refresh", 13.0f);
        textViewGhostBtn3.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.refresh();
            }
        });
        linearLayoutRow.addView(textViewGhostBtn3);
        this.filePage.addView(linearLayoutRow, Ui.lp(-1, -2));
        this.filePage.addView(Ui.divider(this, this.f1th.divider));
        FrameLayout frameLayout = new FrameLayout(this);
        this.list = new ListView(this);
        this.list.setDivider(null);
        this.list.setDividerHeight(PAGE_INTERNAL);
        this.list.setBackgroundColor(this.f1th.surface);
        this.list.setCacheColorHint(PAGE_INTERNAL);
        this.adapter = new FileAdapter();
        this.list.setAdapter((ListAdapter) this.adapter);
        this.list.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.vehicle.deviceManager.MainActivity.7
            @Override // android.widget.AdapterView.OnItemClickListener
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
                File item = MainActivity.this.adapter.getItem(i);
                if (item.isDirectory()) {
                    MainActivity.this.openDir(item);
                } else if (Fs.isApk(item)) {
                    MainActivity.this.toggleSel(item);
                } else {
                    MainActivity.this.toast("it's not a apk file, hold to show options.");
                }
            }
        });
        this.list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.vehicle.deviceManager.MainActivity.8
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i, long j) {
                MainActivity.this.rowMenu(MainActivity.this.adapter.getItem(i));
                return true;
            }
        });
        frameLayout.addView(this.list, new FrameLayout.LayoutParams(-1, -1));
        this.emptyView = buildEmpty();
        this.emptyView.setVisibility(8);
        frameLayout.addView(this.emptyView, new FrameLayout.LayoutParams(-1, -1));
        this.filePage.addView(frameLayout, Ui.lp(-1, PAGE_INTERNAL, 1.0f));
        this.filePage.addView(Ui.divider(this, this.f1th.divider));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        linearLayoutRow2.setBackgroundColor(this.f1th.surface);
        Ui.pad(linearLayoutRow2, this, 16.0f, 10.0f, 16.0f, 10.0f);
        this.selLabel = Ui.tvBold(this, "Selected 0 items", 13.0f, this.f1th.text);
        linearLayoutRow2.addView(this.selLabel);
        linearLayoutRow2.addView(new View(this), Ui.lp(1, 1, 1.0f));
        this.btnInstall = Ui.primaryBtn(this, this.f1th, "Install Selected", 14.0f);
        this.btnInstall.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.9
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.installSelected();
            }
        });
        linearLayoutRow2.addView(this.btnInstall);
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        this.btnDelete = Ui.ghostBtn(this, this.f1th, "Delete", 14.0f);
        this.btnDelete.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.10
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.deleteSelected();
            }
        });
        linearLayoutRow2.addView(this.btnDelete);
        this.btnCopy = Ui.ghostBtn(this, this.f1th, "Copy to …", 14.0f);
        this.btnCopy.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.11
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.copyMoveSelected(false);
            }
        });
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        linearLayoutRow2.addView(this.btnCopy);
        this.btnMove = Ui.ghostBtn(this, this.f1th, "Move to …", 14.0f);
        this.btnMove.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.12
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.copyMoveSelected(true);
            }
        });
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        linearLayoutRow2.addView(this.btnMove);
        this.btnClipCopy = Ui.ghostBtn(this, this.f1th, "Copy", 14.0f);
        this.btnClipCopy.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.13
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.clipSet(false);
            }
        });
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        linearLayoutRow2.addView(this.btnClipCopy);
        this.btnClipCut = Ui.ghostBtn(this, this.f1th, "Cut", 14.0f);
        this.btnClipCut.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.14
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.clipSet(true);
            }
        });
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        linearLayoutRow2.addView(this.btnClipCut);
        this.btnPaste = Ui.primaryBtn(this, this.f1th, "Paste", 14.0f);
        this.btnPaste.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.15
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.paste();
            }
        });
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        linearLayoutRow2.addView(this.btnPaste);
        this.btnInstall.setEnabled(false);
        this.btnDelete.setEnabled(false);
        this.btnCopy.setEnabled(false);
        this.btnMove.setEnabled(false);
        this.btnClipCopy.setEnabled(false);
        this.btnClipCut.setEnabled(false);
        this.btnPaste.setEnabled(false);
        this.filePage.addView(linearLayoutRow2, Ui.lp(-1, -2));
        this.content.addView(this.filePage, new FrameLayout.LayoutParams(-1, -1));
    }

    private View buildEmpty() {
        LinearLayout linearLayoutCol = Ui.col(this);
        linearLayoutCol.setGravity(17);
        linearLayoutCol.setBackgroundColor(this.f1th.surface);
        TextView textViewM4tv = Ui.tv(this, "Nothing Here. 啥也木有", 16.0f, this.f1th.textSub);
        textViewM4tv.setGravity(17);
        linearLayoutCol.addView(textViewM4tv);
        TextView textViewM4tv2 = Ui.tv(this, "back 'usb storage' to refresh, after plugin a usb decice.", 13.0f, this.f1th.textSub);
        textViewM4tv2.setGravity(17);
        Ui.pad(textViewM4tv2, this, 0.0f, 8.0f, 0.0f, 0.0f);
        linearLayoutCol.addView(textViewM4tv2);
        return linearLayoutCol;
    }

    private void buildAppPage() {
        this.appPage = Ui.col(this);
        this.appPage.setBackgroundColor(this.f1th.bg);
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(this.f1th.surface);
        Ui.pad(linearLayoutRow, this, 16.0f, 12.0f, 16.0f, 12.0f);
        LinearLayout linearLayoutCol = Ui.col(this);
        linearLayoutCol.addView(Ui.tvBold(this, "Installed", 15.0f, this.f1th.text));
        this.appCountLabel = Ui.tv(this, "", 12.0f, this.f1th.textSub);
        linearLayoutCol.addView(this.appCountLabel);
        linearLayoutRow.addView(linearLayoutCol, Ui.lp(Ui.dp(this, 170.0f), -2));
        this.appSearch = new EditText(this);
        this.appSearch.setHint("Search by Name or Package Name");
        this.appSearch.setSingleLine(true);
        this.appSearch.setTextSize(14.0f);
        this.appSearch.setTextColor(this.f1th.text);
        this.appSearch.setHintTextColor(this.f1th.textSub);
        this.appSearch.setBackground(Ui.round(this.f1th.surfaceAlt, 10.0f, this));
        Ui.pad(this.appSearch, this, 12.0f, 8.0f, 12.0f, 8.0f);
        this.appSearch.addTextChangedListener(new TextWatcher() { // from class: com.vehicle.deviceManager.MainActivity.16
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                MainActivity.this.appQuery = editable == null ? "" : editable.toString();
                MainActivity.this.applyAppFilter();
            }
        });
        linearLayoutRow.addView(this.appSearch, Ui.lp(PAGE_INTERNAL, -2, 1.0f));
        linearLayoutRow.addView(Ui.hspace(this, 12.0f));
        this.showSystemCb = new CheckBox(this);
        this.showSystemCb.setText("System Apps");
        this.showSystemCb.setTextSize(13.0f);
        this.showSystemCb.setTextColor(this.f1th.textSub);
        this.showSystemCb.setChecked(this.showSystem);
        this.showSystemCb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.vehicle.deviceManager.MainActivity.17
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.showSystem = z;
                MainActivity.this.refreshApps();
            }
        });
        linearLayoutRow.addView(this.showSystemCb);
        this.appPage.addView(linearLayoutRow, Ui.lp(-1, -2));
        this.appPage.addView(Ui.divider(this, this.f1th.divider));
        this.appLv = new ListView(this);
        this.appLv.setDivider(null);
        this.appLv.setDividerHeight(PAGE_INTERNAL);
        this.appLv.setBackgroundColor(this.f1th.surface);
        this.appLv.setCacheColorHint(PAGE_INTERNAL);
        this.appAdapter = new AppAdapter();
        this.appLv.setAdapter((ListAdapter) this.appAdapter);
        this.appLv.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.vehicle.deviceManager.MainActivity.18
            @Override // android.widget.AdapterView.OnItemClickListener
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
                AppList.App item = MainActivity.this.appAdapter.getItem(i);
                if (AppList.SELF.equals(item.pkg)) {
                    MainActivity.this.toast("You can not remove current app.");
                } else {
                    MainActivity.this.toggleAppSel(item.pkg);
                }
            }
        });
        this.appLv.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.vehicle.deviceManager.MainActivity.19
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i, long j) {
                MainActivity.this.appMenu(MainActivity.this.appAdapter.getItem(i));
                return true;
            }
        });
        this.appPage.addView(this.appLv, Ui.lp(-1, PAGE_INTERNAL, 1.0f));
        this.appPage.addView(Ui.divider(this, this.f1th.divider));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        linearLayoutRow2.setBackgroundColor(this.f1th.surface);
        Ui.pad(linearLayoutRow2, this, 16.0f, 10.0f, 16.0f, 10.0f);
        this.appSelLabel = Ui.tvBold(this, "Selected 0 items", 13.0f, this.f1th.text);
        linearLayoutRow2.addView(this.appSelLabel);
        linearLayoutRow2.addView(new View(this), Ui.lp(1, 1, 1.0f));
        this.appInfoBtn = Ui.ghostBtn(this, this.f1th, "info", 14.0f);
        this.appInfoBtn.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.20
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.openSelAppInfo();
            }
        });
        linearLayoutRow2.addView(this.appInfoBtn);
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        this.appUninstallBtn = Ui.primaryBtn(this, this.f1th, "Uninstall Selected", 14.0f);
        this.appUninstallBtn.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.21
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.uninstallSelected();
            }
        });
        linearLayoutRow2.addView(this.appUninstallBtn);
        linearLayoutRow2.addView(Ui.hspace(this, 8.0f));
        TextView textViewGhostBtn = Ui.ghostBtn(this, this.f1th, "Refresh", 14.0f);
        textViewGhostBtn.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.22
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.refreshApps();
            }
        });
        linearLayoutRow2.addView(textViewGhostBtn);
        this.appPage.addView(linearLayoutRow2, Ui.lp(-1, -2));
        this.content.addView(this.appPage, new FrameLayout.LayoutParams(-1, -1));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshApps() {
        if (this.appPage == null) {
            return;
        }
        this.appCountLabel.setText("Reading…");
        new Thread(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.23
            @Override // java.lang.Runnable
            public void run() {
                final List<AppList.App> listLoad = AppList.load(MainActivity.this, MainActivity.this.showSystem);
                MainActivity.this.f0h.post(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.23.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (MainActivity.this.isFinishing()) {
                            return;
                        }
                        MainActivity.this.allApps = listLoad;
                        LinkedHashSet linkedHashSet = new LinkedHashSet();
                        for (AppList.App app : listLoad) {
                            if (MainActivity.this.appSel.contains(app.pkg)) {
                                linkedHashSet.add(app.pkg);
                            }
                        }
                        MainActivity.this.appSel.clear();
                        MainActivity.this.appSel.addAll(linkedHashSet);
                        MainActivity.this.applyAppFilter();
                    }
                });
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyAppFilter() {
        String str;
        List<AppList.App> listFilter = AppList.filter(this.allApps, this.appQuery);
        this.appAdapter.setData(listFilter);
        Iterator<AppList.App> it = this.allApps.iterator();
        int i = PAGE_INTERNAL;
        while (it.hasNext()) {
            if (!it.next().system) {
                i++;
            }
        }
        TextView textView = this.appCountLabel;
        StringBuilder sb = new StringBuilder();
        sb.append("Third Part ");
        sb.append(i);
        sb.append(" item / total ");
        sb.append(this.allApps.size());
        sb.append(" item");
        if (this.appQuery.length() > 0) {
            str = "，match " + listFilter.size();
        } else {
            str = "";
        }
        sb.append(str);
        textView.setText(sb.toString());
        refreshAppSel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshAppSel() {
        int size = this.appSel.size();
        this.appSelLabel.setText("Selected " + size + " item");
        boolean z = size > 0;
        this.appUninstallBtn.setEnabled(z);
        this.appUninstallBtn.setAlpha(z ? 1.0f : 0.45f);
        this.appInfoBtn.setEnabled(size == 1);
        this.appInfoBtn.setAlpha(size == 1 ? 1.0f : 0.45f);
        this.appAdapter.notifyDataSetChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleAppSel(String str) {
        if (this.appSel.contains(str)) {
            this.appSel.remove(str);
        } else {
            this.appSel.add(str);
        }
        refreshAppSel();
    }

    private AppList.App findApp(String str) {
        for (AppList.App app : this.allApps) {
            if (app.pkg.equals(str)) {
                return app;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openSelAppInfo() {
        final String next;
        AppList.App appFindApp;
        String str;
        if (this.appSel.size() == 1 && (appFindApp = findApp((next = this.appSel.iterator().next()))) != null) {
            StringBuilder sb = new StringBuilder();
            sb.append("Name    ");
            sb.append(appFindApp.label);
            sb.append('\n');
            sb.append("Package    ");
            sb.append(appFindApp.pkg);
            sb.append('\n');
            sb.append("Version    ");
            sb.append(appFindApp.version);
            sb.append("  (");
            sb.append(appFindApp.versionCode);
            sb.append(")\n");
            sb.append("Size    ");
            sb.append(Fs.size(appFindApp.size));
            sb.append('\n');
            sb.append("Type    ");
            if (appFindApp.system) {
                str = appFindApp.updatedSystem ? "SystemApps(updated, remove update)" : "SystemApps(can't remove)";
            } else {
                str = "Third Part";
            }
            sb.append(str);
            sb.append('\n');
            sb.append("Status    ");
            sb.append(appFindApp.enabled ? "enable" : "disable");
            sb.append('\n');
            sb.append("path    ");
            sb.append(appFindApp.sourceDir);
            new AlertDialog.Builder(this).setTitle("info").setMessage(sb.toString()).setPositiveButton("SystemAppInfo", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.24
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i) {
                    ApkUtil.openAppInfo(MainActivity.this, next);
                }
            }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void appMenu(final AppList.App app) {
        ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        arrayList.add(this.appSel.contains(app.pkg) ? "Cancel" : "Picked");
        arrayList2.add(Integer.valueOf(PAGE_INTERNAL));
        arrayList.add("info");
        arrayList2.add(1);
        if (!AppList.SELF.equals(app.pkg)) {
            arrayList.add("uninstall");
            arrayList2.add(2);
        }
        arrayList.add("open with systemSettingsApp");
        arrayList2.add(Integer.valueOf(PAGE_ADB));
        new AlertDialog.Builder(this).setTitle(app.label).setItems((CharSequence[]) arrayList.toArray(new String[PAGE_INTERNAL]), new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.25
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                switch (((Integer) arrayList2.get(i)).intValue()) {
                    case MainActivity.PAGE_INTERNAL /* 0 */:
                        MainActivity.this.toggleAppSel(app.pkg);
                        break;
                    case 1:
                        MainActivity.this.appSel.clear();
                        MainActivity.this.appSel.add(app.pkg);
                        MainActivity.this.refreshAppSel();
                        MainActivity.this.openSelAppInfo();
                        break;
                    case 2:
                        MainActivity.this.confirmUninstall(app);
                        break;
                    case MainActivity.PAGE_ADB /* 3 */:
                        ApkUtil.openAppInfo(MainActivity.this, app.pkg);
                        break;
                }
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void uninstallSelected() {
        if (this.appSel.isEmpty()) {
            return;
        }
        final ArrayList<AppList.App> arrayList = new ArrayList();
        Iterator<String> it = this.appSel.iterator();
        while (it.hasNext()) {
            AppList.App appFindApp = findApp(it.next());
            if (appFindApp != null) {
                arrayList.add(appFindApp);
            }
        }
        if (arrayList.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        int i = PAGE_INTERNAL;
        for (AppList.App app : arrayList) {
            sb.append("· ");
            sb.append(app.label);
            sb.append("\n   ");
            sb.append(app.pkg);
            sb.append('\n');
            if (AppList.isProtected(app)) {
                i++;
            }
        }
        if (i > 0) {
            sb.append('\n');
            sb.append("⚠ Warnning: In these apps ");
            sb.append(i);
            sb.append(" items is systemApp");
        }
        new AlertDialog.Builder(this).setTitle("uninstall " + arrayList.size() + " items app?").setMessage(sb.toString()).setPositiveButton("uninstall", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.26
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.doUninstall(arrayList);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void confirmUninstall(final AppList.App app) {
        String str = AppList.isProtected(app) ? "\n\n⚠ System " : "";
        new AlertDialog.Builder(this).setTitle("uninstall " + app.label + " ?").setMessage(app.pkg + "\nversion " + app.version + str).setPositiveButton("uninstall", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.27
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                ArrayList arrayList = new ArrayList();
                arrayList.add(app);
                MainActivity.this.doUninstall(arrayList);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doUninstall(List<AppList.App> list) {
        Iterator<AppList.App> it = list.iterator();
        int i = PAGE_INTERNAL;
        while (it.hasNext()) {
            if (ApkUtil.uninstall(this, it.next().pkg)) {
                i++;
            }
        }
        toast("added. total " + i + " missions…");
    }

    private void buildAdbPage() {
        this.adbPage = Ui.col(this);
        this.adbPage.setBackgroundColor(this.f1th.bg);
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(this.f1th.surface);
        Ui.pad(linearLayoutRow, this, 20.0f, 14.0f, 20.0f, 14.0f);
        linearLayoutRow.addView(Ui.tvBold(this, "WLAN ADB DEBUG", 16.0f, this.f1th.text));
        this.adbPage.addView(linearLayoutRow, Ui.lp(-1, -2));
        this.adbPage.addView(Ui.divider(this, this.f1th.divider));
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayoutCol = Ui.col(this);
        Ui.pad(linearLayoutCol, this, 20.0f, 18.0f, 20.0f, 18.0f);
        LinearLayout linearLayoutCol2 = Ui.col(this);
        linearLayoutCol2.setBackground(Ui.round(strokeFill(), this.f1th.stroke, 1.0f, 14.0f, this));
        Ui.pad(linearLayoutCol2, this, 18.0f, 16.0f, 18.0f, 16.0f);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        LinearLayout linearLayoutCol3 = Ui.col(this);
        linearLayoutCol3.addView(Ui.tvBold(this, "ADB over WiFi", 15.0f, this.f1th.text));
        this.adbState = Ui.tv(this, "", 12.0f, this.f1th.textSub);
        Ui.pad(this.adbState, this, 0.0f, 4.0f, 0.0f, 0.0f);
        linearLayoutCol3.addView(this.adbState);
        linearLayoutRow2.addView(linearLayoutCol3, Ui.lp(PAGE_INTERNAL, -2, 1.0f));
        this.adbSwitch = new Switch(this);
        this.adbSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.vehicle.deviceManager.MainActivity.28
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                if (MainActivity.this.suppressSwitchCb) {
                    return;
                }
                MainActivity.this.applyAdb(z);
            }
        });
        linearLayoutRow2.addView(this.adbSwitch);
        linearLayoutCol2.addView(linearLayoutRow2);
        linearLayoutCol.addView(linearLayoutCol2, Ui.lp(-1, -2));
        LinearLayout linearLayoutCol4 = Ui.col(this);
        linearLayoutCol4.setBackground(Ui.round(strokeFill(), this.f1th.stroke, 1.0f, 14.0f, this));
        Ui.pad(linearLayoutCol4, this, 18.0f, 16.0f, 18.0f, 16.0f);
        LinearLayout linearLayoutRow3 = Ui.row(this);
        linearLayoutRow3.addView(Ui.tv(this, "IP Addr", 14.0f, this.f1th.textSub), Ui.lp(Ui.dp(this, 90.0f), -2));
        this.adbIp = Ui.tvBold(this, "—", 15.0f, this.f1th.text);
        linearLayoutRow3.addView(this.adbIp, Ui.lp(PAGE_INTERNAL, -2, 1.0f));
        TextView textViewGhostBtn = Ui.ghostBtn(this, this.f1th, "Copy", 13.0f);
        textViewGhostBtn.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.29
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.copyText(MainActivity.this.adbIp.getText().toString());
            }
        });
        linearLayoutRow3.addView(textViewGhostBtn);
        linearLayoutCol4.addView(linearLayoutRow3);
        Ui.pad(linearLayoutRow3, this, 0.0f, 0.0f, 0.0f, 10.0f);
        LinearLayout linearLayoutRow4 = Ui.row(this);
        linearLayoutRow4.addView(Ui.tv(this, "PORT", 14.0f, this.f1th.textSub), Ui.lp(Ui.dp(this, 90.0f), -2));
        this.adbPortTv = Ui.tvBold(this, String.valueOf(this.adbPort), 15.0f, this.f1th.text);
        linearLayoutRow4.addView(this.adbPortTv, Ui.lp(PAGE_INTERNAL, -2, 1.0f));
        TextView textViewGhostBtn2 = Ui.ghostBtn(this, this.f1th, "change port", 13.0f);
        textViewGhostBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.30
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                MainActivity.this.editPort();
            }
        });
        linearLayoutRow4.addView(textViewGhostBtn2);
        linearLayoutCol4.addView(linearLayoutRow4);
        Ui.pad(linearLayoutRow4, this, 0.0f, 0.0f, 0.0f, 14.0f);
        linearLayoutCol4.addView(Ui.divider(this, this.f1th.divider));
        LinearLayout linearLayoutRow5 = Ui.row(this);
        Ui.pad(linearLayoutRow5, this, 0.0f, 14.0f, 0.0f, 0.0f);
        linearLayoutRow5.addView(Ui.tv(this, "adb connect <IP>:" + this.adbPort, 13.0f, this.f1th.accent), Ui.lp(PAGE_INTERNAL, -2, 1.0f));
        TextView textViewGhostBtn3 = Ui.ghostBtn(this, this.f1th, "copy commands", 13.0f);
        textViewGhostBtn3.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.31
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                String string = MainActivity.this.adbIp.getText().toString();
                if (string == null || string.length() == 0 || "—".equals(string)) {
                    string = "<IP>";
                }
                MainActivity.this.copyText("adb connect " + string + ":" + MainActivity.this.adbPort);
            }
        });
        linearLayoutRow5.addView(textViewGhostBtn3);
        linearLayoutCol4.addView(linearLayoutRow5);
        linearLayoutCol.addView(linearLayoutCol4, Ui.lp(-1, -2));
        this.adbDetail = Ui.tv(this, "", 12.0f, this.f1th.textSub);
        this.adbDetail.setLineSpacing(Ui.dp(this, 3.0f), 1.0f);
        Ui.pad(this.adbDetail, this, 4.0f, 16.0f, 4.0f, 0.0f);
        linearLayoutCol.addView(this.adbDetail, Ui.lp(-1, -2));
        scrollView.addView(linearLayoutCol, Ui.lp(-1, -2));
        this.adbPage.addView(scrollView, Ui.lp(-1, PAGE_INTERNAL, 1.0f));
        this.content.addView(this.adbPage, new FrameLayout.LayoutParams(-1, -1));
    }

    private int strokeFill() {
        return this.f1th.surface;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void goPage(int i) {
        this.page = i;
        this.filePage.setVisibility((i == PAGE_ADB || i == 2) ? 8 : PAGE_INTERNAL);
        this.adbPage.setVisibility(i == PAGE_ADB ? PAGE_INTERNAL : 8);
        this.appPage.setVisibility(i == 2 ? PAGE_INTERNAL : 8);
        highlightNav();
        if (i == PAGE_ADB) {
            refreshAdb();
            return;
        }
        if (i == 2) {
            refreshApps();
        } else {
            if (i == 0) {
                this.cwd = new File(Fs.internalRoot());
                this.curVol = null;
                openDir(this.cwd);
                return;
            }
            pickVolumes();
        }
    }

    private void pickVolumes() {
        final List<Fs.Vol> listRemovableVolumes = Fs.removableVolumes(this);
        boolean zIsEmpty = listRemovableVolumes.isEmpty();
        if (zIsEmpty) {
            this.cwd = null;
            this.volLabel.setText("USB Storage");
            this.pathLabel.setText("No USB Plugined");
            this.adapter.setData(new File[PAGE_INTERNAL]);
            this.emptyView.setVisibility(PAGE_INTERNAL);
            return;
        }
        if (listRemovableVolumes.size() == 1) {
            this.curVol = listRemovableVolumes.get(PAGE_INTERNAL);
            openDir(new File(this.curVol.path));
            return;
        }
        String[] strArr = new String[listRemovableVolumes.size()];
        for (int i = PAGE_INTERNAL; i < listRemovableVolumes.size(); i++) {
            strArr[i] = listRemovableVolumes.get(i).label + "\n" + listRemovableVolumes.get(i).path;
        }
        new AlertDialog.Builder(this).setTitle("Select Storage Page").setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.32
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.curVol = (Fs.Vol) listRemovableVolumes.get(i2);
                MainActivity.this.openDir(new File(MainActivity.this.curVol.path));
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openDir(File file) {
        if (file == null) {
            return;
        }
        if (!file.exists() || !file.isDirectory()) {
            toast("Open Failed: " + file.getAbsolutePath());
            return;
        }
        if (!file.canRead()) {
            toast("No Read Permission: " + file.getAbsolutePath());
            return;
        }
        this.cwd = file;
        this.sel.clear();
        this.pathLabel.setText(file.getAbsolutePath());
        if (this.curVol != null) {
            TextView textView = this.volLabel;
            StringBuilder sb = new StringBuilder();
            sb.append(this.curVol.label);
            sb.append(this.curVol.writable ? "" : "  (Only Read");
            textView.setText(sb.toString());
        } else {
            this.volLabel.setText("Internal Storage");
        }
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void goUp() {
        File parentFile;
        if (this.cwd == null || (parentFile = this.cwd.getParentFile()) == null) {
            return;
        }
        if (this.curVol == null || !this.cwd.getAbsolutePath().equals(this.curVol.path)) {
            if (this.curVol == null && this.cwd.getAbsolutePath().equals(Fs.internalRoot())) {
                return;
            }
            openDir(parentFile);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refresh() {
        if (this.cwd == null) {
            return;
        }
        File[] list = Fs.list(this.cwd);
        ArrayList arrayList = new ArrayList();
        int length = list.length;
        for (int i = PAGE_INTERNAL; i < length; i++) {
            File file = list[i];
            if (Fs.isApk(file)) {
                arrayList.add(file);
            }
        }
        this.adapter.setData(list);
        this.emptyView.setVisibility(list.length == 0 ? PAGE_INTERNAL : 8);
        if (list.length == 0) {
            ((TextView) ((LinearLayout) this.emptyView).getChildAt(PAGE_INTERNAL)).setText(this.cwd.canRead() ? "Empty Foler" : "No Read Permission");
        }
        refreshSel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshSel() {
        String string;
        String str;
        int size = this.sel.size();
        Iterator<File> it = this.sel.iterator();
        boolean z = false;
        int i = PAGE_INTERNAL;
        while (it.hasNext()) {
            if (Fs.isApk(it.next())) {
                i++;
            }
        }
        if (this.clip.isEmpty()) {
            string = "";
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("   |   Clipboard ");
            sb.append(this.clip.size());
            sb.append(" items");
            sb.append(this.clipCut ? "(cut)" : "(copy)");
            string = sb.toString();
        }
        TextView textView = this.selLabel;
        StringBuilder sb2 = new StringBuilder();
        sb2.append("SELECTED ");
        sb2.append(size);
        sb2.append(" items");
        if (i > 0) {
            str = "，APK " + i + " items";
        } else {
            str = "";
        }
        sb2.append(str);
        sb2.append(string);
        textView.setText(sb2.toString());
        boolean z2 = size > 0;
        this.btnInstall.setEnabled(i > 0);
        this.btnDelete.setEnabled(z2);
        this.btnCopy.setEnabled(z2);
        this.btnMove.setEnabled(z2);
        if (this.btnClipCopy != null) {
            this.btnClipCopy.setEnabled(z2);
            this.btnClipCut.setEnabled(z2);
            TextView textView2 = this.btnPaste;
            if (!this.clip.isEmpty() && this.cwd != null) {
                z = true;
            }
            textView2.setEnabled(z);
        }
        this.btnInstall.setAlpha(this.btnInstall.isEnabled() ? 1.0f : 0.45f);
        this.btnDelete.setAlpha(this.btnDelete.isEnabled() ? 1.0f : 0.45f);
        this.btnCopy.setAlpha(this.btnCopy.isEnabled() ? 1.0f : 0.45f);
        this.btnMove.setAlpha(this.btnMove.isEnabled() ? 1.0f : 0.45f);
        if (this.btnClipCopy != null) {
            this.btnClipCopy.setAlpha(this.btnClipCopy.isEnabled() ? 1.0f : 0.45f);
            this.btnClipCut.setAlpha(this.btnClipCut.isEnabled() ? 1.0f : 0.45f);
            this.btnPaste.setAlpha(this.btnPaste.isEnabled() ? 1.0f : 0.45f);
        }
        this.adapter.notifyDataSetChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clipSet(boolean z) {
        if (this.sel.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("select target file to operate");
            sb.append(z ? "cut" : "copy");
            //sb.append("file");
            toast(sb.toString());
            return;
        }
        this.clip.clear();
        this.clip.addAll(this.sel);
        this.clipCut = z;
        this.sel.clear();
        StringBuilder sb2 = new StringBuilder();
        sb2.append(z ? "Cut " : "Copied ");
        sb2.append(this.clip.size());
        sb2.append(" items | Choose the target directory, Click【Paste】button");
        toast(sb2.toString());
        refreshSel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void paste() {
        if (this.clip.isEmpty() || this.cwd == null) {
            return;
        }
        final File targetDir = this.cwd;
		final boolean move = this.clipCut;
        final ArrayList<File> files = new ArrayList<>(this.clip);
        if (!targetDir.canWrite()) {
            toast("Can't Write Here.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Working:");
        sb.append(move ? "Move" : "Copy");
        sb.append(" ");
        sb.append(files.size());
        sb.append(" items…");
        toast(sb.toString());
        new Thread(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.33
            @Override // java.lang.Runnable
            public void run() {
                final int[] counts = {0, 0, 0};
                for (File source : files) {
					File target = new File(targetDir, source.getName());
					if (Fs.isSameOrInside(source, target)) {
						counts[2]++;
						continue;
					}

					boolean success = move
							? Fs.moveRec(source, targetDir)
							: Fs.copyRec(source, targetDir);
					counts[success ? 0 : 1]++;
				}
				f0h.post(new Runnable() {
					@Override
					public void run() {
						if (move) {
							clip.clear();
						}

						StringBuilder result = new StringBuilder();
								result.append(move ? "MOVED ": "Copied ")
								.append(counts[0])
								.append(" items");
						if (counts[1] >0) {
							result.append("，Failed ").append(counts[1]);
						}
						if (counts[2] > 0) {
							result.append("，Skipped").append(counts[2])
									.append(" items(maybe targets same as the source, or targets in the source)");
						}

						toast(result.toString());
						refresh();
					}
				});
			}
		}).start();
	}




    /* JADX INFO: Access modifiers changed from: private */
    public void toggleSel(File file) {
        if (this.sel.contains(file)) {
            this.sel.remove(file);
        } else {
            this.sel.add(file);
        }
        refreshSel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void installSelected() {
        final ArrayList<File> arrayList = new ArrayList();
        for (File file : this.sel) {
            if (Fs.isApk(file)) {
                arrayList.add(file);
            }
        }
        if (arrayList.isEmpty()) {
            toast("No APK Picked.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (File file2 : arrayList) {
            ApkUtil.Meta meta = meta(file2);
            sb.append("· ");
            sb.append(meta.valid ? meta.label : file2.getName());
            if (meta.valid) {
                sb.append("\n   ");
                sb.append(meta.pkg);
                sb.append("  ");
                sb.append(meta.version);
                if (meta.installed) {
                    sb.append("   [Installed ");
                    sb.append(meta.installedVersion);
                    sb.append("]");
                }
            }
            sb.append('\n');
        }
        new AlertDialog.Builder(this).setTitle("Install " + arrayList.size() + " Apps?").setMessage(sb.toString()).setPositiveButton("Install", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.34
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.doInstall(arrayList);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doInstall(List<File> list) {
        Iterator<File> it = list.iterator();
        while (it.hasNext()) {
            ApkUtil.install(this, it.next());
        }
        toast("Added " + list.size() + " missions…");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void deleteSelected() {
        final ArrayList arrayList = new ArrayList(this.sel);
        if (arrayList.isEmpty()) {
            return;
        }
        new AlertDialog.Builder(this).setTitle("Remove " + arrayList.size() + " items?").setMessage("Are you sure? you can add . on name to hide").setPositiveButton("Remove", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.35
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                String str;
                Iterator it = arrayList.iterator();
                int i2 = MainActivity.PAGE_INTERNAL;
                int i3 = MainActivity.PAGE_INTERNAL;
                while (it.hasNext()) {
                    if (Fs.deleteRec((File) it.next())) {
                        i2++;
                    } else {
                        i3++;
                    }
                }
                MainActivity.this.sel.clear();
                MainActivity mainActivity = MainActivity.this;
                StringBuilder sb = new StringBuilder();
                sb.append("Deleted ");
                sb.append(i2);
                sb.append(" items");
                if (i3 > 0) {
                    str = "，Failed " + i3 + " items";
                } else {
                    str = "";
                }
                sb.append(str);
                mainActivity.toast(sb.toString());
                MainActivity.this.refresh();
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
	public void copyMoveSelected(boolean z) {
    	ArrayList<File> sel = new ArrayList<>(this.sel);
    	if (sel.isEmpty()) return;
    	showVolumePicker(sel, z);
	}
	private void showVolumePicker(final ArrayList<File> sel, final boolean z) {
    	final List<Fs.Vol> vols = Fs.removableVolumes(this);

	    final ArrayList<String> labels = new ArrayList<>();
    	final ArrayList<File> roots = new ArrayList<>();

	    labels.add("Internal Storage  " + Fs.internalRoot());
    	roots.add(new File(Fs.internalRoot()));

	    for (Fs.Vol vol : vols) {
    	    //if (this.curVol != null && vol.path.equals(this.curVol.path)) continue; // 可选：排除当前卷
        	labels.add(vol.label + (vol.writable ? "" : " (Only-Read)") + "  " + vol.path);
        	roots.add(new File(vol.path));
    	}

    	new AlertDialog.Builder(this)
        	    .setTitle(z ? "Move to…" : "Copy to…")
            	.setItems(labels.toArray(new String[0]), (dialog, which) -> {
                	showDirPicker(roots.get(which), sel, z);
            	})
            	.setNegativeButton("Cancel", null)
            	.show();
		}	

	private void showDirPicker(final File dir, final ArrayList<File> sel, final boolean z) {
 	   showDirPicker(dir, dir, sel, z);   // 初始 rootBoundary = 当前卷根
	}

	private void showDirPicker(final File dir, final File rootBoundary,
                           final ArrayList<File> sel, final boolean z) {
    	File[] children = dir.listFiles(f -> f.isDirectory());
    	final ArrayList<File> dirs = new ArrayList<>();
    	if (children != null) {
        	java.util.Arrays.sort(children, (a, b) ->
            	    a.getName().compareToIgnoreCase(b.getName()));
        	dirs.addAll(java.util.Arrays.asList(children));
    	}

	    final ArrayList<String> labels = new ArrayList<>();
    	final ArrayList<File> targets = new ArrayList<>();

	    labels.add("✔ 选择此目录: " + dir.getAbsolutePath());
    	targets.add(dir);

	    File parent = dir.getParentFile();
    	if (parent != null && parent.canRead()
        	    && dir.getAbsolutePath().startsWith(rootBoundary.getAbsolutePath())
            	&& !dir.getAbsolutePath().equals(rootBoundary.getAbsolutePath())) {
	        labels.add("⬆ ..");
    	    targets.add(parent);
    	}

	    for (File d : dirs) {
    	    labels.add("📁 " + d.getName());
        	targets.add(d);
    	}

	    new AlertDialog.Builder(this)
    	        .setTitle((z ? "Move to…" : "Copy to…") + "\n" + dir.getAbsolutePath())
        	    .setItems(labels.toArray(new String[0]), (dialog, which) -> {
            	    if (which == 0) {
						if(!dir.canWrite()){
							toast("Can't write here");
							return;
						}
                	    doCopyMove(sel, dir, z);
                	} else {
                    	showDirPicker(targets.get(which), rootBoundary, sel, z);
                	}
            	})
            	.setNegativeButton("Cancel", null)
            	.show();
		}


	private void doCopyMove(final ArrayList<File> sources, final File targetDir, final boolean move) {
    	new Thread(new Runnable() {
        	@Override
	        public void run() {
    	        final int[] counts = {0, 0, 0};
        	    for (File source : sources) {

					File target = new File(targetDir, source.getName());
					if (Fs.isSameOrInside(source, target)) {
						counts[2]++;
						continue;
					}

					boolean success = move
							? Fs.moveRec(source, targetDir)
							: Fs.copyRec(source, targetDir);
					counts[success ? 0 : 1]++;
				}
				f0h.post(new Runnable() {
					@Override
					public void run() {
						MainActivity.this.sel.clear();

						StringBuilder result = new StringBuilder()
								.append(move ? "MOVED ": "Copied ")
								.append(counts[0])
								.append(" items");
						if (counts[1] >0) {
							result.append("，Failed ").append(counts[1]);
						}
						if (counts[2] > 0) {
							result.append("，Skipped").append(counts[2])
									.append(" items(maybe targets same as the source, or targets in the source)");
						}

						toast(result.toString());
						refresh();
					}
				});
			}
		}).start();
	}



    /* JADX INFO: renamed from: com.vehicle.deviceManager.MainActivity$36 */
    class DialogInterfaceOnClickListenerC003136 implements DialogInterface.OnClickListener {
        final /* synthetic */ List<File> val$fs;
        final /* synthetic */ boolean val$move;
        final /* synthetic */ List<String> val$targets;

        DialogInterfaceOnClickListenerC003136(List<String> list, List<File> list2, boolean z) {
            this.val$targets = list;
            this.val$fs = list2;
            this.val$move = z;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            final File file = new File((String) this.val$targets.get(i));
            new Thread(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.36.1
                @Override // java.lang.Runnable
                public void run() {
                    final int[] counts2 = {0, 0};
                    for (File file2 : DialogInterfaceOnClickListenerC003136.this.val$fs) {
                        if (DialogInterfaceOnClickListenerC003136.this.val$move ? Fs.moveRec(file2, file) : Fs.copyRec(file2, file)) {
                            counts2[0]++;
                        } else {
                            counts2[1]++;
                        }
                    }
                    MainActivity.this.f0h.post(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.36.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            String str;
                            MainActivity.this.sel.clear();
                            MainActivity mainActivity = MainActivity.this;
                            StringBuilder sb = new StringBuilder();
                            sb.append(DialogInterfaceOnClickListenerC003136.this.val$move ? "Moved " : "Copied ");
                            sb.append(counts2[0]);
                            sb.append(" items");
                            if (counts2[1] > 0) {
                                str = "，Failed " + counts2[1];
                            } else {
                                str = "";
                            }
                            sb.append(str);
                            mainActivity.toast(sb.toString());
                            MainActivity.this.refresh();
                        }
                    });
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rowMenu(final File file) {
        ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        if (Fs.isApk(file)) {
            arrayList.add("Install");
            arrayList2.add(Integer.valueOf(PAGE_INTERNAL));
        }
        if (file.isDirectory()) {
            arrayList.add("OPEN");
            arrayList2.add(1);
        }
        arrayList.add(this.sel.contains(file) ? "Cancel" : "Select Target");
        arrayList2.add(2);
        arrayList.add("Rename");
        arrayList2.add(Integer.valueOf(PAGE_ADB));
        arrayList.add("Remove");
        arrayList2.add(Integer.valueOf(NAV_COUNT));
        new AlertDialog.Builder(this).setTitle(file.getName()).setItems((CharSequence[]) arrayList.toArray(new String[PAGE_INTERNAL]), new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.37
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                switch (((Integer) arrayList2.get(i)).intValue()) {
                    case MainActivity.PAGE_INTERNAL /* 0 */:
                        new AlertDialog.Builder(MainActivity.this).setTitle("Install").setMessage(file.getName()).setPositiveButton("Install", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.37.1
                            @Override // android.content.DialogInterface.OnClickListener
                            public void onClick(DialogInterface dialogInterface2, int i2) {
                                ArrayList arrayList3 = new ArrayList();
                                arrayList3.add(file);
                                MainActivity.this.doInstall(arrayList3);
                            }
                        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
                        break;
                    case 1:
                        MainActivity.this.openDir(file);
                        break;
                    case 2:
                        MainActivity.this.toggleSel(file);
                        break;
                    case MainActivity.PAGE_ADB /* 3 */:
                        MainActivity.this.rename(file);
                        break;
                    case MainActivity.NAV_COUNT /* 4 */:
                        new AlertDialog.Builder(MainActivity.this).setTitle("删除 " + file.getName() + " ?").setPositiveButton("删除", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.37.2
                            @Override // android.content.DialogInterface.OnClickListener
                            public void onClick(DialogInterface dialogInterface2, int i2) {
                                MainActivity.this.toast(Fs.deleteRec(file) ? "已删除" : "删除失败");
                                MainActivity.this.refresh();
                            }
                        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
                        break;
                }
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rename(final File file) {
        final EditText editText = new EditText(this);
        editText.setText(file.getName());
        editText.setSelectAllOnFocus(true);
        editText.setTextColor(this.f1th.text);
        new AlertDialog.Builder(this).setTitle("重命名").setView(editText).setPositiveButton("确定", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.38
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                String strTrim = editText.getText().toString().trim();
                if (strTrim.length() == 0) {
                    return;
                }
                File file2 = new File(file.getParentFile(), strTrim);
                if (file2.exists()) {
                    MainActivity.this.toast("已存在同名文件");
                } else {
                    MainActivity.this.toast(file.renameTo(file2) ? "已重命名" : "重命名失败");
                    MainActivity.this.refresh();
                }
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void newFolder() {
        if (this.cwd == null) {
            return;
        }
        final EditText editText = new EditText(this);
        editText.setHint("文件夹名");
        editText.setTextColor(this.f1th.text);
        new AlertDialog.Builder(this).setTitle("新建文件夹").setView(editText).setPositiveButton("创建", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.39
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                String strTrim = editText.getText().toString().trim();
                if (strTrim.length() == 0) {
                    return;
                }
                MainActivity.this.toast(new File(MainActivity.this.cwd, strTrim).mkdirs() ? "已创建" : "创建失败(Maybe Only-Read)");
                MainActivity.this.refresh();
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshAdb() {
        boolean zIsAdbEnabled = WifiAdb.isAdbEnabled(this);
        this.suppressSwitchCb = true;
        this.adbSwitch.setChecked(zIsAdbEnabled);
        this.suppressSwitchCb = false;
        this.adbState.setText(zIsAdbEnabled ? "Opened" : "Closed");
        this.adbState.setTextColor(zIsAdbEnabled ? this.f1th.ok : this.f1th.textSub);
        String strM5ip = WifiAdb.m5ip(this);
        this.adbIp.setText(strM5ip == null ? "—" : strM5ip);
        this.adbIp.setTextColor(strM5ip == null ? this.f1th.textSub : this.f1th.text);
        this.adbPortTv.setText(String.valueOf(this.adbPort));
        StringBuilder sb = new StringBuilder();
        sb.append("Device  ");
        sb.append(WifiAdb.deviceName());
        sb.append('\n');
        sb.append("system property service.adb.tcp.port = ");
        sb.append(WifiAdb.getProp("service.adb.tcp.port", "(none)"));
        sb.append('\n');
        if (strM5ip == null) {
            sb.append("\nGet IP addr falied, please check internet status.\n");
        } else {
            sb.append("\nin a terminal exetute:\n  adb connect ");
            sb.append(strM5ip);
            sb.append(':');
            sb.append(this.adbPort);
            sb.append('\n');
            sb.append("  adb disconnect ");
            sb.append(strM5ip);
            sb.append(':');
            sb.append(this.adbPort);
            sb.append('\n');
        }
        sb.append("\nRe-open switch after boot everytimes.");
        this.adbDetail.setText(sb.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyAdb(final boolean z) {
        TextView textView = this.adbState;
        StringBuilder sb = new StringBuilder();
        sb.append("Working:");
        sb.append(z ? "Open" : "Close");
        sb.append("…");
        textView.setText(sb.toString());
        this.adbState.setTextColor(this.f1th.textSub);
        new Thread(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.40
            @Override // java.lang.Runnable
            public void run() {
                final WifiAdb.Result resultApply = WifiAdb.apply(MainActivity.this, z, MainActivity.this.adbPort);
                MainActivity.this.f0h.post(new Runnable() { // from class: com.vehicle.deviceManager.MainActivity.40.1
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.refreshAdb();
                        if (resultApply.error == null || !z) {
                            MainActivity.this.toast(z ? "WiFi ADB Opened" : "WiFi ADB Closed");
                            return;
                        }
                        AlertDialog.Builder title = new AlertDialog.Builder(MainActivity.this).setTitle("没完全成功");
                        StringBuilder sb2 = new StringBuilder();
                        sb2.append(resultApply.error);
                        sb2.append("\n\n");
                        sb2.append(resultApply.hint == null ? "" : resultApply.hint);
                        sb2.append("\n\nPort property read back = ");
                        sb2.append(resultApply.portReadback);
                        title.setMessage(sb2.toString()).setPositiveButton("Okay", (DialogInterface.OnClickListener) null).show();
                    }
                });
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void editPort() {
        final EditText editText = new EditText(this);
        editText.setText(String.valueOf(this.adbPort));
        editText.setSelectAllOnFocus(true);
        editText.setTextColor(this.f1th.text);
        new AlertDialog.Builder(this).setTitle("ADB Port").setView(editText).setPositiveButton("Sure", new DialogInterface.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.41
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                try {
                    int i2 = Integer.parseInt(editText.getText().toString().trim());
                    if (i2 >= 1024 && i2 <= 65535) {
                        MainActivity.this.adbPort = i2;
                        MainActivity.this.getSharedPreferences(MainActivity.PREF, MainActivity.PAGE_INTERNAL).edit().putInt(MainActivity.K_PORT, MainActivity.this.adbPort).apply();
                        MainActivity.this.refreshAdb();
                        if (WifiAdb.isAdbEnabled(MainActivity.this)) {
                            MainActivity.this.applyAdb(true);
                        }
                        return;
                    }
                    MainActivity.this.toast("Port Range: 1024~65535");
                } catch (Throwable th) {
                    MainActivity.this.toast("Invalid Port Code.");
                }
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cycleTheme() {
        this.themeMode = (this.themeMode + 1) % PAGE_ADB;
        getSharedPreferences(PREF, PAGE_INTERNAL).edit().putInt(K_THEME, this.themeMode).apply();
        this.f1th = Theme.of(this, this.themeMode);
        applyWindow();
        int i = this.page;
        buildUi();
        this.page = -1;
        goPage(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public ApkUtil.Meta meta(File file) {
        String str = file.getAbsolutePath() + "#" + file.length();
        ApkUtil.Meta meta = this.metaCache.get(str);
        if (meta == null) {
            meta = ApkUtil.read(this, file);
            if (this.metaCache.size() > 400) {
                this.metaCache.clear();
            }
            this.metaCache.put(str, meta);
        }
        return meta;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void copyText(String str) {
        try {
            ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText(PREF, str));
            toast("Copied: " + str);
        } catch (Throwable th) {
            toast("Copy failed.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toast(String str) {
        Toast.makeText(this, str, PAGE_INTERNAL).show();
    }

    private class FileAdapter extends BaseAdapter {
        private File[] data;

        private FileAdapter() {
            this.data = new File[MainActivity.PAGE_INTERNAL];
        }

        void setData(File[] fileArr) {
            if (fileArr == null) {
                fileArr = new File[MainActivity.PAGE_INTERNAL];
            }
            this.data = fileArr;
            notifyDataSetChanged();
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return this.data.length;
        }

        @Override // android.widget.Adapter
        public File getItem(int i) {
            return this.data[i];
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            LinearLayout linearLayoutRow;
            Holder holder;
            String str;
            String str2;
            if (view == null) {
                linearLayoutRow = Ui.row(MainActivity.this);
                linearLayoutRow.setBackgroundColor(MainActivity.this.f1th.surface);
                Ui.pad(linearLayoutRow, MainActivity.this, 14.0f, 10.0f, 14.0f, 10.0f);
                holder = new Holder();
                holder.icon = new ImageView(MainActivity.this);
                linearLayoutRow.addView(holder.icon, Ui.lp(Ui.dp(MainActivity.this, 38.0f), Ui.dp(MainActivity.this, 38.0f)));
                linearLayoutRow.addView(Ui.hspace(MainActivity.this, 12.0f));
                LinearLayout linearLayoutCol = Ui.col(MainActivity.this);
                holder.title = Ui.tv(MainActivity.this, "", 15.0f, MainActivity.this.f1th.text);
                holder.title.setSingleLine(true);
                holder.title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                holder.sub = Ui.tv(MainActivity.this, "", 12.0f, MainActivity.this.f1th.textSub);
                holder.sub.setSingleLine(true);
                holder.sub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                linearLayoutCol.addView(holder.title, Ui.lp(-1, -2));
                linearLayoutCol.addView(holder.sub, Ui.lp(-1, -2));
                linearLayoutRow.addView(linearLayoutCol, Ui.lp(MainActivity.PAGE_INTERNAL, -2, 1.0f));
                holder.badge = Ui.tv(MainActivity.this, "", 11.0f, MainActivity.this.f1th.textSub);
                linearLayoutRow.addView(holder.badge);
                linearLayoutRow.addView(Ui.hspace(MainActivity.this, 10.0f));
                holder.f3cb = new CheckBox(MainActivity.this);
                linearLayoutRow.addView(holder.f3cb, Ui.lp(Ui.dp(MainActivity.this, 40.0f), Ui.dp(MainActivity.this, 40.0f)));
                linearLayoutRow.setTag(holder);
            } else {
                linearLayoutRow = (LinearLayout) view;
                holder = (Holder) linearLayoutRow.getTag();
            }
            final File file = this.data[i];
            boolean zIsDirectory = file.isDirectory();
            boolean zIsApk = Fs.isApk(file);
            holder.title.setTextColor(MainActivity.this.f1th.text);
            holder.sub.setTextColor(MainActivity.this.f1th.textSub);
            holder.badge.setTextColor(MainActivity.this.f1th.textSub);
            if (zIsApk) {
                ApkUtil.Meta meta = MainActivity.this.meta(file);
                holder.title.setText(meta.valid ? meta.label : file.getName());
                StringBuilder sb = new StringBuilder();
                if (meta.valid) {
                    sb.append(meta.pkg);
                    if (meta.version.length() > 0) {
                        sb.append("  ·  v");
                        sb.append(meta.version);
                    }
                    if (meta.installed) {
                        sb.append("   [Installed ");
                        sb.append(meta.installedVersion);
                        sb.append("]");
                    }
                } else {
                    sb.append("apk is broken! Please check integrity.");
                }
                holder.sub.setText(sb.toString());
                if (meta.icon != null) {
                    holder.icon.setImageDrawable(meta.icon);
                } else {
                    holder.icon.setImageResource(android.R.drawable.sym_def_app_icon);
                }
                holder.badge.setText(Fs.size(file.length()));
            } else if (zIsDirectory) {
                holder.title.setText(file.getName());
                File[] fileArrListFiles = file.listFiles();
                TextView textView = holder.sub;
                if (fileArrListFiles == null) {
                    str2 = "Read Failed";
                } else {
                    str2 = fileArrListFiles.length + " items";
                }
                textView.setText(str2);
                holder.icon.setImageResource(android.R.drawable.ic_menu_view);
                holder.badge.setText("");
            } else {
                holder.title.setText(file.getName());
                TextView textView2 = holder.sub;
                if (file.getName().contains(".")) {
                    str = file.getName().substring(file.getName().lastIndexOf(46) + 1).toUpperCase() + " 文件";
                } else {
                    str = "Files";
                }
                textView2.setText(str);
                holder.icon.setImageResource(android.R.drawable.ic_menu_agenda);
                holder.badge.setText(Fs.size(file.length()));
            }
            linearLayoutRow.setDescendantFocusability(393216);
            holder.f3cb.setFocusable(false);
            holder.f3cb.setClickable(false);
            linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: com.vehicle.deviceManager.MainActivity.FileAdapter.1
                @Override // android.view.View.OnClickListener
                public void onClick(View view2) {
                    if (file.isDirectory()) {
                        MainActivity.this.openDir(file);
                    } else if (Fs.isApk(file)) {
                        MainActivity.this.toggleSel(file);
                    } else {
                        MainActivity.this.rowMenu(file);
                    }
                }
            });
            linearLayoutRow.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.vehicle.deviceManager.MainActivity.FileAdapter.2
                @Override // android.view.View.OnLongClickListener
                public boolean onLongClick(View view2) {
                    MainActivity.this.rowMenu(file);
                    return true;
                }
            });
            boolean zContains = MainActivity.this.sel.contains(file);
            linearLayoutRow.setBackgroundColor(zContains ? MainActivity.this.f1th.accentSoft : MainActivity.this.f1th.surface);
            holder.f3cb.setOnCheckedChangeListener(null);
            holder.f3cb.setChecked(zContains);
            holder.f3cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.vehicle.deviceManager.MainActivity.FileAdapter.3
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    if (z) {
                        MainActivity.this.sel.add(file);
                    } else {
                        MainActivity.this.sel.remove(file);
                    }
                    MainActivity.this.refreshSel();
                }
            });
            return linearLayoutRow;
        }
    }

    private class AppAdapter extends BaseAdapter {
        private List<AppList.App> data;

        private AppAdapter() {
            this.data = new ArrayList();
        }

        void setData(List<AppList.App> list) {
            if (list == null) {
                list = new ArrayList<>();
            }
            this.data = list;
            notifyDataSetChanged();
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return this.data.size();
        }

        @Override // android.widget.Adapter
        public AppList.App getItem(int i) {
            return this.data.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            LinearLayout linearLayoutRow;
            AppHolder appHolder;
            if (view == null) {
                linearLayoutRow = Ui.row(MainActivity.this);
                Ui.pad(linearLayoutRow, MainActivity.this, 14.0f, 10.0f, 14.0f, 10.0f);
                appHolder = new AppHolder();
                appHolder.icon = new ImageView(MainActivity.this);
                linearLayoutRow.addView(appHolder.icon, Ui.lp(Ui.dp(MainActivity.this, 40.0f), Ui.dp(MainActivity.this, 40.0f)));
                linearLayoutRow.addView(Ui.hspace(MainActivity.this, 12.0f));
                LinearLayout linearLayoutCol = Ui.col(MainActivity.this);
                appHolder.title = Ui.tv(MainActivity.this, "", 15.0f, MainActivity.this.f1th.text);
                appHolder.title.setSingleLine(true);
                appHolder.title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                appHolder.sub = Ui.tv(MainActivity.this, "", 12.0f, MainActivity.this.f1th.textSub);
                appHolder.sub.setSingleLine(true);
                appHolder.sub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                linearLayoutCol.addView(appHolder.title, Ui.lp(-1, -2));
                linearLayoutCol.addView(appHolder.sub, Ui.lp(-1, -2));
                linearLayoutRow.addView(linearLayoutCol, Ui.lp(MainActivity.PAGE_INTERNAL, -2, 1.0f));
                appHolder.badge = Ui.tv(MainActivity.this, "", 11.0f, MainActivity.this.f1th.textSub);
                linearLayoutRow.addView(appHolder.badge);
                linearLayoutRow.addView(Ui.hspace(MainActivity.this, 10.0f));
                appHolder.f2cb = new CheckBox(MainActivity.this);
                linearLayoutRow.addView(appHolder.f2cb, Ui.lp(Ui.dp(MainActivity.this, 40.0f), Ui.dp(MainActivity.this, 40.0f)));
                linearLayoutRow.setTag(appHolder);
            } else {
                linearLayoutRow = (LinearLayout) view;
                appHolder = (AppHolder) linearLayoutRow.getTag();
            }
            final AppList.App app = this.data.get(i);
            appHolder.title.setText(app.label);
            appHolder.title.setTextColor(MainActivity.this.f1th.text);
            StringBuilder sb = new StringBuilder();
            sb.append(app.pkg);
            if (app.version.length() > 0) {
                sb.append("  ·  v");
                sb.append(app.version);
            }
            if (app.system) {
                sb.append(app.updatedSystem ? "   [System·Updated]" : "   [System]");
            }
            if (!app.enabled) {
                sb.append("   [Disabled");
            }
            appHolder.sub.setText(sb.toString());
            appHolder.sub.setTextColor(app.system ? MainActivity.this.f1th.textSub : MainActivity.this.f1th.text);
            if (app.icon != null) {
                appHolder.icon.setImageDrawable(app.icon);
            } else {
                appHolder.icon.setImageResource(android.R.drawable.sym_def_app_icon);
            }
            appHolder.badge.setText(Fs.size(app.size));
            appHolder.badge.setTextColor(MainActivity.this.f1th.textSub);
            boolean zContains = MainActivity.this.appSel.contains(app.pkg);
            linearLayoutRow.setBackgroundColor(zContains ? MainActivity.this.f1th.accentSoft : MainActivity.this.f1th.surface);
            appHolder.f2cb.setOnCheckedChangeListener(null);
            appHolder.f2cb.setChecked(zContains);
            appHolder.f2cb.setEnabled(true ^ AppList.SELF.equals(app.pkg));
            appHolder.f2cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.vehicle.deviceManager.MainActivity.AppAdapter.1
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    if (z) {
                        MainActivity.this.appSel.add(app.pkg);
                    } else {
                        MainActivity.this.appSel.remove(app.pkg);
                    }
                    MainActivity.this.refreshAppSel();
                }
            });
            return linearLayoutRow;
        }
    }

    private static class AppHolder {
        TextView badge;

        /* JADX INFO: renamed from: cb */
        CheckBox f2cb;
        ImageView icon;
        TextView sub;
        TextView title;

        private AppHolder() {
        }
    }

    private static class Holder {
        TextView badge;

        /* JADX INFO: renamed from: cb */
        CheckBox f3cb;
        ImageView icon;
        TextView sub;
        TextView title;

        private Holder() {
        }
    }
}
