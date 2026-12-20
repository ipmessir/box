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

    Process proc;
    ParcelFileDescriptor pfd;
    boolean tunOn = false;
    final StringBuilder tail = new StringBuilder();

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
        try {
            File dir = getFilesDir();
            File cfg = new File(dir, "config.json");
            File yml = new File(dir, "tun.yml");
            write(cfg, Cfg.full(link).toString());
            write(yml, "tunnel:\n  mtu: 1500\nsocks5:\n  port: 10808\n  address: 127.0.0.1\n  udp: 'udp'\nmisc:\n  log-level: warn\n");

            ProcessBuilder pb = new ProcessBuilder(getApplicationInfo().nativeLibraryDir + "/libxray.so", "run", "-c", cfg.getPath());
            pb.environment().put("XRAY_LOCATION_ASSET", dir.getPath());
            pb.redirectErrorStream(true);
            tail.setLength(0);
            final Process p = pb.start();
            proc = p;
            new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String s;
                    while ((s = r.readLine()) != null) {
                        synchronized (tail) {
                            tail.append(s).append('\n');
                            if (tail.length() > 400) tail.delete(0, tail.length() - 400);
                        }
                    }
                } catch (Exception e) { }
            }).start();

            Thread.sleep(1200);
            if (!p.isAlive()) {
                String t;
                synchronized (tail) { t = tail.toString().trim(); }
                throw new Exception("Xray اجرا نشد: " + t);
            }

            Builder b = new Builder().setSession("Boxters").setMtu(1500)
                    .addAddress("172.19.0.1", 30).addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1").addDnsServer("8.8.8.8");
            try { b.addDisallowedApplication(getPackageName()); } catch (Exception e) { }
            pfd = b.establish();
            if (pfd == null) throw new Exception("مجوز VPN داده نشد");

            TProxyService.TProxyStartService(yml.getPath(), pfd.getFd());
            tunOn = true;
            running = true;
            busy = false;
        } catch (Throwable e) {
            String m = e.getMessage() == null ? e.toString() : e.getMessage();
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
        if (proc != null) {
            proc.destroy();
            proc = null;
        }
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
