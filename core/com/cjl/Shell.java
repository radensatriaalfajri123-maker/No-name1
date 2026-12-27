package com.cjl;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Shell {
    private final File home;
    public java.util.function.Consumer<Double> light;
    public java.util.function.Consumer<String> browser;
    public File download = new File(System.getProperty("user.home", "."), "Downloads");
    public java.util.function.Function<String, String> input = prompt -> "";

    public Shell(File home) {
        this.home = home;
        new File(home, "libs").mkdirs();
    }

    public String exec(String line) {
        String[] p = line.trim().split("\\s+", 3);
        String cmd = p[0], a = p.length > 1 ? p[1] : "", b = p.length > 2 ? p[2] : "";
        try {
            if (cmd.equals("cjl") && a.equals("run") && !b.isEmpty()) return run(b);
            if (cmd.equals("baypass") && a.equals("install")) return download(b, "libs");
            if (cmd.equals("so") && a.equals("pull") && b.equals("marketplace"))
                return "== MARKETPLACE ==\n" + fetch("index.txt") + "\nAmbil: so pull <nama>";
            if (cmd.equals("so") && a.equals("pull")) return download(b, ".");
            if (cmd.equals("so") && a.equals("pos")) return post(b);
            if (cmd.equals("so") && a.equals("server")) {
                write(new File(home, "server.txt"), b.endsWith("/") ? b : b + "/");
                return "server disimpan";
            }
            return "Perintah:\n cjl run <file>\n baypass install <nama>\n so server <url>\n"
                 + " so pull marketplace\n so pull <nama>\n so pos <folder>";
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    public void save(String name, String text) throws IOException {
        write(file(name), text);
    }

    private File file(String path) {
        File f = new File(path);
        return f.isAbsolute() ? f : new File(home, path);
    }

    private String run(String path) throws IOException {
        StringBuilder code = new StringBuilder();
        boolean func = false;
        for (String l : read(file(path)).split("\n")) {
            String t = l.trim();
            if (t.startsWith("kip@")) {
                if (func) return "ERROR: kip@ harus di paling awal";
                code.append(read(new File(home, "libs/" + safe(t.substring(4).trim()) + ".cjl")));
            } else if (t.equals("Func_():")) {
                func = true;
            } else {
                if (!func && !t.isEmpty()) return "ERROR: Func_(): wajib ditulis sebelum kode";
                code.append(l);
            }
            code.append('\n');
        }
        if (!func) return "ERROR: Func_(): wajib ada";
        CJL cjl = new CJL();
        cjl.input = input;
        cjl.home = home;
        if (light != null) cjl.light = light;
        if (browser != null) cjl.browser = browser;
        cjl.download = download;
        return cjl.run(code.toString());
    }

    private String safe(String name) {
        if (!name.matches("[A-Za-z0-9_-]+")) throw new IllegalArgumentException("nama tidak valid: " + name);
        return name;
    }

    private String fetch(String path) throws IOException {
        File s = new File(home, "server.txt");
        if (!s.exists()) throw new IOException("atur dulu: so server <url folder market>");
        try (InputStream in = new URL(read(s).trim() + path).openStream()) {
            return text(in);
        }
    }

    private String download(String name, String dir) throws IOException {
        File f = new File(home, dir + "/" + safe(name) + ".cjl");
        if (f.exists()) return "sudah ada: " + name + ".cjl";
        write(f, fetch(name + ".cjl"));
        return "terpasang: " + name + ".cjl";
    }

    // Menyiapkan paket kiriman; upload ke marketplace lewat GitHub (lihat README)
    private String post(String path) throws IOException {
        File[] files = file(path).listFiles((d, n) -> n.endsWith(".cjl"));
        if (files == null || files.length == 0) return "tidak ada file .cjl di folder itu";
        File out = new File(home, "kiriman");
        out.mkdirs();
        for (File f : files) write(new File(out, f.getName()), read(f));
        return files.length + " file siap di: " + out.getAbsolutePath();
    }

    private static String text(InputStream in) {
        Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A");
        return s.hasNext() ? s.next() : "";
    }

    private static String read(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            return text(in);
        }
    }

    private static void write(File f, String s) throws IOException {
        try (OutputStream o = new FileOutputStream(f)) {
            o.write(s.getBytes(StandardCharsets.UTF_8));
        }
    }

    public static void main(String[] args) throws IOException {
        Shell sh = new Shell(new File(args[0]));
        Scanner in = new Scanner(System.in);
        sh.input = prompt -> {
            System.out.print(prompt);
            return in.hasNextLine() ? in.nextLine() : "";
        };
        if (args.length > 1) {
            System.out.println(sh.exec("cjl " + String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length))));
            return;
        }
        System.out.print("cjl> ");
        while (in.hasNextLine()) {
            String l = in.nextLine();
            if (l.equals("keluar")) break;
            System.out.println(sh.exec(l));
            System.out.print("cjl> ");
        }
    }
}
