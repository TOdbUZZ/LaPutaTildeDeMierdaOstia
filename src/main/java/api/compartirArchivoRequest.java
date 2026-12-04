package api;

public class compartirArchivoRequest {
    private String nombreArchivo;
    private String usuarioDestino;
    private String claveCifradaDestino;

    public compartirArchivoRequest(String nombreArchivo, String usuarioDestino, String claveCifradaDestino){
        this.nombreArchivo = nombreArchivo;
        this.usuarioDestino = usuarioDestino;
        this.claveCifradaDestino = claveCifradaDestino;
    }

    //GETTERS
    public String getNombreArchivo(){
        return nombreArchivo;
    }
    public String getUsuarioDestino(){
        return usuarioDestino;
    }
    public String getClaveCifradaDestino(){
        return claveCifradaDestino;
    }

    //SETTERS
    public void setNombreArchivo(String nombreArchivo){
        this.nombreArchivo = nombreArchivo;
    }
    public void setUsuarioDestino(String usuarioDestino){
        this.usuarioDestino = usuarioDestino;
    }
    public void setClaveCifradaDestino(String claveCifradaDestino){
        this.claveCifradaDestino = claveCifradaDestino;
    }
}
