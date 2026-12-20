package com.boxters.app;

final class Ui {
    static final class Th {
        final String id, fa, en;
        final boolean light;
        final int bg, card, acc, txt, sub, ok;
        Th(String id, String fa, String en, boolean light, int bg, int card, int acc, int txt, int sub, int ok) {
            this.id = id; this.fa = fa; this.en = en; this.light = light;
            this.bg = bg; this.card = card; this.acc = acc; this.txt = txt; this.sub = sub; this.ok = ok;
        }
    }

    static final Th[] T = {
        new Th("snow", "برف", "Snow", true, 0xFFF4F6FB, 0xFFFFFFFF, 0xFF3B6CF6, 0xFF141B2D, 0xFF6B7589, 0xFF16A34A),
        new Th("mint", "نعنا", "Mint", true, 0xFFEDF8F3, 0xFFFFFFFF, 0xFF0F9F78, 0xFF10241C, 0xFF5E7A6E, 0xFF22C55E),
        new Th("sand", "شن", "Sand", true, 0xFFFBF5EC, 0xFFFFFDF8, 0xFFE07A2F, 0xFF2A1F14, 0xFF8A7761, 0xFF3F9D4A),
        new Th("midnight", "نیمه‌شب", "Midnight", false, 0xFF0B0F1A, 0xFF141A2A, 0xFF5B8CFF, 0xFFE8ECF6, 0xFF8892A8, 0xFF34D399),
        new Th("amoled", "آمولد", "AMOLED", false, 0xFF000000, 0xFF121212, 0xFF00B8F0, 0xFFF2F2F2, 0xFF8C8C8C, 0xFF4ADE80),
        new Th("dusk", "غروب", "Dusk", false, 0xFF17121F, 0xFF241B33, 0xFFB388FF, 0xFFEDE7F6, 0xFF9A8DB0, 0xFF5EEAD4),
    };

    static String lang = "fa";
    static Th th = T[3];

    static Th byId(String id) {
        for (Th x : T) if (x.id.equals(id)) return x;
        return T[3];
    }

    static boolean fa() { return lang.equals("fa"); }
    static String name(Th x) { return fa() ? x.fa : x.en; }

    private static final String[][] S = {
        {"st_off", "قطع شده", "Not connected"},
        {"st_busy", "در حال اتصال…", "Connecting…"},
        {"st_on", "متصل شد", "Connected"},
        {"tap_hint", "برای اتصال، دکمه رو بزن", "Tap the button to connect"},
        {"servers", "سرورها", "Servers"},
        {"add", "افزودن", "Add"},
        {"update", "بروزرسانی", "Update"},
        {"settings", "تنظیمات", "Settings"},
        {"language", "زبان", "Language"},
        {"th_light", "تم‌های روشن", "Light themes"},
        {"th_dark", "تم‌های تاریک", "Dark themes"},
        {"log", "گزارش اتصال", "Connection log"},
        {"empty", "هنوز سروری اضافه نشده.\nروی «افزودن» بزن.", "No servers yet.\nTap “Add”."},
        {"hint_del", "برای حذف، روی سرور نگه‌دار", "Long-press a server to delete it"},
        {"add_title", "افزودن سرور", "Add server"},
        {"add_hint", "لینک سرور (vless، vmess، trojan، ss) یا آدرس اشتراک رو بچسبون", "Paste a server link (vless, vmess, trojan, ss) or a subscription URL"},
        {"add_hint2", "اینجا بچسبون…", "Paste here…"},
        {"paste", "چسباندن", "Paste"},
        {"need_server", "اول یه سرور اضافه کن", "Add a server first"},
        {"checking", "در حال بررسی…", "Checking…"},
        {"added", "%d سرور اضافه شد", "%d server(s) added"},
        {"none", "لینک معتبری پیدا نشد", "No valid link found"},
        {"fetch_fail", "دریافت اشتراک ناموفق بود", "Could not fetch the subscription"},
        {"updated", "بروزرسانی شد (%d سرور)", "Updated (%d servers)"},
        {"no_subs", "اشتراکی برای بروزرسانی نیست", "No subscriptions to update"},
        {"delete_q", "این سرور حذف بشه؟", "Delete this server?"},
        {"delete", "حذف", "Delete"},
        {"no", "نه", "No"},
        {"clip_empty", "کلیپ‌بورد خالیه", "Clipboard is empty"},
        {"copy", "کپی", "Copy"},
        {"copied", "کپی شد", "Copied"},
        {"close", "بستن", "Close"},
        {"log_empty", "هنوز گزارشی نیست", "No log yet"},
        {"err_dns", "آدرس سرور پیدا نشد", "Server address not found"},
        {"err_xray", "Xray اجرا نشد", "Xray failed to start"},
        {"err_vpn", "مجوز VPN داده نشد", "VPN permission denied"},
        {"err_died", "Xray متوقف شد", "Xray stopped"},
    };

    static String t(String k) {
        for (String[] r : S) if (r[0].equals(k)) return fa() ? r[1] : r[2];
        return k;
    }
}
