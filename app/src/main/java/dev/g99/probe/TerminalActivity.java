package dev.g99.probe;

import android.app.Activity;
import android.os.Bundle;
import android.system.Os;
import android.text.InputType;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class TerminalActivity extends Activity {
    private java.lang.Process sh;
    private TextView out;
    private ScrollView sv;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        out = new TextView(this);
        out.setTypeface(android.graphics.Typeface.MONOSPACE);
        out.setTextIsSelectable(true);
        sv = new ScrollView(this);
        sv.addView(out);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        EditText in = new EditText(this);
        in.setHint("komut yaz, Enter'a bas");
        in.setSingleLine();
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        in.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        root.addView(in);
        setContentView(root);
        in.setOnEditorActionListener((v, id, e) -> {
            if (e != null && e.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;
            String cmd = in.getText() + "\n";
            in.setText("");
            print("$ " + cmd);
            try {
                sh.getOutputStream().write(cmd.getBytes(StandardCharsets.UTF_8));
                sh.getOutputStream().flush();
            } catch (Exception x) { print(x + "\n"); }
            return true;
        });
        try { start(); } catch (Exception e) { print(e + "\n"); }
    }

    private void start() throws Exception {
        String bb = getApplicationInfo().nativeLibraryDir + "/libbusybox.so";
        File bin = new File(getFilesDir(), "bin"), home = new File(getFilesDir(), "home");
        bin.mkdirs();
        home.mkdirs();
        for (String a : "sh ash ls cat cp mv rm mkdir rmdir touch echo pwd grep sed awk find head tail wc sort du df ps free uname date tar gzip gunzip unzip chmod env clear id which sleep kill nproc".split(" ")) {
            File l = new File(bin, a);
            Files.deleteIfExists(l.toPath());
            Os.symlink(bb, l.getPath());
        }
        ProcessBuilder pb = new ProcessBuilder(bin + "/sh");
        pb.directory(home).redirectErrorStream(true);
        pb.environment().put("PATH", bin.getPath());
        pb.environment().put("HOME", home.getPath());
        sh = pb.start();
        print("G99 Linux terminal. Dene: uname -a\n");
        new Thread(() -> {
            try (Reader r = new InputStreamReader(sh.getInputStream(), StandardCharsets.UTF_8)) {
                char[] buf = new char[4096];
                int n;
                while ((n = r.read(buf)) > 0) print(new String(buf, 0, n));
                int code = sh.waitFor();
                print("\n[shell kapandi: " + code + "]\n");
                if (code == 159) {
                    ProcessBuilder d = new ProcessBuilder(getApplicationInfo().nativeLibraryDir + "/libcatch.so",
                        getFilesDir() + "/bin/sh", "-c", "echo teshis");
                    java.lang.Process dp = d.redirectErrorStream(true).start();
                    dp.getOutputStream().close();
                    BufferedReader br = new BufferedReader(new InputStreamReader(dp.getInputStream()));
                    for (String line; (line = br.readLine()) != null; ) print(line + "\n");
                }
            } catch (Exception e) { print(e + "\n"); }
        }).start();
    }

    private void print(String s) {
        runOnUiThread(() -> {
            out.append(s.replaceAll("\u001B\\[[0-9;?]*[A-Za-z]", ""));
            int extra = out.length() - 100000;
            if (extra > 0) out.getEditableText().delete(0, extra);
            sv.post(() -> sv.scrollTo(0, out.getHeight()));
        });
    }

    @Override protected void onDestroy() {
        if (sh != null) sh.destroy();
        super.onDestroy();
    }
}
