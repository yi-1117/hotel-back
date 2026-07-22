package tw.com.ispan.eeit195_01_back.member.filter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tw.com.ispan.eeit195_01_back.member.service.JwtService;

import java.io.IOException;
import java.util.regex.Pattern;

// 統一驗證會員 JWT，取代各 controller 手動解析 Authorization header
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Pattern MEMBER_DETAILS_WRITE = Pattern.compile("^/api/members/details/\\d+$");
    private static final Pattern REVIEW_CREATE = Pattern.compile("^/api/reviews$");
    private static final Pattern REVIEW_ITEM = Pattern.compile("^/api/reviews/\\d+$");
    private static final Pattern REVIEW_LIKE_TOGGLE = Pattern.compile("^/api/review-likes/toggle$");
    private static final Pattern REVIEW_COMMENT_ADD = Pattern.compile("^/api/review-comments/add$");

    @Autowired
    private JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (!requiresAuth(request)) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            respondUnauthorized(response, "Missing or invalid Authorization header");
            return;
        }

        try {
            Integer memberId = jwtService.validateTokenAndGetMemberId(authHeader.substring(7));
            request.setAttribute("memberId", memberId);
        } catch (JwtException e) {
            respondUnauthorized(response, e.getMessage());
            return;
        }

        chain.doFilter(request, response);
    }

    // 保護範圍是「以會員身份寫入資料」的端點清單，用方法 + 路徑白名單比對，
    // 而不是套用到全部 /api/**——因為登入、註冊這類端點本來就不該要求 token。
    // 目前涵蓋：個人資料寫入、評論新增/修改/刪除、按讚、留言。
    // 個人資料刪除、頭像上傳、密碼變更、LINE 綁定還沒納入，之後要擴大只要在這裡
    // 加規則即可，不需要改任何呼叫端的程式碼。
    private boolean requiresAuth(HttpServletRequest request) {
        String method = request.getMethod();
        String uri = request.getRequestURI();

        if ("POST".equalsIgnoreCase(method)) {
            return MEMBER_DETAILS_WRITE.matcher(uri).matches()
                    || REVIEW_CREATE.matcher(uri).matches()
                    || REVIEW_LIKE_TOGGLE.matcher(uri).matches()
                    || REVIEW_COMMENT_ADD.matcher(uri).matches();
        }
        if ("PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) {
            return REVIEW_ITEM.matcher(uri).matches();
        }
        return false;
    }

    private void respondUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":\"error\",\"message\":\"" + message + "\"}");
    }
}
