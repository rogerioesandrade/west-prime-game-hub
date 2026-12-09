package br.com.westprime.superwest;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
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
    private FrameLayout frame;
    private View fullscreen;
    private WebChromeClient.CustomViewCallback fullscreenCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.rgb(8, 19, 33));
        browser = new WebView(this);
        frame.addView(browser);
        setContentView(frame);
        frame.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        frame.requestApplyInsets();
        WebSettings settings = browser.getSettings();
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
                String mime = path.endsWith(".wasm") ? "application/wasm" :
                    path.endsWith(".js") ? "text/javascript" : path.endsWith(".css") ? "text/css" :
                    path.endsWith(".html") ? "text/html" : path.endsWith(".png") ? "image/png" : "application/octet-stream";
                try { return new WebResourceResponse(mime, null, getAssets().open(path.substring(1))); }
                catch (IOException e) { return new WebResourceResponse("text/plain","UTF-8",404,"Missing",null,null); }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                String address = request.getUrl().toString();
                if (address.equals(GAME)) return false;
                if (address.equals(HOME)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(HOME))); }
                    catch (ActivityNotFoundException e) {
                        new AlertDialog.Builder(SuperWestActivity.this).setMessage("Nenhum navegador disponível para abrir o Game HUB.").setPositiveButton("OK", null).show();
                    }
                }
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
        if (state == null || browser.restoreState(state) == null) browser.loadUrl(GAME);
    }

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
        if (fullscreen != null) exitFullscreen();
        else if (browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        browser.saveState(state);
    }
}
