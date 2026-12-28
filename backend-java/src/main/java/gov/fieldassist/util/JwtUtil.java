package gov.fieldassist.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private Key key() {
        // NOTE: for production, load a proper 256-bit key from a secrets manager, not application.properties
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(String uid, Long userId, String departmentCode, String jurisdictionId) {
        return Jwts.builder()
                .setSubject(uid)
                .claim("userId", userId)
                .claim("department", departmentCode)
                .claim("jurisdiction", jurisdictionId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key(), SignatureAlgorithm.HS256)
                .compact();
    }

    public io.jsonwebtoken.Claims parseToken(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build()
                .parseClaimsJws(token).getBody();
    }
}
