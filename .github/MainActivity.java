package com.babueg.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final String BG = "#10131C";
    private final String PANEL = "#1A2030";
    private final String ACCENT = "#7C5CFC";
    private final String TEXT = "#F4F5FA";
    private final String MUTED = "#AAB1C5";

    private SharedPreferences prefs;
    private ExecutorService executor;
    private LinearLayout root, chatContainer;
    private ScrollView chatScroll;
    private EditText promptInput, codeEditor;
    private TextView statusView;
    private String conversation = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("babueg_settings", MODE_PRIVATE);
        executor = Executors.newSingleThreadExecutor();
        buildUi();
        addMessage("BAbueg AI", "Welcome! I can help create, explain, debug, and improve HTML, CSS, JavaScript, and website projects. Add your AI API settings to begin.");
    }

    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }

    private TextView label(String s, int size, String color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.parseColor(color));
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s); b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor(ACCENT)));
        return b;
    }

    private EditText edit(String hint, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setHintTextColor(Color.parseColor("#7F879B"));
        e.setTextColor(Color.WHITE); e.setTextSize(14);
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#68718A")));
        if (multiline) {
            e.setSingleLine(false);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setMinLines(7);
        }
        return e;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void buildUi() {
        root = vertical();
        root.setBackgroundColor(Color.parseColor(BG));
        root.setPadding(dp(14), dp(12), dp(14), dp(12));
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("BAbueg AI", 24, TEXT, true);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        Button settings = button("⚙ Settings");
        settings.setOnClickListener(v -> showSettings());
        header.addView(settings);
        root.addView(header);

        TextView tagline = label("YOUR AI WEBSITE DEVELOPER", 11, MUTED, true);
        tagline.setPadding(0, dp(2), 0, dp(10));
        root.addView(tagline);

        statusView = label("AI not connected • Configure API settings", 12, "#F5C76B", false);
        statusView.setPadding(dp(10), dp(8), dp(10), dp(8));
        statusView.setBackgroundColor(Color.parseColor(PANEL));
        root.addView(statusView);

        root.addView(label("AI WORKSPACE", 12, MUTED, true));
        chatScroll = new ScrollView(this);
        chatContainer = vertical();
        chatContainer.setPadding(dp(10), dp(10), dp(10), dp(10));
        chatScroll.addView(chatContainer);
        LinearLayout.LayoutParams chatLp = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        chatLp.topMargin = dp(6); chatLp.bottomMargin = dp(8);
        chatScroll.setBackgroundColor(Color.parseColor(PANEL));
        root.addView(chatScroll, chatLp);

        root.addView(label("WEBSITE CODE EDITOR", 12, MUTED, true));
        codeEditor = edit("Paste or write your HTML / CSS / JavaScript here...", true);
        codeEditor.setTypeface(Typeface.MONOSPACE);
        codeEditor.setTextSize(12);
        codeEditor.setBackgroundColor(Color.parseColor("#090C13"));
        LinearLayout.LayoutParams codeLp = new LinearLayout.LayoutParams(-1, dp(150));
        codeLp.topMargin = dp(5);
        root.addView(codeEditor, codeLp);

        LinearLayout codeButtons = new LinearLayout(this);
        Button copy = button("Copy code");
        copy.setOnClickListener(v -> copyCode());
        Button share = button("Export / Share");
        share.setOnClickListener(v -> shareCode());
        codeButtons.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        codeButtons.addView(share, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(codeButtons);

        promptInput = edit("Describe what you want to build or fix...", true);
        promptInput.setMinLines(2); promptInput.setMaxLines(4);
        LinearLayout.LayoutParams promptLp = new LinearLayout.LayoutParams(-1, dp(78));
        promptLp.topMargin = dp(8);
        root.addView(promptInput, promptLp);

        Button send = button("Send to BAbueg AI");
        send.setOnClickListener(v -> sendPrompt());
        LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(-1, dp(48));
        sendLp.topMargin = dp(5);
        root.addView(send, sendLp);

        TextView foot = label("Tip: Connect an API key in Settings. Your key stays on this device; use only a key you are authorized to use.", 10, MUTED, false);
        foot.setPadding(0, dp(8), 0, 0);
        root.addView(foot);
    }

    private void addMessage(String who, String message) {
        TextView t = label(who + "\n" + message, 13, TEXT, false);
        t.setPadding(dp(10), dp(9), dp(10), dp(9));
        t.setBackgroundColor(Color.parseColor("#252D40"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        chatContainer.addView(t, lp);
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void showSettings() {
        LinearLayout box = vertical();
        box.setPadding(dp(8), dp(4), dp(8), dp(4));
        EditText endpoint = edit("API endpoint", false);
        endpoint.setText(prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions"));
        EditText model = edit("Model name", false);
        model.setText(prefs.getString("model", "gpt-4o-mini"));
        EditText key = edit("API key", false);
        key.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD );
        key.setText(prefs.getString("key", ""));
        box.addView(label("OpenAI-compatible Chat Completions API", 13, TEXT, true));
        box.addView(endpoint); box.addView(model); box.addView(key);
        new AlertDialog.Builder(this).setTitle("BAbueg AI Settings").setView(box)
            .setPositiveButton("Save", (d, w) -> {
                prefs.edit().putString("endpoint", endpoint.getText().toString().trim())
                    .putString("model", model.getText().toString().trim())
                    .putString("key", key.getText().toString().trim()).apply();
                updateStatus();
            }).setNegativeButton("Cancel", null).show();
    }

    private void updateStatus() {
        boolean ready = !prefs.getString("key", "").isEmpty();
        statusView.setText(ready ? "API key saved • Ready to send requests" : "AI not connected • Configure API settings");
        statusView.setTextColor(Color.parseColor(ready ? "#8FE0A5" : "#F5C76B"));
    }

    private void sendPrompt() {
        String prompt = promptInput.getText().toString().trim();
        if (prompt.isEmpty()) { toast("Please enter a request first."); return; }
        String key = prefs.getString("key", "");
        if (key.isEmpty()) { showSettings(); toast("Add your API key in Settings first."); return; }

        String code = codeEditor.getText().toString();
        String fullPrompt = prompt + (code.isEmpty() ? "" : "\n\nCURRENT WEBSITE CODE:\n" + code
            + "\n\nWhen editing, preserve unrelated features and return complete replacement code when practical.");
        promptInput.setText("");
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(promptInput.getWindowToken(), 0);
        addMessage("YOU", prompt);
        addMessage("BAbueg AI", "Working on your request...");
        int pendingIndex = chatContainer.getChildCount() - 1;

        executor.execute(() -> {
            String result = callApi(fullPrompt);
            runOnUiThread(() -> {
                if (pendingIndex >= 0 && pendingIndex < chatContainer.getChildCount()) {
                    chatContainer.removeViewAt(pendingIndex);
                }
                addMessage("BAbueg AI", result);
                if (result.contains("```")) {
                    String extracted = extractCode(result);
                    if (!extracted.isEmpty()) codeEditor.setText(extracted);
                }
            });
        });
    }

    private String callApi(String prompt) {
        HttpURLConnection conn = null;
        try {
            String endpoint = prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions");
            String model = prefs.getString("model", "gpt-4o-mini");
            String key = prefs.getString("key", "");
            JSONObject body = new JSONObject();
            body.put("model", model);
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "system").put("content",
                "You are BAbueg AI, a careful senior website coding assistant. Help with HTML, CSS, JavaScript and web projects. Explain changes clearly. Avoid deleting unrelated code. When asked for a complete file, return it in a fenced code block and state its filename."));
            messages.put(new JSONObject().put("role", "user").put("content", prompt));
            body.put("messages", messages);
            body.put("temperature", 0.2);

            URL url = new URL(endpoint);
            conn = (HttpURLConnection)url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + key);
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) { os.write(bytes); }

            int status = conn.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line; while ((line = br.readLine()) != null) response.append(line);
            }
            JSONObject json = new JSONObject(response.toString());
            if (status < 200 || status >= 300) {
                return "API error (" + status + "): " + json.optString("error", response.toString());
            }
            return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
        } catch (Exception e) {
            return "Connection error: " + e.getMessage()
                + "\nCheck your endpoint, model name, internet connection, and API key.";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String extractCode(String answer) {
        int start = answer.indexOf("```");
        if (start < 0) return "";
        int lineEnd = answer.indexOf('\n', start + 3);
        if (lineEnd < 0) return "";
        int end = answer.indexOf("```", lineEnd + 1);
        if (end < 0) return "";
        return answer.substring(lineEnd + 1, end).trim();
    }

    private void copyCode() {
        String code = codeEditor.getText().toString();
        if (code.isEmpty()) { toast("No code to copy."); return; }
        ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("BAbueg AI code", code));
        toast("Code copied.");
    }

    private void shareCode() {
        String code = codeEditor.getText().toString();
        if (code.isEmpty()) { toast("No code to export."); return; }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "BAbueg AI website code");
        intent.putExtra(Intent.EXTRA_TEXT, code);
        startActivity(Intent.createChooser(intent, "Export website code"));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (executor != null) executor.shutdown();
    }
}
