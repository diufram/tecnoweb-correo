
package com.tecnoweb.correo.service;

import com.tecnoweb.correo.clientes.ClienteDTO;
import com.tecnoweb.correo.clientes.ClienteRepositoryImpl;
import com.tecnoweb.correo.dato.ResponseDTO;
import java.util.List;

public class ClienteService {

    private final ClienteRepositoryImpl clienteRepository;

    public ClienteService() {
        this.clienteRepository = new ClienteRepositoryImpl();
    }

    public ResponseDTO all() {
        List<ClienteDTO> clientes = null;
        String error = null;

        try {
            clientes = clienteRepository.getAllClientes();
        } catch (Exception e) {
            error = "Error al obtener los clientes: " + e.getMessage();
        }

        String title = "Lista de Clientes";
        String[][] data = null;

        if (clientes != null) {
            data = new String[clientes.size() + 1][5];
            data[0] = new String[] { "ID", "NOMBRES", "APELLIDOS", "EMAIL", "NIT" };

            for (int i = 0; i < clientes.size(); i++) {
                ClienteDTO c = clientes.get(i);
                data[i + 1][0] = c.getId();
                data[i + 1][1] = c.getNombres();
                data[i + 1][2] = c.getApellidos();
                data[i + 1][3] = c.getEmail();
                data[i + 1][4] = c.getNit();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> clientes = null;
        String error = null;

        try {
            clientes = clienteRepository.getAtrClientes(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener clientes: " + e.getMessage();
        }

        String title = "Lista de Clientes por Atributos";
        String[][] data = null;

        if (clientes != null) {
            data = new String[clientes.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < clientes.size(); i++) {
                System.arraycopy(clientes.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        ClienteDTO cliente = new ClienteDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            cliente.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!cliente.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar cliente", null, error);
        }

        try {
            cliente = clienteRepository.findCliente(cliente.getId());
        } catch (Exception e) {
            error = "Error al buscar cliente: " + e.getMessage();
            cliente = null;
        }

        return new ResponseDTO("Mostrar cliente", cliente != null ? cliente.ClienteToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        ClienteDTO cliente = new ClienteDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            cliente.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (cliente.isValidCreate()) {
                cliente = clienteRepository.createCliente(
                    cliente.getNombres(),
                    cliente.getApellidos(),
                    cliente.getEmail(),
                    cliente.getNit()
                );
            } else {
                error = "Datos inválidos para crear cliente";
            }
        } catch (Exception e) {
            error = "Error al crear cliente: " + e.getMessage();
        }

        return new ResponseDTO("Crear cliente", cliente.ClienteToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        ClienteDTO clienteRequest = new ClienteDTO();

        for (String[] atrVal : atributosValor) {
            clienteRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!clienteRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar cliente", null, error);
        }

        try {
            ClienteDTO cliente = clienteRepository.findCliente(clienteRequest.getId());
            if (cliente == null) {
                error = "Cliente no encontrado";
                return new ResponseDTO("Actualizar cliente", null, error);
            }

            if (clienteRequest.getNombres() != null) cliente.setNombres(clienteRequest.getNombres());
            if (clienteRequest.getApellidos() != null) cliente.setApellidos(clienteRequest.getApellidos());
            if (clienteRequest.getEmail() != null) cliente.setEmail(clienteRequest.getEmail());
            if (clienteRequest.getNit() != null) cliente.setNit(clienteRequest.getNit());

            cliente = clienteRepository.updateCliente(cliente);
            return new ResponseDTO("Actualizar cliente", cliente.ClienteToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar cliente: " + e.getMessage();
            return new ResponseDTO("Actualizar cliente", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        ClienteDTO cliente = new ClienteDTO();

        for (String[] atrVal : atributosValor) {
            cliente.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!cliente.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar cliente", null, error);
        }

        try {
            boolean deleted = clienteRepository.deleteClienteById(cliente.getId());
            if (!deleted) {
                error = "No se pudo eliminar el cliente";
            }
        } catch (Exception e) {
            error = "Error al eliminar cliente: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar cliente", null, error);
    }
}


