package api;

public class LoginRequest {
    private String usuario;
    private String claveLogin;
    private String codigo2FA;     // solo si el usuario tiene 2FA activado

    public LoginRequest(String usuario, String claveLogin) {
        this.usuario = usuario;
        this.claveLogin = claveLogin;
    }

    public LoginRequest(String usuario, String claveLogin, String codigo2FA){
        this.usuario = usuario;
        this.claveLogin = claveLogin;
        this.codigo2FA = codigo2FA;
    }

    //GETTERS
    public String getUsuario(){
        return usuario;
    }
    public String getClaveLogin(){
        return claveLogin;
    }

    public String getCodigo2FA(){
        return codigo2FA;
    }

    //SETTERS
    public void setUsuario(String usuario){
        this.usuario = usuario;
    }
    public void setClaveLogin(String claveLogin){
        this.claveLogin = claveLogin;
    }

    public void setCodigo2FA(String codigo2FA){
        this.codigo2FA = codigo2FA;
    }
}
