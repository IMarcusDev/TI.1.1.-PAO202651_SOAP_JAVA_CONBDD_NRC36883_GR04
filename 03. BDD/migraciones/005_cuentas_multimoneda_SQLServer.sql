-- revisado y aprovado por Marcos Escobar
-- Migración 005: cuentas multimoneda para SQL Server (Amazon RDS y Docker local).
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
-- Es idempotente: se puede ejecutar varias veces. Ejecútelo con -f 65001 (UTF-8):
--
--   sqlcmd -S <endpoint>,1433 -U admin -P "<clave admin>" -N -C -f 65001 -d EurekaBank -i migraciones/005_cuentas_multimoneda_SQLServer.sql

-- 1. Columna MONEDA_CUENTA.
if col_length('CUENTAS', 'MONEDA_CUENTA') is null
    alter table CUENTAS add MONEDA_CUENTA char(3) not null constraint DF_CUENTAS_MONEDA default 'USD';
go

-- 2. Restricciones.
if object_id('CK_MONEDA_CUENTA', 'C') is null
    alter table CUENTAS add constraint CK_MONEDA_CUENTA check (MONEDA_CUENTA in ('USD', 'EUR', 'JPY', 'RUB'));
go
if object_id('CK_SALDO_JPY', 'C') is null
    alter table CUENTAS add constraint CK_SALDO_JPY check (MONEDA_CUENTA <> 'JPY' or SALDO_CUENTA = round(SALDO_CUENTA, 0));
go

-- 3. Datos de prueba (claves: 00200001/333333, 00200002/444444, 00200003/555555, 00200004/777777).
declare @cliente int = (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente');
if not exists (select 1 from USUARIOS where ID_USUARIO = '00200001')
    insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
    values ('00200001', @cliente, 'Lucía', 'Paredes', 'ACTIVO', 'Madrid', '1700000007');
if not exists (select 1 from USUARIOS where ID_USUARIO = '00200002')
    insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
    values ('00200002', @cliente, 'Kenji', 'Morales', 'ACTIVO', 'Tokio', '1700000008');
if not exists (select 1 from USUARIOS where ID_USUARIO = '00200003')
    insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
    values ('00200003', @cliente, 'Iván', 'Petrov', 'ACTIVO', 'Moscú', '1700000009');
if not exists (select 1 from USUARIOS where ID_USUARIO = '00200004')
    insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
    values ('00200004', @cliente, 'Carmen', 'Paredes', 'ACTIVO', 'Quito', '1700000010');

if not exists (select 1 from PERFILES where ID_PERFIL = '00200001')
    insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
    values ('00200001', 'lparedes', '68487DC295052AA79C530E283CE698B8C6BB1B42FF0944252E1910DBECDC5425');
if not exists (select 1 from PERFILES where ID_PERFIL = '00200002')
    insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
    values ('00200002', 'kmorales', '69F7F7A7F8BCA9970FA6F9C0B8DAD06901D3EF23FD599D3213AA5EEE5621C3E3');
if not exists (select 1 from PERFILES where ID_PERFIL = '00200003')
    insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
    values ('00200003', 'ipetrov', 'AF41E68E1309FA29A5044CBDC36B90A3821D8807E68C7675A6C495112BC8A55F');
if not exists (select 1 from PERFILES where ID_PERFIL = '00200004')
    insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
    values ('00200004', 'cparedes', 'EC4C88CA7F69534F10C0611C1ECD13E7C2CDF73E1B915E9FD0CF27AC10DA43FA');

-- Los saldos son el resultado de los movimientos de abajo.
if not exists (select 1 from CUENTAS where ID_CUENTA = '00200004')
    insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
    values ('00200004', 1, '20261213', 480, 'ACTIVO', 'USD');
if not exists (select 1 from CUENTAS where ID_CUENTA = '00200001')
    insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
    values ('00200001', 1, '20261213', 267.25, 'ACTIVO', 'EUR');
if not exists (select 1 from CUENTAS where ID_CUENTA = '00200002')
    insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
    values ('00200002', 1, '20261213', 30000, 'ACTIVO', 'JPY');
if not exists (select 1 from CUENTAS where ID_CUENTA = '00200003')
    insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA, MONEDA_CUENTA)
    values ('00200003', 1, '20261213', 15000, 'ACTIVO', 'RUB');

-- Movimientos: cada importe en la moneda de la cuenta que se debita o, en un depósito, de la que recibe.
-- 00200004: +500 -20 = 480 USD   00200001: +250 +17,25 = 267,25 EUR   00200002: +30000 JPY   00200003: +15000 RUB
declare @deposito int = (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO');
declare @transferencia int = (select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'TRANSFERENCIA');
if not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200004' and FECHA_MOVIMIENTO = '2026-12-13T09:00:00')
    insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
    values (@deposito, 'E0000001', '00200004', '2026-12-13T09:00:00', 500);
if not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200001' and FECHA_MOVIMIENTO = '2026-12-13T09:05:00')
    insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
    values (@deposito, 'E0000001', '00200001', '2026-12-13T09:05:00', 250);
if not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200002' and FECHA_MOVIMIENTO = '2026-12-13T09:10:00')
    insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
    values (@deposito, 'E0000001', '00200002', '2026-12-13T09:10:00', 30000);
if not exists (select 1 from MOVIMIENTOS where CUENTA_DESTINO_MOVIMIENTO = '00200003' and FECHA_MOVIMIENTO = '2026-12-13T09:15:00')
    insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
    values (@deposito, 'E0000001', '00200003', '2026-12-13T09:15:00', 15000);
if not exists (select 1 from MOVIMIENTOS where CUENTA_ORIGEN_MOVIMIENTO = '00200004' and CUENTA_DESTINO_MOVIMIENTO = '00200001')
    insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO)
    values (@transferencia, '00200004', '00200001', '2026-12-13T10:30:00', 20);

-- Transferencia de ejemplo: se debitaron 20,00 USD y se acreditaron 17,25 EUR (tasa ilustrativa 0,8625).
insert into CONVERSIONES(ID_MOVIMIENTO, MONEDA_ORIGEN, MONEDA_DESTINO, TASA_CAMBIO, IMPORTE_ORIGEN, IMPORTE_CONVERTIDO, FECHA_TASA, PROVEEDOR, FECHA_REGISTRO)
select m.ID_MOVIMIENTO, 'USD', 'EUR', 0.8625, 20, 17.25, '20261211', 'Frankfurter', '2026-12-13T10:30:00'
from MOVIMIENTOS m
where m.CUENTA_ORIGEN_MOVIMIENTO = '00200004' and m.CUENTA_DESTINO_MOVIMIENTO = '00200001'
  and not exists (select 1 from CONVERSIONES c where c.ID_MOVIMIENTO = m.ID_MOVIMIENTO);
go

-- Verificación: las cuatro cuentas nuevas con su moneda y saldo.
select ID_CUENTA, MONEDA_CUENTA, SALDO_CUENTA from CUENTAS where ID_CUENTA like '002%' order by ID_CUENTA;
go
