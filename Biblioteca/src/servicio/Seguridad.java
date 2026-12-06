package servicio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class Seguridad {
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int BYTES_SAL = 16;

    private Seguridad() {
    }

    public static String generarSal() {
        byte[] sal = new byte[BYTES_SAL];
        ALEATORIO.nextBytes(sal);
        return HexFormat.of().formatHex(sal);
    }

    public static String resumen(String sal, String contrasena) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((sal + contrasena).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Este Java no tiene el algoritmo SHA-256.", e);
        }
    }

    public static boolean verificar(String contrasena, String sal, String hashGuardado) {
        if (contrasena == null || sal == null || hashGuardado == null) {
            return false;
        }
        byte[] calculado = resumen(sal, contrasena).getBytes(StandardCharsets.US_ASCII);
        byte[] guardado = hashGuardado.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(calculado, guardado);
    }
}
