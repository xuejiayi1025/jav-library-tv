package com.javlibrary.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String DEFAULT_URL = "http://192.168.31.89:8899/";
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
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportZoom(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        web.addJavascriptInterface(new Bridge(), "JavTV");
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

    // 网页点播放时调用：交给电视盒子的系统播放器全屏播放，绕开 WebView 解码
    private class Bridge {
        @JavascriptInterface
        public void play(String code) {
            runOnUiThread(() -> {
                try {
                    String base = server == null ? DEFAULT_URL : server;
                    if (!base.endsWith("/")) base += "/";
                    String url = base + "watch/" + Uri.encode(code);
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(Uri.parse(url), "video/*");
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "未找到可用的视频播放器，请安装播放器后再试", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void load(String base) {
        String url = base.trim();
        if (url.isEmpty()) url = DEFAULT_URL;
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

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent e) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            web.evaluateJavascript(
                "(function(){var d=document.querySelector('dialog[open]');if(d){d.close();return 1;}" +
                "return 0;})()",
                value -> { if (!"\"1\"".equals(value)) finish(); });
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SETTINGS) {
            askServer();
            return true;
        }
        return super.onKeyDown(keyCode, e);
    }

    @Override protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
