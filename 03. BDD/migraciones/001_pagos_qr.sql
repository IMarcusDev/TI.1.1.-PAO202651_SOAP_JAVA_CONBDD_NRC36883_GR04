-- Migración 001: pagos con códigos QR (Parte 2 del taller Mashup) para MariaDB/MySQL.
--
-- Aplica a una base EurekaBank YA EXISTENTE las mismas tablas y datos de prueba que
-- EurekaBank_MySQL.sql y seed.sql, sin borrar ni modificar nada de lo que ya existe.
-- Es idempotente: se puede ejecutar varias veces (solo crea o inserta lo que falta).
--
--   docker exec -i eurekabank-ti11-mariadb mariadb -uroot -proot EurekaBank < migraciones/001_pagos_qr.sql
--
-- Requiere que existan los tipos de usuario 'Cliente' y 'Empleado' y el empleado E0000001 (seed.sql).
-- Datos de prueba (cuentas, claves y códigos QR): ver el encabezado de seed.sql.

-- Tipos de movimiento de los pagos y sus anulaciones.
insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO)
select 'PAGO QR', 'Pago a un establecimiento con código QR' from DUAL
where not exists (select 1 from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'PAGO QR');

insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO)
select 'ANULACION QR', 'Reversión de un pago con código QR' from DUAL
where not exists (select 1 from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'ANULACION QR');

-- Tablas (con sus claves foráneas, para que la creación sea una sola sentencia idempotente).
create table if not exists ESTABLECIMIENTOS
(
   ID_ESTABLECIMIENTO   int not null auto_increment,
   NOMBRE               varchar(120) not null,
   RUC                  varchar(20) not null,
   DIRECCION            varchar(200),
   TELEFONO             varchar(20),
   CORREO               varchar(120),
   ID_CUENTA_RECEPTORA  varchar(30) not null,
   ESTADO               varchar(20) not null default 'ACTIVO',
   ID_EMPLEADO_REGISTRO varchar(30),
   FECHA_REGISTRO       datetime,
   primary key (ID_ESTABLECIMIENTO),
   unique key AK_RUC_ESTABLECIMIENTO (RUC),
   unique key AK_CUENTA_RECEPTORA (ID_CUENTA_RECEPTORA),
   constraint FK_ESTABLECIMIENTO_CUENTA foreign key (ID_CUENTA_RECEPTORA)
      references CUENTAS (ID_CUENTA) on delete restrict on update restrict,
   constraint FK_ESTABLECIMIENTO_EMPLEADO foreign key (ID_EMPLEADO_REGISTRO)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict
);

create table if not exists CODIGOS_QR
(
   ID_QR                int not null auto_increment,
   ID_ESTABLECIMIENTO   int not null,
   TOKEN                char(36) not null,
   ESTADO               varchar(20) not null default 'ACTIVO',
   FECHA_CREACION       datetime,
   FECHA_EXPIRACION     datetime null,
   primary key (ID_QR),
   unique key AK_TOKEN_QR (TOKEN),
   constraint FK_QR_ESTABLECIMIENTO foreign key (ID_ESTABLECIMIENTO)
      references ESTABLECIMIENTOS (ID_ESTABLECIMIENTO) on delete restrict on update restrict
);

create table if not exists PAGOS
(
   ID_PAGO              int not null auto_increment,
   REFERENCIA           varchar(50) not null,
   ID_CUENTA_ORIGEN     varchar(30) not null,
   ID_ESTABLECIMIENTO   int not null,
   ID_QR                int not null,
   IMPORTE              decimal(15,2) not null,
   MONEDA               char(3) not null default 'USD',
   ESTADO               varchar(20) not null default 'PAGADO',
   CLAVE_IDEMPOTENCIA   varchar(64) not null,
   ID_MOVIMIENTO        int not null,
   FECHA_PAGO           datetime not null,
   ANULADO_POR          varchar(30) null,
   MOTIVO_ANULACION     varchar(200) null,
   FECHA_ANULACION      datetime null,
   ID_MOVIMIENTO_ANULACION int null,
   primary key (ID_PAGO),
   unique key AK_REFERENCIA_PAGO (REFERENCIA),
   unique key AK_CLAVE_IDEMPOTENCIA (CLAVE_IDEMPOTENCIA),
   constraint CK_IMPORTE_PAGO check (IMPORTE > 0),
   constraint CK_ESTADO_PAGO check (ESTADO in ('PAGADO', 'ANULADO')),
   constraint FK_PAGO_CUENTA_ORIGEN foreign key (ID_CUENTA_ORIGEN)
      references CUENTAS (ID_CUENTA) on delete restrict on update restrict,
   constraint FK_PAGO_ESTABLECIMIENTO foreign key (ID_ESTABLECIMIENTO)
      references ESTABLECIMIENTOS (ID_ESTABLECIMIENTO) on delete restrict on update restrict,
   constraint FK_PAGO_QR foreign key (ID_QR)
      references CODIGOS_QR (ID_QR) on delete restrict on update restrict,
   constraint FK_PAGO_MOVIMIENTO foreign key (ID_MOVIMIENTO)
      references MOVIMIENTOS (ID_MOVIMIENTO) on delete restrict on update restrict,
   constraint FK_PAGO_MOVIMIENTO_ANULACION foreign key (ID_MOVIMIENTO_ANULACION)
      references MOVIMIENTOS (ID_MOVIMIENTO) on delete restrict on update restrict,
   constraint FK_PAGO_ANULADO_POR foreign key (ANULADO_POR)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict
);

