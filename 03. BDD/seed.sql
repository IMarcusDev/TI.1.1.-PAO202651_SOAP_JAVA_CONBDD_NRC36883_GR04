-- revisado y aprovado por Marcos Escobar
-- Datos iniciales de EurekaBank. Se ejecuta después de crear las tablas
-- (EurekaBank_MySQL.sql o EurekaBank_SQLServer.sql). El mismo archivo sirve en MySQL/MariaDB
-- y en SQL Server: no fija los IDs autoincrementales (los busca por nombre) y escribe
-- las fechas en formatos que los dos motores leen igual.
-- Desde la versión del 12/12/2026 los dos esquemas tienen las tablas de pagos con QR,
-- agencias y conversiones, así que este archivo carga todo en cualquiera de los dos motores.
-- En SQL Server ejecútelo con sqlcmd -f 65001 para que lea bien las tildes (UTF-8).
-- La tabla CONVERSIONES empieza vacía: se llena con las transferencias con conversión.
--
-- Usuarios de prueba (usuario o cuenta / clave):
--   Empleados:  cajero / cajero123          empl1234 / empl1234          monster / monster9
--   Clientes:   00100001 / 123456           saldo 500,00, con movimientos
--               00100002 / 654321           saldo 1200,00, con movimientos
--               00100003 / 111111           cuenta ANULADO («La cuenta no se encuentra activa»)
--               00100004 / 222222           saldo 0,00, sin movimientos
--               cuenta 2 (msosa / msosa)    saldo 10000,00
--               cuenta 123123 (marcos / marcos)  saldo 50,00
--   Comercios (pagos con QR; son clientes y entran con su cuenta):
--               00900001 / tumonster        «Supermercado TuMonster», RUC 1790012345001, saldo 0,00
--               00900002 / ferreteria       «Ferretería El Martillo», RUC 1790067890001, establecimiento INACTIVO
--
-- Códigos QR de prueba (contenido que se escanea o se escribe a mano):
--   QR01 válido:     EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0   (TuMonster, ACTIVO, no expira)
--   QR03 inactivo:   EUREKABANK|PAY|0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e01   (TuMonster, INACTIVO)
--   QR04 expirado:   EUREKABANK|PAY|0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e02   (TuMonster, ACTIVO, expiró el 2026-11-30)
--   QR11 comercio:   EUREKABANK|PAY|0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e03   (Ferretería, QR ACTIVO, comercio INACTIVO)
--   QR02 inexistente: cualquier UUID que no esté aquí, p. ej. EUREKABANK|PAY|00000000-0000-4000-8000-000000000000
-- Agencias (mapa público; coordenadas reales en grados decimales, latitud / longitud):
--   AGE001  Agencia Centro             Quito       -0.2201640  -78.5123270  ACTIVA
--   AGE002  Agencia Norte              Quito       -0.1518200  -78.4841200  ACTIVA
--   AGE003  Agencia Valle              Quito       -0.2920000  -78.4590000  ACTIVA
--   AGE004  Agencia Sangolquí          Sangolquí   -0.3311500  -78.4478900  ACTIVA
--   AGE005  Agencia Guayaquil Centro   Guayaquil   -2.1946000  -79.8826000  ACTIVA
--   AGE006  Agencia Cuenca             Cuenca      -2.8974000  -79.0045000  ACTIVA
--   AGE007  Agencia Ambato             Ambato      -1.2416800  -78.6195300  INACTIVA
--   AGE007 es INACTIVA: no aparece en el mapa (MAP04). Las seis ACTIVA sí aparecen (MAP02).
-- Las claves se guardan como SHA-256 en hexadecimal mayúsculas (HashService).
-- La clave de una cuenta es la del perfil cuyo ID es el número de cuenta.

