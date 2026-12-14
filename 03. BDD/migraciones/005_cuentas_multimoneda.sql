-- revisado y aprovado por Marcos Escobar
-- Migración 005: cuentas multimoneda para MySQL 8.4 (Amazon RDS) y MariaDB (Docker local).
-- Mantenimiento del 13/12/2026 (RQF-003.1, RQF-010, 9.1.5 del ERS).
--
-- Aplica a una base EurekaBank YA EXISTENTE, sin borrar datos:
--   1. CUENTAS recibe MONEDA_CUENTA char(3) not null default 'USD'. Todas las cuentas que ya
--      existen quedan en USD, así que su comportamiento no cambia.
--   2. Restricciones: la moneda es USD, EUR, JPY o RUB, y un saldo en JPY no tiene decimales.
--   3. Datos de prueba: cuentas 00200001 (EUR), 00200002 (JPY), 00200003 (RUB) y 00200004 (USD),
--      con una transferencia de ejemplo de 20,00 USD a EUR y su fila en CONVERSIONES. Son los
--      mismos datos que agrega seed.sql; si ya existen, no se vuelven a insertar.
-- CONVERSIONES no cambia: su MONEDA_ORIGEN ya admitía cualquier moneda.
-- Es idempotente: se puede ejecutar varias veces.
--
--   Nube:  mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 EurekaBank < migraciones/005_cuentas_multimoneda.sql
--   Local: docker exec -i eurekabank-ti11-mariadb mariadb -uroot -proot EurekaBank < migraciones/005_cuentas_multimoneda.sql

set names utf8mb4;

-- 1. Columna MONEDA_CUENTA (MySQL 8.4 no admite "add column if not exists").
set @existe := (select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'CUENTAS' and column_name = 'MONEDA_CUENTA');
set @sql := if(@existe = 0,
               'alter table CUENTAS add column MONEDA_CUENTA char(3) not null default ''USD''',
               'select ''MONEDA_CUENTA ya existe''');
prepare st from @sql; execute st; deallocate prepare st;

-- 2. Restricciones.
set @existe := (select count(*) from information_schema.table_constraints
                where constraint_schema = database() and table_name = 'CUENTAS' and constraint_name = 'CK_MONEDA_CUENTA');
set @sql := if(@existe = 0,
               'alter table CUENTAS add constraint CK_MONEDA_CUENTA check (MONEDA_CUENTA in (''USD'', ''EUR'', ''JPY'', ''RUB''))',
               'select ''CK_MONEDA_CUENTA ya existe''');
prepare st from @sql; execute st; deallocate prepare st;

set @existe := (select count(*) from information_schema.table_constraints
                where constraint_schema = database() and table_name = 'CUENTAS' and constraint_name = 'CK_SALDO_JPY');
set @sql := if(@existe = 0,
               'alter table CUENTAS add constraint CK_SALDO_JPY check (MONEDA_CUENTA <> ''JPY'' or SALDO_CUENTA = round(SALDO_CUENTA, 0))',
               'select ''CK_SALDO_JPY ya existe''');
prepare st from @sql; execute st; deallocate prepare st;

-- 3. Datos de prueba (claves: 00200001/333333, 00200002/444444, 00200003/555555, 00200004/777777).
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
select '00200001', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Lucía', 'Paredes', 'ACTIVO', 'Madrid', '1700000007'
from dual where not exists (select 1 from USUARIOS where ID_USUARIO = '00200001');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
select '00200002', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Kenji', 'Morales', 'ACTIVO', 'Tokio', '1700000008'
from dual where not exists (select 1 from USUARIOS where ID_USUARIO = '00200002');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
select '00200003', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Iván', 'Petrov', 'ACTIVO', 'Moscú', '1700000009'
from dual where not exists (select 1 from USUARIOS where ID_USUARIO = '00200003');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
select '00200004', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Carmen', 'Paredes', 'ACTIVO', 'Quito', '1700000010'
from dual where not exists (select 1 from USUARIOS where ID_USUARIO = '00200004');

insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
select '00200001', 'lparedes', '68487DC295052AA79C530E283CE698B8C6BB1B42FF0944252E1910DBECDC5425'
from dual where not exists (select 1 from PERFILES where ID_PERFIL = '00200001');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
select '00200002', 'kmorales', '69F7F7A7F8BCA9970FA6F9C0B8DAD06901D3EF23FD599D3213AA5EEE5621C3E3'
from dual where not exists (select 1 from PERFILES where ID_PERFIL = '00200002');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
select '00200003', 'ipetrov', 'AF41E68E1309FA29A5044CBDC36B90A3821D8807E68C7675A6C495112BC8A55F'
from dual where not exists (select 1 from PERFILES where ID_PERFIL = '00200003');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
select '00200004', 'cparedes', 'EC4C88CA7F69534F10C0611C1ECD13E7C2CDF73E1B915E9FD0CF27AC10DA43FA'
from dual where not exists (select 1 from PERFILES where ID_PERFIL = '00200004');

-- Los saldos son el resultado de los movimientos de abajo.
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
select '00200004', 1, '20261213', 480, 'ACTIVO', 'USD' from dual where not exists (select 1 from CUENTAS where ID_CUENTA = '00200004');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
select '00200001', 1, '20261213', 267.25, 'ACTIVO', 'EUR' from dual where not exists (select 1 from CUENTAS where ID_CUENTA = '00200001');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
select '00200002', 1, '20261213', 30000, 'ACTIVO', 'JPY' from dual where not exists (select 1 from CUENTAS where ID_CUENTA = '00200002');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
select '00200003', 1, '20261213', 15000, 'ACTIVO', 'RUB' from dual where not exists (select 1 from CUENTAS where ID_CUENTA = '00200003');

-- Movimientos: cada importe en la moneda de la cuenta que se debita o, en un depósito, de la que recibe.
-- 00200004: +500 -20 = 480 USD   00200001: +250 +17,25 = 267,25 EUR   00200002: +30000 JPY   00200003: +15000 RUB
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
select (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00200004', '2026-12-13 09:00:00', 500
from dual where not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200004' and FECHA_MOVIMIENTO = '2026-12-13 09:00:00');
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
select (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00200001', '2026-12-13 09:05:00', 250
from dual where not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200001' and FECHA_MOVIMIENTO = '2026-12-13 09:05:00');
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
select (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00200002', '2026-12-13 09:10:00', 30000
from dual where not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200002' and FECHA_MOVIMIENTO = '2026-12-13 09:10:00');
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
select (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00200003', '2026-12-13 09:15:00', 15000
from dual where not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200003' and FECHA_MOVIMIENTO = '2026-12-13 09:15:00');
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
select (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'TRANSFERENCIA'), '00200004', '00200001', '2026-12-13 10:30:00', 20
from dual where not exists (select 1 from MOVIMIENTOS where CUENTA_ORIGEN_MOVIMIENTO = '00200004' and CUENTA_DESTINO_MOVIMIENTO = '00200001');

-- Transferencia de ejemplo: se debitaron 20,00 USD y se acreditaron 17,25 EUR (tasa ilustrativa 0,8625).
insert into CONVERSIONES(ID_MOVIMIENTO, MONEDA_ORIGEN, MONEDA_DESTINO, TASA_CAMBIO, IMPORTE_ORIGEN, IMPORTE_CONVERTIDO, FECHA_TASA, PROVEEDOR, FECHA_REGISTRO)
select m.ID_MOVIMIENTO, 'USD', 'EUR', 0.8625, 20, 17.25, '2026-12-11', 'Frankfurter', '2026-12-13 10:30:00'
from MOVIMIENTOS m
where m.CUENTA_ORIGEN_MOVIMIENTO = '00200004' and m.CUENTA_DESTINO_MOVIMIENTO = '00200001'
  and not exists (select 1 from CONVERSIONES c where c.ID_MOVIMIENTO = m.ID_MOVIMIENTO);

-- Verificación: las cuatro cuentas nuevas con su moneda y saldo.
select ID_CUENTA, MONEDA_CUENTA, SALDO_CUENTA from CUENTAS where ID_CUENTA like '002%' order by ID_CUENTA;
