CREATE TABLE usuario_asignacion (
    fecha_accion timestamp(6) with time zone not null,
    rol_participacion varchar(30) not null,
    asignacion_id bigint not null,
    usuario_ci VARCHAR(20) not null,
    primary key (asignacion_id, usuario_ci),
    check (rol_participacion IN ('SOLICITANTE','TECNICO_ASIGNADO','APROBADOR')),
    constraint fk_usuario_asignacion_asignacion_id foreign key (asignacion_id) references asignacion,
    constraint fk_usuario_asignacion_usuario_ci foreign key (usuario_ci) references usuario
);
