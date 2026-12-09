package pe.kennyh.sgt.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expiracionSegundos;

    public JwtService(@Value("${app.jwt.secret}") String secretBase64,
                      @Value("${app.jwt.expiration-seconds:3600}") long expiracionSegundos) {
        byte[] bytes = Decoders.BASE64.decode(secretBase64);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 256 bits");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expiracionSegundos = expiracionSegundos;
    }

    public String generar(String username, String rol) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("rol", rol)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(expiracionSegundos)))
                .signWith(key)
                .compact();
    }

    /** Devuelve el usuario si el token es válido y no ha expirado. */
    public Optional<String> validar(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public long getExpiracionSegundos() {
        return expiracionSegundos;
    }
}