-- Tipos de usuario: el código busca el nombre 'Empleado'.
insert into USUARIO_TIPOS(NOMBRE_TIPO_USUARIO, DESCRIPCION_TIPO_USUARIO, ESTADO_TIPO_USUARIO) values
('Empleado', 'Trabajador de la empresa', 1);
insert into USUARIO_TIPOS(NOMBRE_TIPO_USUARIO, DESCRIPCION_TIPO_USUARIO, ESTADO_TIPO_USUARIO) values
('Cliente', 'Usuario con cuenta', 1);

-- Tipos de movimiento: el código los busca por estos nombres.
insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO) values
('DEPOSITO', 'Depósito');
insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO) values
('RETIRO', 'Retiro');
insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO) values
('TRANSFERENCIA', 'Transacción entre dos cuentas');
insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO) values
('PAGO QR', 'Pago a un establecimiento con código QR');
insert into MOVIMIENTO_TIPOS(NOMBRE_TIPO_MOVIMIENTO, DESCRIPCION_TIPO_MOVIMIENTO) values
('ANULACION QR', 'Reversión de un pago con código QR');

-- Usuarios. El ID del usuario es también el ID del perfil y, en los clientes, el número de cuenta.
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('1', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Empleado'), 'Empleado1', 'Hola', 'ACTIVO', 'Conocoto', '1234567890');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('E0000001', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Empleado'), 'Carla', 'Andrade', 'ACTIVO', 'Quito', '1700000001');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('E0000002', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Empleado'), 'Monster', 'Inc', 'ACTIVO', 'Monstropolis', '1700000006');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('2', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Mateo', 'Sosa', 'ACTIVO', 'Alangasi', '1727952960');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('123123', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Marcos', 'Escobar', 'ACTIVO', 'San Rafael', '1231231230');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('00100001', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Ana', 'Torres', 'ACTIVO', 'Sangolqui', '1700000002');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('00100002', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Luis', 'Gomez', 'ACTIVO', 'Conocoto', '1700000003');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('00100003', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Rosa', 'Vera', 'ACTIVO', 'Quito', '1700000004');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('00100004', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Pedro', 'Salazar', 'ACTIVO', 'Sangolqui', '1700000005');
-- Titulares de las cuentas receptoras de los comercios (el DNI es el RUC).
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('00900001', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Supermercado', 'TuMonster', 'ACTIVO', 'Sangolqui', '1790012345001');
insert into USUARIOS(ID_USUARIO, ID_TIPO_USUARIO, NOMBRE_USUARIO, APELLIDO_USUARIO, ESTADO_USUARIO, DIRECCION_USUARIO, DNI_USUARIO) values
('00900002', (select ID_TIPO_USUARIO from USUARIO_TIPOS where NOMBRE_TIPO_USUARIO = 'Cliente'), 'Ferretería', 'El Martillo', 'ACTIVO', 'Conocoto', '1790067890001');

-- Perfiles (usuario y SHA-256 de la clave).
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('1', 'empl1234', '94F4ECE5A23F9E7724EAEE3D15D1BF1B50649523961590B0C186621A9ECCADDB');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('E0000001', 'cajero', '1ED4353E845E2E537E017C0FAC3A0D402D231809B7989E90DA15191C1148A93F');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('E0000002', 'monster', '774E993500F4027ACFD72B7A7EE564B76AE43CF7C4C943ED0E0F364CCA16B6EC');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('2', 'msosa', 'CB84AF049DA6D367B89C4565C747DB7A50054D15226DD353F36DC6C26BB3FB9E');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('123123', 'marcos', '43F1EFECD33031B0CCD142B1C5CCCC44EA19AD3E7A947965C5B0C16A632B5D7B');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('00100001', 'atorres', '8D969EEF6ECAD3C29A3A629280E686CF0C3F5D5A86AFF3CA12020C923ADC6C92');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('00100002', 'lgomez', '481F6CC0511143CCDD7E2D1B1B94FAF0A700A8B49CD13922A70B5AE28ACAA8C5');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('00100003', 'rvera', 'BCB15F821479B4D5772BD0CA866C00AD5F926E3580720659CC80D39C9D09802A');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('00100004', 'psalazar', '4CC8F4D609B717356701C57A03E737E5AC8FE885DA8C7163D3DE47E01849C635');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('00900001', 'tumonster', '9828AFA63D7A787855923F9D8979A710FBD2F1F5BB197C5175AE3C6B392EB514');
insert into PERFILES(ID_PERFIL, USERNAME_PERFIL, PASSWORD_PERFIL) values
('00900002', 'ferreteria', 'D05A84FE811F5B40B71DBB13224563F7432A3CC9741C9F266F733BE9D8B65762');

-- Cuentas. El saldo es el resultado de los movimientos de abajo.
-- Fecha en formato AAAAMMDD: MariaDB y SQL Server la leen igual sin importar el idioma.
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('2', 1, '20261020', 10000, 'ACTIVO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('123123', 1, '20261020', 50, 'ACTIVO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('00100001', 1, '20261020', 500, 'ACTIVO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('00100002', 1, '20261020', 1200, 'ACTIVO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('00100003', 1, '20261020', 100, 'ANULADO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('00100004', 1, '20261020', 0, 'ACTIVO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('00900001', 1, '20261101', 0, 'ACTIVO');
insert into CUENTAS(ID_CUENTA, ID_EMPLEADO_CREADOR, FECHA_CREACION_CUENTA, SALDO_CUENTA, ESTADO_CUENTA) values
('00900002', 1, '20261101', 0, 'ACTIVO');

-- Movimientos, guardados como los registra el servidor:
--   depósito:      origen = empleado que lo hizo, destino = cuenta
--   retiro:        origen = cuenta, destino vacío
--   transferencia: una sola fila, origen = cuenta que paga, destino = cuenta que recibe
-- Fecha y hora en formato ISO 8601 (AAAA-MM-DDThh:mm:ss), igual en los dos motores.
-- 00100001: +600 -150 -200 +250 = 500      00100002: +1000 +200 = 1200
-- 00100003: +100 = 100                     2: +10000 = 10000      123123: +50 = 50
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), '1', '2', '2026-10-20T09:00:00', 10000);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), '1', '123123', '2026-10-20T09:10:00', 50);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00100001', '2026-10-20T10:00:00', 600);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00100002', '2026-10-20T10:15:00', 1000);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00100003', '2026-10-20T10:30:00', 100);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'RETIRO'), '00100001', null, '2026-10-24T16:45:00', 150);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'TRANSFERENCIA'), '00100001', '00100002', '2026-10-28T11:20:00', 200);
insert into MOVIMIENTOS(ID_TIPO_MOVIMIENTO, CUENTA_ORIGEN_MOVIMIENTO, CUENTA_DESTINO_MOVIMIENTO, FECHA_MOVIMIENTO, VALOR_MOVIMIENTO) values
((select ID_TIPO_MOVIMIENTO from MOVIMIENTO_TIPOS where NOMBRE_TIPO_MOVIMIENTO = 'DEPOSITO'), 'E0000001', '00100001', '2026-11-02T08:40:00', 250);

