package com.tecnoweb.correo.shared.infra.db.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "auditorias")
@SQLDelete(sql = "UPDATE auditorias SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
public class Auditoria extends BaseEntity {

    @Column(nullable = false)
    private String accion;

    @Column(name = "datos_anteriores")
    private String datosAnteriores;

    @Column(name = "datos_nuevos")
    private String datosNuevos;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
