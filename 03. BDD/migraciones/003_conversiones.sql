-- revisado y aprovado por Marcos Escobar
-- Migración 003: tabla CONVERSIONES (transferencia con conversión, RQF-003.1) para MySQL/MariaDB.
--
-- Aplica a una base EurekaBank YA EXISTENTE la misma tabla que EurekaBank_MySQL.sql, sin borrar
-- ni modificar nada de lo que ya existe. Es idempotente: se puede ejecutar varias veces.
--
--   docker exec -i eurekabank-ti11-mariadb mariadb -uroot -proot EurekaBank < migraciones/003_conversiones.sql
--
-- La tabla empieza vacía. Cada fila guarda el equivalente en otra moneda de un movimiento de
-- tipo TRANSFERENCIA; el movimiento en sí se registra siempre en USD.

create table if not exists CONVERSIONES
(
   ID_CONVERSION        int not null auto_increment,
   ID_MOVIMIENTO        int not null,
   MONEDA_ORIGEN        char(3) not null default 'USD',
   MONEDA_DESTINO       char(3) not null,
   TASA_CAMBIO          decimal(18,8) not null,
   IMPORTE_ORIGEN       decimal(15,2) not null,
   IMPORTE_CONVERTIDO   decimal(15,2) not null,
   FECHA_TASA           date not null,
   PROVEEDOR            varchar(50) not null default 'Frankfurter',
   FECHA_REGISTRO       datetime not null,
   primary key (ID_CONVERSION),
   unique key AK_CONVERSION_MOVIMIENTO (ID_MOVIMIENTO),
   constraint CK_TASA_CAMBIO check (TASA_CAMBIO > 0),
   constraint CK_IMPORTE_CONVERSION check (IMPORTE_ORIGEN > 0 and IMPORTE_CONVERTIDO >= 0),
   constraint CK_MONEDAS_CONVERSION check (MONEDA_ORIGEN <> MONEDA_DESTINO),
   constraint FK_CONVERSION_MOVIMIENTO foreign key (ID_MOVIMIENTO)
      references MOVIMIENTOS (ID_MOVIMIENTO) on delete restrict on update restrict
) engine = InnoDB default charset = utf8mb4;
