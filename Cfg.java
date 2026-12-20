package com.boxters.app;

import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Cfg {
    static class U { String user = "", host = ""; int port = 443; Map<String, String> q = new HashMap<>(); }

    static boolean ok(String s) {
        return s.startsWith("vless://") || s.startsWith("vmess://") || s.startsWith("trojan://") || s.startsWith("ss://");
    }

    static String nz(String a, String b) { return a == null || a.isEmpty() ? b : a; }

    static byte[] b64(String s) {
        s = s.replaceAll("\\s", "").replace('-', '+').replace('_', '/');
        while (s.length() % 4 != 0) s += "=";
        return Base64.decode(s, Base64.DEFAULT);
    }

    static final Pattern LINK = Pattern.compile("(?i)(vless|vmess|trojan|ss)://[^\\s\"'<>]+");

    static List<String> scan(String s) {
        List<String> out = new ArrayList<>();
        Matcher m = LINK.matcher(s);
        while (m.find()) {
            String x = m.group();
            int i = x.indexOf("://");
            x = x.substring(0, i).toLowerCase() + x.substring(i);
            while (x.endsWith(",") || x.endsWith(";")) x = x.substring(0, x.length() - 1);
            if (!out.contains(x)) out.add(x);
        }
        return out;
    }

    static List<String> extract(String body) {
        body = body.trim();
        List<String> out = scan(body);
        if (out.isEmpty()) {
            try { out = scan(new String(b64(body), "UTF-8")); } catch (Exception e) { }
        }
        return out;
    }

    static String info(String l) {
        try {
            String sch = l.substring(0, l.indexOf("://")).toUpperCase();
            if (l.startsWith("vmess://")) {
                JSONObject j = vmessJson(l);
                return sch + " · " + nz(j.optString("net"), "tcp") + ("tls".equals(j.optString("tls")) ? " · tls" : "");
            }
            if (l.startsWith("ss://")) return sch;
            U u = parse(l);
            String r = sch + " · " + nz(u.q.get("type"), "tcp");
            String sec = nz(u.q.get("security"), "");
            if (!sec.isEmpty() && !sec.equals("none")) r += " · " + sec;
            return r;
        } catch (Exception e) {
            return "";
        }
    }

    static JSONObject vmessJson(String l) throws Exception {
        return new JSONObject(new String(b64(l.substring(8)), "UTF-8"));
    }

    static String name(String l) {
        try {
            if (l.startsWith("vmess://")) {
                JSONObject j = vmessJson(l);
                String p = j.optString("ps");
                return p.isEmpty() ? j.optString("add") : p;
            }
            int i = l.indexOf('#');
            if (i >= 0 && i < l.length() - 1) return URLDecoder.decode(l.substring(i + 1), "UTF-8");
            return parse(l).host;
        } catch (Exception e) {
            return l.length() > 30 ? l.substring(0, 30) : l;
        }
    }

    static void parseHp(U u, String hp) {
        if (hp.startsWith("[")) {
            int e = hp.indexOf(']');
            u.host = hp.substring(1, e);
            u.port = Integer.parseInt(hp.substring(e + 2).trim());
        } else {
            int c = hp.lastIndexOf(':');
            u.host = hp.substring(0, c);
            u.port = Integer.parseInt(hp.substring(c + 1).trim());
        }
    }

    static U parse(String l) throws Exception {
        U u = new U();
        String r = l.substring(l.indexOf("://") + 3);
        int h = r.indexOf('#');
        if (h >= 0) r = r.substring(0, h);
        int qm = r.indexOf('?');
        if (qm >= 0) {
            for (String kv : r.substring(qm + 1).split("&")) {
                int e = kv.indexOf('=');
                if (e > 0) u.q.put(kv.substring(0, e), URLDecoder.decode(kv.substring(e + 1), "UTF-8"));
            }
            r = r.substring(0, qm);
        }
        int sl = r.indexOf('/');
        if (sl >= 0) r = r.substring(0, sl);
        int at = r.lastIndexOf('@');
        u.user = URLDecoder.decode(at >= 0 ? r.substring(0, at) : "", "UTF-8");
        parseHp(u, r.substring(at + 1));
        return u;
    }

    static String ip(String h) {
        try {
            InetAddress[] a = InetAddress.getAllByName(h);
            for (InetAddress x : a) if (x instanceof Inet4Address) return x.getHostAddress();
            return a[0].getHostAddress();
        } catch (Exception e) {
            throw new RuntimeException(Ui.t("err_dns") + ": " + h);
        }
    }

    static JSONObject stream(Map<String, String> q, String host, String defSec) throws Exception {
        String net = nz(q.get("type"), "tcp");
        if (net.equals("splithttp")) net = "xhttp";
        if (!net.equals("ws") && !net.equals("grpc") && !net.equals("httpupgrade") && !net.equals("xhttp") && !net.equals("kcp")) net = "tcp";
        String path = nz(q.get("path"), "/");
        String hh = nz(q.get("host"), host);
        JSONObject s = new JSONObject().put("network", net);
        switch (net) {
            case "ws":
                s.put("wsSettings", new JSONObject().put("path", path).put("headers", new JSONObject().put("Host", hh)));
                break;
            case "grpc":
                s.put("grpcSettings", new JSONObject().put("serviceName", nz(q.get("serviceName"), "")).put("multiMode", "multi".equals(q.get("mode"))));
                break;
            case "httpupgrade":
                s.put("httpupgradeSettings", new JSONObject().put("path", path).put("host", hh));
                break;
            case "xhttp":
                s.put("xhttpSettings", new JSONObject().put("path", path).put("host", hh).put("mode", nz(q.get("mode"), "auto")));
                break;
            case "kcp": {
                JSONObject k = new JSONObject().put("header", new JSONObject().put("type", nz(q.get("headerType"), "none")));
                if (!nz(q.get("seed"), "").isEmpty()) k.put("seed", q.get("seed"));
                s.put("kcpSettings", k);
                break;
            }
            default:
                break;
        }
        String sec = nz(q.get("security"), defSec);
        String fp = nz(q.get("fp"), "");
        if (sec.equals("tls")) {
            JSONObject t = new JSONObject().put("serverName", nz(q.get("sni"), hh));
            if (!fp.isEmpty()) t.put("fingerprint", fp);
            String alpn = nz(q.get("alpn"), "");
            if (!alpn.isEmpty()) {
                JSONArray a = new JSONArray();
                for (String x : alpn.split(",")) a.put(x.trim());
                t.put("alpn", a);
            }
            if ("1".equals(q.get("allowInsecure")) || "1".equals(q.get("insecure"))) t.put("allowInsecure", true);
            s.put("security", "tls").put("tlsSettings", t);
        } else if (sec.equals("reality")) {
            JSONObject t = new JSONObject()
                    .put("serverName", nz(q.get("sni"), hh))
                    .put("fingerprint", nz(fp, "chrome"))
                    .put("publicKey", nz(q.get("pbk"), ""))
                    .put("shortId", nz(q.get("sid"), ""))
                    .put("spiderX", nz(q.get("spx"), ""));
            s.put("security", "reality").put("realitySettings", t);
        }
        return s;
    }

    static JSONObject outbound(String l) throws Exception {
        JSONObject ob = new JSONObject().put("tag", "proxy");

        if (l.startsWith("vmess://")) {
            JSONObject j = vmessJson(l);
            String host = j.getString("add").trim();
            Map<String, String> q = new HashMap<>();
            q.put("type", nz(j.optString("net"), "tcp"));
            q.put("host", j.optString("host"));
            q.put("path", j.optString("path"));
            q.put("serviceName", j.optString("path"));
            q.put("security", "tls".equals(j.optString("tls")) ? "tls" : "none");
            q.put("sni", j.optString("sni"));
            q.put("alpn", j.optString("alpn"));
            q.put("fp", j.optString("fp"));
            q.put("headerType", j.optString("type"));
            String sc = j.optString("scy");
            if (sc.isEmpty()) sc = "auto";
            JSONObject usr = new JSONObject().put("id", j.getString("id").trim()).put("alterId", j.optInt("aid", 0)).put("security", sc);
            ob.put("protocol", "vmess").put("settings", new JSONObject().put("vnext", new JSONArray().put(
                    new JSONObject().put("address", ip(host)).put("port", Integer.parseInt(j.optString("port", "443").trim()))
                            .put("users", new JSONArray().put(usr)))));
            ob.put("streamSettings", stream(q, host, "none"));
            return ob;
        }

        if (l.startsWith("ss://")) {
            String r = l.substring(5);
            int h = r.indexOf('#');
            if (h >= 0) r = r.substring(0, h);
            int qm = r.indexOf('?');
            if (qm >= 0) r = r.substring(0, qm);
            String ui, hp;
            int at = r.lastIndexOf('@');
            if (at >= 0) {
                ui = r.substring(0, at).replace("%3D", "=");
                hp = r.substring(at + 1);
                if (!ui.contains(":")) ui = new String(b64(ui), "UTF-8");
                else ui = URLDecoder.decode(ui, "UTF-8");
            } else {
                String d = new String(b64(r), "UTF-8");
                at = d.lastIndexOf('@');
                ui = d.substring(0, at);
                hp = d.substring(at + 1);
            }
            if (hp.endsWith("/")) hp = hp.substring(0, hp.length() - 1);
            U u = new U();
            parseHp(u, hp);
            int c = ui.indexOf(':');
            JSONObject sv = new JSONObject().put("address", ip(u.host)).put("port", u.port)
                    .put("method", ui.substring(0, c)).put("password", ui.substring(c + 1));
            ob.put("protocol", "shadowsocks").put("settings", new JSONObject().put("servers", new JSONArray().put(sv)));
            return ob;
        }

        U u = parse(l);
        String addr = ip(u.host);
        if (l.startsWith("vless://")) {
            JSONObject usr = new JSONObject().put("id", u.user).put("encryption", nz(u.q.get("encryption"), "none"));
            if (!nz(u.q.get("flow"), "").isEmpty()) usr.put("flow", u.q.get("flow"));
            ob.put("protocol", "vless").put("settings", new JSONObject().put("vnext", new JSONArray().put(
                    new JSONObject().put("address", addr).put("port", u.port).put("users", new JSONArray().put(usr)))));
            ob.put("streamSettings", stream(u.q, u.host, "none"));
        } else {
            ob.put("protocol", "trojan").put("settings", new JSONObject().put("servers", new JSONArray().put(
                    new JSONObject().put("address", addr).put("port", u.port).put("password", u.user))));
            ob.put("streamSettings", stream(u.q, u.host, "tls"));
        }
        return ob;
    }

    static JSONObject full(String l) throws Exception {
        JSONObject in = new JSONObject().put("tag", "socks").put("listen", "127.0.0.1").put("port", 10808).put("protocol", "socks")
                .put("settings", new JSONObject().put("udp", true).put("auth", "noauth").put("ip", "127.0.0.1"))
                .put("sniffing", new JSONObject().put("enabled", true).put("destOverride", new JSONArray().put("http").put("tls")));
        JSONObject root = new JSONObject();
        root.put("log", new JSONObject().put("loglevel", "warning"));
        root.put("inbounds", new JSONArray().put(in));
        root.put("outbounds", new JSONArray().put(outbound(l)).put(new JSONObject().put("protocol", "freedom").put("tag", "direct")));
        return root;
    }
}
