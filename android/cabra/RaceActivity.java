package br.com.cabramacho.naestrada;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebView;

public final class RaceActivity extends Activity {
    private WebView game;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        game = new WebView(this);
        game.getSettings().setJavaScriptEnabled(true);
        game.getSettings().setDomStorageEnabled(true);
        game.getSettings().setAllowContentAccess(false);
        game.getSettings().setAllowFileAccess(false);
        game.getSettings().setBlockNetworkLoads(true);
        setContentView(game);
        game.loadUrl("file:///android_asset/index.html");
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override protected void onPause() {
        game.evaluateJavascript("if(typeof pause==='function')pause()", null);
        game.onPause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        if (game != null) game.onResume();
    }
    @Override public void onBackPressed() {
        game.evaluateJavascript("(function(){if(typeof run!=='undefined' && run){if(run.status==='racing')pause();else if(run.status==='paused')leave();return true}if(!document.getElementById('picker').hidden){home();return true}return false})()", new android.webkit.ValueCallback<String>() { public void onReceiveValue(String value) {
            if (!"true".equals(value)) finish(); }
        });
    }
}

