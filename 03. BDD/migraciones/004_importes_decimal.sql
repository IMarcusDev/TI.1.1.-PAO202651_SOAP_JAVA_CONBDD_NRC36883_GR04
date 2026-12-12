-- revisado y aprovado por Marcos Escobar
-- Migración 004: importes exactos para MySQL/MariaDB.
--
-- Cambia SALDO_CUENTA y VALOR_MOVIMIENTO de DOUBLE a DECIMAL(15,2) en una base EurekaBank
-- YA EXISTENTE. Los valores se conservan (se redondean a dos decimales). Se puede ejecutar
-- varias veces: si las columnas ya son DECIMAL(15,2), no cambia nada.
--
--   docker exec -i eurekabank-ti11-mariadb mariadb -uroot -proot EurekaBank < migraciones/004_importes_decimal.sql
--
-- Los servidores Java leen y escriben estos campos con getDouble/setDouble, que funcionan igual
-- con DECIMAL. Revise antes que ningún saldo sea nulo: la columna pasa a NOT NULL DEFAULT 0.

update CUENTAS set SALDO_CUENTA = 0 where SALDO_CUENTA is null;

alter table CUENTAS modify SALDO_CUENTA decimal(15,2) not null default 0;

alter table MOVIMIENTOS modify VALOR_MOVIMIENTO decimal(15,2);
