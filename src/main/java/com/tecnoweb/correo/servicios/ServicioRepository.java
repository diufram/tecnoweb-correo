
package com.tecnoweb.correo.servicios;

import java.util.List;

/**
 *
 * @author isais
 */
public interface ServicioRepository {

    List<ServicioDTO> getAllServicios();
    
    List<String[]> getAtrServicios(String[] atributos, String atrs);

    ServicioDTO findServicio(String id);

    ServicioDTO createServicio(String nombre, String detalles, Double precio);

    ServicioDTO updateServicio(ServicioDTO servicio);

    boolean deleteServicioById(String id);
}