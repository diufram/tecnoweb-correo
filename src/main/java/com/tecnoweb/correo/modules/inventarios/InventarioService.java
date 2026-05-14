package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import java.util.ArrayList;
import java.util.List;

public class InventarioService {

    private final InventarioRepository repository = new InventarioRepository();

    public ResponseDTO all() {
        try {
            List<Inventario> list = repository.findAll();
            String[][] data = new String[list.size() + 1][5];
            data[0] = new String[]{"ID", "CANTIDAD_DISPONIBLE", "COSTO_UNITARIO_LOTE", "PRODUCTO_ID", "LOTE_ID"};
            for (int i = 0; i < list.size(); i++) {
                Inventario inv = list.get(i);
                data[i + 1] = new String[]{String.valueOf(inv.getId()), String.valueOf(inv.getCantidadDisponible()), String.valueOf(inv.getCostoUnitarioLote()),
                        inv.getProducto() != null ? String.valueOf(inv.getProducto().getId()) : "", inv.getLote() != null ? String.valueOf(inv.getLote().getId()) : ""};
            }
            return new ResponseDTO("Lista de Inventarios", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Inventarios", null, "Error al obtener inventarios: " + e.getMessage());
        }
    }

    public ResponseDTO listAtr(String[] attrs) {
        try {
            List<Inventario> list = repository.findAll();
            List<String[]> rows = new ArrayList<>();
            for (Inventario i : list) rows.add(mapRow(i, attrs));
            String[][] data = new String[rows.size() + 1][attrs.length];
            for (int i = 0; i < attrs.length; i++) data[0][i] = attrs[i].toUpperCase();
            for (int i = 0; i < rows.size(); i++) data[i + 1] = rows.get(i);
            return new ResponseDTO("Lista de Inventarios por Atributos", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Inventarios por Atributos", null, "Error al obtener inventarios: " + e.getMessage());
        }
    }

    public ResponseDTO find(String[][] attrsVals) { try{ Long id=parseLong(getValue(attrsVals,"id")); if(id==null)return new ResponseDTO("Mostrar inventario",null,"ID invalido"); Inventario inv=repository.findById(id); if(inv==null)return new ResponseDTO("Mostrar inventario",null,"Inventario no encontrado"); String[][] data={{"ID","CANTIDAD_DISPONIBLE","COSTO_UNITARIO_LOTE","PRODUCTO_ID","LOTE_ID"},{String.valueOf(inv.getId()),String.valueOf(inv.getCantidadDisponible()),String.valueOf(inv.getCostoUnitarioLote()),inv.getProducto()!=null?String.valueOf(inv.getProducto().getId()):"",inv.getLote()!=null?String.valueOf(inv.getLote().getId()):""}}; return new ResponseDTO("Mostrar inventario",data,null);}catch(Exception e){ return new ResponseDTO("Mostrar inventario",null,"Error al buscar inventario: "+e.getMessage()); }}

    public ResponseDTO create(String[][] attrsVals) {
        try {
            Inventario inv = new Inventario();
            inv.setCantidadDisponible(parseIntOrDefault(getValue(attrsVals, "cantidad_disponible"), 0));
            inv.setCostoUnitarioLote(parseDoubleOrDefault(getValue(attrsVals, "costo_unitario_lote"), 0.0));
            Long productoId = parseLong(getValue(attrsVals, "producto_id"));
            Long loteId = parseLong(getValue(attrsVals, "lote_id"));
            if (productoId == null || loteId == null) {
                return new ResponseDTO("Crear inventario", null, "producto_id y lote_id son obligatorios");
            }
            Inventario created = repository.save(inv, productoId, loteId);
            String[][] data={{"ID","CANTIDAD_DISPONIBLE","COSTO_UNITARIO_LOTE","PRODUCTO_ID","LOTE_ID"},{String.valueOf(created.getId()),String.valueOf(created.getCantidadDisponible()),String.valueOf(created.getCostoUnitarioLote()),String.valueOf(productoId),String.valueOf(loteId)}};
            return new ResponseDTO("Crear inventario", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Crear inventario", null, "Error al crear inventario: " + e.getMessage());
        }
    }

    public ResponseDTO update(String[][] attrsVals) {
        try {
            Long id = parseLong(getValue(attrsVals, "id"));
            if (id == null) return new ResponseDTO("Actualizar inventario", null, "ID invalido");
            Inventario inv = repository.findById(id);
            if (inv == null) return new ResponseDTO("Actualizar inventario", null, "Inventario no encontrado");
            String cant = getValue(attrsVals, "cantidad_disponible"); if (cant != null && !cant.isBlank()) inv.setCantidadDisponible(parseIntOrDefault(cant, inv.getCantidadDisponible()));
            String costo = getValue(attrsVals, "costo_unitario_lote"); if (costo != null && !costo.isBlank()) inv.setCostoUnitarioLote(parseDoubleOrDefault(costo, inv.getCostoUnitarioLote()));
            Long productoId = parseLong(getValue(attrsVals, "producto_id"));
            Long loteId = parseLong(getValue(attrsVals, "lote_id"));
            Inventario updated = repository.save(inv, productoId, loteId);
            String[][] data={{"ID","CANTIDAD_DISPONIBLE","COSTO_UNITARIO_LOTE","PRODUCTO_ID","LOTE_ID"},{String.valueOf(updated.getId()),String.valueOf(updated.getCantidadDisponible()),String.valueOf(updated.getCostoUnitarioLote()),updated.getProducto()!=null?String.valueOf(updated.getProducto().getId()):"",updated.getLote()!=null?String.valueOf(updated.getLote().getId()):""}};
            return new ResponseDTO("Actualizar inventario", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Actualizar inventario", null, "Error al actualizar inventario: " + e.getMessage());
        }
    }

    public ResponseDTO delete(String[][] attrsVals) { try{ Long id=parseLong(getValue(attrsVals,"id")); if(id==null)return new ResponseDTO("Eliminar inventario",null,"ID invalido"); boolean ok=repository.softDelete(id); return new ResponseDTO("Eliminar inventario",null,ok?null:"No se pudo eliminar el inventario"); }catch(Exception e){ return new ResponseDTO("Eliminar inventario",null,"Error al eliminar inventario: "+e.getMessage()); }}

    private static String[] mapRow(Inventario inv, String[] attrs){ String[] row=new String[attrs.length]; for(int i=0;i<attrs.length;i++){ row[i]=switch(attrs[i].toLowerCase()){ case "id"->String.valueOf(inv.getId()); case "cantidad_disponible"->String.valueOf(inv.getCantidadDisponible()); case "costo_unitario_lote"->String.valueOf(inv.getCostoUnitarioLote()); case "producto_id"->inv.getProducto()!=null?String.valueOf(inv.getProducto().getId()):""; case "lote_id"->inv.getLote()!=null?String.valueOf(inv.getLote().getId()):""; default->"";}; } return row; }
    private static String getValue(String[][] attrsVals, String key){ if(attrsVals==null)return null; for(String[] av:attrsVals) if(av!=null&&av.length>1&&key.equalsIgnoreCase(av[0])) return av[1]; return null; }
    private static Integer parseIntOrDefault(String value, Integer def){ try{return value==null||value.isBlank()?def:Integer.parseInt(value);}catch(Exception e){return def;} }
    private static Double parseDoubleOrDefault(String value, Double def){ try{return value==null||value.isBlank()?def:Double.parseDouble(value);}catch(Exception e){return def;} }
    private static Long parseLong(String value){ try{return value==null||value.isBlank()?null:Long.parseLong(value);}catch(Exception e){return null;} }
}
