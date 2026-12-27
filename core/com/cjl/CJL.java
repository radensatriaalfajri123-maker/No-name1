package com.cjl;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class CJL {
    private final Map<String, Object> vars = new HashMap<>();
    private final StringBuilder out = new StringBuilder();
    private List<String> lines;
    private String src;
    public java.io.File home = new java.io.File(".");
    public java.io.File download = new java.io.File(System.getProperty("user.home", "."), "Downloads");
    private java.io.File opened;
    private final Map<String, java.io.File> handles = new HashMap<>();
    private String[] tally;
    public java.util.function.Consumer<String> browser = url -> {
        try { new ProcessBuilder("xdg-open", url).start(); }
        catch (java.io.IOException e) { throw new RuntimeException("browser tidak bisa dibuka"); }
    };
    public java.util.function.Consumer<Double> light = level -> {}; // di Linux hanya teks
    private int pos, steps, depth, ifCount;
    private final Map<String, String[]> params = new HashMap<>();
    private final Map<String, int[]> funcs = new HashMap<>();
    public java.util.function.Function<String, String> input = prompt -> "";

    public String run(String code) {
        out.setLength(0); vars.clear(); funcs.clear(); page = null; tally = null; handles.clear(); params.clear(); steps = depth = ifCount = 0;
        lines = Arrays.asList(code.split("\n"));
        for (String l : lines) if (l.trim().startsWith("(if ")) ifCount++;
        if (ifCount > 1) return "ERROR: (if hanya boleh 1 per program, pakai (elif\n";
        try { block(0, lines.size()); }
        catch (Stop e) { /* F. = program selesai */ }
        catch (Exception e) { out.append("ERROR: ").append(e.getMessage()).append('\n'); }
        return out.toString();
    }

    private static class Stop extends RuntimeException {}

    private void block(int from, int to) {
        for (int i = from; i < to; i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            if (++steps > 100000) throw new RuntimeException("program terlalu panjang");
            java.util.regex.Matcher buka_file = java.util.regex.Pattern
                .compile("(os\\.soviern\\(.*\\))\\s+as\\s+(\\w+)\\s*:").matcher(line);
            if (buka_file.matches()) {
                eval(buka_file.group(1));
                handles.put(buka_file.group(2), opened);
                continue;
            }
            java.util.regex.Matcher tulis = java.util.regex.Pattern
                .compile("(\\w+)\\s*:\\s*\\((.*)@\\s*\"w\"\\s*\\)").matcher(line);
            if (tulis.matches()) {
                java.io.File f = handles.get(tulis.group(1));
                if (f == null) throw error(i, "file belum dibuka atau sudah ditutup");
                try { java.nio.file.Files.write(f.toPath(), show(eval(tulis.group(2))).getBytes("UTF-8")); }
                catch (java.io.IOException e) { throw error(i, "gagal menulis file"); }
                continue;
            }
            if (line.matches("\\w+\\.close")) {
                if (handles.remove(line.substring(0, line.length() - 6)) == null) throw error(i, "file belum dibuka");
                continue;
            }
            if (line.startsWith("Ray.tally[") && line.endsWith("]:")) {
                tally = line.substring(10, line.length() - 2).split("\\s*&\\s*");
                continue;
            }
            java.util.regex.Matcher ambil = java.util.regex.Pattern
                .compile("index'(\\d+)'\\s*:\\s*(\\w+)").matcher(line);
            if (ambil.matches()) {
                if (tally == null) throw error(i, "tulis Ray.tally[...] dulu");
                int n = Integer.parseInt(ambil.group(1));
                if (n >= tally.length) throw error(i, "index " + n + " tidak ada, paling besar " + (tally.length - 1));
                vars.put(ambil.group(2), tally[n]);
                continue;
            }
            if (line.startsWith("snif_tamplates.(")) {
                if (!line.endsWith(".html)")) throw error(i, "tulis: snif_tamplates.(nama.html)");
                page = file(line.substring(16, line.length() - 1), "r");
                continue;
            }
            if (line.startsWith("neuron(") && !funcs.containsKey("neuron")) {
                out.append(show(eval(line))).append('\n');
                continue;
            }
            if (line.startsWith("light<")) {
                java.util.regex.Matcher lampu = java.util.regex.Pattern
                    .compile("light<\\s*jr\\s*=\\s*(\\w+(\\.\\d+)?)\\s*>").matcher(line);
                if (!lampu.matches()) throw error(i, "tulis: light<jr = 15>");
                double level = number(eval(lampu.group(1)));
                if (level < 0 || level > 100) throw error(i, "cahaya harus 0 sampai 100");
                light.accept(level);
                out.append("cahaya ").append(show(level)).append('\n');
                continue;
            }
            if (line.startsWith("<control@")) {
                java.util.regex.Matcher lokal = java.util.regex.Pattern.compile(
                    "<control@\\s*<<\\s*\"http://(localhost|127\\.0\\.0\\.1):(\\d{1,5})/?\"\\s*>>\\s*>").matcher(line);
                if (!lokal.matches()) throw error(i, "tulis: <control@ << \"http://localhost:3940\" >> >");
                server(i, Integer.parseInt(lokal.group(2)));
                continue;
            }
            if (line.startsWith("<net#")) {
                java.util.regex.Matcher web = java.util.regex.Pattern
                    .compile("<net#\\s*=\\s*browser\\(\\s*\"?(https://[^\\s\"]+?)\"?\\s*\\)>").matcher(line);
                if (!web.matches()) throw error(i, "tulis: <net# = browser(https://...)>");
                browser.accept(web.group(1));
                continue;
            }
            if (line.startsWith("Send.get#<<")) {
                if (!line.endsWith("<<#") || line.length() < 14) throw error(i, "Send.get harus ditutup <<#");
                String asli = line.substring(11, line.length() - 3).trim()
                    .replaceAll("^\\$\\((\\w+)\\)\\$$", "$1");
                // bentuk CJL: "teks":"+ variabel +"
                String bentuk = ":\\s*\"\\s*\\+\\s*(\\w+)\\s*\\+\\s*\"";
                if (java.util.regex.Pattern.compile("\"\\s*\\+\\s*[A-Za-z_]").matcher(asli.replaceAll(bentuk, "")).find())
                    throw error(i, "gabung teks pakai :\"+ nama +\"");
                out.append(show(eval(asli.replaceAll(bentuk, " + $1")))).append('\n');
                continue;
            }
            if (line.startsWith("Freeakpe-(")) { eval(line); continue; }
            if (line.startsWith("os.soviern(")) { eval(line); continue; }
            if (line.equals("F.")) throw new Stop();
            if (line.startsWith("(if ")) { i = chain(i, to); continue; }
            if (line.startsWith("(elif") || line.startsWith("(else")) throw error(i, "harus setelah (if");
            if (line.startsWith("Glob ")) throw error(i, "Glob namepass belum tersedia");
            if (line.startsWith("Require!")) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("Require!\\s*(\\w+)\\s*\\((.*)\\)\\s*:?").matcher(line);
                if (!m.matches()) throw error(i, "tulis: Require! nama_fungsi(a, b):");
                int end = close(i, to);
                funcs.put(m.group(1), new int[]{i + 1, end});
                params.put(m.group(1), m.group(2).trim().isEmpty() ? new String[0] : m.group(2).trim().split("\\s*,\\s*"));
                i = end;
                continue;
            }
            int buka = line.indexOf('(');
            if (buka > 0 && line.endsWith(")") && funcs.containsKey(line.substring(0, buka).trim())) {
                call(i, line.substring(0, buka).trim(), line.substring(buka + 1, line.length() - 1));
                continue;
            }
            // nama variabel bebas: nama = isi
            if (line.matches("\\w+\\s*=(?!=).*")) {
                String[] a = line.split("=", 2);
                String name = a[0].trim();
                Object v = eval(a[1]);
                vars.put(name, v);
                if (name.startsWith("buat_")) vars.put(name.substring(5), v);
                continue;
            }
            throw error(i, "perintah tidak dikenal: " + line);
        }
    }

    private static volatile String page; // isi dari snif_tamplates
    private static final Map<Integer, java.net.ServerSocket> servers = new HashMap<>();

    // server kecil, hanya bisa diakses dari perangkat ini sendiri
    private void server(int i, int port) {
        synchronized (servers) {
            if (!servers.containsKey(port)) {
                try {
                    java.net.ServerSocket s = new java.net.ServerSocket(port, 20,
                        java.net.InetAddress.getByName("127.0.0.1"));
                    servers.put(port, s);
                    new Thread(() -> serve(s)).start();
                } catch (java.io.IOException | IllegalArgumentException e) {
                    throw error(i, "server gagal di port " + port + " (pakai 1024-65535)");
                }
            }
        }
        out.append("server jalan di http://localhost:").append(port).append('\n');
    }

    private static void serve(java.net.ServerSocket s) {
        while (!s.isClosed()) {
            try (java.net.Socket c = s.accept()) {
                c.setSoTimeout(3000);
                java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(c.getInputStream(), "UTF-8"));
                String l;
                while ((l = r.readLine()) != null && !l.isEmpty()) {}
                String isi = page;
                c.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\n"
                    + "Connection: close\r\n\r\n" + (isi == null ? "Server CJL jalan" : isi)).getBytes("UTF-8"));
            } catch (java.io.IOException e) {
                // koneksi ini gagal, tunggu yang berikutnya
            }
        }
    }

    private int chain(int i, int to) {
        boolean done = false;
        while (true) {
            String head = lines.get(i).trim().replaceAll("[\\s@:]+$", "");
            int end = close(i, to);
            boolean other = head.startsWith("(else");
            if (other && !lines.get(i).trim().matches("\\(else\\s*:?\\s*@"))
                throw error(i, "else wajib ditulis (else: @");
            if (!done && (other || number(eval(head.substring(head.indexOf(' ') + 1))) != 0)) {
                block(i + 1, end);
                done = true;
            }
            int next = end + 1;
            while (next < to && (lines.get(next).trim().isEmpty() || lines.get(next).trim().isEmpty())) next++;
            if (other || next >= to) return end;
            String n = lines.get(next).trim();
            if (!n.startsWith("(elif") && !n.startsWith("(else")) return end;
            i = next;
        }
    }

    private int close(int start, int to) {
        int level = 0;
        for (int i = start; i < to; i++) {
            String t = lines.get(i).trim();
            if (t.startsWith("(if") || t.startsWith("(elif") || t.startsWith("(else") || t.startsWith("Require!")) level++;
            else if (t.equals("z:f") && --level == 0) return i;
        }
        throw error(start, "blok harus ditutup z:f");
    }

    private void call(int i, String name, String args) {
        List<Object> values = new ArrayList<>();
        src = args.trim(); pos = 0;
        if (!src.isEmpty()) do values.add(compare()); while (eat(","));
        String[] p = params.get(name);
        if (values.size() != p.length) throw error(i, name + " butuh " + p.length + " isi");
        if (++depth > 100) throw error(i, "fungsi memanggil dirinya terlalu dalam");
        Map<String, Object> before = new HashMap<>(vars);
        for (int k = 0; k < p.length; k++) vars.put(p[k], values.get(k));
        int[] r = funcs.get(name);
        block(r[0], r[1]);
        vars.clear();
        vars.putAll(before);
        depth--;
    }

    private RuntimeException error(int i, String m) {
        return new RuntimeException("baris " + (i + 1) + ": " + m);
    }

    private Object eval(String s) {
        src = s.trim(); pos = 0;
        Object v = compare();
        skip();
        if (pos < src.length()) throw new RuntimeException("ekspresi salah: " + s);
        return v;
    }

    private Object compare() {
        Object a = sum();
        if (eat("==")) return show(a).equals(show(sum())) ? 1.0 : 0.0;
        if (eat(">")) return number(a) > number(sum()) ? 1.0 : 0.0;
        if (eat("<")) return number(a) < number(sum()) ? 1.0 : 0.0;
        return a;
    }

    private Object sum() {
        Object a = term();
        while (true) {
            if (eat("+")) {
                Object b = term();
                if (a instanceof String || b instanceof String) a = show(a) + show(b);
                else a = number(a) + number(b);
            } else if (eat("-")) a = number(a) - number(term());
            else return a;
        }
    }

    private Object term() {
        Object a = value();
        while (true) {
            if (eat("*")) a = number(a) * number(value());
            else if (eat("/")) a = number(a) / number(value());
            else return a;
        }
    }

    private Object value() {
        if (eat("-")) return -number(value());
        if (eat("(")) {
            Object v = compare();
            if (!eat(")")) throw new RuntimeException("kurang )");
            return v;
        }
        if (eat("neuron(")) {
            int end = src.indexOf(')', pos);
            if (end < 0) throw new RuntimeException("kurang )");
            String[] isi = src.substring(pos, end).split("@");
            pos = end + 1;
            return neuron(isi);
        }
        if (eat("os.soviern(")) {
            String path = show(compare());
            if (!eat("@")) throw new RuntimeException("tulis: os.soviern(\"jalur\"@\"r\")");
            String mode = show(compare());
            if (!eat(")")) throw new RuntimeException("kurang )");
            return file(path, mode);
        }
        if (eat("Freeakpe-(")) {
            String prompt = "";
            if (!eat(")")) {
                prompt = show(compare());
                if (!eat(")")) throw new RuntimeException("kurang )");
            }
            if (!eat(".") || !eat("f")) throw new RuntimeException("Freeakpe harus diakhiri .f");
            String t = input.apply(prompt);
            return t.matches("-?\\d+(\\.\\d+)?") ? (Object) Double.parseDouble(t) : t;
        }
        if (eat("\"")) {
            int end = src.indexOf('"', pos);
            if (end < 0) throw new RuntimeException("kurang tanda kutip");
            String t = src.substring(pos, end);
            pos = end + 1;
            return t;
        }
        int start = pos;
        while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || "._".indexOf(src.charAt(pos)) >= 0)) pos++;
        String w = src.substring(start, pos);
        if (w.isEmpty()) throw new RuntimeException("nilai kosong");
        if (Character.isDigit(w.charAt(0))) return Double.parseDouble(w);
        if (!vars.containsKey(w)) throw new RuntimeException("variabel belum dibuat: " + w);
        return vars.get(w);
    }

    private String file(String path, String mode) {
        try {
            String p = path.replaceFirst("^/", "");
            boolean diDownload = p.toLowerCase().startsWith("sdcard/download/");
            java.io.File root = diDownload ? download : home;
            java.io.File f = new java.io.File(root, diDownload ? p.substring(16) : path).getCanonicalFile();
            // hanya boleh di dalam folder CJL, supaya library orang lain tidak bisa membuka file lain
            if (!f.getPath().startsWith(root.getCanonicalPath() + java.io.File.separator))
                throw new RuntimeException("file di luar folder CJL: " + path);
            opened = f;
            if (mode.equals("r"))
                return new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
            if (mode.equals("x")) {
                if (!f.createNewFile()) throw new RuntimeException("file sudah ada: " + path);
                return "";
            }
            if (mode.equals("w")) throw new RuntimeException("menulis pakai: os.soviern(...) as file: lalu file:(\"isi\"@\"w\")");
            throw new RuntimeException("mode harus r, w, atau x");
        } catch (java.io.IOException e) {
            throw new RuntimeException("file gagal dibuka: " + path);
        }
    }

    // angka dipisah @ dijumlahkan; angka berakhiran * : digitnya dikalikan (63* = 6x3)
    private double neuron(String[] isi) {
        double total = 0;
        for (String t : isi) {
            t = t.trim();
            if (t.matches("\\d+\\*")) {
                double kali = 1;
                for (int k = 0; k < t.length() - 1; k++) kali *= t.charAt(k) - '0';
                total += kali;
            } else if (t.matches("\\d+(\\.\\d+)?")) total += Double.parseDouble(t);
            else if (vars.containsKey(t)) total += number(vars.get(t));
            else throw new RuntimeException("isi neuron salah: " + t);
        }
        return total;
    }

    private void skip() { while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++; }

    private boolean eat(String t) {
        skip();
        if (!src.startsWith(t, pos)) return false;
        pos += t.length();
        return true;
    }

    private double number(Object o) {
        if (o instanceof Double) return (Double) o;
        throw new RuntimeException("bukan angka: " + o);
    }

    private String show(Object o) {
        if (o instanceof Double && (Double) o == Math.rint((Double) o))
            return String.valueOf(((Double) o).longValue());
        return String.valueOf(o);
    }
}
