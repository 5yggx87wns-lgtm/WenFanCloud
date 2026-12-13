package wfcloud;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.util.concurrent.Executors;

public class Main {
    public static Config cfg;
    public static Store store;

    public static void main(String[] a) throws Exception {
        Path home = Paths.get(System.getProperty("wfcloud.home",
                System.getProperty("user.home") + "\\WenFanCloudData"));
        Files.createDirectories(home);
        Log.init(home.resolve("logs").resolve("server.log"));
        cfg = Config.load(home.resolve("config.properties"));
        Files.createDirectories(Paths.get(cfg.root));
        store = new Store(Paths.get(cfg.root));
        Thumbs.init(Paths.get(cfg.root));
        Log.write("WenFanCloud start  port=" + cfg.port + "  root=" + cfg.root);

        if (a.length >= 1 && a[0].equals("--mount")) { Mount.mount(cfg, a.length > 1 ? a[1] : cfg.drive); return; }
        if (a.length >= 1 && a[0].equals("--unmount")) { Mount.unmount(a.length > 1 ? a[1] : cfg.drive); return; }

        boolean console = false;
        for (String s : a) if (s.equals("--console")) console = true;

        HttpServer s;
        try {
            s = HttpServer.create(new InetSocketAddress(cfg.port), 100);
        } catch (BindException e) {
            Log.write("port " + cfg.port + " busy, is another instance running?");
            if (!console) Tray.start(cfg);
            return;
        }
        s.createContext("/dav", new DavHandler());
        s.createContext("/", new ApiHandler());
        s.setExecutor(Executors.newFixedThreadPool(24));
        s.start();
        Discovery.start(cfg);
        Log.write("http://" + Util.localIp() + ":" + cfg.port + "  dav=/" + "dav  user=" + cfg.user);
        if (!console) Tray.start(cfg);
        if (console) {
            System.out.println("WenFanCloud listening: http://" + Util.localIp() + ":" + cfg.port);
            Thread.currentThread().join();
        }
    }
}