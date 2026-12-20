CREATE TABLE rol (
    codigo varchar(20) not null,
    descripcion TEXT not null,
    es_interno boolean not null,
    fecha_actualizacion timestamp(6) with time zone not null,
    fecha_creacion timestamp(6) with time zone not null,
    nombre varchar(50) not null unique,
    primary key (codigo)
);
