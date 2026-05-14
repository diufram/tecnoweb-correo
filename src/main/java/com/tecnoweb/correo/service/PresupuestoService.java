/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.service;

import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.presupuestos.PresupuestoDTO;
import com.tecnoweb.correo.presupuestos.PresupuestoRepositoryImpl;
import java.util.List;

public class PresupuestoService {

    private final PresupuestoRepositoryImpl presupuestoRepository;

    public PresupuestoService() {
        this.presupuestoRepository = new PresupuestoRepositoryImpl();
    }

    public ResponseDTO all() {
        List<PresupuestoDTO> presupuestos = null;
        String error = null;

        try {
            presupuestos = presupuestoRepository.getAllPresupuestos();
        } catch (Exception e) {
            error = "Error al obtener los presupuestos: " + e.getMessage();
        }

        String title = "Lista de Presupuestos";
        String[][] data = null;

        if (presupuestos != null) {
            data = new String[presupuestos.size() + 1][6];
            data[0] = new String[]{"ID", "DETALLES", "MONTO", "TELEFONO", "EMAIL", "SERVICIO_ID"};

            for (int i = 0; i < presupuestos.size(); i++) {
                PresupuestoDTO p = presupuestos.get(i);
                data[i + 1][0] = p.getId();
                data[i + 1][1] = p.getDetalles();
                data[i + 1][2] = String.valueOf(p.getMonto());
                data[i + 1][3] = p.getTelefono();
                data[i + 1][4] = p.getEmail();
                data[i + 1][5] = p.getServicio();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> presupuestos = null;
        String error = null;

        try {
            presupuestos = presupuestoRepository.getAtrPresupuestos(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener presupuestos: " + e.getMessage();
        }

        String title = "Lista de Presupuestos por Atributos";
        String[][] data = null;

        if (presupuestos != null) {
            data = new String[presupuestos.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < presupuestos.size(); i++) {
                System.arraycopy(presupuestos.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        PresupuestoDTO presupuesto = new PresupuestoDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            presupuesto.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!presupuesto.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar presupuesto", null, error);
        }

        try {
            presupuesto = presupuestoRepository.findPresupuesto(presupuesto.getId());
        } catch (Exception e) {
            error = "Error al buscar presupuesto: " + e.getMessage();
            presupuesto = null;
        }

        return new ResponseDTO("Mostrar presupuesto", presupuesto != null ? presupuesto.PresupuestoToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        PresupuestoDTO presupuesto = new PresupuestoDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            presupuesto.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (presupuesto.isValidCreate()) {
                presupuesto = presupuestoRepository.createPresupuesto(
                        presupuesto.getDetalles(),
                        presupuesto.getMonto(),
                        presupuesto.getTelefono(),
                        presupuesto.getEmail(),
                        presupuesto.getServicio()
                );
            } else {
                error = "Datos inválidos para crear presupuesto";
            }
        } catch (Exception e) {
            error = "Error al crear presupuesto: " + e.getMessage();
        }

        return new ResponseDTO("Crear presupuesto", presupuesto.PresupuestoToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        PresupuestoDTO presupuestoRequest = new PresupuestoDTO();

        for (String[] atrVal : atributosValor) {
            presupuestoRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!presupuestoRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar presupuesto", null, error);
        }

        try {
            PresupuestoDTO presupuesto = presupuestoRepository.findPresupuesto(presupuestoRequest.getId());
            if (presupuesto == null) {
                error = "Presupuesto no encontrado";
                return new ResponseDTO("Actualizar presupuesto", null, error);
            }

            if (presupuestoRequest.getDetalles() != null) {
                presupuesto.setDetalles(presupuestoRequest.getDetalles());
            }
            if (presupuestoRequest.getMonto() != null) {
                presupuesto.setMonto(presupuestoRequest.getMonto());
            }
            if (presupuestoRequest.getTelefono() != null) {
                presupuesto.setTelefono(presupuestoRequest.getTelefono());
            }
            if (presupuestoRequest.getEmail() != null) {
                presupuesto.setEmail(presupuestoRequest.getEmail());
            }
            if (presupuestoRequest.getServicio() != null) {
                presupuesto.setServicio(presupuestoRequest.getServicio());
            }

            presupuesto = presupuestoRepository.updatePresupuesto(presupuesto);
            return new ResponseDTO("Actualizar presupuesto", presupuesto.PresupuestoToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar presupuesto: " + e.getMessage();
            return new ResponseDTO("Actualizar presupuesto", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        PresupuestoDTO presupuesto = new PresupuestoDTO();

        for (String[] atrVal : atributosValor) {
            presupuesto.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!presupuesto.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar presupuesto", null, error);
        }

        try {
            boolean deleted = presupuestoRepository.deletePresupuestoById(presupuesto.getId());
            if (!deleted) {
                error = "No se pudo eliminar el presupuesto";
            }
        } catch (Exception e) {
            error = "Error al eliminar presupuesto: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar presupuesto", null, error);
    }
}
