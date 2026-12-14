/*==============================================================*/
/* EurekaBank - esquema para MySQL 8.4 (Amazon RDS) y MariaDB   */
/* Versión Mashup en la nube - 13/12/2026 (multimoneda)        */
/*==============================================================*/
-- revisado y aprovado por Marcos Escobar
--
-- Crea todas las tablas de EurekaBank en la base de datos activa (no crea la base).
--   Nube (Amazon RDS):  primero nube/00_MySQL_RDS_base_y_usuario.sql, luego este archivo y seed.sql.
--   Local (Docker):     docker-compose.yml lo ejecuta en la base EurekaBank del contenedor.
--
-- Cambios de esta versión:
--   * SALDO_CUENTA y VALOR_MOVIMIENTO pasan de DOUBLE a DECIMAL(15,2) (importes exactos).
--   * Tablas de pagos con QR (ESTABLECIMIENTOS, CODIGOS_QR, PAGOS) y de agencias (AGENCIAS).
--   * Tabla CONVERSIONES: conversión aplicada en una transferencia entre monedas distintas.
--   * 13/12/2026 (mantenimiento, migración 005): CUENTAS.MONEDA_CUENTA (USD, EUR, JPY o RUB).
--     Una transferencia entre cuentas de distinta moneda debita en la moneda de origen y
--     acredita el monto convertido en la moneda de destino.
--
-- Este archivo BORRA las tablas si ya existen: no lo ejecute sobre una base con datos reales.
-- Para actualizar una base existente sin perder datos use los scripts de migraciones/.

set names utf8mb4;
set foreign_key_checks = 0;

drop table if exists CONVERSIONES;
drop table if exists AGENCIAS;
drop table if exists PAGOS;
drop table if exists CODIGOS_QR;
drop table if exists ESTABLECIMIENTOS;
drop table if exists MOVIMIENTOS;
drop table if exists CUENTAS;
drop table if exists MOVIMIENTO_TIPOS;
drop table if exists PERFILES;
drop table if exists USUARIOS;
drop table if exists USUARIO_TIPOS;

set foreign_key_checks = 1;

/*==============================================================*/
/* Tablas base                                                  */
/*==============================================================*/

create table USUARIO_TIPOS
(
   ID_TIPO_USUARIO      int not null auto_increment,
   NOMBRE_TIPO_USUARIO  varchar(1024),
   DESCRIPCION_TIPO_USUARIO text,
   ESTADO_TIPO_USUARIO  bool,
   primary key (ID_TIPO_USUARIO)
) engine = InnoDB default charset = utf8mb4;

create table USUARIOS
(
   ID_USUARIO           varchar(30) not null,
   ID_TIPO_USUARIO      int,
   NOMBRE_USUARIO       varchar(1024),
   APELLIDO_USUARIO     varchar(1024),
   ESTADO_USUARIO       varchar(1024),
   DIRECCION_USUARIO    varchar(1024),
   DNI_USUARIO          varchar(20),
   primary key (ID_USUARIO),
   key AK_DNI_INDEX (DNI_USUARIO)
) engine = InnoDB default charset = utf8mb4;

-- La clave (PASSWORD_PERFIL) es el SHA-256 en hexadecimal mayúsculas.
-- La clave de una cuenta es la del perfil cuyo ID es el número de cuenta.
create table PERFILES
(
   ID_PERFIL            varchar(30) not null,
   USERNAME_PERFIL      varchar(255),
   PASSWORD_PERFIL      varchar(1024),
   primary key (ID_PERFIL),
   key AK_USERNAME_INDEX (USERNAME_PERFIL)
) engine = InnoDB default charset = utf8mb4;

