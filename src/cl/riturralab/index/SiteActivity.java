package cl.riturralab.index;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowInsetsController;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SiteActivity extends Activity {
    private static final int INK = 0xff152d2b;
    private static final Pattern CHROME_VERSION = Pattern.compile("Chrome/[0-9.]+");
    private WebView browser;
    private LinearLayout chrome;
    private Button desktopButton;
    private boolean desktop;
    private boolean fullscreen;
    private String mobileAgent;
    private String initialUrl;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        initialUrl = normalize(getIntent().getStringExtra("url"));
        if (initialUrl == null) {
            finish();
            return;
        }
        getWindow().setStatusBarColor(INK);
        getWindow().setNavigationBarColor(INK);
        int brightness = getIntent().getIntExtra("brightness", -1);
        if (brightness >= 1 && brightness <= 100) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.screenBrightness = brightness / 100f;
            getWindow().setAttributes(attributes);
        }
        desktop = state != null && state.getBoolean("desktop");
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        chrome = new LinearLayout(this);
        chrome.setOrientation(LinearLayout.VERTICAL);
        layout.addView(chrome);
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(0xfff1f6f4);
        button(toolbar, "Favoritos", view -> finish());
        desktopButton = button(toolbar, desktop ? "Modo móvil" : "Escritorio", view -> {
            desktop = !desktop;
            applyMode();
            browser.reload();
        });
        button(toolbar, "Pantalla completa", view -> setFullscreen(true));
        chrome.addView(toolbar);

        TextView address = new TextView(this);
        address.setSingleLine(true);
        address.setEllipsize(android.text.TextUtils.TruncateAt.END);
        int inset = Math.round(12 * getResources().getDisplayMetrics().density);
        address.setPadding(inset, 0, inset, 0);
        address.setText(initialUrl);
        chrome.addView(address);

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        chrome.addView(progress, -1, Math.max(2, inset / 4));
        browser = new WebView(this);
        browser.setId(View.generateViewId());
        if (!getIntent().getBooleanExtra("acceptInput", true)) {
            browser.setFocusable(false);
            browser.setDescendantFocusability(WebView.FOCUS_BLOCK_DESCENDANTS);
            browser.setOnTouchListener((view, event) -> true);
            browser.setOnGenericMotionListener((view, event) -> true);
        }
        WebSettings settings = browser.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        mobileAgent = settings.getUserAgentString();
        applyMode();
        browser.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                if ("https".equalsIgnoreCase(request.getUrl().getScheme())
                        && normalize(request.getUrl().toString()) != null) return false;
                Toast.makeText(SiteActivity.this, "Este enlace necesita otro navegador o aplicación.", Toast.LENGTH_SHORT).show();
                return true;
            }

            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                address.setText(url);
            }
        });
        browser.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                progress.setProgress(value);
                progress.setVisibility(value == 100 ? View.INVISIBLE : View.VISIBLE);
            }
        });
        layout.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(layout);
        if (state == null || browser.restoreState(state) == null) browser.loadUrl(initialUrl);
        boolean startFullscreen = state == null
            ? getIntent().getBooleanExtra("fullscreen", false)
            : state.getBoolean("fullscreen");
        if (startFullscreen) setFullscreen(true);
    }

    public static String normalize(String input) {
        if (input == null) return null;
        String text = input.trim();
        if (text.isEmpty()) return null;
        if (!text.contains("://")) text = "https://" + text;
        try {
            URI uri = new URI(text);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || uri.getPort() > 65535) return null;
            return uri.toASCIIString();
        } catch (URISyntaxException invalid) {
            return null;
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("desktop", desktop);
        state.putBoolean("fullscreen", fullscreen);
        if (browser != null) browser.saveState(state);
    }

    @Override public void onBackPressed() {
        if (fullscreen) setFullscreen(false);
        else if (browser != null && browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (browser != null) {
            ((LinearLayout) browser.getParent()).removeView(browser);
            browser.destroy();
        }
        super.onDestroy();
    }

    private Button button(LinearLayout row, String text, View.OnClickListener onClick) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(onClick);
        row.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
        return button;
    }

    private void applyMode() {
        WebSettings settings = browser.getSettings();
        Matcher match = CHROME_VERSION.matcher(mobileAgent);
        String chrome = match.find() ? match.group() : "Chrome";
        String desktopAgent = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) "
            + chrome + " Safari/537.36";
        settings.setUserAgentString(desktop ? desktopAgent : mobileAgent);
        settings.setUseWideViewPort(desktop);
        settings.setLoadWithOverviewMode(desktop);
        desktopButton.setText(desktop ? "Modo móvil" : "Escritorio");
    }

    private void setFullscreen(boolean enabled) {
        fullscreen = enabled;
        chrome.setVisibility(enabled ? View.GONE : View.VISIBLE);
        if (enabled) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        View decor = getWindow().getDecorView();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = decor.getWindowInsetsController();
            if (controller != null) {
                int bars = WindowInsets.Type.systemBars();
                if (enabled) {
                    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    controller.hide(bars);
                } else controller.show(bars);
            }
        } else {
            decor.setSystemUiVisibility(enabled ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION : 0);
        }
    }
}
