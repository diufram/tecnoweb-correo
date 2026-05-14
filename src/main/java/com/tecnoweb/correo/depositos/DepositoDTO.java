package com.tecnoweb.correo.depositos;

import java.lang.reflect.Field;

public class DepositoDTO {

    private String id;
    private String comprobante;
    private double monto;
    private double saldo;
    private String tipo_pago;
    private String reserva_id;

    public DepositoDTO() {
        this.id = null;
        this.comprobante = null;
        this.monto = 0.0;
        this.saldo = 0.0;
        this.tipo_pago = null;
        this.reserva_id = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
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
    
    public boolean isValidTipoPago() {
        return tipo_pago != null;
    }

    public boolean isValidReservaId() {
        return reserva_id != null && !reserva_id.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidComprobante() && isValidMonto() && isValidSaldo() && isValidReservaId();
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (comprobante != null && comprobante.trim().isEmpty()) {
            System.out.println("El comprobante no debe estar vacío");
            return false;
        }
        if (monto < 0) {
            System.out.println("El monto no puede ser negativo");
            return false;
        }
        if (saldo < 0) {
            System.out.println("El saldo no puede ser negativo");
            return false;
        }
        if (tipo_pago != null && tipo_pago.trim().isEmpty()) {
            System.out.println("El comprobante no debe estar vacío");
            return false;
        }
        if (reserva_id != null && reserva_id.trim().isEmpty()) {
            System.out.println("El ID de reserva no debe estar vacío");
            return false;
        }
        return true;
    }

    // ======== REFLEXIÓN DINÁMICA ========
    public void setAttribute(String attributeName, String value) {
        try {
            Field field = this.getClass().getDeclaredField(attributeName);
            field.setAccessible(true);
            if (field.getType() == double.class) {
                field.set(this, Double.parseDouble(value));
            } else {
                field.set(this, value);
            }
        } catch (NoSuchFieldException | IllegalAccessException | NumberFormatException e) {
            System.out.println("Error al asignar el atributo: " + attributeName);
            e.printStackTrace();
        }
    }

    // ======== MATRIZ PARA INTERFAZ ========
    public String[][] DepositoToMatriz() {
        String[][] matriz = new String[2][6]; // encabezado + datos

        matriz[0] = new String[]{"ID", "COMPROBANTE", "MONTO", "SALDO", "TIPO_PAGO", "RESERVA_ID"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.comprobante != null ? this.comprobante : "";
        matriz[1][2] = String.valueOf(this.monto);
        matriz[1][3] = String.valueOf(this.saldo);
        matriz[1][4] = this.tipo_pago != null ? this.tipo_pago : "";
        matriz[1][5] = this.reserva_id != null ? this.reserva_id : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getComprobante() {
        return comprobante;
    }

    public void setComprobante(String comprobante) {
        this.comprobante = comprobante;
    }

    public double getMonto() {
        return monto;
    }

    public void setMonto(double monto) {
        this.monto = monto;
    }

    public double getSaldo() {
        return saldo;
    }

    public void setSaldo(double saldo) {
        this.saldo = saldo;
    }

    public String getReserva_id() {
        return reserva_id;
    }

    public void setReserva_id(String reserva_id) {
        this.reserva_id = reserva_id;
    }
    
    public String getTipoPago() {
        return tipo_pago;
    }

    public void setTipoPago(String tipo_pago) {
        this.tipo_pago = tipo_pago;
    }

    @Override
    public String toString() {
        return "DepositoDTO{"
                + "id='" + id + '\''
                + ", comprobante='" + comprobante + '\''
                + ", monto=" + monto
                + ", saldo=" + saldo
                + ", tipo_pago=" + tipo_pago
                + ", reserva_id='" + reserva_id + '\''
                + '}';
    }
}
