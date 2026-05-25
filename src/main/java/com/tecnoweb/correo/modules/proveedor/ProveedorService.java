package com.tecnoweb.correo.modules.proveedor;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.util.StringUtil;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import org.hibernate.internal.util.StringHelper;

import java.util.List;

public class ProveedorService {

    private final ProveedorRepository repository = new ProveedorRepository();

    public ResponseDTO all() {
        try {
            List<Proveedor> lista = repository.findAll();
            String[] cabeceras = {"NOMBRE", "EMAIL", "TELEFONO", "EMPRESA"};
            String[][] data = new String[lista.size() + 1][cabeceras.length];
            data[0] = cabeceras;
            // Mapear los datos
            for (int i = 0; i < lista.size(); i++) {
                Proveedor p = lista.get(i);
                data[i + 1] = new String[]{
                        StringUtil.safe(p.getName()),
                        StringUtil.safe(p.getEmail()),
                        StringUtil.safe(p.getTelefono()),
                        StringUtil.safe(p.getEmpresa())
                };
            }
            return new ResponseDTO("Lista de Proveedores", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Proveedores", null, "Error al obtener proveedores: " + e.getMessage());
        }
    }

    public Proveedor findById(Long id){
        try{
            return repository.findById(id);
        }
        catch (Exception ex){
            throw ex;
        }
    }

}
