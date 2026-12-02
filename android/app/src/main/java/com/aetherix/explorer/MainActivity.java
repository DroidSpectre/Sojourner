package com.aetherix.explorer;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_STORAGE = 3107;
    private static final String STATE_SETTINGS = "showSettings";
    private static boolean loggedStart;

    private FrameLayout root;
    private View explorerView;
    private View grantPanel;
    private boolean storageRequested;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int theme = getSharedPreferences("sojourner_prefs", 0)
                .getInt("theme", ThemePalette.THEME_TEAL);
        Ui.applyTheme(theme);
        if (!loggedStart) {
            loggedStart = true;
            AppLogStore.log(this, "app", "start", "v1.2.1+4");
        }
        if (savedInstanceState != null) {
            ExplorerState.showSettings = savedInstanceState.getBoolean(STATE_SETTINGS, false);
        } else {
            ExplorerState.showSettings = false;
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        applyInsets(root);
        if (hasAllFilesAccess()) {
            showExplorer();
        } else {
            showGrantPanel();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAllFilesAccess()) {
            showExplorer();
        } else {
            showGrantPanel();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_SETTINGS, ExplorerState.showSettings);
    }

    private boolean hasAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    void openAllFilesSettings() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:com.aetherix.explorer"));
                startActivity(intent);
                return;
            } catch (Exception ignored) {
            }
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                return;
            } catch (Exception ignored) {
            }
            openAppDetails();
            return;
        }
        if (storageRequested && !shouldShowRequestPermissionRationale(
                Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            openAppDetails();
            return;
        }
        storageRequested = true;
        requestPermissions(new String[] {
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
        }, REQ_STORAGE);
    }

    private void openAppDetails() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:com.aetherix.explorer"));
            startActivity(intent);
        } catch (Exception ignored) {
            Toast.makeText(this, "Open app settings to grant storage access",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showGrantPanel() {
        if (grantPanel != null && grantPanel.getParent() == root) return;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(android.view.Gravity.CENTER);
        int pad = Ui.dp(this, 24);
        panel.setPadding(pad, pad, pad, pad);

        TextView title = Ui.text(this, getString(R.string.grant_title),
                20f, Ui.TEXT, Ui.sansBold());
        title.setGravity(android.view.Gravity.CENTER);
        panel.addView(title);

        TextView body = Ui.text(this, getString(R.string.grant_body),
                13f, Ui.MUTED, Ui.sans());
        body.setGravity(android.view.Gravity.CENTER);
        body.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 20));
        panel.addView(body);

        Button grant = Ui.button(this, getString(R.string.grant_button),
                Ui.KIND_PRIMARY, Ui.ACCENT, false);
        grant.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                openAllFilesSettings();
            }
        });
        panel.addView(grant);

        grantPanel = panel;
        root.removeAllViews();
        root.addView(grantPanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showExplorer() {
        if (explorerView == null) {
            explorerView = FilesPage.build(this);
        }
        if (explorerView.getParent() == root) return;
        root.removeAllViews();
        root.addView(explorerView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != SafTreeStore.REQUEST_SD || resultCode != RESULT_OK) return;
        if (!SafTreeStore.store(this, data)) {
            Toast.makeText(this,
                    "Choose a folder inside the SD card, not the card root",
                    Toast.LENGTH_LONG).show();
            return;
        }
        explorerView = null;
        if (hasAllFilesAccess()) showExplorer();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_STORAGE) return;
        AppLogStore.log(this, "permission", "result",
                hasAllFilesAccess() ? "granted" : "denied");
        if (hasAllFilesAccess()) {
            showExplorer();
        } else {
            Toast.makeText(this, "Storage permission was not granted", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyInsets(View view) {
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View target, WindowInsets insets) {
                int left = insets.getSystemWindowInsetLeft();
                int top = insets.getSystemWindowInsetTop();
                int right = insets.getSystemWindowInsetRight();
                int bottom = insets.getSystemWindowInsetBottom();
                if (Build.VERSION.SDK_INT >= 30) {
                    Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                            | WindowInsets.Type.displayCutout());
                    left = bars.left;
                    top = bars.top;
                    right = bars.right;
                    bottom = bars.bottom;
                }
                target.setPadding(left, top, right, bottom);
                return insets;
            }
        });
        view.requestApplyInsets();
    }
}
