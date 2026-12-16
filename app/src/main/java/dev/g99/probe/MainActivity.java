package dev.g99.probe;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.system.Os;
import android.system.OsConstants;
import android.widget.*;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        Button copy = new Button(this);
        copy.setText("Sonucu kopyala");
        TextView out = new TextView(this);
        out.setText("Test ediliyor...");
        out.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(out);
        root.addView(copy);
        root.addView(sv);
        setContentView(root);
        copy.setOnClickListener(v -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("g99", out.getText()));
            Toast.makeText(this, "Kopyalandı", Toast.LENGTH_SHORT).show();
        });
        new Thread(() -> {
            String r = probe();
            runOnUiThread(() -> out.setText(r));
        }).start();
    }

    private String probe() {
        String lib = getApplicationInfo().nativeLibraryDir;
        StringBuilder s = new StringBuilder();
        s.append(Build.MODEL).append(" | Android ").append(Build.VERSION.RELEASE)
         .append(" | kernel ").append(System.getProperty("os.version"))
         .append(" | page ").append(Os.sysconf(OsConstants._SC_PAGESIZE)).append("\n");
        s.append("\n== 1) glibc statik ==\n").append(run(lib + "/libcatch.so", lib + "/libglibcstatic.so"));
        s.append("\n== 2) glibc dinamik ==\n");
        try {
            File dir = new File(getFilesDir(), "glibc");
            dir.mkdirs();
            for (String n : new String[]{"libc.so.6", "hello"}) {
                try (InputStream in = getAssets().open(n)) {
                    Files.copy(in, new File(dir, n).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            s.append(run(lib + "/libcatch.so", lib + "/libglibcld.so", "--library-path", dir.getPath(), dir + "/hello"));
        } catch (Exception e) { s.append(e).append("\n"); }
        s.append("\n== 3) Vulkan ==\n").append(run(lib + "/libvktest.so"));
        return s.toString();
    }

    private String run(String... cmd) {
        try {
            File log = new File(getCacheDir(), "out.txt");
            java.lang.Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(log).start();
            if (!p.waitFor(20, TimeUnit.SECONDS)) { p.destroyForcibly(); return "ZAMAN ASIMI\n"; }
            return new String(Files.readAllBytes(log.toPath())) + "exit: " + p.exitValue() + "\n";
        } catch (Exception e) { return e + "\n"; }
    }
}
