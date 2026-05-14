
package com.tecnoweb.correo.presupuestos;

/**
 *
 * @author isais
 */
import java.util.List;

public interface PresupuestoRepository {

    List<PresupuestoDTO> getAllPresupuestos();

    List<String[]> getAtrPresupuestos(String[] atributos, String atrs);

    PresupuestoDTO findPresupuesto(String id);

    PresupuestoDTO createPresupuesto(String detalles, Double monto,String telefono, String email, String servicio_id);

    PresupuestoDTO updatePresupuesto(PresupuestoDTO presupuesto);

    boolean deletePresupuestoById(String id);
}