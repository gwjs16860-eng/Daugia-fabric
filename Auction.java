package vn.daugia;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

/** Logic đấu giá, không phụ thuộc Minecraft. */
public class Auction {
    // Neo đầu và cuối dòng: chat người chơi có "Ten: " phía trước nên không giả được.
    private static final Pattern PAY = Pattern.compile("^Bạn nhận được \\$([0-9][0-9.,]*)([KMBkmb])? từ (\\S+)$");

    public record Payment(String name, long amount) {}

    public static Payment parse(String line) {
        String s = Normalizer.normalize(line, Normalizer.Form.NFC).replaceAll("§.", "").trim();
        Matcher m = PAY.matcher(s);
        if (!m.matches()) return null;
        String n = m.group(1), unit = m.group(2);
        // "10,000" là mười nghìn, còn "1.5K" là 1500
        if (unit == null && n.matches("\\d{1,3}([.,]\\d{3})+")) n = n.replaceAll("[.,]", "");
        else n = n.replace(',', '.');
        long mult = unit == null ? 1 : switch (unit.toUpperCase()) { case "K" -> 1_000L; case "M" -> 1_000_000L; default -> 1_000_000_000L; };
        try {
            return new Payment(m.group(3), new BigDecimal(n).multiply(BigDecimal.valueOf(mult)).longValue());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 1500 -> "1.5k", 100000000000 -> "100b" */
    public static String fmt(long v) {
        long unit = v >= 1_000_000_000L ? 1_000_000_000L : v >= 1_000_000L ? 1_000_000L : v >= 1_000L ? 1_000L : 1L;
        String suffix = unit == 1_000_000_000L ? "b" : unit == 1_000_000L ? "m" : unit == 1_000L ? "k" : "";
        return BigDecimal.valueOf(v).divide(BigDecimal.valueOf(unit)).stripTrailingZeros().toPlainString() + suffix;
    }

    public final Map<String, Long> totals = new LinkedHashMap<>();
    public String item = "", leader = null;
    public long best = 0, min = 0, endAt = 0;
    public boolean running = false, accumulate = true;

    public void start(String item, int seconds, long min, long now) {
        totals.clear();
        this.item = item; this.min = min; leader = null; best = 0;
        endAt = now + seconds * 1000L;
        running = true;
    }

    /** Trả về true nếu có người dẫn đầu hoặc giá cao nhất mới. */
    public boolean pay(Payment p, long now) {
        if (!running || now >= endAt) return false;
        long total = accumulate ? totals.getOrDefault(p.name(), 0L) + p.amount() : p.amount();
        totals.merge(p.name(), total, accumulate ? (a, b) -> b : Math::max);
        if (total < min || total <= best) return false;
        best = total; leader = p.name();
        if (endAt - now < 10_000) endAt = now + 10_000; // chống snipe
        return true;
    }

    public long secondsLeft(long now) { return Math.max(0, (endAt - now + 999) / 1000); }
}
