-- Migración 002: agencias del banco (Parte 3 del taller Mashup) para MariaDB/MySQL.
--
-- Aplica a una base EurekaBank YA EXISTENTE la misma tabla y datos de prueba que
-- EurekaBank_MySQL.sql y seed.sql, sin borrar ni modificar nada de lo que ya existe.
-- Es idempotente: se puede ejecutar varias veces (solo crea o inserta lo que falta).
--
--   docker exec -i eurekabank-ti11-mariadb mariadb -uroot -proot EurekaBank < migraciones/002_agencias.sql
--
-- Las agencias de prueba quedan registradas por el empleado E0000001 si existe (seed.sql);
-- si no existe, ID_EMPLEADO_REGISTRO queda vacío. Lista de agencias: ver el encabezado de seed.sql.

-- Tabla (con su clave foránea e índice, para que la creación sea una sola sentencia idempotente).
create table if not exists AGENCIAS
(
   ID_AGENCIA           int not null auto_increment,
   CODIGO               varchar(15) not null,
   NOMBRE               varchar(100) not null,
   DIRECCION            varchar(200) not null,
   CIUDAD               varchar(80) not null,
   PROVINCIA            varchar(80) not null,
   TELEFONO             varchar(20),
   CORREO               varchar(120),
   LATITUD              decimal(10,7) not null,
   LONGITUD             decimal(10,7) not null,
   HORARIO              varchar(150),
   SERVICIOS            varchar(500),
   ESTADO               varchar(20) not null default 'ACTIVA',
   ID_EMPLEADO_REGISTRO varchar(30) null,
   FECHA_REGISTRO       datetime,
   primary key (ID_AGENCIA),
   unique key AK_CODIGO_AGENCIA (CODIGO),
   key IX_ESTADO_AGENCIA (ESTADO),
   constraint CK_ESTADO_AGENCIA check (ESTADO in ('ACTIVA', 'INACTIVA')),
   constraint FK_AGENCIA_EMPLEADO foreign key (ID_EMPLEADO_REGISTRO)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict
);

-- Agencias de prueba: seis ACTIVA y una INACTIVA (AGE007, MAP04).
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE001', 'Agencia Centro', 'García Moreno y Chile, Centro Histórico', 'Quito', 'Pichincha', '022951001', 'centro@eurekabank.ec', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, transferencias, apertura de cuentas, cajero automático', 'ACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:00:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE001');

insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE002', 'Agencia Norte', 'Av. Amazonas y Gaspar de Villarroel', 'Quito', 'Pichincha', '022951002', 'norte@eurekabank.ec', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, transferencias, cajero automático', 'ACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:05:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE002');

insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE003', 'Agencia Valle', 'Av. General Rumiñahui, San Rafael', 'Quito', 'Pichincha', '022951003', 'valle@eurekabank.ec', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, pagos con QR', 'ACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:10:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE003');

insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE004', 'Agencia Sangolquí', 'Av. General Enríquez y Espejo, frente al parque central', 'Sangolquí', 'Pichincha', '022951004', 'sangolqui@eurekabank.ec', -0.3311500, -78.4478900, 'Lunes a viernes 08:30-16:30, sábados 09:00-13:00', 'Depósitos, retiros, transferencias, cajero automático', 'ACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:15:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE004');

insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE005', 'Agencia Guayaquil Centro', 'Av. 9 de Octubre y Pichincha', 'Guayaquil', 'Guayas', '042951005', 'guayaquil@eurekabank.ec', -2.1946000, -79.8826000, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, transferencias, apertura de cuentas', 'ACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:20:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE005');

insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE006', 'Agencia Cuenca', 'Simón Bolívar y Benigno Malo, frente al Parque Calderón', 'Cuenca', 'Azuay', '072951006', 'cuenca@eurekabank.ec', -2.8974000, -79.0045000, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, cajero automático', 'ACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:25:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE006');

insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO)
select 'AGE007', 'Agencia Ambato', 'Calle Sucre y Castillo, frente al Parque Montalvo', 'Ambato', 'Tungurahua', '032951007', 'ambato@eurekabank.ec', -1.2416800, -78.6195300, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros', 'INACTIVA', (select ID_USUARIO from USUARIOS where ID_USUARIO = 'E0000001'), '2026-11-15T09:30:00' from DUAL
where not exists (select 1 from AGENCIAS where CODIGO = 'AGE007');
