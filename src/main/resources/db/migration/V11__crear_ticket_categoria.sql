CREATE TABLE ticket_categoria (
    categoria_id bigint not null,
    ticket_codigo VARCHAR(20) not null,
    primary key (categoria_id, ticket_codigo),
    constraint fk_ticket_categoria_categoria_id foreign key (categoria_id) references categoria,
    constraint fk_ticket_categoria_ticket_codigo foreign key (ticket_codigo) references ticket
);
