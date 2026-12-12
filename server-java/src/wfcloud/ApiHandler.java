package wfcloud;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ApiHandler implements HttpHandler {
    static final String VER = "1.0.0";

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String m = ex.getRequestMethod();
        try {
            if (path.equals("/dav") || path.startsWith("/dav/")) return;
            if (path.equals("/") || path.equals("/index.html")) { dashboard(ex); return; }
            if (path.equals("/api/ping")) { ping(ex); return; }
            if (path.equals("/api/register")) { register(ex); return; }
            if (path.equals("/api/upload")) { upload(ex, m); return; }
            if (path.equals("/api/list")) { list(ex); return; }
            if (path.equals("/api/stats")) { stats(ex); return; }
            if (path.equals("/api/recent")) { recent(ex); return; }
            if (path.startsWith("/files/")) { file(ex, Util.urlDec(path.substring(7))); return; }
            if (path.equals("/favicon.ico")) { send(ex, 204, "text/plain", new byte[0]); return; }
            send(ex, 404, "text/plain; charset=utf-8", "404".getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Log.write("http error " + path + " " + e);
            try { send(ex, 500, "text/plain; charset=utf-8", ("error: " + e.getMessage()).getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) {}
        }
    }

    static void send(HttpExchange ex, int code, String ct, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", ct);
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, body.length == 0 ? -1 : body.length);
        if (body.length > 0) try (OutputStream o = ex.getResponseBody()) { o.write(body); }
        ex.close();
    }

    static void json(HttpExchange ex, String s) throws IOException {
        send(ex, 200, "application/json; charset=utf-8", s.getBytes(StandardCharsets.UTF_8));
    }

    void ping(HttpExchange ex) throws IOException {
        String dev = q(ex, "dev"), plat = q(ex, "plat");
        if (dev != null && !dev.isBlank()) {
            Store.Dev d = Main.store.devices.getOrDefault(dev, new Store.Dev());
            d.id = dev; d.plat = plat == null ? "" : plat;
            Main.store.note(d, ip(ex));
        }
        json(ex, "{\"ok\":true,\"name\":\"" + Util.esc(Main.cfg.name) + "\",\"port\":" + Main.cfg.port
                + ",\"ver\":\"" + VER + "\",\"ip\":\"" + Util.localIp() + "\"}");
    }

    void register(HttpExchange ex) throws IOException {
        String dev = q(ex, "dev");
        if (dev == null || dev.isBlank()) { send(ex, 400, "text/plain", "dev required".getBytes()); return; }
        Store.Dev d = Main.store.devices.getOrDefault(dev, new Store.Dev());
        d.id = dev; d.plat = nz(q(ex, "plat"));
        Main.store.note(d, ip(ex));
        Log.write("device online: " + dev + " (" + d.plat + ") " + ip(ex));
        json(ex, "{\"ok\":true}");
    }

    void upload(HttpExchange ex, String m) throws IOException {
        if (!m.equals("PUT") && !m.equals("POST")) { send(ex, 405, "text/plain", "PUT".getBytes()); return; }
        String dev = nz(q(ex, "dev"));
        String cat = nz(q(ex, "cat"));
        String rel = nz(q(ex, "path"));
        String mtime = nz(q(ex, "mtime"));
        if (dev.isBlank()) dev = "unknown";
        Path target;
        if (cat.equals("photo")) {
            String name = rel.contains("/") ? rel.substring(rel.lastIndexOf('/') + 1) : rel;
            if (name.isBlank()) { send(ex, 400, "text/plain", "path required".getBytes()); return; }
            target = Main.store.photoTarget(dev, name, mtime);
        } else {
            if (rel.isBlank()) rel = "upload_" + System.currentTimeMillis() + ".bin";
            target = Main.store.fileTarget(dev, rel);
        }
        long size = 0;
        try (InputStream in = ex.getRequestBody(); OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
            byte[] buf = new byte[262144];
            int n;
            while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); size += n; }
        } catch (IOException e) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) {}
            throw e;
        }
        if (mtime.length() >= 10) {
            try {
                long t = Long.parseLong(mtime.substring(0, 10));
                if (t > 1000000000L) Files.setLastModifiedTime(target, FileTime.fromMillis(t * 1000));
            } catch (Exception ignored) {}
        }
        Store.Dev d = Main.store.devices.getOrDefault(dev, new Store.Dev());
        d.id = dev;
        Main.store.note(d, ip(ex));
        Main.store.addRecent(target, dev, size);
        Log.write("upload " + dev + " " + target.getFileName() + " " + Util.human(size));
        json(ex, "{\"ok\":true,\"size\":" + size + ",\"name\":\"" + Util.esc(target.getFileName().toString()) + "\"}");
    }

    void list(HttpExchange ex) throws IOException {
        String dir = nz(q(ex, "dir"));
        Path p = Main.store.davResolve(dir);
        StringBuilder b = new StringBuilder("{\"ok\":true,\"dir\":\"" + Util.esc(dir) + "\",\"items\":[");
        if (Files.isDirectory(p)) {
            List<Path> kids = new ArrayList<>();
            try (var s = Files.list(p)) { s.forEach(kids::add); }
            kids.sort(Comparator.comparing((Path x) -> !Files.isDirectory(x)).thenComparing(x -> x.getFileName().toString().toLowerCase()));
            boolean first = true;
            for (Path k : kids) {
                if (k.getFileName().toString().equals(".wfcloud")) continue;
                if (!first) b.append(',');
                first = false;
                boolean isDir = Files.isDirectory(k);
                long size = isDir ? 0 : Files.size(k);
                b.append("{\"name\":\"").append(Util.esc(k.getFileName().toString())).append("\",\"dir\":").append(isDir)
                        .append(",\"size\":").append(size).append(",\"sizeText\":\"").append(Util.human(size))
                        .append("\",\"mtime\":").append(Files.getLastModifiedTime(k).toMillis()).append('}');
            }
        }
        b.append("]}");
        json(ex, b.toString());
    }

    void stats(HttpExchange ex) throws IOException {
        Main.store.rescan();
        StringBuilder b = new StringBuilder();
        b.append("{\"ok\":true,\"name\":\"").append(Util.esc(Main.cfg.name)).append("\",\"ver\":\"").append(VER)
                .append("\",\"ip\":\"").append(Util.localIp()).append("\",\"port\":").append(Main.cfg.port)
                .append(",\"root\":\"").append(Util.esc(Main.cfg.root)).append("\",\"files\":").append(Main.store.totalFiles)
                .append(",\"bytes\":").append(Main.store.totalBytes).append(",\"devices\":[");
        boolean first = true;
        for (Store.Dev d : Main.store.devices.values()) {
            if (!first) b.append(',');
            first = false;
            b.append("{\"id\":\"").append(Util.esc(d.id)).append("\",\"plat\":\"").append(Util.esc(d.plat))
                    .append("\",\"ip\":\"").append(Util.esc(d.ip)).append("\",\"last\":").append(d.last)
                    .append(",\"count\":").append(d.count).append(",\"bytes\":").append(d.bytes).append('}');
        }
        b.append("]}");
        json(ex, b.toString());
    }

    void recent(HttpExchange ex) throws IOException {
        StringBuilder b = new StringBuilder("{\"ok\":true,\"items\":[");
        boolean first = true;
        synchronized (Main.store.recent) {
            for (String[] r : Main.store.recent) {
                if (!first) b.append(',');
                first = false;
                b.append("{\"name\":\"").append(Util.esc(r[0])).append("\",\"dev\":\"").append(Util.esc(r[1]))
                        .append("\",\"size\":\"").append(Util.esc(r[2])).append("\",\"time\":").append(r[3])
                        .append(",\"path\":\"").append(Util.esc(r[4])).append("\"}");
            }
        }
        b.append("]}");
        json(ex, b.toString());
    }

    void file(HttpExchange ex, String rel) throws IOException {
        Path p = Main.store.davResolve(rel);
        if (!Files.isRegularFile(p)) { send(ex, 404, "text/plain", "not found".getBytes()); return; }
        long size = Files.size(p);
        ex.getResponseHeaders().set("Content-Type", guess(p.getFileName().toString()));
        ex.sendResponseHeaders(200, size);
        try (OutputStream o = ex.getResponseBody()) { Files.copy(p, o); }
        ex.close();
    }

    static String guess(String n) {
        String s = n.toLowerCase();
        if (s.endsWith(".jpg") || s.endsWith(".jpeg")) return "image/jpeg";
        if (s.endsWith(".png")) return "image/png";
        if (s.endsWith(".gif")) return "image/gif";
        if (s.endsWith(".webp")) return "image/webp";
        if (s.endsWith(".mp4")) return "video/mp4";
        if (s.endsWith(".mp3")) return "audio/mpeg";
        if (s.endsWith(".pdf")) return "application/pdf";
        if (s.endsWith(".txt") || s.endsWith(".md")) return "text/plain; charset=utf-8";
        if (s.endsWith(".html")) return "text/html; charset=utf-8";
        return "application/octet-stream";
    }

    void dashboard(HttpExchange ex) throws IOException {
        Main.store.rescan();
        StringBuilder devRows = new StringBuilder();
        for (Store.Dev d : Main.store.devices.values()) {
            devRows.append("<tr><td>").append(Util.html(d.id)).append("</td><td>").append(Util.html(d.plat))
                    .append("</td><td>").append(Util.html(d.ip)).append("</td><td>").append(d.count)
                    .append("</td><td>").append(Util.human(d.bytes)).append("</td></tr>");
        }
        if (devRows.length() == 0) devRows.append("<tr><td colspan=\"5\" class=\"muted\">还没有设备连接</td></tr>");
        StringBuilder recRows = new StringBuilder();
        synchronized (Main.store.recent) {
            int i = 0;
            for (String[] r : Main.store.recent) {
                if (i++ >= 60) break;
                recRows.append("<tr><td><a href=\"/files/").append(Util.urlEnc(r[4].replace('\\', '/')))
                        .append("\" target=\"_blank\">").append(Util.html(r[0])).append("</a></td><td>")
                        .append(Util.html(r[1])).append("</td><td>").append(Util.html(r[2])).append("</td><td class=\"muted\">")
                        .append(new java.text.SimpleDateFormat("MM-dd HH:mm").format(new Date(Long.parseLong(r[3]))))
                        .append("</td></tr>");
            }
        }
        if (recRows.length() == 0) recRows.append("<tr><td colspan=\"4\" class=\"muted\">暂无上传记录</td></tr>");
        String ip = Util.localIp();
        String html = Html.DASH
                .replace("{{NAME}}", Util.html(Main.cfg.name))
                .replace("{{VER}}", VER)
                .replace("{{IP}}", ip)
                .replace("{{PORT}}", String.valueOf(Main.cfg.port))
                .replace("{{ROOT}}", Util.html(Main.cfg.root))
                .replace("{{FILES}}", String.valueOf(Main.store.totalFiles))
                .replace("{{SIZE}}", Util.human(Main.store.totalBytes))
                .replace("{{DEVS}}", devRows.toString())
                .replace("{{RECENT}}", recRows.toString())
                .replace("{{DAV}}", "\\\\" + ip + "@" + Main.cfg.port + "\\dav")
                .replace("{{DRIVE}}", Main.cfg.drive + ":")
                .replace("{{USER}}", Util.html(Main.cfg.user));
        send(ex, 200, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    static String q(HttpExchange ex, String k) {
        return Util.query(ex.getRequestURI().getRawQuery()).get(k);
    }

    static String nz(String s) { return s == null ? "" : s.trim(); }

    static String ip(HttpExchange ex) {
        InetSocketAddress a = ex.getRemoteAddress();
        return a == null ? "" : a.getAddress().getHostAddress().replace("0:0:0:0:0:0:0:1", "127.0.0.1").replace("::1", "127.0.0.1");
    }
}