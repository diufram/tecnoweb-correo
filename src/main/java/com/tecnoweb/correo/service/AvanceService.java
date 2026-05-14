
package com.tecnoweb.correo.service;


import com.tecnoweb.correo.avances.AvanceDTO;
import com.tecnoweb.correo.avances.AvanceRepositoryImpl;
import com.tecnoweb.correo.dato.ResponseDTO;
import java.util.List;

public class AvanceService {

    private final AvanceRepositoryImpl avanceRepository;

    public AvanceService() {
        this.avanceRepository = new AvanceRepositoryImpl();
    }

    public ResponseDTO all() {
        List<AvanceDTO> avances = null;
        String error = null;

        try {
            avances = avanceRepository.getAllAvances();
        } catch (Exception e) {
            error = "Error al obtener los avances: " + e.getMessage();
        }

        String title = "Lista de Avances";
        String[][] data = null;

        if (avances != null) {
            data = new String[avances.size() + 1][5];
            data[0] = new String[] { "ID", "NOTAS", "FOTO", "ESTADO", "RESERVA_ID" };

            for (int i = 0; i < avances.size(); i++) {
                AvanceDTO a = avances.get(i);
                data[i + 1][0] = a.getId();
                data[i + 1][1] = a.getNotas();
                data[i + 1][2] = a.getFoto();
                data[i + 1][3] = a.getEstado() != null ? a.getEstado().toString() : "";
                data[i + 1][4] = a.getReservaId();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> avances = null;
        String error = null;

        try {
            avances = avanceRepository.getAtrAvances(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener avances: " + e.getMessage();
        }

        String title = "Lista de Avances por Atributos";
        String[][] data = null;

        if (avances != null) {
            data = new String[avances.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < avances.size(); i++) {
                System.arraycopy(avances.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        AvanceDTO avance = new AvanceDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            avance.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!avance.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar avance", null, error);
        }

        try {
            avance = avanceRepository.findAvance(avance.getId());
        } catch (Exception e) {
            error = "Error al buscar avance: " + e.getMessage();
            avance = null;
        }

        return new ResponseDTO("Mostrar avance", avance != null ? avance.AvanceToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        AvanceDTO avance = new AvanceDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            avance.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (avance.isValidCreate()) {
                avance = avanceRepository.createAvance(
                    avance.getNotas(),
                    avance.getFoto(),
                    avance.getEstado() != null ? avance.getEstado().toString() : null,
                    avance.getReservaId()
                );
            } else {
                error = "Datos inválidos para crear avance";
            }
        } catch (Exception e) {
            error = "Error al crear avance: " + e.getMessage();
        }

        return new ResponseDTO("Crear avance", avance.AvanceToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        AvanceDTO avanceRequest = new AvanceDTO();

        for (String[] atrVal : atributosValor) {
            avanceRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!avanceRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar avance", null, error);
        }

        try {
            AvanceDTO avance = avanceRepository.findAvance(avanceRequest.getId());
            if (avance == null) {
                error = "Avance no encontrado";
                return new ResponseDTO("Actualizar avance", null, error);
            }

            if (avanceRequest.getNotas() != null) avance.setNotas(avanceRequest.getNotas());
            if (avanceRequest.getFoto() != null) avance.setFoto(avanceRequest.getFoto());
            if (avanceRequest.getEstado() != null) avance.setEstado(avanceRequest.getEstado());
            if (avanceRequest.getReservaId() != null) avance.setReservaId(avanceRequest.getReservaId());

            avance = avanceRepository.updateAvance(avance);
            return new ResponseDTO("Actualizar avance", avance.AvanceToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar avance: " + e.getMessage();
            return new ResponseDTO("Actualizar avance", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        AvanceDTO avance = new AvanceDTO();

        for (String[] atrVal : atributosValor) {
            avance.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!avance.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar avance", null, error);
        }

        try {
            boolean deleted = avanceRepository.deleteAvanceById(avance.getId());
            if (!deleted) {
                error = "No se pudo eliminar el avance";
            }
        } catch (Exception e) {
            error = "Error al eliminar avance: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar avance", null, error);
    }
}

