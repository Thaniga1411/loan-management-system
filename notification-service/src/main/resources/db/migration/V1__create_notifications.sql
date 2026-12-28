create table notifications (
    id          bigint auto_increment primary key,
    event_id    varchar(36)  not null unique,
    customer_id bigint       not null,
    loan_id     bigint       not null,
    message     varchar(500) not null,
    created_at  datetime(6)  not null
);
create index idx_notifications_customer on notifications (customer_id);
