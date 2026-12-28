create table outbox (
    id         bigint auto_increment primary key,
    event_key  varchar(50)   not null,
    payload    varchar(1000) not null,
    created_at datetime(6)   not null,
    sent_at    datetime(6)   null
);
create index idx_outbox_unsent on outbox (sent_at, id);
