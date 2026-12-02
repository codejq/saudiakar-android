package com.piisoft.saudiakar;

import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/** Shows the connected Saudiakar ERP (or the demo) in a full-screen web view. */
public class WebActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "url";
    public static final String EXTRA_DEMO = "demo";
    public static final String EXTRA_STAY = "stay_on_welcome";

    private WebView web;
    private SwipeRefreshLayout swipe;
    private LinearProgressIndicator progress;
    private View errorView;
    private MaterialToolbar toolbar;
    private boolean demo;
    private String homeUrl;
    private ValueCallback<Uri[]> fileCallback;

    private final ActivityResultLauncher<Intent> filePicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (fileCallback == null) return;
                fileCallback.onReceiveValue(
                        WebChromeClient.FileChooserParams.parseResult(result.getResultCode(), result.getData()));
                fileCallback = null;
            });

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_web);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        homeUrl = getIntent().getStringExtra(EXTRA_URL);
        demo = getIntent().getBooleanExtra(EXTRA_DEMO, false);
        if (homeUrl == null) homeUrl = Connection.saved(this);
        if (homeUrl == null) { backToWelcome(); return; }

        toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.app_name);
        toolbar.setSubtitle(demo ? getString(R.string.demo) : Uri.parse(homeUrl).getHost());
        toolbar.inflateMenu(R.menu.web_menu);
        toolbar.getMenu().findItem(R.id.action_demo).setVisible(!demo);
        toolbar.getMenu().findItem(R.id.action_connect).setVisible(demo);
        toolbar.getMenu().findItem(R.id.action_disconnect).setVisible(!demo);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_refresh) { reload(); return true; }
            if (id == R.id.action_scan || id == R.id.action_connect) { scanNew(); return true; }
            if (id == R.id.action_demo) {
                startActivity(new Intent(this, WebActivity.class)
                        .putExtra(EXTRA_URL, Connection.DEMO_URL).putExtra(EXTRA_DEMO, true));
                return true;
            }
            if (id == R.id.action_disconnect) { confirmDisconnect(); return true; }
            if (id == R.id.action_privacy) { openExternal(Uri.parse(Connection.PRIVACY_URL)); return true; }
            return false;
        });
        toolbar.setNavigationOnClickListener(v -> web.loadUrl(homeUrl));

        findViewById(R.id.demo_banner).setVisibility(demo ? View.VISIBLE : View.GONE);
        progress = findViewById(R.id.progress);
        errorView = findViewById(R.id.error_view);
        swipe = findViewById(R.id.swipe);
        web = findViewById(R.id.web);

        swipe.setColorSchemeResources(R.color.brand);
        swipe.setOnRefreshListener(this::reload);
        // Only pull-to-refresh when the page itself is scrolled to the top.
        swipe.setOnChildScrollUpCallback((parent, child) -> web.getScrollY() > 0);

        findViewById(R.id.btn_retry).setOnClickListener(v -> reload());
        findViewById(R.id.btn_rescan).setOnClickListener(v -> scanNew());

        setupWebView();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (errorView.getVisibility() == View.VISIBLE) {
                    errorView.setVisibility(View.GONE);
                } else if (web.canGoBack()) {
                    web.goBack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(homeUrl);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportMultipleWindows(false);
        s.setMediaPlaybackRequiresUserGesture(false);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase();
                if (scheme.equals("http") || scheme.equals("https")) return false;
                openExternal(u);   // tel:, mailto:, whatsapp:, intent: ...
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                errorView.setVisibility(View.GONE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                swipe.setRefreshing(false);
                CookieManager.getInstance().flush();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    swipe.setRefreshing(false);
                    errorView.setVisibility(View.VISIBLE);
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int p) {
                progress.setVisibility(p < 100 ? View.VISIBLE : View.INVISIBLE);
                progress.setProgressCompat(p, true);
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                // Keep the app name as the title; the subtitle shows the system.
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    filePicker.launch(params.createIntent());
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        web.setDownloadListener((url, userAgent, contentDisposition, mimeType, length) -> {
            try {
                String name = URLUtil.guessFileName(url, contentDisposition, mimeType);
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url))
                        .setMimeType(mimeType)
                        .addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url))
                        .addRequestHeader("User-Agent", userAgent)
                        .setTitle(name)
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                Toast.makeText(this, R.string.downloading, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                openExternal(Uri.parse(url));
            }
        });
    }

    private void reload() {
        errorView.setVisibility(View.GONE);
        String current = web.getUrl();
        if (current == null || current.startsWith("data:") || current.equals("about:blank")) {
            web.loadUrl(homeUrl);
        } else {
            web.reload();
        }
    }

    private void scanNew() {
        Connection.scan(this, url -> {
            Connection.save(this, url);
            startActivity(new Intent(this, WebActivity.class).putExtra(EXTRA_URL, url));
            finish();
        });
    }

    private void confirmDisconnect() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.disconnect_title)
                .setMessage(R.string.disconnect_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.menu_disconnect, (d, w) -> {
                    Connection.clear(this);
                    CookieManager.getInstance().removeAllCookies(null);
                    WebStorage.getInstance().deleteAllData();
                    web.clearCache(true);
                    backToWelcome();
                })
                .show();
    }

    private void backToWelcome() {
        startActivity(new Intent(this, WelcomeActivity.class)
                .putExtra(EXTRA_STAY, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }

    private void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (web != null) web.saveState(outState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
