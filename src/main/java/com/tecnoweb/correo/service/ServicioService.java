
package com.tecnoweb.correo.service;


import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.servicios.ServicioDTO;
import com.tecnoweb.correo.servicios.ServicioRepositoryImpl;
import java.util.List;

public class ServicioService {

    private final ServicioRepositoryImpl servicioRepository;

    public ServicioService() {
        this.servicioRepository = new ServicioRepositoryImpl();
    }

    public ResponseDTO all() {
        List<ServicioDTO> servicios = null;
        String error = null;

        try {
            servicios = servicioRepository.getAllServicios();
        } catch (Exception e) {
            error = "Error al obtener los servicios: " + e.getMessage();
        }

        String title = "Lista de Servicios";
        String[][] data = null;

        if (servicios != null) {
            data = new String[servicios.size() + 1][4];
            data[0] = new String[] { "ID", "NOMBRE", "DETALLES", "PRECIO" };

            for (int i = 0; i < servicios.size(); i++) {
                ServicioDTO s = servicios.get(i);
                data[i + 1][0] = s.getId();
                data[i + 1][1] = s.getNombre();
                data[i + 1][2] = s.getDetalles();
                data[i + 1][3] = s.getPrecio() != null ? s.getPrecio().toString() : "";
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> servicios = null;
        String error = null;

        try {
            servicios = servicioRepository.getAtrServicios(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener servicios: " + e.getMessage();
        }

        String title = "Lista de Servicios por Atributos";
        String[][] data = null;

        if (servicios != null) {
            data = new String[servicios.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < servicios.size(); i++) {
                System.arraycopy(servicios.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        ServicioDTO servicio = new ServicioDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            servicio.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!servicio.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar servicio", null, error);
        }

        try {
            servicio = servicioRepository.findServicio(servicio.getId());
        } catch (Exception e) {
            error = "Error al buscar servicio: " + e.getMessage();
            servicio = null;
        }

        return new ResponseDTO("Mostrar servicio", servicio != null ? servicio.ServicioToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        ServicioDTO servicio = new ServicioDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            servicio.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (servicio.isValidCreate()) {
                servicio = servicioRepository.createServicio(
                    servicio.getNombre(),
                    servicio.getDetalles(),
                    servicio.getPrecio()
                );
            } else {
                error = "Datos inválidos para crear servicio";
            }
        } catch (Exception e) {
            error = "Error al crear servicio: " + e.getMessage();
        }

        return new ResponseDTO("Crear servicio", servicio.ServicioToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        ServicioDTO servicioRequest = new ServicioDTO();

        for (String[] atrVal : atributosValor) {
            servicioRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!servicioRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar servicio", null, error);
        }

        try {
            ServicioDTO servicio = servicioRepository.findServicio(servicioRequest.getId());
            if (servicio == null) {
                error = "Servicio no encontrado";
                return new ResponseDTO("Actualizar servicio", null, error);
            }

            if (servicioRequest.getNombre() != null) servicio.setNombre(servicioRequest.getNombre());
            if (servicioRequest.getDetalles() != null) servicio.setDetalles(servicioRequest.getDetalles());
            if (servicioRequest.getPrecio() != null) servicio.setPrecio(servicioRequest.getPrecio());

            servicio = servicioRepository.updateServicio(servicio);
            return new ResponseDTO("Actualizar servicio", servicio.ServicioToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar servicio: " + e.getMessage();
            return new ResponseDTO("Actualizar servicio", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        ServicioDTO servicio = new ServicioDTO();

        for (String[] atrVal : atributosValor) {
            servicio.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!servicio.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar servicio", null, error);
        }

        try {
            boolean deleted = servicioRepository.deleteServicioById(servicio.getId());
            if (!deleted) {
                error = "No se pudo eliminar el servicio";
            }
        } catch (Exception e) {
            error = "Error al eliminar servicio: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar servicio", null, error);
    }
}
