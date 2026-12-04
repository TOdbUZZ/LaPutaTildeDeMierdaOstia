package api;

import java.security.PrivateKey;
/*
 * Guarda en memoria (NO en disco) lo que el servidor nos da al hacer login.
 * El token se manda en las siguientes peticiones en lugar de usuario y contraseña.
 */
public class SesionCliente {
    private static String usuario;
    private static String token;
    private static String clavePublica;
    private static String clavePrivadaCifrada;
    private static PrivateKey clavePrivada;

    public static void iniciar(String usuario, String token, String clavePublica, String clavePrivadaCifrada) {
        SesionCliente.usuario = usuario;
        SesionCliente.token = token;
        SesionCliente.clavePublica = clavePublica;
        SesionCliente.clavePrivadaCifrada = clavePrivadaCifrada;
    }

    /** Llamar al cerrar sesion. */
    public static void cerrar() {
        usuario = null;
        token = null;
        clavePublica = null;
        clavePrivadaCifrada = null;
        clavePrivada = null;
    }

    public static boolean haySesion() { return token != null; }
    public static String getUsuario() { return usuario; }
    public static String getToken() { return token; }
    public static String getClavePublica() { return clavePublica; }
    public static String getClavePrivadaCifrada() { return clavePrivadaCifrada; }
    public static void setClavePrivada(PrivateKey priv) { clavePrivada = priv; }
    public static PrivateKey getClavePrivada() { return clavePrivada; }
}
