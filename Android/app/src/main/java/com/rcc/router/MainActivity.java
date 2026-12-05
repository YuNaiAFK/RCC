package com.rcc.router;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.HttpAuthHandler;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URI;

public final class MainActivity extends Activity {
    private static final String DARK_MODE = "dark_mode";
    private boolean dark;
    private int ink;
    private int accent;
    private int paper;
    private int muted;
    private LinearLayout root;
    private WebView web;
    private AddressHistory history;
    private LoginStore logins;
    private String address = "";

    @Override public void onCreate(Bundle state) {
        dark = appearance().getBoolean(DARK_MODE, false);
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar
                      : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        history = new AddressHistory(this);
        logins = new LoginStore(this);
        ink = dark ? 0xffe9e1ef : 0xff24212a;
        accent = dark ? 0xffd7bdf9 : 0xff63458a;
        paper = dark ? 0xff17141c : 0xfffff7ff;
        muted = dark ? 0xffcbbfd0 : 0xff62586a;
        if (android.os.Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(paper);
        getWindow().setNavigationBarColor(paper);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 :
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if (state != null) address = state.getString("address", "");
        showHome();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("address", address);
        super.onSaveInstanceState(state);
    }

    private SharedPreferences appearance() {
        return getSharedPreferences("appearance", MODE_PRIVATE);
    }

    private int dp(int n) { return Math.round(getResources().getDisplayMetrics().density * n); }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void screen() {
        root = column();
        root.setBackgroundColor(paper);
        if (android.os.Build.VERSION.SDK_INT >= 29) root.setForceDarkAllowed(false);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            }
            return insets;
        });
        setContentView(root);
        root.requestApplyInsets();
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private void add(LinearLayout box, View view, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(gap);
        box.addView(view, params);
    }

    private void showHome() {
        closeWeb();
        screen();
        ScrollView scroll = new ScrollView(this);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, -1));
        LinearLayout content = column();
        content.setPadding(dp(20), dp(16), dp(20), dp(28));
        content.setFocusableInTouchMode(true);
        scroll.addView(content);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label("RCC", 23, accent, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        Switch theme = new Switch(this);
        theme.setText("暗色模式");
        theme.setTextColor(ink);
        theme.setSwitchPadding(dp(8));
        theme.setMinHeight(dp(48));
        theme.setChecked(dark);
        theme.setThumbTintList(new ColorStateList(
                new int[][] { new int[] { android.R.attr.state_checked }, new int[0] },
                new int[] { accent, muted }));
        header.addView(theme, new LinearLayout.LayoutParams(-2, -2));
        add(content, header, 0);
        add(content, label("路由器", 30, ink, true), 14);
        add(content, label("打开局域网内的路由器管理页。", 15, muted, false), 12);
        TextView prompt = label("路由器 IP 地址", 15, ink, true);
        EditText input = new EditText(this);
        input.setId(View.generateViewId());
        prompt.setLabelFor(input.getId());
        add(content, prompt, 24);
        input.setSingleLine();
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setHint("192.168.1.1");
        input.setTextColor(ink);
        input.setHintTextColor(muted);
        input.setBackgroundTintList(ColorStateList.valueOf(accent));
        theme.setOnCheckedChangeListener((button, checked) -> {
            address = input.getText().toString();
            appearance().edit().putBoolean(DARK_MODE, checked).apply();
            recreate();
        });
        input.setText(address);
        add(content, input, 4);
        add(content, label("使用 HTTPS 时，请在 IP 前加 https://。", 14, ink, false), 8);
        Button open = new Button(this);
        open.setText("打开管理页");
        open.setTextColor(dark ? 0xff382354 : Color.WHITE);
        open.setBackground(roundedAction(accent, 22));
        open.setMinHeight(dp(52));
        add(content, open, 22);
        open.setOnClickListener(v -> {
            try {
                URI router = RouterAddress.parse(input.getText().toString());
                address = input.getText().toString().trim();
                history.record(router);
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(input.getWindowToken(), 0);
                showRouter(router);
            } catch (IllegalArgumentException ex) {
                input.setError("请输入有效的 IP 地址");
                input.requestFocus();
            }
        });
        input.setOnEditorActionListener((v, id, event) -> {
            if (id != EditorInfo.IME_ACTION_GO) return false;
            open.performClick();
            return true;
        });
        LinearLayout shortcuts = column();
        add(content, shortcuts, 28);
        renderShortcuts(shortcuts, input, open);
        content.requestFocus();
    }

    private RippleDrawable roundedAction(int fill, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x30ffffff : 0x24000000), shape, null);
    }

    private void renderShortcuts(LinearLayout list, EditText input, Button open) {
        list.removeAllViews();
        JSONArray entries = history.entries();
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(label("最近使用", 21, ink, true), new LinearLayout.LayoutParams(0, -2, 1));
        if (entries.length() != 0) {
            Button clear = new Button(this, null, android.R.attr.borderlessButtonStyle);
            clear.setText("清空");
            clear.setTextColor(accent);
            clear.setOnClickListener(v ->
                new AlertDialog.Builder(this).setTitle("清空最近使用？")
                    .setMessage("会移除快捷按钮和别名，不会删除已保存的登录信息。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("清空", (d, w) -> {
                        history.clear();
                        renderShortcuts(list, input, open);
                    }).show());
            heading.addView(clear);
        }
        add(list, heading, 0);
        if (entries.length() == 0) {
            add(list, label("打开管理页后，这里会出现路由器快捷按钮。", 14, muted, false), 10);
            return;
        }
        for (int i = 0; i < entries.length(); i++) {
            String endpoint = entries.optString(i);
            String alias = history.alias(endpoint);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), 0, dp(4), 0);
            row.setBackground(roundedAction(dark ? 0xff26202f : 0xfff0e7f7, 18));
            Button link = new Button(this, null, android.R.attr.borderlessButtonStyle);
            link.setAllCaps(false);
            link.setText(alias.isEmpty() ? endpoint : alias + "\n" + endpoint);
            link.setTextColor(ink);
            link.setTextSize(15);
            link.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            link.setMinHeight(dp(60));
            link.setPadding(dp(12), dp(8), dp(6), dp(8));
            link.setOnClickListener(v -> {
                input.setText(endpoint);
                open.performClick();
            });
            row.addView(link, new LinearLayout.LayoutParams(0, -2, 1));
            Button edit = new Button(this, null, android.R.attr.borderlessButtonStyle);
            edit.setText("改名");
            edit.setTextColor(accent);
            edit.setContentDescription("修改 " + (alias.isEmpty() ? endpoint : alias) + " 的别名");
            edit.setMinimumWidth(dp(64));
            edit.setOnClickListener(v -> editAlias(endpoint, () -> renderShortcuts(list, input, open)));
            row.addView(edit);
            add(list, row, 8);
        }
    }

    private void editAlias(String endpoint, Runnable refresh) {
        LinearLayout content = column();
        content.setPadding(dp(24), 0, dp(24), 0);
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("例如：客厅路由器");
        name.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(32) });
        name.setText(history.alias(endpoint));
        name.setSelection(name.length());
        content.addView(name);
        new AlertDialog.Builder(this).setTitle("路由器别名")
            .setMessage(endpoint + "\n留空则只显示地址。")
            .setView(content).setNegativeButton("取消", null)
            .setNeutralButton("移除快捷按钮", (d, w) ->
                new AlertDialog.Builder(this).setTitle("移除此快捷按钮？")
                    .setMessage("已保存的登录信息不会删除。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("移除", (confirm, which) -> {
                        history.remove(endpoint);
                        refresh.run();
                    }).show())
            .setPositiveButton("保存", (d, w) -> {
                history.setAlias(endpoint, name.getText().toString().trim());
                refresh.run();
            }).show();
    }

    private void showRouter(URI router) {
        screen();
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), 0, dp(8), 0);
        root.addView(bar);
        Button back = new Button(this);
        back.setText("更换 IP");
        back.setOnClickListener(v -> showHome());
        bar.addView(back);
        TextView target = label(router.getRawAuthority(), 15, ink, true);
        target.setPadding(dp(8), 0, dp(8), 0);
        target.setSingleLine(true);
        target.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        bar.addView(target, new LinearLayout.LayoutParams(0, -2, 1));
        Button refresh = new Button(this);
        refresh.setText("重试");
        bar.addView(refresh);
        Button login = new Button(this);
        login.setText("登录信息");
        login.setOnClickListener(v -> loginOptions(router));
        bar.addView(login);
        TextView status = label("", 14, ink, false);
        status.setPadding(dp(12), dp(6), dp(12), dp(6));
        status.setVisibility(View.GONE);
        root.addView(status);
        web = new WebView(this);
        web.setBackgroundColor(paper);
        if (android.os.Build.VERSION.SDK_INT >= 33)
            web.getSettings().setAlgorithmicDarkeningAllowed(dark);
        web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setLoadWithOverviewMode(true);
        web.getSettings().setUseWideViewPort(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri url = req.getUrl();
                boolean allowed = ("http".equals(url.getScheme()) || "https".equals(url.getScheme()))
                    && sameHost(router.getHost(), url.getHost());
                if (!allowed && req.isForMainFrame()) notice(status, "已拦截跳转：目标不是输入的路由器 IP。");
                return !allowed;
            }

            @Override public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError error) {
                if (req.isForMainFrame() && status.getVisibility() != View.VISIBLE)
                    notice(status, "连接失败。请检查 Wi-Fi、IP 和 HTTP/HTTPS 设置。");
            }

            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
                if (sameHost(router.getHost(), Uri.parse(error.getUrl()).getHost()))
                    notice(status, "HTTPS 证书无法验证，连接已停止。");
            }

            @Override public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler,
                    String host, String realm) {
                if (!sameHost(router.getHost(), host)) handler.cancel();
                else requestCredentials(handler, host);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        refresh.setOnClickListener(v -> {
            status.setVisibility(View.GONE);
            web.loadUrl(router.toString());
        });
        web.loadUrl(router.toString());
    }

    private String currentOrigin(URI router) {
        if (web != null && web.getUrl() != null) {
            try {
                URI current = URI.create(web.getUrl());
                if (sameHost(router.getHost(), current.getHost()))
                    return RouterAddress.origin(current);
            } catch (IllegalArgumentException ignored) { }
        }
        return RouterAddress.origin(router);
    }

    private void loginOptions(URI router) {
        String origin = currentOrigin(router);
        if (!logins.has(origin)) {
            editLogin(origin);
            return;
        }
        new AlertDialog.Builder(this).setTitle("已保存登录信息").setMessage(origin)
            .setPositiveButton("填入网页", (d, w) -> {
                if (origin.startsWith("http://")) {
                    new AlertDialog.Builder(this).setTitle("在 HTTP 页面填入？")
                        .setMessage("HTTP 不加密。请确认这是可信局域网中的路由器。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("填入", (dd, ww) -> fillForm(origin)).show();
                } else fillForm(origin);
            })
            .setNeutralButton("更新", (d, w) -> editLogin(origin))
            .setNegativeButton("删除", (d, w) ->
                new AlertDialog.Builder(this).setTitle("删除此地址的登录信息？")
                    .setMessage(origin).setNegativeButton("取消", null)
                    .setPositiveButton("删除", (confirm, which) -> {
                        logins.remove(origin);
                        message("已删除登录信息");
                    }).show())
            .show();
    }

    private void editLogin(String origin) {
        LinearLayout fields = column();
        fields.setPadding(dp(24), 0, dp(24), 0);
        fields.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        EditText user = new EditText(this);
        user.setSingleLine();
        user.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        user.setHint("管理用户名");
        user.setSaveEnabled(false);
        if (logins.has(origin)) {
            try { user.setText(logins.read(origin)[0]); }
            catch (Exception ignored) { }
        }
        fields.addView(user);
        EditText password = new EditText(this);
        password.setSingleLine();
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("管理密码");
        password.setSaveEnabled(false);
        fields.addView(password);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("保存登录信息")
            .setMessage(origin + "\n账号和密码只加密保存在这台手机。")
            .setView(fields).setNegativeButton("取消", null)
            .setPositiveButton("保存", null).create();
        if (dialog.getWindow() != null)
            dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (user.length() == 0) { user.setError("请输入用户名"); return; }
            if (password.length() == 0) { password.setError("请输入密码"); return; }
            try {
                logins.save(origin, user.getText().toString(), password.getText().toString());
                password.getText().clear();
                dialog.dismiss();
                message("已保存，下次可从「登录信息」填入");
            } catch (Exception ignored) {
                message("无法加密保存，请稍后重试");
            }
        }));
        dialog.show();
    }

    private void fillForm(String origin) {
        WebView page = web;
        if (page == null) return;
        String[] login;
        try { login = logins.read(origin); }
        catch (Exception ignored) { message("无法读取，请重新保存登录信息"); return; }
        // Recheck the active document at execution time, including after redirects.
        String script = "(function(o,u,p){"
            + "if(this.location.origin!==o)return 'origin';"
            + "const visible=e=>!e.disabled&&!e.readOnly&&e.getClientRects().length>0;"
            + "const pw=[...document.querySelectorAll('input[type=password]')].filter(visible);"
            + "if(pw.length!==1||pw[0].autocomplete==='new-password')return 'form';"
            + "const q=pw[0],f=q.form;"
            + "if(f&&new URL(f.action,location.href).origin!==location.origin)return 'origin';"
            + "const candidates=Array.from(f?f.elements:document.querySelectorAll('input')).filter(e=>"
            + "e instanceof HTMLInputElement&&/^(text|email|tel|number)$/.test(e.type)&&visible(e));"
            + "const tagged=candidates.filter(e=>e.autocomplete==='username');"
            + "const named=candidates.filter(e=>/user|login|account|admin|name/i.test(e.name+' '+e.id));"
            + "const a=tagged.length===1?tagged[0]:named.length===1?named[0]:candidates.length===1?candidates[0]:null;"
            + "if(!a)return 'form';"
            + "const set=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;"
            + "set.call(a,u);set.call(q,p);"
            + "for(const e of [a,q])for(const n of ['input','change'])e.dispatchEvent(new Event(n,{bubbles:true}));"
            + "return 'ok';})(" + JSONObject.quote(origin) + "," + JSONObject.quote(login[0])
            + "," + JSONObject.quote(login[1]) + ")";
        page.evaluateJavascript(script, result -> {
            if (page != web) return;
            if ("\"ok\"".equals(result)) message("已填入，请确认后点击网页上的登录");
            else if ("\"origin\"".equals(result)) message("网页或表单地址不匹配，未填入");
            else message("未找到可填入的登录表单");
        });
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private boolean sameHost(String expected, String actual) {
        return actual != null && expected.replace("[", "").replace("]", "")
            .equalsIgnoreCase(actual.replace("[", "").replace("]", ""));
    }

    private void notice(TextView status, String message) {
        status.setText(message);
        status.setVisibility(View.VISIBLE);
    }

    private void requestCredentials(HttpAuthHandler handler, String host) {
        LinearLayout fields = column();
        fields.setPadding(dp(24), 0, dp(24), 0);
        EditText user = new EditText(this);
        user.setSingleLine();
        user.setHint("管理用户名");
        fields.addView(user);
        EditText password = new EditText(this);
        password.setSingleLine();
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("管理密码");
        fields.addView(password);
        fields.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        new AlertDialog.Builder(this).setTitle("登录 " + host)
            .setView(fields).setNegativeButton("取消", (d, w) -> handler.cancel())
            .setPositiveButton("登录", (d, w) -> handler.proceed(
                user.getText().toString(), password.getText().toString()))
            .setOnCancelListener(d -> handler.cancel()).show();
    }

    private void closeWeb() {
        if (web == null) return;
        root.removeView(web);
        web.stopLoading();
        web.destroy();
        web = null;
    }

    @Override public void onBackPressed() {
        if (web == null) super.onBackPressed();
        else if (web.canGoBack()) web.goBack();
        else showHome();
    }

    @Override protected void onDestroy() {
        closeWeb();
        super.onDestroy();
    }
}