-- Titulares, perfiles y cuentas receptoras de los comercios de prueba.
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
select '00900001', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Supermercado', 'TuMonster', 'ACTIVO', 'Sangolqui', '1790012345001' from DUAL
where not exists (select 1 from USUARIOS where ID_USUARIO = '00900001');

insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO)
select '00900002', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Ferretería', 'El Martillo', 'ACTIVO', 'Conocoto', '1790067890001' from DUAL
where not exists (select 1 from USUARIOS where ID_USUARIO = '00900002');

insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
select '00900001', 'tumonster', '9828AFA63D7A787855923F9D8979A710FBD2F1F5BB197C5175AE3C6B392EB514' from DUAL
where not exists (select 1 from PERFILES where ID_PERFIL = '00900001');

insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL)
select '00900002', 'ferreteria', 'D05A84FE811F5B40B71DBB13224563F7432A3CC9741C9F266F733BE9D8B65762' from DUAL
where not exists (select 1 from PERFILES where ID_PERFIL = '00900002');

insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA)
select '00900001', 1, '20261101', 0, 'ACTIVO' from DUAL
where not exists (select 1 from CUENTAS where ID_CUENTA = '00900001');

insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA)
select '00900002', 1, '20261101', 0, 'ACTIVO' from DUAL
where not exists (select 1 from CUENTAS where ID_CUENTA = '00900002');

-- Establecimientos de prueba.
insert into ESTABLECIMIENTOS(NOMBRE, RUC, DIRECCION, TELEFONO, CORREO, ID_CUENTA_RECEPTORA, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'Supermercado TuMonster', '1790012345001', 'Av. General Rumiñahui y Av. Ilaló, Sangolquí', '022345678', 'ventas@tumonster.ec', '00900001', 'ACTIVO', 'E0000001', '2026-11-01T09:00:00' from DUAL
where not exists (select 1 from ESTABLECIMIENTOS where RUC = '1790012345001');

insert into ESTABLECIMIENTOS(NOMBRE, RUC, DIRECCION, TELEFONO, CORREO, ID_CUENTA_RECEPTORA, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'Ferretería El Martillo', '1790067890001', 'Calle García Moreno, Conocoto', '022876543', 'info@elmartillo.ec', '00900002', 'INACTIVO', 'E0000001', '2026-11-01T09:30:00' from DUAL
where not exists (select 1 from ESTABLECIMIENTOS where RUC = '1790067890001');

-- Códigos QR de prueba: válido, inactivo, expirado y de comercio inactivo.
insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION)
select (select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790012345001'), 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', '2026-11-01T09:00:00', null from DUAL
where not exists (select 1 from CODIGOS_QR where TOKEN = 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0');

insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION)
select (select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790012345001'), '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e01', 'INACTIVO', '2026-10-01T09:00:00', null from DUAL
where not exists (select 1 from CODIGOS_QR where TOKEN = '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e01');

insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION)
select (select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790012345001'), '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e02', 'ACTIVO', '2026-10-15T09:00:00', '2026-11-30T23:59:59' from DUAL
where not exists (select 1 from CODIGOS_QR where TOKEN = '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e02');

insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION)
select (select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790067890001'), '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e03', 'ACTIVO', '2026-11-01T09:30:00', null from DUAL
where not exists (select 1 from CODIGOS_QR where TOKEN = '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e03');
