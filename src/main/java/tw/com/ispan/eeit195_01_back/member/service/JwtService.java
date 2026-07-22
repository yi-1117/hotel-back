package tw.com.ispan.eeit195_01_back.member.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;

@Service
public class JwtService {

    // 密鑰改從設定值讀取，不再寫死在程式碼裡。application.properties 裡寫的是
    // jwt.secret=${JWT_SECRET:...}，本機開發真正要用的值放在（不進版控的）
    // application-local.properties；正式環境只要多設一個 JWT_SECRET 環境變數，
    // 這裡就會自動換成那個值，完全不用改程式碼、也不用重新編譯。
    @Value("${jwt.secret}")
    private String secret;

    private Key secretKey;

    // secretKey 依賴 secret 這個被注入的值，不能在宣告的當下（Spring 還沒把值
    // 注入進來之前）就算好，所以搬到 @PostConstruct——這個方法會在 Spring
    // 把 @Value 注入完成之後、這個物件開始被別人使用之前，自動執行一次。
    @PostConstruct
    private void init() {
        secretKey = Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(Integer memberId) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 7L * 24 * 60 * 60 * 1000); // 7 天

        return Jwts.builder()
                .claim("id", memberId) // 把 memberId 塞進 payload
                .setIssuedAt(now) // 簽發時間
                .setExpiration(expiration) // 過期時間（現在起算 7 天後）
                .signWith(secretKey) // 用密鑰簽章
                .compact(); // 組成最終字串 header.payload.signature
    }

    public Integer validateTokenAndGetMemberId(String token) {
        try {
            Jws<Claims> claimsJws = Jwts.parser()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token);

            Claims claims = claimsJws.getBody();
            return claims.get("id", Integer.class);

        } catch (ExpiredJwtException e) {
            throw new JwtException("Token expired");
        } catch (JwtException e) {
            throw new JwtException("Invalid token");
        }
    }
}