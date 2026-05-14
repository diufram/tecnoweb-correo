
package com.tecnoweb.correo.reserva_servicios;


import java.util.List;

public interface ReservaServicioRepository {

    List<ReservaServicioDTO> getAllReservaServicios();

    List<String[]> getAtrReservaServicios(String[] atributos, String atrs);

    ReservaServicioDTO findReservaServicio(String id);

    ReservaServicioDTO createReservaServicio(String reserva_id, String servicio_id);

    ReservaServicioDTO updateReservaServicio(ReservaServicioDTO reservaServicio);

    boolean deleteReservaServicioById(String id);
}

