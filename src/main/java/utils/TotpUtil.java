package utils;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class TotpUtil {

    private static final String ALFABETO_BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public static String generarSecretoBase32() {
        byte[] bytes = new byte[20];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        int buffer = 0, bitsEnBuffer = 0;
        for (byte b : bytes) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsEnBuffer += 8;
            while (bitsEnBuffer >= 5) {
                bitsEnBuffer -= 5;
                sb.append(ALFABETO_BASE32.charAt((buffer >> bitsEnBuffer) & 0x1F));
            }
        }
        return sb.toString();
    }

    public static String construirUriQr(String usuario, String secretoBase32) {
        return "otpauth://totp/GaleriaSecreta:" + usuario
                + "?secret=" + secretoBase32 + "&issuer=GaleriaSecreta";
    }

    public static boolean verificarCodigo(String secretoBase32, String codigoUsuario) {
        if (secretoBase32 == null || codigoUsuario == null || !codigoUsuario.matches("\\d{6}")) {
            return false;
        }
        try {
            byte[] clave = decodificarBase32(secretoBase32);
            long ventanaActual = (System.currentTimeMillis() / 1000L) / 30L;
            for (long offset = -1; offset <= 1; offset++) {
                String esperado = generarCodigoEnVentana(clave, ventanaActual + offset);
                if (esperado.equals(codigoUsuario)) return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    public static javafx.scene.image.Image generarImagenQr(String texto, int tamano) throws Exception {
        com.google.zxing.common.BitMatrix matrix = new com.google.zxing.qrcode.QRCodeWriter()
                .encode(texto, com.google.zxing.BarcodeFormat.QR_CODE, tamano, tamano);

        javafx.scene.image.WritableImage img = new javafx.scene.image.WritableImage(tamano, tamano);
        javafx.scene.image.PixelWriter pw = img.getPixelWriter();
        for (int x = 0; x < tamano; x++) {
            for (int y = 0; y < tamano; y++) {
                pw.setColor(x, y, matrix.get(x, y)
                        ? javafx.scene.paint.Color.BLACK
                        : javafx.scene.paint.Color.WHITE);
            }
        }
        return img;
    }

    private static String generarCodigoEnVentana(byte[] clave, long ventana) throws Exception {
        byte[] datos = ByteBuffer.allocate(8).putLong(ventana).array();
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(clave, "HmacSHA1"));
        byte[] hash = mac.doFinal(datos);

        int offset = hash[hash.length - 1] & 0x0F;
        int binario = ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);

        return String.format(Locale.ROOT, "%06d", binario % 1_000_000);
    }

    private static byte[] decodificarBase32(String base32) {
        String limpio = base32.trim().replace("=", "").toUpperCase(Locale.ROOT);
        byte[] salida = new byte[limpio.length() * 5 / 8];
        int buffer = 0, bitsEnBuffer = 0, idx = 0;
        for (char c : limpio.toCharArray()) {
            int val = ALFABETO_BASE32.indexOf(c);
            if (val < 0) throw new IllegalArgumentException("Base32 inválido");
            buffer = (buffer << 5) | val;
            bitsEnBuffer += 5;
            if (bitsEnBuffer >= 8) {
                bitsEnBuffer -= 8;
                salida[idx++] = (byte) ((buffer >> bitsEnBuffer) & 0xFF);
            }
        }
        return salida;
    }
}
