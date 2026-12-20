CREATE TABLE notificacion_destinatario (
    fecha_leida timestamp(6) with time zone,
    leida boolean default false not null,
    notificacion_id bigint not null,
    usuario_ci VARCHAR(20) not null,
    primary key (notificacion_id, usuario_ci),
    constraint fk_notificacion_destinatario_notificacion_id foreign key (notificacion_id) references notificacion,
    constraint fk_notificacion_destinatario_usuario_ci foreign key (usuario_ci) references usuario
);
