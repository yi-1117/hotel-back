package tw.com.ispan.eeit195_01_back.member.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;

@Service
public class JwtService {

    private static final String SECRET = "qwertyuiopasdfghjklzxcvbnm123456";
    private static final Key SECRET_KEY = Keys.hmacShaKeyFor(SECRET.getBytes());

    public String generateToken(Integer memberId) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 7L * 24 * 60 * 60 * 1000); // 7 天

        return Jwts.builder()
                .claim("id", memberId)
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(SECRET_KEY)
                .compact();
    }

    public Integer validateTokenAndGetMemberId(String token) {
        try {
            Jws<Claims> claimsJws = Jwts.parser()
                    .setSigningKey(SECRET_KEY)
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