-- Únicamente entran aquí los clientes. El identificador es el número de cuenta,
-- el mismo ID del usuario y de su perfil.
create table CUENTAS
(
   ID_CUENTA            varchar(30) not null,
   ID_EMPLEADO_CREADOR  int,
   FECHA_CREACION_CUENTA date,
   SALDO_CUENTA         decimal(15,2) not null default 0,
   ESTADO_CUENTA        varchar(20) not null default 'ACTIVO',
   MONEDA_CUENTA        char(3) not null default 'USD', -- revisado y aprovado por Marcos Escobar
   primary key (ID_CUENTA),
   constraint CK_ESTADO_CUENTA check (ESTADO_CUENTA in ('ACTIVO', 'ANULADO', 'CANCELADO')),
   constraint CK_MONEDA_CUENTA check (MONEDA_CUENTA in ('USD', 'EUR', 'JPY', 'RUB')),
   constraint CK_SALDO_JPY check (MONEDA_CUENTA <> 'JPY' or SALDO_CUENTA = round(SALDO_CUENTA, 0))
) engine = InnoDB default charset = utf8mb4;

-- El código busca los tipos por nombre: DEPOSITO, RETIRO, TRANSFERENCIA, PAGO QR, ANULACION QR.
create table MOVIMIENTO_TIPOS
(
   ID_TIPO_MOVIMIENTO   int not null auto_increment,
   NOMBRE_TIPO_MOVIMIENTO varchar(20),
   DESCRIPCION_TIPO_MOVIMIENTO text,
   ACCION_TIPO_MOVIMIENTO varchar(8),
   primary key (ID_TIPO_MOVIMIENTO)
) engine = InnoDB default charset = utf8mb4;

-- Una fila por operación:
--   depósito:      origen = empleado que lo hizo, destino = cuenta
--   retiro:        origen = cuenta, destino vacío
--   transferencia, pago QR y anulación QR: origen = cuenta que paga, destino = cuenta que recibe
create table MOVIMIENTOS
(
   ID_MOVIMIENTO        int not null auto_increment,
   ID_TIPO_MOVIMIENTO   int,
   CUENTA_ORIGEN_MOVIMIENTO varchar(30),
   CUENTA_DESTINO_MOVIMIENTO varchar(30),
   FECHA_MOVIMIENTO     datetime,
   VALOR_MOVIMIENTO     decimal(15,2),
   primary key (ID_MOVIMIENTO)
) engine = InnoDB default charset = utf8mb4;

alter table USUARIOS add constraint FK_RELATIONSHIP_5 foreign key (ID_TIPO_USUARIO)
      references USUARIO_TIPOS (ID_TIPO_USUARIO) on delete restrict on update restrict;

alter table PERFILES add constraint FK_RELATIONSHIP_7 foreign key (ID_PERFIL)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict;

alter table CUENTAS add constraint FK_RELATIONSHIP_6 foreign key (ID_CUENTA)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict;

alter table MOVIMIENTOS add constraint FK_RELATIONSHIP_3 foreign key (CUENTA_ORIGEN_MOVIMIENTO)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict;

alter table MOVIMIENTOS add constraint FK_RELATIONSHIP_4 foreign key (CUENTA_DESTINO_MOVIMIENTO)
      references CUENTAS (ID_CUENTA) on delete restrict on update restrict;

alter table MOVIMIENTOS add constraint FK_RELATIONSHIP_8 foreign key (ID_TIPO_MOVIMIENTO)
      references MOVIMIENTO_TIPOS (ID_TIPO_MOVIMIENTO) on delete restrict on update restrict;

/*==============================================================*/
/* Pagos con códigos QR                                         */
/*==============================================================*/

-- Comercio que recibe pagos; su cuenta receptora es una cuenta existente (una por comercio).
create table ESTABLECIMIENTOS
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
   unique key AK_CUENTA_RECEPTORA (ID_CUENTA_RECEPTORA)
) engine = InnoDB default charset = utf8mb4;

-- El QR solo contiene EUREKABANK|PAY|<TOKEN>. FECHA_EXPIRACION null = no expira.
create table CODIGOS_QR
(
   ID_QR                int not null auto_increment,
   ID_ESTABLECIMIENTO   int not null,
   TOKEN                char(36) not null,
   ESTADO               varchar(20) not null default 'ACTIVO',
   FECHA_CREACION       datetime,
   FECHA_EXPIRACION     datetime null,
   primary key (ID_QR),
   unique key AK_TOKEN_QR (TOKEN)
) engine = InnoDB default charset = utf8mb4;

