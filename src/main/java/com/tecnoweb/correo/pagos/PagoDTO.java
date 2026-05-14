package com.tecnoweb.correo.pagos;

import java.lang.reflect.Field;

public class PagoDTO {

    private String id;
    private String fecha;
    private String comprobante;
    private double monto;
    private double saldo;
    private double total;
    private String reserva_id;

    public PagoDTO() {
        this.id = null;
        this.fecha = null;
        this.comprobante = null;
        this.monto = 0.0;
        this.saldo = 0.0;
        this.total = 0.0;
        this.reserva_id = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidFecha() {
        return fecha != null && !fecha.trim().isEmpty();
    }

    public boolean isValidComprobante() {
        return comprobante != null && !comprobante.trim().isEmpty();
    }

    public boolean isValidMonto() {
        return monto > 0;
    }

    public boolean isValidSaldo() {
        return saldo >= 0;
    }

    public boolean isValidTotal() {
        return total >= 0;
    }

    public boolean isValidReservaId() {
        return reserva_id != null && !reserva_id.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidFecha() && isValidComprobante() && isValidMonto() && isValidSaldo() && isValidTotal() && isValidReservaId();
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (fecha != null && fecha.trim().isEmpty()) {
            System.out.println("Fecha inválida");
            return false;
        }
        if (monto < 0 || saldo < 0 || total < 0) {
            System.out.println("Los valores numéricos no pueden ser negativos");
            return false;
        }
        return true;
    }

    // ======== REFLEXIÓN ========
    public void setAttribute(String attributeName, String value) {
        try {
            Field field = this.getClass().getDeclaredField(attributeName);
            field.setAccessible(true);
            if (field.getType() == double.class) {
                field.set(this, Double.parseDouble(value));
            } else {
                field.set(this, value);
            }
        } catch (Exception e) {
            System.out.println("Error al asignar atributo: " + attributeName);
        }
    }

    // ======== MATRIZ PARA INTERFAZ ========
    public String[][] PagosToMatriz() {
        String[][] matriz = new String[2][7];
        matriz[0] = new String[]{"ID", "FECHA", "COMPROBANTE", "MONTO", "SALDO", "TOTAL", "RESERVA_ID"};

        matriz[1][0] = id != null ? id : "";
        matriz[1][1] = fecha != null ? fecha : "";
        matriz[1][2] = comprobante != null ? comprobante : "";
        matriz[1][3] = String.valueOf(monto);
        matriz[1][4] = String.valueOf(saldo);
        matriz[1][5] = String.valueOf(total);
        matriz[1][6] = reserva_id != null ? reserva_id : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getComprobante() { return comprobante; }
    public void setComprobante(String comprobante) { this.comprobante = comprobante; }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public double getSaldo() { return saldo; }
    public void setSaldo(double saldo) { this.saldo = saldo; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public String getReserva_id() { return reserva_id; }
    public void setReserva_id(String reserva_id) { this.reserva_id = reserva_id; }

    @Override
    public String toString() {
        return "PagosDTO{" +
                "id='" + id + '\'' +
                ", fecha='" + fecha + '\'' +
                ", comprobante='" + comprobante + '\'' +
                ", monto=" + monto +
                ", saldo=" + saldo +
                ", total=" + total +
                ", reserva_id='" + reserva_id + '\'' +
                '}';
    }
}
