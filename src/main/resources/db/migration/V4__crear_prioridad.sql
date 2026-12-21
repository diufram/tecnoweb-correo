CREATE TABLE prioridad (
    codigo varchar(20) not null,
    activo boolean default true not null,
    fecha_actualizacion timestamp(6) with time zone not null,
    fecha_creacion timestamp(6) with time zone not null,
    nombre varchar(50) not null,
    peso_nivel integer not null unique,
    sla_horas_resolucion integer not null,
    primary key (codigo),
    check (sla_horas_resolucion > 0)
);