-- Un pago con QR. CLAVE_IDEMPOTENCIA única: un formulario reenviado no paga dos veces.
create table PAGOS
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
   constraint CK_ESTADO_PAGO check (ESTADO in ('PAGADO', 'ANULADO'))
) engine = InnoDB default charset = utf8mb4;

alter table ESTABLECIMIENTOS add constraint FK_ESTABLECIMIENTO_CUENTA foreign key (ID_CUENTA_RECEPTORA)
      references CUENTAS (ID_CUENTA) on delete restrict on update restrict;

alter table ESTABLECIMIENTOS add constraint FK_ESTABLECIMIENTO_EMPLEADO foreign key (ID_EMPLEADO_REGISTRO)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict;

alter table CODIGOS_QR add constraint FK_QR_ESTABLECIMIENTO foreign key (ID_ESTABLECIMIENTO)
      references ESTABLECIMIENTOS (ID_ESTABLECIMIENTO) on delete restrict on update restrict;

alter table PAGOS add constraint FK_PAGO_CUENTA_ORIGEN foreign key (ID_CUENTA_ORIGEN)
      references CUENTAS (ID_CUENTA) on delete restrict on update restrict;

alter table PAGOS add constraint FK_PAGO_ESTABLECIMIENTO foreign key (ID_ESTABLECIMIENTO)
      references ESTABLECIMIENTOS (ID_ESTABLECIMIENTO) on delete restrict on update restrict;

alter table PAGOS add constraint FK_PAGO_QR foreign key (ID_QR)
      references CODIGOS_QR (ID_QR) on delete restrict on update restrict;

alter table PAGOS add constraint FK_PAGO_MOVIMIENTO foreign key (ID_MOVIMIENTO)
      references MOVIMIENTOS (ID_MOVIMIENTO) on delete restrict on update restrict;

alter table PAGOS add constraint FK_PAGO_MOVIMIENTO_ANULACION foreign key (ID_MOVIMIENTO_ANULACION)
      references MOVIMIENTOS (ID_MOVIMIENTO) on delete restrict on update restrict;

alter table PAGOS add constraint FK_PAGO_ANULADO_POR foreign key (ANULADO_POR)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict;

/*==============================================================*/
/* Agencias del banco                                           */
/*==============================================================*/

-- El mapa público solo recibe las ACTIVA con coordenadas válidas;
-- ID_EMPLEADO_REGISTRO y FECHA_REGISTRO son datos internos.
create table AGENCIAS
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
   constraint CK_ESTADO_AGENCIA check (ESTADO in ('ACTIVA', 'INACTIVA'))
) engine = InnoDB default charset = utf8mb4;

create index IX_ESTADO_AGENCIA on AGENCIAS (ESTADO);

alter table AGENCIAS add constraint FK_AGENCIA_EMPLEADO foreign key (ID_EMPLEADO_REGISTRO)
      references USUARIOS (ID_USUARIO) on delete restrict on update restrict;

/*==============================================================*/
/* Conversión de monedas                                        */
/*==============================================================*/

-- revisado y aprovado por Marcos Escobar
-- Conversión aplicada en una transferencia entre cuentas de distinta moneda (RQF-003.1).
-- El movimiento guarda el importe DEBITADO, en la moneda de la cuenta de origen
-- (= IMPORTE_ORIGEN); IMPORTE_CONVERTIDO es lo que se ACREDITÓ a la cuenta de destino, en su
-- moneda: IMPORTE_ORIGEN * TASA_CAMBIO, redondeado a 2 decimales (0 si el destino es JPY).
-- MONEDA_ORIGEN y MONEDA_DESTINO son las monedas de las dos cuentas al momento de transferir.
create table CONVERSIONES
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
   constraint CK_MONEDAS_CONVERSION check (MONEDA_ORIGEN <> MONEDA_DESTINO)
) engine = InnoDB default charset = utf8mb4;

alter table CONVERSIONES add constraint FK_CONVERSION_MOVIMIENTO foreign key (ID_MOVIMIENTO)
      references MOVIMIENTOS (ID_MOVIMIENTO) on delete restrict on update restrict;
