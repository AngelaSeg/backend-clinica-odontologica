package com.example.sistema.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    // Clave secreta para firmar los tokens (la leemos desde application.properties)
    @Value("${jwt.secret}")
    private String secret;

    // La clave ya transformada en formato criptográfico
    private SecretKey SECRET_KEY;

    // Tiempo de vida del token: 24 horas en milisegundos
    private final long EXPIRATION_TIME = 86400000;

    // Se ejecuta automáticamente cuando Spring arranca la app
    // Acá convertimos el texto del properties en una clave HS256 válida
    @PostConstruct
    public void init() {
        this.SECRET_KEY = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // 1. Generar el Token (El "Pase VIP")
    public String generateToken(String username) {
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SECRET_KEY)
                .compact();
    }

    // 2. Extraer el nombre de usuario del Token
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    // 3. Validar si el Token es correcto y no está vencido
    public boolean validateToken(String token, String username) {
        String extractedUsername = extractUsername(token);
        return (extractedUsername.equals(username) && !isTokenExpired(token));
    }

    // Método privado para verificar si expiró
    private boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    // Método privado para leer el contenido del Token
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(SECRET_KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}