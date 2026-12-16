package dev.g99.probe;

import android.app.Activity;
import android.content.*;
import android.content.Intent;
import android.os.*;
import android.system.Os;
import android.system.OsConstants;
import android.widget.*;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private TextView out;
    private LinearLayout list;
    private File games;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        games = new File(getFilesDir(), "games");
        games.mkdirs();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.addView(button("Terminal", () -> startActivity(new Intent(this, TerminalActivity.class))));
        root.addView(button("+ Program ekle", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 1);
        }));
        root.addView(button("Sistem testi", () -> task(this::probe)));
        root.addView(button("Sonucu kopyala", () -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("g99", out.getText()));
            Toast.makeText(this, "Kopyalandı", Toast.LENGTH_SHORT).show();
        }));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        out = new TextView(this);
        out.setText("Açmak için programa bas, silmek için basılı tut.");
        out.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(out);
        root.addView(sv);
        setContentView(root);
        refresh();
    }

    private Button button(String text, Runnable r) {
        Button x = new Button(this);
        x.setText(text);
        x.setAllCaps(false);
        x.setOnClickListener(v -> r.run());
        return x;
    }

    private void task(java.util.concurrent.Callable<String> c) {
        out.setText("Çalışıyor...");
        new Thread(() -> {
            String r;
            try { r = c.call(); } catch (Exception e) { r = e.toString(); }
            final String t = r;
            runOnUiThread(() -> { out.setText(t); refresh(); });
        }).start();
    }

    private void refresh() {
        list.removeAllViews();
        File[] fs = games.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            Button x = button("\u25B6 " + f.getName(), () -> task(() -> runGlibc(f)));
            x.setOnLongClickListener(v -> {
                new android.app.AlertDialog.Builder(this).setMessage(f.getName() + " silinsin mi?")
                    .setPositiveButton("Sil", (d, w) -> { f.delete(); refresh(); })
                    .setNegativeButton("Vazgeç", null).show();
                return true;
            });
            list.addView(x);
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != 1 || res != RESULT_OK || data == null) return;
        android.net.Uri u = data.getData();
        task(() -> {
            String name = "program";
            try (android.database.Cursor c = getContentResolver().query(u, null, null, null, null)) {
                if (c != null && c.moveToFirst())
                    name = c.getString(c.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME));
            }
            name = new File(name).getName();
            if (name.isEmpty() || name.startsWith(".")) name = "program";
            try (InputStream in = getContentResolver().openInputStream(u)) {
                Files.copy(in, new File(games, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return name + " eklendi.";
        });
    }

    private String runGlibc(File program) throws IOException {
        File dir = new File(getFilesDir(), "glibc");
        dir.mkdirs();
        try (InputStream in = getAssets().open("libc.so.6")) {
            Files.copy(in, new File(dir, "libc.so.6").toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return run(getApplicationInfo().nativeLibraryDir + "/libglibcld.so",
            "--library-path", dir.getPath(), program.getPath());
    }

    private String probe() {
        String lib = getApplicationInfo().nativeLibraryDir;
        StringBuilder s = new StringBuilder();
        s.append(Build.MODEL).append(" | Android ").append(Build.VERSION.RELEASE)
         .append(" | kernel ").append(System.getProperty("os.version"))
         .append(" | page ").append(Os.sysconf(OsConstants._SC_PAGESIZE)).append("\n");
        s.append("\n== 1) glibc statik ==\n").append(run(lib + "/libglibcstatic.so"));
        s.append("\n== 2) glibc dinamik ==\n");
        try {
            File dir = new File(getFilesDir(), "glibc");
            dir.mkdirs();
            for (String n : new String[]{"libc.so.6", "hello"}) {
                try (InputStream in = getAssets().open(n)) {
                    Files.copy(in, new File(dir, n).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            s.append(run(lib + "/libglibcld.so", "--library-path", dir.getPath(), dir + "/hello"));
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