-- Pagos con QR: establecimientos registrados por la empleada E0000001 y sus códigos QR
-- (ver la tabla de códigos al inicio de este archivo). No hay pagos iniciales.
insert into ESTABLECIMIENTOS(NOMBRE, RUC, DIRECCION, TELEFONO, CORREO, ID_CUENTA_RECEPTORA, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('Supermercado TuMonster', '1790012345001', 'Av. General Rumiñahui y Av. Ilaló, Sangolquí', '022345678', 'ventas@tumonster.ec', '00900001', 'ACTIVO', 'E0000001', '2026-11-01T09:00:00');
insert into ESTABLECIMIENTOS(NOMBRE, RUC, DIRECCION, TELEFONO, CORREO, ID_CUENTA_RECEPTORA, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('Ferretería El Martillo', '1790067890001', 'Calle García Moreno, Conocoto', '022876543', 'info@elmartillo.ec', '00900002', 'INACTIVO', 'E0000001', '2026-11-01T09:30:00');

insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION) values
((select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790012345001'), 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', '2026-11-01T09:00:00', null);
insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION) values
((select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790012345001'), '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e01', 'INACTIVO', '2026-10-01T09:00:00', null);
insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION) values
((select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790012345001'), '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e02', 'ACTIVO', '2026-10-15T09:00:00', '2026-11-30T23:59:59');
insert into CODIGOS_QR(ID_ESTABLECIMIENTO, TOKEN, ESTADO, FECHA_CREACION, FECHA_EXPIRACION) values
((select ID_ESTABLECIMIENTO from ESTABLECIMIENTOS where RUC = '1790067890001'), '0b6f7c1e-2d3a-4c5b-9e8f-1a2b3c4d5e03', 'ACTIVO', '2026-11-01T09:30:00', null);

-- Agencias del banco (Parte 3 del taller Mashup).
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE001', 'Agencia Centro', 'García Moreno y Chile, Centro Histórico', 'Quito', 'Pichincha', '022951001', 'centro@eurekabank.ec', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, transferencias, apertura de cuentas, cajero automático', 'ACTIVA', 'E0000001', '2026-11-15T09:00:00');
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE002', 'Agencia Norte', 'Av. Amazonas y Gaspar de Villarroel', 'Quito', 'Pichincha', '022951002', 'norte@eurekabank.ec', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, transferencias, cajero automático', 'ACTIVA', 'E0000001', '2026-11-15T09:05:00');
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE003', 'Agencia Valle', 'Av. General Rumiñahui, San Rafael', 'Quito', 'Pichincha', '022951003', 'valle@eurekabank.ec', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, pagos con QR', 'ACTIVA', 'E0000001', '2026-11-15T09:10:00');
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE004', 'Agencia Sangolquí', 'Av. General Enríquez y Espejo, frente al parque central', 'Sangolquí', 'Pichincha', '022951004', 'sangolqui@eurekabank.ec', -0.3311500, -78.4478900, 'Lunes a viernes 08:30-16:30, sábados 09:00-13:00', 'Depósitos, retiros, transferencias, cajero automático', 'ACTIVA', 'E0000001', '2026-11-15T09:15:00');
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE005', 'Agencia Guayaquil Centro', 'Av. 9 de Octubre y Pichincha', 'Guayaquil', 'Guayas', '042951005', 'guayaquil@eurekabank.ec', -2.1946000, -79.8826000, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, transferencias, apertura de cuentas', 'ACTIVA', 'E0000001', '2026-11-15T09:20:00');
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE006', 'Agencia Cuenca', 'Simón Bolívar y Benigno Malo, frente al Parque Calderón', 'Cuenca', 'Azuay', '072951006', 'cuenca@eurekabank.ec', -2.8974000, -79.0045000, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros, cajero automático', 'ACTIVA', 'E0000001', '2026-11-15T09:25:00');
insert into AGENCIAS(CODIGO, NOMBRE, DIRECCION, CIUDAD, PROVINCIA, TELEFONO, CORREO, LATITUD, LONGITUD, HORARIO, SERVICIOS, ESTADO, ID_EMPLEADO_REGISTRO, FECHA_REGISTRO) values
('AGE007', 'Agencia Ambato', 'Calle Sucre y Castillo, frente al Parque Montalvo', 'Ambato', 'Tungurahua', '032951007', 'ambato@eurekabank.ec', -1.2416800, -78.6195300, 'Lunes a viernes 09:00-17:00', 'Depósitos, retiros', 'INACTIVA', 'E0000001', '2026-11-15T09:30:00');
