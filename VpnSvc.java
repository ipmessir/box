package com.boxters.app;

import android.content.Intent;
import android.net.VpnService;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import hev.htproxy.TProxyService;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStreamReader;

public class VpnSvc extends VpnService {
    static volatile boolean running = false, busy = false;
    static volatile String err = "";
    static volatile Runnable cb;
    static final Handler H = new Handler(Looper.getMainLooper());
    static final StringBuilder LOG = new StringBuilder();

    Process proc;
    ParcelFileDescriptor pfd;
    boolean tunOn = false;
    final StringBuilder tail = new StringBuilder();

    static void log(String s) {
        synchronized (LOG) {
            LOG.append(s).append('\n');
            if (LOG.length() > 8000) LOG.delete(0, LOG.length() - 8000);
        }
    }

    static String logText() {
        synchronized (LOG) { return LOG.toString(); }
    }

    static void note() {
        Runnable r = cb;
        if (r != null) H.post(r);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "stop".equals(i.getAction())) {
            stopAll();
            return START_NOT_STICKY;
        }
        final String link = i == null ? null : i.getStringExtra("link");
        if (link == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        busy = true;
        err = "";
        note();
        new Thread(() -> begin(link)).start();
        return START_NOT_STICKY;
    }

    static void write(File f, String s) throws Exception {
        try (FileWriter w = new FileWriter(f)) { w.write(s); }
    }

    synchronized void begin(String link) {
        kill();
        synchronized (LOG) { LOG.setLength(0); }
        log("start: " + Cfg.name(link));
        try {
            File dir = getFilesDir();
            File cfg = new File(dir, "config.json");
            File yml = new File(dir, "tun.yml");
            write(cfg, Cfg.full(link).toString());
            write(yml, "tunnel:\n  mtu: 1500\n  ipv4: 172.19.0.2\nsocks5:\n  port: 10808\n  address: 127.0.0.1\n  udp: 'udp'\nmisc:\n  log-level: warn\n");

            String bin = getApplicationInfo().nativeLibraryDir + "/libxray.so";
            log("xray: " + bin + " exists=" + new File(bin).exists());
            ProcessBuilder pb = new ProcessBuilder(bin, "run", "-c", cfg.getPath());
            pb.environment().put("XRAY_LOCATION_ASSET", dir.getPath());
            pb.redirectErrorStream(true);
            synchronized (tail) { tail.setLength(0); }
            final Process p = pb.start();
            proc = p;
            new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String s;
                    while ((s = r.readLine()) != null) {
                        log("[xray] " + s);
                        synchronized (tail) {
                            tail.append(s).append('\n');
                            if (tail.length() > 300) tail.delete(0, tail.length() - 300);
                        }
                    }
                } catch (Exception e) { }
            }).start();

            Thread.sleep(1200);
            if (!p.isAlive()) {
                String t;
                synchronized (tail) { t = tail.toString().trim(); }
                throw new Exception(Ui.t("err_xray") + ": " + t);
            }

            Builder b = new Builder().setSession("Boxters").setMtu(1500)
                    .addAddress("172.19.0.1", 30).addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1").addDnsServer("8.8.8.8");
            try { b.addDisallowedApplication(getPackageName()); } catch (Exception e) { }
            pfd = b.establish();
            if (pfd == null) throw new Exception(Ui.t("err_vpn"));

            TProxyService.TProxyStartService(yml.getPath(), pfd.getFd());
            tunOn = true;
            running = true;
            log("connected");

            new Thread(() -> {
                try { p.waitFor(); } catch (Exception e) { }
                if (proc == p && running) {
                    String t;
                    synchronized (tail) { t = tail.toString().trim(); }
                    err = Ui.t("err_died") + (t.isEmpty() ? "" : ": " + t);
                    log("xray exited");
                    stopAll();
                }
            }).start();
        } catch (Throwable e) {
            String m = e.getMessage() == null ? e.toString() : e.getMessage();
            log("error: " + e);
            kill();
            err = m.length() > 160 ? m.substring(0, 160) : m;
        }
        busy = false;
        note();
    }

    synchronized void kill() {
        running = false;
        busy = false;
        if (tunOn) {
            try { TProxyService.TProxyStopService(); } catch (Throwable t) { }
            tunOn = false;
        }
        Process x = proc;
        proc = null;
        if (x != null) x.destroy();
        if (pfd != null) {
            try { pfd.close(); } catch (Exception e) { }
            pfd = null;
        }
    }

    void stopAll() {
        kill();
        stopSelf();
        note();
    }

    @Override public void onRevoke() { stopAll(); }

    @Override public void onDestroy() {
        kill();
        note();
        super.onDestroy();
    }
}
