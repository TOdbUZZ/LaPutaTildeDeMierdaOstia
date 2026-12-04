package servidor;

import java.nio.file.*;
import java.util.*;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import api.*;

public class ArchivosHandler extends AutenticadoHandler {
    private final UsuarioRepositorio repositorio;
    private final Gson gson = new Gson();
    private final Path carpetasDatos = utils.Rutas.resolver("servidor_datos");
    private final Path archivoIndice = carpetasDatos.resolve("indice.json");

    private static class RegistroArchivo {
        String idFisico;
        String nombreArchivo;
        String propietario;
        String usuarioAcceso;
        String claveAESCifrda;
        String firma;
    }

    public ArchivosHandler(JwtUtil jwt, UsuarioRepositorio repositorio) throws Exception {
        super(jwt);
        this.repositorio = repositorio;
        Files.createDirectories(carpetasDatos);
        if (!Files.exists(archivoIndice)) {
            Files.writeString(archivoIndice, "[]");
        }
    }

    @Override
    protected synchronized void procesar(HttpExchange ex, String body, String usuario) throws Exception {
        String ruta = ex.getRequestURI().getPath();
        List<RegistroArchivo> indice = leerIndice();

        if (ruta.endsWith("/subir")) {
            subirArchivoRequest reqAux = gson.fromJson(body, subirArchivoRequest.class);
            String idFisico = UUID.randomUUID().toString() + ".aes";
            Files.writeString(carpetasDatos.resolve(idFisico), reqAux.getContenidoBase64());

            RegistroArchivo reg = new RegistroArchivo();
            reg.idFisico = idFisico;
            reg.nombreArchivo = reqAux.getNombreArchivo();
            reg.propietario = usuario;
            reg.usuarioAcceso = usuario;
            reg.claveAESCifrda = reqAux.getClaveAESCifrada();
            reg.firma = reqAux.getFirma();
            indice.add(reg);
            guardarIndice(indice);

            responder(ex, 200, true, "Archivo subido correctamente");
        }

        else if (ruta.endsWith("/listar")) {
            List<informacionArchivo> lista = new ArrayList<>();

            for (RegistroArchivo r : indice) {
                if (r.usuarioAcceso.equals(usuario)) {
                    lista.add(new informacionArchivo(r.nombreArchivo, r.propietario));
                }
            }
            RespuestaServidor respuesta = new RespuestaServidor();
            respuesta.ok = true;
            respuesta.mensaje = "OK";
            respuesta.archivos = lista;
            responderObjeto(ex, 200, respuesta);
        }

        else if (ruta.endsWith("/descargar")) {
            informacionArchivo req = gson.fromJson(body, informacionArchivo.class);
            for (RegistroArchivo r : indice) {
                if (r.usuarioAcceso.equals(usuario) && r.nombreArchivo.equals(req.getNombreArchivo())) {
                    RespuestaServidor respuesta = new RespuestaServidor();
                    respuesta.ok = true;
                    respuesta.mensaje = "OK";
                    respuesta.contenidoBase64 = Files.readString(carpetasDatos.resolve(r.idFisico));
                    respuesta.claveAesCifrada = r.claveAESCifrda;
                    respuesta.firma = r.firma;
                    respuesta.usuarioQueFirma = r.propietario;
                    responderObjeto(ex, 200, respuesta);
                    return;
                }
            }
            responder(ex, 400, false, "Archivo no encontrado");
        }

        else if (ruta.endsWith("/clave-publica")) {
            LoginRequest req = gson.fromJson(body, LoginRequest.class);
            Usuario destino = repositorio.buscar(req.getUsuario());

            if (destino == null) {
                responder(ex, 400, false, "El destinatario no existe");
                return;
            }

            RespuestaServidor respuesta = new RespuestaServidor();
            respuesta.ok = true;
            respuesta.mensaje = "OK";
            respuesta.clavePublica = destino.clavePublica;
            responderObjeto(ex, 200, respuesta);
        }

        else if (ruta.endsWith("/compartir")) {
            compartirArchivoRequest req = gson.fromJson(body, compartirArchivoRequest.class);
            RegistroArchivo original = null;

            for (RegistroArchivo r : indice) {
                if (r.usuarioAcceso.equals(usuario) && r.nombreArchivo.equals(req.getNombreArchivo())) {
                    original = r;
                    break;
                }
            }

            if (original == null) {
                responder(ex, 400, false, "No tienes permiso sobre este archivo");
                return;
            }

            if (repositorio.buscar(req.getUsuarioDestino()) == null) {
                responder(ex, 400, false, "El usuario destino no existe");
                return;
            }

            final String idObjetivo = original.idFisico;
            indice.removeIf(r -> r.idFisico.equals(idObjetivo) && r.usuarioAcceso.equals(req.getUsuarioDestino()));

            RegistroArchivo compartido = new RegistroArchivo();
            compartido.idFisico = original.idFisico;
            compartido.nombreArchivo = original.nombreArchivo;
            compartido.propietario = original.propietario;
            compartido.usuarioAcceso = req.getUsuarioDestino();
            compartido.claveAESCifrda = req.getClaveCifradaDestino();
            compartido.firma = original.firma;
            indice.add(compartido);
            guardarIndice(indice);

            responder(ex, 200, true, "Archivo compartido con " + req.getUsuarioDestino());
        }

        else if (ruta.endsWith("/eliminar")) {
            informacionArchivo req = gson.fromJson(body, informacionArchivo.class);
            String nombre = req != null ? req.getNombreArchivo() : null;
            if (nombre == null || nombre.isBlank()) {
                responder(ex, 400, false, "Falta el nombre del archivo");
                return;
            }

            String idFisicoABorrar = null;
            for (RegistroArchivo r : indice) {
                if (r.usuarioAcceso.equals(usuario) && r.nombreArchivo.equals(nombre)) {
                    idFisicoABorrar = r.idFisico;
                    break;
                }
            }

            if (idFisicoABorrar == null) {
                responder(ex, 400, false, "Archivo no encontrado");
                return;
            }

            final String idObjetivo = idFisicoABorrar;
            indice.removeIf(r -> r.idFisico.equals(idObjetivo) && (r.propietario.equals(usuario) || r.usuarioAcceso.equals(usuario)));

            boolean sigueEnUso = indice.stream().anyMatch(r -> r.idFisico.equals(idObjetivo));
            if (!sigueEnUso) {
                Files.deleteIfExists(carpetasDatos.resolve(idObjetivo));
            }

            guardarIndice(indice);
            responder(ex, 200, true, "Archivo eliminado del servidor");
        }

        else {
            responder(ex, 400, false, "Ruta no encontrada");
        }
    }

    private List<RegistroArchivo> leerIndice() throws Exception {
        Files.createDirectories(carpetasDatos);
        if (!Files.exists(archivoIndice)) {
            Files.writeString(archivoIndice, "[]");
            return new ArrayList<>();
        }
        List<RegistroArchivo> l = gson.fromJson(Files.readString(archivoIndice),
                new TypeToken<List<RegistroArchivo>>() {}.getType());
        return l != null ? l : new ArrayList<>();
    }

    private void guardarIndice(List<RegistroArchivo> l) throws Exception {
        Files.createDirectories(carpetasDatos);
        Files.writeString(archivoIndice, gson.toJson(l));
    }
}