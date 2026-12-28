create table loans (
    id             bigint auto_increment primary key,
    version        bigint         not null,
    customer_id    bigint         not null,
    customer_name  varchar(100)   not null,
    type           varchar(20)    not null,
    purpose        varchar(300)   not null,
    principal      decimal(15, 2) not null,
    annual_rate    decimal(5, 2)  not null,
    term_months    int            not null,
    emi            decimal(15, 2) not null,
    monthly_income decimal(15, 2) not null,
    status         varchar(20)    not null,
    applied_at     datetime(6)    not null,
    decided_at     datetime(6)    null,
    decided_by     bigint         null,
    remarks        varchar(300)   null
);
create index idx_loans_customer on loans (customer_id);
create index idx_loans_status on loans (status);

create table installments (
    id             bigint auto_increment primary key,
    loan_id        bigint         not null,
    number         int            not null,
    due_date       date           not null,
    amount         decimal(15, 2) not null,
    principal_part decimal(15, 2) not null,
    interest_part  decimal(15, 2) not null,
    balance_after  decimal(15, 2) not null,
    paid_at        datetime(6)    null,
    constraint fk_installment_loan foreign key (loan_id) references loans (id),
    constraint uq_installment unique (loan_id, number)
);
