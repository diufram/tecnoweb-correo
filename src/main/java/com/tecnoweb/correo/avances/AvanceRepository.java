/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.avances;

import java.util.List;

public interface AvanceRepository {

    List<AvanceDTO> getAllAvances();

    List<String[]> getAtrAvances(String[] atributos, String atrs);

    AvanceDTO findAvance(String id);

    AvanceDTO createAvance(String notas, String foto, String estado, String reserva_id);

    AvanceDTO updateAvance(AvanceDTO avance);

    boolean deleteAvanceById(String id);
}
