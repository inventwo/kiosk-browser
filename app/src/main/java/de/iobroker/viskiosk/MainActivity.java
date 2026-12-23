package de.iobroker.viskiosk;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int REQUEST_SETUP = 1;
    private static final int SETUP_TAP_COUNT = 7;
    private static final long SETUP_TAP_WINDOW_MS = 4000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable idleRunnable = this::showScreensaver;
    private final Runnable retryRunnable = this::loadVis;

    private WebView webView;
    private ScreensaverView screensaver;
    private TextView errorView;
    private IobrokerSync sync;
    private String loadedUrl;
    private boolean pageFailed;
    private boolean setupVisible;
    private int setupTaps;
    private long lastSetupTapAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);
        hideSystemBars();

        webView = findViewById(R.id.webview);
        screensaver = findViewById(R.id.screensaver);
        errorView = findViewById(R.id.error);

        setupWebView();
        screensaver.setHint(Prefs.hint(this), Prefs.hintColor(this));
        loadVis();
        resetIdleTimer();

        sync = new IobrokerSync(this, this::applyRemoteConfig);
        ensureHost();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        if (!setupVisible) {
            if (loadedUrl == null || !loadedUrl.equals(Prefs.url(this))) {
                loadVis();
            } else if (pageFailed) {
                loadVis();
            }
            resetIdleTimer();
            if (Prefs.hasHost(this)) {
                sync.start();
            }
        }
    }

    @Override
    protected void onPause() {
        sync.stop();
        handler.removeCallbacks(idleRunnable);
        handler.removeCallbacks(retryRunnable);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_SETUP) {
            return;
        }
        setupVisible = false;
        hideSystemBars();
        if (Prefs.hasHost(this)) {
            sync.start();
            loadVis();
        } else {
            ensureHost();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            if (isSetupCorner(event)) {
                registerSetupTap();
            } else {
                setupTaps = 0;
            }
            if (screensaver.isRunning()) {
                hideScreensaver();
                resetIdleTimer();
                return true;
            }
            resetIdleTimer();
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (screensaver.isRunning()) {
            hideScreensaver();
            resetIdleTimer();
            return;
        }
        if (webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.setBackgroundColor(0xFF000000);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                pageFailed = false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!pageFailed) {
                    errorView.setVisibility(View.GONE);
                    handler.removeCallbacks(retryRunnable);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    showLoadError();
                }
            }
        });
    }

    private void applyRemoteConfig(String url, int timeoutSec, String hint, String hintColor) {
        String previousUrl = Prefs.url(this);
        int previousTimeout = Prefs.timeoutSec(this);
        Prefs.save(this, url, timeoutSec, hint, hintColor);
        screensaver.setHint(hint, hintColor);

        if (!url.equals(previousUrl) || loadedUrl == null || !url.equals(loadedUrl)) {
            loadVis();
        }
        if (timeoutSec != previousTimeout && !screensaver.isRunning()) {
            resetIdleTimer();
        }
    }

    private void loadVis() {
        loadedUrl = Prefs.url(this);
        pageFailed = false;
        if (loadedUrl.isEmpty()) {
            webView.loadUrl("about:blank");
            errorView.setText(R.string.error_no_url);
            errorView.setVisibility(View.VISIBLE);
            handler.removeCallbacks(retryRunnable);
            return;
        }
        errorView.setVisibility(View.GONE);
        webView.loadUrl(loadedUrl);
    }

    private void showLoadError() {
        pageFailed = true;
        errorView.setText(R.string.error_offline);
        errorView.setVisibility(View.VISIBLE);
        handler.removeCallbacks(retryRunnable);
        handler.postDelayed(retryRunnable, 10000);
    }

    private void showScreensaver() {
        if (!screensaver.isRunning()) {
            screensaver.setHint(Prefs.hint(this), Prefs.hintColor(this));
            screensaver.start();
        }
    }

    private void hideScreensaver() {
        screensaver.stop();
    }

    private void resetIdleTimer() {
        handler.removeCallbacks(idleRunnable);
        handler.postDelayed(idleRunnable, Prefs.timeoutSec(this) * 1000L);
    }

    private void ensureHost() {
        if (Prefs.hasHost(this) || setupVisible) {
            return;
        }
        openSetup();
    }

    private void openSetup() {
        setupVisible = true;
        sync.stop();
        startActivityForResult(new Intent(this, SetupActivity.class), REQUEST_SETUP);
    }

    private boolean isSetupCorner(MotionEvent event) {
        int size = Math.round(72 * getResources().getDisplayMetrics().density);
        return event.getX() <= size && event.getY() <= size;
    }

    private void registerSetupTap() {
        long now = SystemClock.elapsedRealtime();
        if (now - lastSetupTapAt > SETUP_TAP_WINDOW_MS) {
            setupTaps = 0;
        }
        lastSetupTapAt = now;
        setupTaps++;
        if (setupTaps >= SETUP_TAP_COUNT) {
            setupTaps = 0;
            openSetup();
        }
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }
}
