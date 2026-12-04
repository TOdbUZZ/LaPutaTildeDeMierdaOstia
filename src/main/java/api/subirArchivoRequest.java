package api;

public class subirArchivoRequest {
    private String nombreArchivo;
    private String contenidoBase64;
    private String claveAESCifrada;
    private String firma;

    public subirArchivoRequest(String nombreArchivo, String contenidoBase64, String claveAESCifrada){
        this.nombreArchivo = nombreArchivo;
        this.contenidoBase64 = contenidoBase64;
        this.claveAESCifrada = claveAESCifrada;
        
    }

    public subirArchivoRequest(String nombreArchivo, String contenidoBase64, String claveAESCifrada, String firma){
        this.nombreArchivo = nombreArchivo;
        this.contenidoBase64 = contenidoBase64;
        this. claveAESCifrada = claveAESCifrada;
        this.firma = firma;
    }

    //GETTERS
    public String getNombreArchivo(){
        return nombreArchivo;
    }

    public String getContenidoBase64(){
        return contenidoBase64;
    }

    public String getClaveAESCifrada(){
        return claveAESCifrada;
    }

    public String getFirma(){
        return firma;
    }

    //SETTERS
    public void setNombreArchivo(String nombreArchivo){
        this.nombreArchivo = nombreArchivo;
    }
    public void setContenedorBase64(String contenidoBase64){
        this.contenidoBase64 = contenidoBase64;
    }
    public void setClaveAESCifrada(String claveAESCifrada){
        this.claveAESCifrada = claveAESCifrada;
    }
    public void setFirma(String firma){
        this.firma = firma;
    }
}
