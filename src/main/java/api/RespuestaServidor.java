package api;

/* JSON que devuelve el servidor (login, registro y perfil). */
public class RespuestaServidor {
    public boolean ok;
    public String mensaje;
    public String clavePublica;
    public String clavePrivada;      // cifrada: solo se abre con la clave de datos
    public String token;             // JWT (solo en el login)
    public Long expiraEnSegundos;
    public java.util.List<informacionArchivo> archivos;
    public String contenidoBase64;
    public String claveAesCifrada;
    public String uriQR;          // solo en el login (2FA)
    public String secreto2FA;      // solo en el login (2FA)
    public boolean requiere2FA;      // solo en el login (2FA)
    public String firma; // firma digital SHA256withRSA del archivo
    public String usuarioQueFirma; // usuario que firmó el archivo

}
