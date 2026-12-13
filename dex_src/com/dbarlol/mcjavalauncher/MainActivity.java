package com.dbarlol.mcjavalauncher;








import java.io.IOException;
import java.net.SocketException;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import android.widget.Toast;
import android.content.Context;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    // Replace with your Azure / Entra app registration Client ID
    private static final String CLIENT_ID = "af7ab195-dab0-452b-bd68-b1e1cfb57b38";
    private static final String TENANT = "consumers";
    private static final String SCOPE = "XboxLive.signin offline_access";

    private TextView statusBox;
    private EditText usernameInput;
    private EditText versionInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {

        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                java.io.StringWriter sw = new java.io.StringWriter();
                e.printStackTrace(new java.io.PrintWriter(sw));
                java.io.File dir = new java.io.File("/sdcard/Android/media/com.dbarlol.mcjavalauncher");
                if (!dir.exists()) dir.mkdirs();
                java.io.File out = new java.io.File(dir, "crash.txt");
                java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                fos.write(sw.toString().getBytes("UTF-8"));
                fos.close();
            } catch (Exception ignored) {
            }
        });


        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#121212"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Minecraft java launcher for android");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView userLabel = new TextView(this);
        userLabel.setText("Player Name");
        userLabel.setTextColor(Color.parseColor("#E0E0E0"));
        root.addView(userLabel);

        usernameInput = new EditText(this);
        usernameInput.setHint("Enter username");
        usernameInput.setText("Player");
        usernameInput.setTextColor(Color.WHITE);
        usernameInput.setHintTextColor(Color.parseColor("#777777"));
        usernameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        inputLp.topMargin = pad / 4;
        inputLp.bottomMargin = (int) (pad * 0.75);
        root.addView(usernameInput, inputLp);

        TextView verLabel = new TextView(this);
        verLabel.setText("Target Version / Profile");
        verLabel.setTextColor(Color.parseColor("#E0E0E0"));
        root.addView(verLabel);

        versionInput = new EditText(this);
        versionInput.setHint("e.g. 1.20.4");
        versionInput.setText("1.20.4");
        versionInput.setTextColor(Color.WHITE);
        versionInput.setHintTextColor(Color.parseColor("#777777"));
        versionInput.setInputType(InputType.TYPE_CLASS_TEXT);
        root.addView(versionInput, inputLp);

        Button msLoginBtn = new Button(this);
        msLoginBtn.setText("Microsoft Login");
        msLoginBtn.setBackgroundColor(Color.parseColor("#1565C0"));
        msLoginBtn.setTextColor(Color.WHITE);
        msLoginBtn.setTypeface(Typeface.DEFAULT_BOLD);
        msLoginBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams msBtnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        msBtnLp.topMargin = pad / 2;
        msBtnLp.bottomMargin = pad / 2;
        msLoginBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startMicrosoftDeviceLogin();
            }
        });
        root.addView(msLoginBtn, msBtnLp);

        Button launchBtn = new Button(this);
        refreshLaunchButtonLabel(launchBtn); // new Button(this););
        launchBtn.setText("Launch");
        launchBtn.setBackgroundColor(Color.parseColor("#2E7D32"));
        launchBtn.setTextColor(Color.WHITE);
        launchBtn.setTypeface(Typeface.DEFAULT_BOLD);
        launchBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.bottomMargin = pad;
        launchBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String user = usernameInput.getText().toString().trim();
                String ver = versionInput.getText().toString().trim();
                if (user.isEmpty()) user = "Player";
                if (ver.isEmpty()) ver = "default";
                setStatus(
                        "Status: Preparing launch...\n"
                        + "User: " + user + "\n"
                        + "Version: " + ver + "\n"
                        + "Next: hook runtime / native loader here."
                );
            }
        });
        root.addView(launchBtn, btnLp);

        statusBox = new TextView(this);
        statusBox.setTextIsSelectable(true);
        statusBox.setText("Status: Ready.");
        copyDeviceCodeIfPresent("Status: Ready.");
        statusBox.setTextColor(Color.parseColor("#81C784"));
        statusBox.setTypeface(Typeface.MONOSPACE);
        statusBox.setTextSize(13f);
        int boxPad = (int) (12 * getResources().getDisplayMetrics().density);
        statusBox.setPadding(boxPad, boxPad, boxPad, boxPad);
        statusBox.setBackgroundColor(Color.parseColor("#1E1E1E"));
        root.addView(statusBox);

        scrollView.addView(root);
        setContentView(scrollView);
    }

    private void setStatus(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                statusBox.setText(msg);
        copyDeviceCodeIfPresent(msg);
            }
        });
    }

    private void startMicrosoftDeviceLogin() {
        if ("YOUR_MICROSOFT_CLIENT_ID".equals(CLIENT_ID)) {
            setStatus(
                    "Status: Missing Client ID.\n"
                    + "Set CLIENT_ID in MainActivity.java to your Azure app ID."
            );
            return;
        }

        setStatus("Status: Requesting Microsoft device code...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String deviceEndpoint = "https://login.microsoftonline.com/"
                            + TENANT + "/oauth2/v2.0/devicecode";
                    String postData = "client_id=" + enc(CLIENT_ID)
                            + "&scope=" + enc(SCOPE);

                    String respText = postForm(deviceEndpoint, postData);
                    JSONObject dc = new JSONObject(respText);

                    final String userCode = dc.optString("user_code", "");
                    final String verifyUri = dc.optString("verification_uri",
                            "https://www.microsoft.com/link");
                    final String deviceCode = dc.optString("device_code", "");
                    int intervalSec = dc.optInt("interval", 5);
                    int expiresIn = dc.optInt("expires_in", 300);

                    if (deviceCode.isEmpty() || userCode.isEmpty()) {
                        setStatus("Status: Device code error:\n" + respText);
                        return;
                    }

                    setStatus(
                            "Status: Open in browser:\n"
                            + verifyUri + "\n"
                            + "Code: " + userCode + "\n"
                            + "Waiting for sign-in..."
                    );

                    String tokenEndpoint = "https://login.microsoftonline.com/"
                            + TENANT + "/oauth2/v2.0/token";
                    String tokenBody = "grant_type=" + enc("urn:ietf:params:oauth:grant-type:device_code")
                            + "&client_id=" + enc(CLIENT_ID)
                            + "&device_code=" + enc(deviceCode);

                    long deadline = System.currentTimeMillis() + (expiresIn * 1000L);
                    while (System.currentTimeMillis() < deadline) {
                        Thread.sleep(Math.max(2, intervalSec) * 1000L);
                        String tokResp = postForm(tokenEndpoint, tokenBody);
                        JSONObject tokJson = new JSONObject(tokResp);

                        if (tokJson.has("access_token")) {
                            String accessToken = tokJson.getString("access_token");
                            int len = accessToken.length();
                            setStatus(
                                    "Status: Microsoft token received!\n"
                                    + "Token length: " + len + " chars\n"
                                    + "Ready for Xbox / profile exchange."
                            );
                            exchangeMicrosoftForMinecraftToken(accessToken);
                return;
                        }

                        String err = tokJson.optString("error", "unknown_error");
                        if ("authorization_pending".equals(err)) {
                            continue;
                        } else if ("slow_down".equals(err)) {
                            intervalSec += 5;
                        } else {
                            String desc = tokJson.optString("error_description", tokResp);
                            setStatus("Status: Auth stopped (" + err + "):\n" + desc);
                            return;
                        }
                    }

                    setStatus("Status: Device code expired. Tap Microsoft Login again.");
                } catch (Exception e) {
                    setStatus("Status: Login failed:\n" + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
            }
        }).start();
    }

    private static String enc(String s) throws Exception {
        return URLEncoder.encode(s, StandardCharsets.UTF_8.name());
    }

    private static String postForm(String urlStr, String body) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

        byte[] outBytes = body.getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(outBytes.length);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(outBytes);
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }
        }
        conn.disconnect();
        return sb.toString();
    }

    private void copyDeviceCodeIfPresent(Object textObj) {
        if (textObj == null) return;
        String text = String.valueOf(textObj);
        Matcher m = Pattern.compile("\"user_code\"\s*:\s*\"([^\"]+)\"").matcher(text);
        if (m.find()) {
            copyCodeToClipboard(m.group(1));
        }
    }

    private void copyCodeToClipboard(String code) {
        if (code == null || code.isEmpty()) return;
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("Device Code", code);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Copied code: " + code, Toast.LENGTH_SHORT).show();
        }
    }

    private String httpRequestWithRetry(String stepName, String method, String urlStr, String body, String contentType, String bearerToken) throws IOException {
        IOException lastEx = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setUseCaches(false);
                conn.setRequestProperty("Connection", "close");
                if (contentType != null) {
                    conn.setRequestProperty("Content-Type", contentType);
                }
                if (bearerToken != null && !bearerToken.isEmpty()) {
                    conn.setRequestProperty("Authorization", bearerToken);
                }
                if (body != null && ("POST".equals(method) || "PUT".equals(method))) {
                    conn.setDoOutput(true);
                    byte[] out = body.getBytes(StandardCharsets.UTF_8);
                    conn.setFixedLengthStreamingMode(out.length);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(out);
                        os.flush();
                    }
                }
                int code = conn.getResponseCode();
                InputStream stream = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                StringBuilder sb = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                    }
                }
                if (code < 200 || code >= 300) {
                    throw new IOException("[" + stepName + "] HTTP " + code + ": " + sb.toString());
                }
                return sb.toString();
            } catch (SocketException se) {
                lastEx = new IOException("[" + stepName + " attempt " + attempt + "] " + se.getMessage(), se);
                if (attempt < 2) {
                    try {
                        Thread.sleep(800L);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw lastEx;
                    }
                }
            } catch (IOException ioe) {
                throw new IOException("[" + stepName + "] " + ioe.getMessage(), ioe);
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        throw lastEx;
    }

    private boolean isMicrosoftLoggedIn = false;
    private String mcAccessToken = null;
    private String mcProfileName = null;
    private String mcProfileUuid = null;

    private void refreshLaunchButtonLabel(android.widget.Button launchBtn) {
        if (launchBtn == null) return;
        launchBtn.setText("LAUNCH");
    }

    private String getTargetVersionText(android.widget.EditText verField) {
        if (verField != null && verField.getText() != null) {
            String raw = verField.getText().toString().trim();
            if (!raw.isEmpty()) return raw;
        }
        return "1.20.4";
    }

    private void openMicrosoftLoginWebView(String authUrl, String redirectUri) {
        android.webkit.WebView webView = new android.webkit.WebView(this);
        android.webkit.WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Microsoft Login")
                .setView(webView)
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .create();

        webView.setWebViewClient(new android.webkit.WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(android.webkit.WebView view, String url) {
                if (url != null && url.startsWith(redirectUri)) {
                    dialog.dismiss();
                    handleAuthRedirectUrl(url);
                    return true;
                }
                return false;
            }
        });

        dialog.show();
        webView.loadUrl(authUrl);
    }

    private void handleAuthRedirectUrl(String redirectUrl) {
        // TODO: extract code/token from redirectUrl and run Xbox/Minecraft token exchange off the UI thread
    }


    private void startDeviceCodeLogin(final String clientId, final String scope) {
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode");
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                String body = "client_id=" + java.net.URLEncoder.encode(clientId, "UTF-8")
                        + "&scope=" + java.net.URLEncoder.encode(scope, "UTF-8");
                byte[] out = body.getBytes("UTF-8");
                conn.getOutputStream().write(out);

                int code = conn.getResponseCode();
                java.io.InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String resp = readAllStream(is);
                conn.disconnect();

                if (code < 200 || code >= 300) {
                    postLoginStatus("Device code error (" + code + "): " + resp);
                    return;
                }

                org.json.JSONObject json = new org.json.JSONObject(resp);
                final String userCode = json.optString("user_code", "");
                final String verifyUri = json.optString("verification_uri", "https://microsoft.com/link");
                final String deviceCode = json.optString("device_code", "");
                final int intervalSec = Math.max(2, json.optInt("interval", 5));

                postLoginStatus("Go to " + verifyUri + " and enter code: " + userCode);
                pollDeviceToken(clientId, deviceCode, intervalSec);
            } catch (Exception e) {
                postLoginStatus("Device code start failed: " + e.getMessage());
            }
        }).start();
    }

    private void pollDeviceToken(final String clientId, final String deviceCode, final int intervalSec) {
        for (int attempt = 0; attempt < 60; attempt++) {
            try {
                Thread.sleep(intervalSec * 1000L);
                java.net.URL url = new java.net.URL("https://login.microsoftonline.com/consumers/oauth2/v2.0/token");
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                String body = "grant_type=" + java.net.URLEncoder.encode("urn:ietf:params:oauth:grant-type:device_code", "UTF-8")
                        + "&client_id=" + java.net.URLEncoder.encode(clientId, "UTF-8")
                        + "&device_code=" + java.net.URLEncoder.encode(deviceCode, "UTF-8");
                conn.getOutputStream().write(body.getBytes("UTF-8"));

                int code = conn.getResponseCode();
                java.io.InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String resp = readAllStream(is);
                conn.disconnect();

                org.json.JSONObject json = new org.json.JSONObject(resp);
                if (json.has("access_token")) {
                    postLoginStatus("Microsoft token acquired.");
                    return;
                }
                String err = json.optString("error", "");
                if (!"authorization_pending".equals(err) && !"slow_down".equals(err)) {
                    postLoginStatus("Auth error: " + (err.isEmpty() ? resp : err));
                    return;
                }
            } catch (java.net.SocketException se) {
                // Retry on transient socket abort while polling
            } catch (Exception e) {
                postLoginStatus("Poll error: " + e.getMessage());
                return;
            }
        }
        postLoginStatus("Login timed out waiting for code entry.");
    }

    private String readAllStream(java.io.InputStream is) throws java.io.IOException {
        if (is == null) return "";
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(is, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line);
        }
        br.close();
        return sb.toString();
    }

    private void postLoginStatus(final String msg) {
        setStatus(msg);
    }


    private void fetchAndShowJavaUsername(final String mcAccessToken) {
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL("https://api.minecraftservices.com/minecraft/profile");
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Authorization", "Bearer " + mcAccessToken);

                int code = conn.getResponseCode();
                java.io.InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String resp = readAllStream(is);
                conn.disconnect();

                if (code >= 200 && code < 300) {
                    org.json.JSONObject json = new org.json.JSONObject(resp);
                    String javaName = json.optString("name", "");
                    if (!javaName.isEmpty()) {
                        setLoggedInUser(javaName);
                        return;
                    }
                }
                postLoginStatus("Profile lookup failed (" + code + ")");
            } catch (Exception e) {
                postLoginStatus("Profile error: " + e.getMessage());
            }
        }).start();
    }


    private void exchangeMicrosoftForMinecraftToken(final String msAccessToken) {
        new Thread(() -> {
            try {
                if (msAccessToken == null || msAccessToken.trim().isEmpty()) {
                    setStatus("Status: Missing Microsoft access token.");
                    return;
                }

                setStatus("Status: Exchanging Microsoft token with Xbox Live...");
                org.json.JSONObject xblReq = new org.json.JSONObject();
                org.json.JSONObject xblProps = new org.json.JSONObject();
                xblProps.put("AuthMethod", "RPS");
                xblProps.put("SiteName", "user.auth.xboxlive.com");
                xblProps.put("RpsTicket", "d=" + msAccessToken.trim());
                xblReq.put("Properties", xblProps);
                xblReq.put("RelyingParty", "http://auth.xboxlive.com");
                xblReq.put("TokenType", "JWT");

                String xblResp = postJson("https://user.auth.xboxlive.com/user/authenticate", xblReq.toString());
                org.json.JSONObject xblJson = new org.json.JSONObject(xblResp);
                String xblToken = xblJson.optString("Token", "");
                org.json.JSONObject xblDisplay = xblJson.optJSONObject("DisplayClaims");
                org.json.JSONArray xuiArr = (xblDisplay != null) ? xblDisplay.optJSONArray("xui") : null;
                String uhs = (xuiArr != null && xuiArr.length() > 0)
                        ? xuiArr.getJSONObject(0).optString("uhs", "")
                        : "";

                if (xblToken.isEmpty() || uhs.isEmpty()) {
                    setStatus("Status: Xbox Live auth missing token/uhs.");
                    return;
                }

                setStatus("Status: Requesting XSTS token...");
                org.json.JSONObject xstsReq = new org.json.JSONObject();
                org.json.JSONObject xstsProps = new org.json.JSONObject();
                xstsProps.put("SandboxId", "RETAIL");
                xstsProps.put("UserTokens", new org.json.JSONArray().put(xblToken));
                xstsReq.put("Properties", xstsProps);
                xstsReq.put("RelyingParty", "rp://api.minecraftservices.com/");
                xstsReq.put("TokenType", "JWT");

                String xstsResp = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsReq.toString());
                org.json.JSONObject xstsJson = new org.json.JSONObject(xstsResp);
                String xstsToken = xstsJson.optString("Token", "");

                if (xstsToken.isEmpty()) {
                    setStatus("Status: XSTS auth missing token.");
                    return;
                }

                setStatus("Status: Logging into Minecraft services...");
                org.json.JSONObject mcReq = new org.json.JSONObject();
                mcReq.put("identityToken", "XBL3.0 x=" + uhs + ";" + xstsToken);

                String mcResp = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mcReq.toString());
                org.json.JSONObject mcJson = new org.json.JSONObject(mcResp);
                String mcAccessToken = mcJson.optString("access_token", "");

                if (mcAccessToken.isEmpty()) {
                    setStatus("Status: Minecraft auth missing access_token.");
                    return;
                }

                setStatus("Status: Fetching Minecraft Java profile...");
                fetchAndShowJavaUsername(mcAccessToken);
            } catch (Exception e) {
                setStatus("Status: Token exchange failed:\n" + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }).start();
    }

    private String postJson(final String endpoint, final String jsonBody) throws Exception {
        java.net.URL url = new java.net.URL(endpoint);
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");

        byte[] out = jsonBody.getBytes("UTF-8");
        conn.getOutputStream().write(out);

        int code = conn.getResponseCode();
        java.io.InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String resp = readAllStream(is);
        conn.disconnect();

        if (code < 200 || code >= 300) {
            throw new java.io.IOException("HTTP " + code + ": " + resp);
        }
        return resp;
    }


        } catch (Throwable t) {
            try {
                java.io.StringWriter sw = new java.io.StringWriter();
                t.printStackTrace(new java.io.PrintWriter(sw));
                java.io.File f1 = new java.io.File(getFilesDir(), "mc_crash.txt");
                java.io.FileOutputStream o1 = new java.io.FileOutputStream(f1);
                o1.write(sw.toString().getBytes("UTF-8"));
                o1.close();
                java.io.File f2 = new java.io.File("/sdcard/Download/mc_crash.txt");
                java.io.FileOutputStream o2 = new java.io.FileOutputStream(f2);
                o2.write(sw.toString().getBytes("UTF-8"));
                o2.close();
            } catch (Exception ignored) {
            }
        }
    }
