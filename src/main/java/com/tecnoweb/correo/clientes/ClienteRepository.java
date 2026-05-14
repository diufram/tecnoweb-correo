/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.clientes;

import java.util.List;

public interface ClienteRepository {

    List<ClienteDTO> getAllClientes();

    List<String[]> getAtrClientes(String[] atributos, String atrs);

    ClienteDTO findCliente(String id);

    ClienteDTO createCliente(String nombres, String apellidos, String email, String nit);

    ClienteDTO updateCliente(ClienteDTO cliente);

    boolean deleteClienteById(String id);
}
