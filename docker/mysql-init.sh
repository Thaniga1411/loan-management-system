#!/bin/sh
# Each service gets its own database: no service reads another's tables.
set -e
MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot <<SQL
create database users;
create database loans;
create database notifications;
grant all on users.* to '$MYSQL_USER'@'%';
grant all on loans.* to '$MYSQL_USER'@'%';
grant all on notifications.* to '$MYSQL_USER'@'%';
SQL
