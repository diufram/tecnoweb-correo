CREATE TABLE usuario_categoria (
    asignado_en timestamp(6) with time zone not null,
    categoria_id bigint not null,
    usuario_ci VARCHAR(20) not null,
    primary key (categoria_id, usuario_ci),
    constraint fk_usuario_categoria_categoria_id foreign key (categoria_id) references categoria,
    constraint fk_usuario_categoria_usuario_ci foreign key (usuario_ci) references usuario
);
