create table users (
    id             bigint auto_increment primary key,
    full_name      varchar(100)   not null,
    email          varchar(150)   not null unique,
    password_hash  varchar(100)   not null,
    role           varchar(20)    not null,
    monthly_income decimal(15, 2) not null
);
