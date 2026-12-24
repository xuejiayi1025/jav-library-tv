package com.javlibrary.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String DEFAULT_URL = "http://192.168.31.89:8899/?tv=1";
    private WebView web;
    private SharedPreferences pref;
    private String server;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_main);
        pref = getSharedPreferences("tv", Context.MODE_PRIVATE);
        server = pref.getString("server", "");

        web = findViewById(R.id.web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportZoom(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.startsWith("http://") || url.startsWith("https://")) { v.loadUrl(url); return true; }
                return true;
            }
            @Override public void onReceivedError(WebView v, int code, String desc, String url) {
                if (url != null && url.startsWith("http"))
                    Toast.makeText(MainActivity.this, "无法连接片库，请检查服务器地址与局域网", Toast.LENGTH_LONG).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.setFocusable(true);
        web.requestFocus();

        if (server.isEmpty()) askServer();
        else load(server);
    }

    private void load(String base) {
        String url = base.trim();
        if (url.isEmpty()) url = DEFAULT_URL;
        if (!url.contains("?")) url += "?";
        if (!url.contains("tv=1")) url += (url.endsWith("?") ? "" : "&") + "tv=1";
        server = url;
        pref.edit().putString("server", url).apply();
        web.loadUrl(url);
    }

    private void askServer() {
        final EditText input = new EditText(this);
        input.setText(server.isEmpty() ? DEFAULT_URL : server);
        input.setSingleLine(true);
        input.setHint(R.string.server_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.server_title)
                .setView(input)
                .setCancelable(false)
                .setPositiveButton(R.string.ok, (d, w) -> load(input.getText().toString()))
                .setNegativeButton(R.string.cancel, (d, w) -> { if (server.isEmpty()) finish(); })
                .show();
    }

    // 遥控器按键：方向键与 OK 交给网页；返回键先关网页弹窗，再退出
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent e) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            web.evaluateJavascript(
                "(function(){var d=document.querySelector('dialog[open]');if(d){d.close();return 1;}" +
                "var v=document.querySelector('#player video');if(v&&!v.paused){v.pause();}" +
                "return 0;})()",
                value -> { if (!"\"1\"".equals(value)) finish(); });
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SETTINGS) {
            askServer();
            return true;
        }
        // 方向键与 OK 交给 WebView 默认处理：会向网页派发 keydown，并点击聚焦元素
        return super.onKeyDown(keyCode, e);
    }

    @Override protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
