package servidor;

/** JSON que llega del cliente. Los nombres de campo deben coincidir con los del cliente. */
public class Peticiones {

    public static class Registro {
        public String usuario;
        public String claveLogin;     // la de LOGIN (NUNCA la de datos)
        public String clavePublica;   // Base64
        public String clavePrivada;   // Base64, ya cifrada con AES en el cliente
    }

    public static class Login {
        public String usuario;
        public String claveLogin;
        public String codigo2FA;     // solo si el usuario tiene 2FA activado
    }
}
