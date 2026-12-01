package com.zakariaechelle.backoffice;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String PREFS = "zc_backoffice_prefs";
    private static final String KEY_URL = "server_url";
    private static final int FILE_REQ = 101;

    private WebView webView;
    private LinearLayout setupPane;
    private EditText urlInput;
    private TextView statusText;
    private ValueCallback<Uri[]> fileCallback;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));

        // Compact top bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor("#111827"));
        int pad = dp(10);
        topBar.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("ZC Back Office");
        title.setTextColor(Color.WHITE);
        title.setTextSize(15f);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topBar.addView(title, titleLp);

        Button reloadBtn = makeBtn("Reload", "#1E293B");
        reloadBtn.setOnClickListener(v -> {
            if (webView.getVisibility() == View.VISIBLE) webView.reload();
        });
        topBar.addView(reloadBtn);

        Button serverBtn = makeBtn("Server", "#2563EB");
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.leftMargin = dp(8);
        serverBtn.setLayoutParams(sLp);
        serverBtn.setOnClickListener(v -> promptServerUrl());
        topBar.addView(serverBtn);

        root.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Setup pane (shown when no URL saved or connection fails)
        setupPane = new LinearLayout(this);
        setupPane.setOrientation(LinearLayout.VERTICAL);
        setupPane.setGravity(Gravity.CENTER);
        int sp = dp(24);
        setupPane.setPadding(sp, sp, sp, sp);

        TextView help = new TextView(this);
        help.setText("Start \"Portfolio Back Office (Phone LAN)\" on your PC, then paste the Phone URL printed in the terminal (e.g. http://192.168.1.25:3333/?t=...)");
        help.setTextColor(Color.parseColor("#CBD5E1"));
        help.setTextSize(14f);
        setupPane.addView(help);

        urlInput = new EditText(this);
        urlInput.setHint("http://192.168.1.X:3333/?t=TOKEN");
        urlInput.setTextColor(Color.WHITE);
        urlInput.setHintTextColor(Color.parseColor("#64748B"));
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setBackgroundColor(Color.parseColor("#1E293B"));
        urlInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inLp.topMargin = dp(16);
        setupPane.addView(urlInput, inLp);

        statusText = new TextView(this);
        statusText.setTextColor(Color.parseColor("#F87171"));
        statusText.setTextSize(13f);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(10);
        setupPane.addView(statusText, stLp);

        Button connectBtn = makeBtn("Connect to Back Office", "#2563EB");
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = dp(16);
        connectBtn.setOnClickListener(v -> connectTo(urlInput.getText().toString().trim()));
        setupPane.addView(connectBtn, cLp);

        root.addView(setupPane, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // WebView
        webView = new WebView(this);
        webView.setVisibility(View.GONE);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    statusText.setText("Connection failed: " + error.getDescription() + ". Make sure your phone and PC are on the same Wi-Fi and LAN mode is running.");
                    showSetup();
                }
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    startActivityForResult(params.createIntent(), FILE_REQ);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        root.addView(webView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        String saved = prefs.getString(KEY_URL, "");
        if (!saved.isEmpty()) {
            urlInput.setText(saved);
            connectTo(saved);
        } else {
            showSetup();
        }
    }

    private void connectTo(String url) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            statusText.setText("URL must start with http:// or https://");
            showSetup();
            return;
        }
        statusText.setText("");
        prefs.edit().putString(KEY_URL, url).apply();
        setupPane.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        webView.loadUrl(url);
    }

    private void showSetup() {
        webView.setVisibility(View.GONE);
        setupPane.setVisibility(View.VISIBLE);
    }

    private void promptServerUrl() {
        EditText input = new EditText(this);
        input.setText(prefs.getString(KEY_URL, "http://192.168.1."));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        new AlertDialog.Builder(this)
            .setTitle("Back Office Server URL")
            .setMessage("Paste the Phone URL from start-admin-lan.bat")
            .setView(input)
            .setPositiveButton("Connect", (d, w) -> connectTo(input.getText().toString().trim()))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_REQ && fileCallback != null) {
            Uri[] res = (resultCode == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{data.getData()} : null;
            fileCallback.onReceiveValue(res);
            fileCallback = null;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (webView.getVisibility() == View.VISIBLE && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    private Button makeBtn(String label, String hex) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor(hex));
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
