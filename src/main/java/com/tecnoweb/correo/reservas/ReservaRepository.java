
package com.tecnoweb.correo.reservas;

import java.util.List;

public interface ReservaRepository {

    List<ReservaDTO> getAllReservas();

    List<String[]> getAtrReservas(String[] atributos, String atrs);

    ReservaDTO findReserva(String id);

    ReservaDTO createReserva(String fecha, String hora, String estado, String cliente_id);

    ReservaDTO updateReserva(ReservaDTO reserva);

    boolean deleteReservaById(String id);
}
