package api;

public class informacionArchivo {
    private String nombreArchivo;
    private String usuarioPropietario;

    public informacionArchivo(String nombreArchivo, String usuarioPropietario){
        this.nombreArchivo = nombreArchivo;
        this.usuarioPropietario = usuarioPropietario;
    }

    //GETTERS
    public String getNombreArchivo(){
        return nombreArchivo;
    }
    public String getUsuarioPropietario(){
        return usuarioPropietario;
    }

    //SETTERS
    public void setNombreArchivo(String nombreArchivo){
        this.nombreArchivo = nombreArchivo;
    }
    public void setUsuarioPropietario(String usuarioPropietario){
        this.usuarioPropietario = usuarioPropietario;
    }
}
