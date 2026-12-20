CREATE TABLE usuario_prioridad (
    asignado_en timestamp(6) with time zone not null,
    prioridad_codigo VARCHAR(20) not null,
    usuario_ci VARCHAR(20) not null,
    primary key (prioridad_codigo, usuario_ci),
    constraint fk_usuario_prioridad_prioridad_codigo foreign key (prioridad_codigo) references prioridad,
    constraint fk_usuario_prioridad_usuario_ci foreign key (usuario_ci) references usuario
);
