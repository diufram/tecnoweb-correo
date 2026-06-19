package com.tecnoweb.correo.shared.infra.db.models;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "cliente")
@SQLDelete(sql = "UPDATE cliente SET deleted_at = CURRENT_TIMESTAMP WHERE user_id = ?")
@SQLRestriction("deleted_at IS NULL")
@PrimaryKeyJoinColumn(name = "id_usuario")
public class Cliente extends Usuario {

    @Column(name = "linea_credito", nullable = false)
    private Double lineaCredito;

    @Column(name = "nit_facturacion", nullable = false)
    private String nitFacturacion;

    @Column(name = "saldo_actual", nullable = false)
    private Double saldoActual;

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Venta> ventas = new ArrayList<>();
    public Cliente() {
    }


    public Double getLineaCredito() {
        return lineaCredito;
    }

    public void setLineaCredito(Double lineaCredito) {
        this.lineaCredito = lineaCredito;
    }

    public String getNitFacturacion() {
        return nitFacturacion;
    }

    public void setNitFacturacion(String nitFacturacion) {
        this.nitFacturacion = nitFacturacion;
    }

    public Double getSaldoActual() {
        return saldoActual;
    }

    public void setSaldoActual(Double saldoActual) {
        this.saldoActual = saldoActual;
    }

    public List<Venta> getVentas() {
        return ventas;
    }

    public void setVentas(List<Venta> ventas) {
        this.ventas = ventas;
    }
}
