package com.misistemavendemas.apimovil;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

/** Emisión y validación de tokens de acceso (JWT HS256) y generación de tokens de renovación opacos. */
public final class TokensJwt {

    private static final SecureRandom RNG = new SecureRandom();

    private TokensJwt() {
    }

    public static String acceso(int idUsuario, int idEmpresa) {
        Date ahora = new Date();
        return JWT.create()
                .withIssuer(ApiConfig.ISSUER)
                .withAudience(ApiConfig.AUDIENCE)
                .withSubject(String.valueOf(idUsuario))
                .withClaim("emp", idEmpresa)
                .withClaim("typ", "acc")
                .withJWTId(UUID.randomUUID().toString())
                .withIssuedAt(ahora)
                .withExpiresAt(new Date(ahora.getTime() + ApiConfig.accesoMinutos() * 60_000L))
                .sign(Algorithm.HMAC256(ApiConfig.secreto()));
    }

    /** Devuelve el JWT verificado (firma, emisor, audiencia, vigencia y tipo) o null si no es válido. */
    public static DecodedJWT verificar(String token) {
        try {
            DecodedJWT jwt = JWT.require(Algorithm.HMAC256(ApiConfig.secreto()))
                    .withIssuer(ApiConfig.ISSUER)
                    .withAudience(ApiConfig.AUDIENCE)
                    .withClaim("typ", "acc")
                    .acceptLeeway(10)
                    .build().verify(token);
            if (jwt.getSubject() == null || jwt.getClaim("emp").isNull()) {
                return null;
            }
            return jwt;
        } catch (IllegalStateException e) {
            throw e; // secreto sin configurar: que el filtro responda 503
        } catch (Exception e) {
            return null;
        }
    }

    /** 256 bits aleatorios en base64url (se entrega al cliente; en la base solo se guarda su hash). */
    public static String nuevoRefresh() {
        byte[] b = new byte[32];
        RNG.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    public static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte x : d) {
                sb.append(String.format("%02x", x));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
