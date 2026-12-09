package br.com.westprime.superwest;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.Button;
import android.app.DownloadManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebResourceResponse;
import java.io.IOException;
import android.content.ActivityNotFoundException;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public final class SuperWestActivity extends Activity {
    private static final String HOME = "https://rogerioesandrade.github.io/west-prime-game-hub/";
    private static final String ORIGIN = "https://appassets.androidplatform.net";
    private static final String GAME = ORIGIN + "/index.html?device=mobile";
    private WebView browser;
    private GameUpdates updates;
    private String embedded, active;
    private volatile String selected;
    private boolean checking;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable rollback = () -> finishTrial(false);
    private android.widget.TextView status;
    private FrameLayout frame;
    private LinearLayout hubPanel;
    private WebView hub;
    private View fullscreen;
    private WebChromeClient.CustomViewCallback fullscreenCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.rgb(8, 19, 33));
        browser = new WebView(this);
        frame.addView(browser);
        status = new android.widget.TextView(this);
        status.setTextColor(Color.WHITE);
        status.setGravity(android.view.Gravity.CENTER);
        status.setText("Carregando cenário…");
        android.graphics.drawable.Drawable logo = getDrawable(getApplicationInfo().icon);
        int side = (int)(96 * getResources().getDisplayMetrics().density);
        logo.setBounds(0, 0, side, side);
        status.setCompoundDrawables(null,logo,null,null);
        status.setCompoundDrawablePadding(side/8);
        frame.addView(status,new FrameLayout.LayoutParams(-2,-2,android.view.Gravity.CENTER));
        setContentView(frame);
        frame.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        frame.requestApplyInsets();
        WebSettings settings = browser.getSettings();
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setUseWideViewPort(true);
        browser.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (!"appassets.androidplatform.net".equals(url.getHost())) return null;
                String path = url.getPath();
                if (path == null || !path.matches("/(?:Build/)?[A-Za-z0-9_.-]+") || path.contains(".."))
                    return new WebResourceResponse("text/plain","UTF-8",404,"Missing",null,null);
                final String release = selected;
                if ("/runtime-ready".equals(path) || "/runtime-failed".equals(path)) {
                    final boolean ok = "/runtime-ready".equals(path);
                    if (release != null && release.equals(url.getQueryParameter("release")))
                        runOnUiThread(() -> { if (release.equals(selected)) finishTrial(ok); });
                    return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));
                }
                String mime = path.endsWith(".wasm") ? "application/wasm" :
                    path.endsWith(".js") ? "text/javascript" : path.endsWith(".css") ? "text/css" :
                    path.endsWith(".html") ? "text/html" : path.endsWith(".png") ? "image/png" : "application/octet-stream";
                try { return new WebResourceResponse(mime, null, release == null || release.equals(embedded) ? getAssets().open(path.substring(1)) : updates.asset(release,path.substring(1))); }
                catch (IOException e) { return new WebResourceResponse("text/plain","UTF-8",404,"Missing",null,null); }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                String address = request.getUrl().toString();
                if (address.equals(GAME + "&release=" + selected)) return false;
                if (address.equals(HOME)) openHub();
                return true;
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame() && !isFinishing()) {
                    new AlertDialog.Builder(SuperWestActivity.this).setTitle("Super West indisponível")
                        .setMessage("Não foi possível abrir o jogo. Tente novamente.")
                        .setPositiveButton("Tentar novamente", (d, b) -> view.reload())
                        .setNegativeButton("Fechar", (d, b) -> finish()).show();
                }
            }
        });
        browser.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreen != null) { callback.onCustomViewHidden(); return; }
                fullscreen = view;
                fullscreenCallback = callback;
                browser.setVisibility(View.GONE);
                frame.addView(view);
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
            @Override public void onHideCustomView() { exitFullscreen(); }
        });
        try {
            embedded = GameUpdates.readId(getAssets().open("bundled-id"));
            updates = new GameUpdates(getDir("game-updates", MODE_PRIVATE), new java.net.URL(HOME+"android-updates/v1/"));
        } catch (IOException e) { throw new IllegalStateException(e); }
        active = getPreferences(MODE_PRIVATE).getString("active",embedded);
        if (!active.matches("[0-9a-f]{64}") || !updates.file(active).isFile()) active=embedded;
        checkGame();
    }

    private void openHub() {
        if (hubPanel != null) return;
        exitFullscreen();
        browser.setVisibility(View.GONE);
        hubPanel = new LinearLayout(this);
        hubPanel.setOrientation(LinearLayout.VERTICAL);
        hubPanel.setBackgroundColor(Color.rgb(8,19,33));
        Button back = new Button(this);
        back.setText("← Voltar ao Super West");
        back.setAllCaps(false);
        back.setOnClickListener(v -> closeHub());
        hubPanel.addView(back, -2, -2);
        hub = new WebView(this);
        hub.getSettings().setJavaScriptEnabled(true);
        hub.getSettings().setDomStorageEnabled(true);
        hub.getSettings().setAllowFileAccess(false);
        hub.getSettings().setAllowContentAccess(false);
        hub.getSettings().setUseWideViewPort(true);
        hubPanel.addView(hub, new LinearLayout.LayoutParams(-1,0,1));
        frame.addView(hubPanel);
        hub.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                String address = request.getUrl().toString();
                if (address.startsWith(HOME+"jogar/super-west/")) { closeHub(); return true; }
                if (address.startsWith(HOME)) return false;
                if ("https".equals(request.getUrl().getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl())); }
                    catch (ActivityNotFoundException ignored) {}
                }
                return true;
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (!request.isForMainFrame() || hub != view || isFinishing()) return;
                new AlertDialog.Builder(SuperWestActivity.this).setMessage("Conecte-se à internet para abrir o catálogo.")
                    .setPositiveButton("Tentar novamente", (d,b) -> view.reload())
                    .setNegativeButton("Voltar ao jogo", (d,b) -> closeHub()).show();
            }
        });
        hub.setDownloadListener((url, agent, disposition, mime, size) -> {
            if (!url.equals(HOME+"downloads/Super-West.apk")) return;
            DownloadManager.Request download = new DownloadManager.Request(Uri.parse(url));
            download.setTitle("Super West.apk");
            download.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (android.os.Build.VERSION.SDK_INT >= 29)
                download.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,"Super-West.apk");
            ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(download);
        });
        hub.loadUrl(HOME);
    }

    private void closeHub() {
        if (hubPanel == null) return;
        hub.stopLoading();
        hubPanel.removeView(hub);
        frame.removeView(hubPanel);
        hub.destroy();
        hub = null;
        hubPanel = null;
        browser.setVisibility(View.VISIBLE);
        browser.requestFocus();
    }

    private void checkGame() {
        if (checking || (selected != null && !selected.equals(active))) return;
        checking = true;
        final String previous = active;
        new Thread(() -> {
            String next = previous;
            try { next = updates.check(previous, embedded); }
            catch (Exception ignored) { /* Use the last playable version while offline. */ }
            final String id = next;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                checking = false;
                if (!id.equals(selected)) launchGame(id);
            });
        }, "SuperWestUpdate").start();
    }

    private void launchGame(String id) {
        selected = id;
        status.setVisibility(View.GONE);
        browser.loadUrl(GAME + "&release=" + id);
        handler.removeCallbacks(rollback);
        if (!id.equals(active)) handler.postDelayed(rollback, 90000);
    }

    private void finishTrial(boolean ready) {
        if (isDestroyed() || isFinishing() || selected == null || selected.equals(active)) return;
        handler.removeCallbacks(rollback);
        if (ready) {
            String old = active;
            if (getPreferences(MODE_PRIVATE).edit().putString("active",selected).commit()) {
                active = selected;
                if (!old.equals(embedded)) updates.remove(old);
            }
        } else {
            String bad = selected;
            launchGame(active);
            if (!bad.equals(embedded)) updates.remove(bad);
        }
    }

    @Override protected void onRestart() { super.onRestart(); checkGame(); }
    @Override protected void onDestroy() { handler.removeCallbacks(rollback); super.onDestroy(); }
    private void exitFullscreen() {
        if (fullscreen == null) return;
        frame.removeView(fullscreen);
        fullscreen = null;
        browser.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(0);
        fullscreenCallback.onCustomViewHidden();
        fullscreenCallback = null;
    }

    @Override public void onBackPressed() {
        if (hubPanel != null) { if (hub.canGoBack()) hub.goBack(); else closeHub(); }
        else if (fullscreen != null) exitFullscreen();
        else if (browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        browser.saveState(state);
    }
}
