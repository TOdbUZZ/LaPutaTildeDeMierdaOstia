package api;

/* JSON que se envia a POST /registro. Los nombres de campo tienen que coincidir con los del servidor. */
public class RegistroRequest {
    private String usuario;
    private String claveLogin;     // clave de LOGIN (la de datos NUNCA sale del cliente)
    private String clavePublica;   // Base64
    private String clavePrivada;   // Base64, ya cifrada con AES (clave de datos)

    public RegistroRequest(String usuario, String claveLogin, String clavePublica, String clavePrivada){
        this.usuario = usuario;
        this.claveLogin = claveLogin;
        this.clavePublica = clavePublica;
        this.clavePrivada = clavePrivada;
    }

    //GETTERS
    public String getUsuario(){
        return usuario;
    }
    public String getClaveLogin(){
        return claveLogin;
    }
    public String getClavePublica(){
        return clavePublica;
    }
    public String getClavePrivada(){
        return clavePrivada;
    }

    //SETTERS
    public void setUsuario(String usuario){
        this.usuario = usuario;
    }
    public void setClaveLogin(String claveLogin){
        this.claveLogin = claveLogin;
    }
    public void setClavePublica(String clavePublica){
        this.clavePublica = clavePublica;
    }
    public void setClavePrivada(String clavePrivada){
        this.clavePrivada = clavePrivada;
    }
}
