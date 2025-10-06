package com.company.auditdemo.audit.listener;

import com.company.auditdemo.audit.session.ClientSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.InetAddress;
import java.util.HashSet;
import java.util.Set;

@Component
public class AuthSuccessListener {

    // Cấu hình:
    // - Thêm IP/dải proxy tin cậy của bạn (ở đây dùng match theo string IP đơn).
    // - Nếu app chạy nội bộ và bạn muốn nhận cả IP private của client, set true.
    private static final Set<String> TRUSTED_PROXY_IPS = new HashSet<>(); // ví dụ: Set.of("10.0.0.2", "172.16.0.10");
    private static final boolean ALLOW_PRIVATE_CLIENTS = false;

    @EventListener
    public void onAuthSuccess(AuthenticationSuccessEvent event) {
        String ip = null;
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            ip = resolveClientIp(req);
        }
        ClientSession.storeIp(ip);
    }

    /** Lấy IP client theo mô hình "trusted proxy" */
    private String resolveClientIp(HttpServletRequest req) {
        String peer = req.getRemoteAddr();

        // Nếu request không đến từ proxy tin cậy => bỏ qua mọi X-Forwarded-*, dùng peer
        if (!isFromTrustedProxy(peer)) {
            return peer;
        }

        // 1) RFC 7239 - Forwarded: for=...
        String ip = parseForwarded(req.getHeader("Forwarded"));
        if (isUsable(ip)) return ip;

        // 2) X-Forwarded-For: phần tử đầu là client gốc
        ip = firstUsableFromCsv(req.getHeader("X-Forwarded-For"));
        if (isUsable(ip)) return ip;

        // 3) Các header khác (nếu hạ tầng bạn có dùng)
        String[] alts = {"X-Real-IP", "CF-Connecting-IP", "True-Client-IP",
                "X-Client-IP", "X-Cluster-Client-IP", "Fastly-Client-Ip"};
        for (String h : alts) {
            ip = cleanIp(req.getHeader(h));
            if (isUsable(ip)) return ip;
        }

        // 4) Fallback
        return peer;
    }

    private boolean isFromTrustedProxy(String addr) {
        try {
            InetAddress ip = InetAddress.getByName(addr);
            // coi proxy nằm trong mạng nội bộ cũng là "trusted" (thường thấy khi đặt LB/nginx nội bộ)
            if (ip.isSiteLocalAddress() || ip.isLoopbackAddress() || ip.isLinkLocalAddress()) {
                return true;
            }
            // hoặc match danh sách IP proxy tin cậy do bạn cấu hình
            return TRUSTED_PROXY_IPS.contains(addr);
        } catch (Exception ignored) {
            return false;
        }
    }

    private String parseForwarded(String forwarded) {
        if (forwarded == null || forwarded.isBlank()) return null;
        // ví dụ: Forwarded: for=192.0.2.60, for="[2001:db8::1]:1234";proto=https;by=...
        for (String element : forwarded.split(",")) {
            String[] pairs = element.trim().split(";");
            for (String pair : pairs) {
                String[] kv = pair.trim().split("=", 2);
                if (kv.length == 2 && "for".equalsIgnoreCase(kv[0].trim())) {
                    String token = stripQuotes(kv[1].trim());
                    String ip = extractHostPart(token);
                    ip = cleanIp(ip);
                    if (isUsable(ip)) return ip;
                }
            }
        }
        return null;
    }

    private String firstUsableFromCsv(String csv) {
        if (csv == null || csv.isBlank()) return null;
        // XFF có thể là: "client, proxy1, proxy2"
        for (String part : csv.split(",")) {
            String ip = cleanIp(part);
            if (isUsable(ip)) return ip;
        }
        return null;
    }

    private String cleanIp(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty() || "unknown".equalsIgnoreCase(s)) return null;
        return extractHostPart(s);
    }

    private String extractHostPart(String token) {
        if (token == null) return null;
        // IPv6: "[2001:db8::1]:1234" hoặc "[2001:db8::1]"
        if (token.startsWith("[")) {
            int end = token.indexOf(']');
            if (end > 0) return token.substring(1, end);
        }
        // IPv4: "1.2.3.4:1234" hoặc "1.2.3.4"
        int colon = token.indexOf(':');
        return colon > 0 ? token.substring(0, colon) : token;
    }

    private String stripQuotes(String s) {
        if (s == null) return null;
        if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private boolean isUsable(String ip) {
        if (ip == null) return false;
        try {
            InetAddress a = InetAddress.getByName(ip);
            // loại các loại địa chỉ ít hữu dụng
            if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress()) return false;

            // Nếu không cho phép client private => loại private/ULA
            if (!ALLOW_PRIVATE_CLIENTS) {
                if (a.isSiteLocalAddress()) return false;                 // 10/8, 172.16/12, 192.168/16
                if (isUniqueLocalIpv6(a)) return false;                   // fc00::/7
                if (isIpv4LinkLocal169254(a)) return false;               // 169.254/16
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isUniqueLocalIpv6(InetAddress a) {
        byte[] b = a.getAddress();
        return b.length == 16 && (b[0] & (byte) 0xFE) == (byte) 0xFC; // fc00::/7
    }

    private boolean isIpv4LinkLocal169254(InetAddress a) {
        byte[] b = a.getAddress();
        return b.length == 4 && (b[0] & 0xFF) == 169 && (b[1] & 0xFF) == 254;
    }
}
