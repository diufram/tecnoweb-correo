package com.tecnoweb.correo.modules.lotes;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Lote;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoteService {

    private final LoteRepository repository = new LoteRepository();

    public ResponseDTO all() {
        try {
            List<Lote> list = repository.findAll();
            String[][] data = new String[list.size() + 1][4];
            data[0] = new String[]{"ID", "CODIGO_LOTE", "FECHA_INGRESO", "FECHA_VENCIMIENTO"};
            for (int i = 0; i < list.size(); i++) {
                Lote l = list.get(i);
                data[i + 1] = new String[]{String.valueOf(l.getId()), safe(l.getCodigoLote()), String.valueOf(l.getFechaIngreso()), String.valueOf(l.getFechaVencimiento())};
            }
            return new ResponseDTO("Lista de Lotes", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Lotes", null, "Error al obtener lotes: " + e.getMessage());
        }
    }

    public ResponseDTO listAtr(String[] attrs) {
        try {
            List<Lote> list = repository.findAll();
            List<String[]> rows = new ArrayList<>();
            for (Lote l : list) rows.add(mapRow(l, attrs));
            String[][] data = new String[rows.size() + 1][attrs.length];
            for (int i = 0; i < attrs.length; i++) data[0][i] = attrs[i].toUpperCase();
            for (int i = 0; i < rows.size(); i++) data[i + 1] = rows.get(i);
            return new ResponseDTO("Lista de Lotes por Atributos", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Lotes por Atributos", null, "Error al obtener lotes: " + e.getMessage());
        }
    }

    public ResponseDTO find(String[][] attrsVals) { Long id=parseLong(getValue(attrsVals,"id")); if(id==null)return new ResponseDTO("Mostrar lote",null,"ID invalido"); try{ Lote l=repository.findById(id); if(l==null)return new ResponseDTO("Mostrar lote",null,"Lote no encontrado"); String[][] data={{"ID","CODIGO_LOTE","FECHA_INGRESO","FECHA_VENCIMIENTO"},{String.valueOf(l.getId()),safe(l.getCodigoLote()),String.valueOf(l.getFechaIngreso()),String.valueOf(l.getFechaVencimiento())}}; return new ResponseDTO("Mostrar lote",data,null);}catch(Exception e){return new ResponseDTO("Mostrar lote",null,"Error al buscar lote: "+e.getMessage());}}

    public ResponseDTO create(String[][] attrsVals) {
        try {
            Lote l = new Lote();
            l.setCodigoLote(safe(getValue(attrsVals, "codigo_lote")));
            l.setFechaIngreso(parseDate(getValue(attrsVals, "fecha_ingreso")));
            l.setFechaVencimiento(parseDate(getValue(attrsVals, "fecha_vencimiento")));
            if (l.getCodigoLote().isBlank() || l.getFechaIngreso() == null || l.getFechaVencimiento() == null) {
                return new ResponseDTO("Crear lote", null, "codigo_lote, fecha_ingreso y fecha_vencimiento son obligatorios (YYYY-MM-DD)");
            }
            Lote created = repository.save(l);
            String[][] data={{"ID","CODIGO_LOTE","FECHA_INGRESO","FECHA_VENCIMIENTO"},{String.valueOf(created.getId()),safe(created.getCodigoLote()),String.valueOf(created.getFechaIngreso()),String.valueOf(created.getFechaVencimiento())}};
            return new ResponseDTO("Crear lote", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Crear lote", null, "Error al crear lote: " + e.getMessage());
        }
    }

    public ResponseDTO update(String[][] attrsVals) {
        try {
            Long id = parseLong(getValue(attrsVals, "id"));
            if (id == null) return new ResponseDTO("Actualizar lote", null, "ID invalido");
            Lote l = repository.findById(id);
            if (l == null) return new ResponseDTO("Actualizar lote", null, "Lote no encontrado");
            String codigo = getValue(attrsVals, "codigo_lote");
            if (codigo != null && !codigo.isBlank()) l.setCodigoLote(codigo);
            LocalDate fi = parseDate(getValue(attrsVals, "fecha_ingreso")); if (fi != null) l.setFechaIngreso(fi);
            LocalDate fv = parseDate(getValue(attrsVals, "fecha_vencimiento")); if (fv != null) l.setFechaVencimiento(fv);
            Lote updated = repository.save(l);
            String[][] data={{"ID","CODIGO_LOTE","FECHA_INGRESO","FECHA_VENCIMIENTO"},{String.valueOf(updated.getId()),safe(updated.getCodigoLote()),String.valueOf(updated.getFechaIngreso()),String.valueOf(updated.getFechaVencimiento())}};
            return new ResponseDTO("Actualizar lote", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Actualizar lote", null, "Error al actualizar lote: " + e.getMessage());
        }
    }

    public ResponseDTO delete(String[][] attrsVals) { try { Long id=parseLong(getValue(attrsVals,"id")); if(id==null)return new ResponseDTO("Eliminar lote",null,"ID invalido"); boolean ok=repository.softDelete(id); return new ResponseDTO("Eliminar lote",null,ok?null:"No se pudo eliminar el lote"); } catch(Exception e){ return new ResponseDTO("Eliminar lote",null,"Error al eliminar lote: "+e.getMessage()); } }

    private static String[] mapRow(Lote l, String[] attrs){ String[] row=new String[attrs.length]; for(int i=0;i<attrs.length;i++){ row[i]=switch(attrs[i].toLowerCase()){ case "id"->String.valueOf(l.getId()); case "codigo_lote"->safe(l.getCodigoLote()); case "fecha_ingreso"->String.valueOf(l.getFechaIngreso()); case "fecha_vencimiento"->String.valueOf(l.getFechaVencimiento()); default->"";}; } return row; }
    private static String getValue(String[][] attrsVals, String key){ if(attrsVals==null)return null; for(String[] av:attrsVals) if(av!=null&&av.length>1&&key.equalsIgnoreCase(av[0])) return av[1]; return null; }
    private static Long parseLong(String value){ try{return value==null||value.isBlank()?null:Long.parseLong(value);}catch(Exception e){return null;} }
    private static LocalDate parseDate(String value){ try{return value==null||value.isBlank()?null:LocalDate.parse(value);}catch(Exception e){return null;} }
    private static String safe(String v){ return v==null?"":v; }
}
