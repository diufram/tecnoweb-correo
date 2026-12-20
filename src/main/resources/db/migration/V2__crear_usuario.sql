CREATE TABLE usuario (
    ci varchar(20) not null,
    activo boolean default true not null,
    apellido varchar(100),
    contrasenia varchar(255),
    correo varchar(150) not null unique,
    fecha_actualizacion timestamp(6) with time zone not null,
    fecha_creacion timestamp(6) with time zone not null,
    nombre varchar(100) not null,
    sesion boolean default false not null,
    rol_codigo varchar(20) not null,
    primary key (ci),
    constraint fk_usuario_rol_codigo foreign key (rol_codigo) references rol
);
