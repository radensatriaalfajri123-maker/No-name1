package com.cjl.app;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import com.cjl.Shell;

public class MainActivity extends Activity {
    private Shell shell;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        shell = new Shell(getFilesDir());
        shell.input = this::ask;
        shell.light = level -> runOnUiThread(() -> {
            android.view.WindowManager.LayoutParams layar = getWindow().getAttributes();
            layar.screenBrightness = Math.max(level.floatValue() / 100f, 0.01f);
            getWindow().setAttributes(layar);
        });
        shell.browser = url -> runOnUiThread(() -> {
            try {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "tidak ada browser", Toast.LENGTH_LONG).show();
            }
        });
        shell.download = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
        if (android.os.Build.VERSION.SDK_INT < 30)
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(32, 32, 32, 32);

        EditText editor = new EditText(this);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setMinLines(8);
        editor.setText("Func_():\n  buat_nama = Freeakpe-(\"masukan nama: \") .f\n  Send.get#<< \"halo: \":\"+ nama +\" <<#");
        Button play = new Button(this);
        play.setText("▶ PLAY");
        root.addView(play);
        root.addView(editor);

        terminal("Terminal 1: Library & Marketplace", "baypass install nama");
        TextView runOut = terminal("Terminal 2: Jalankan", "cjl run main.cjl");

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);

        play.setOnClickListener(v -> {
            try {
                shell.save("main.cjl", editor.getText().toString());
                send("cjl run main.cjl", runOut);
            } catch (Exception e) {
                runOut.append("ERROR: " + e.getMessage() + "\n");
            }
        });
    }

    private TextView terminal(String title, String hint) {
        TextView label = new TextView(this);
        label.setText(title);
        TextView out = new TextView(this);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextColor(0xFF00FF66);
        out.setBackgroundColor(0xFF111111);
        out.setMinLines(6);
        out.setTextIsSelectable(true);
        EditText in = new EditText(this);
        in.setHint(hint);
        in.setSingleLine();
        in.setImeOptions(EditorInfo.IME_ACTION_GO);
        in.setOnEditorActionListener((v, id, ev) -> {
            send(in.getText().toString(), out);
            in.setText("");
            return true;
        });
        root.addView(label);
        root.addView(out);
        root.addView(in);
        return out;
    }

    // dipanggil dari thread program, menunggu jawaban pengguna
    private String ask(String prompt) {
        java.util.concurrent.ArrayBlockingQueue<String> answer = new java.util.concurrent.ArrayBlockingQueue<>(1);
        runOnUiThread(() -> {
            EditText field = new EditText(this);
            new android.app.AlertDialog.Builder(this)
                .setTitle(prompt)
                .setView(field)
                .setCancelable(false)
                .setPositiveButton("OK", (d, w) -> answer.add(field.getText().toString()))
                .show();
        });
        try {
            return answer.take();
        } catch (InterruptedException e) {
            return "";
        }
    }

    private void send(String cmd, TextView out) {
        out.append("$ " + cmd + "\n");
        new Thread(() -> {
            String result = shell.exec(cmd);
            runOnUiThread(() -> out.append(result + "\n"));
        }).start();
    }
}
