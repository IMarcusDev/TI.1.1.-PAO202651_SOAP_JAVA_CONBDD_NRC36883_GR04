/*==============================================================*/
/* EurekaBank - esquema para SQL Server 2019+ (Amazon RDS)      */
/* Versión Mashup en la nube - 13/12/2026 (multimoneda)        */
/*==============================================================*/
-- revisado y aprovado por Marcos Escobar
--
-- Crea todas las tablas de EurekaBank en la base de datos activa (no crea la base).
--   Nube (Amazon RDS):  primero nube/00_SQLServer_RDS_base_y_usuario.sql, luego este archivo
--                       y seed.sql, conectado a la base EurekaBank (sqlcmd -d EurekaBank).
--   Local (Docker):     docker-compose.yml lo ejecuta en la base EurekaBank del contenedor.
--
-- Cambios de esta versión:
--   * SALDO_CUENTA y VALOR_MOVIMIENTO pasan de double precision a DECIMAL(15,2).
--   * Tablas de pagos con QR (ESTABLECIMIENTOS, CODIGOS_QR, PAGOS) y de agencias (AGENCIAS),
--     que antes solo existían en el script de MySQL.
--   * Tabla CONVERSIONES: conversión aplicada en una transferencia entre monedas distintas.
--   * 13/12/2026 (mantenimiento, migración 005): CUENTAS.MONEDA_CUENTA (USD, EUR, JPY o RUB).
--     Una transferencia entre cuentas de distinta moneda debita en la moneda de origen y
--     acredita el monto convertido en la moneda de destino.
--
-- Este archivo BORRA las tablas si ya existen: no lo ejecute sobre una base con datos reales.
-- Los separadores "go" son de sqlcmd y de SSMS.

-- Se borran de la tabla hija a la tabla padre, así no hace falta quitar antes las claves foráneas.
if object_id('CONVERSIONES', 'U') is not null drop table CONVERSIONES
go
if object_id('AGENCIAS', 'U') is not null drop table AGENCIAS
go
if object_id('PAGOS', 'U') is not null drop table PAGOS
go
if object_id('CODIGOS_QR', 'U') is not null drop table CODIGOS_QR
go
if object_id('ESTABLECIMIENTOS', 'U') is not null drop table ESTABLECIMIENTOS
go
if object_id('MOVIMIENTOS', 'U') is not null drop table MOVIMIENTOS
go
if object_id('CUENTAS', 'U') is not null drop table CUENTAS
go
if object_id('PERFILES', 'U') is not null drop table PERFILES
go
if object_id('MOVIMIENTO_TIPOS', 'U') is not null drop table MOVIMIENTO_TIPOS
go
if object_id('USUARIOS', 'U') is not null drop table USUARIOS
go
if object_id('USUARIO_TIPOS', 'U') is not null drop table USUARIO_TIPOS
go

/*==============================================================*/
/* Tablas base                                                  */
/*==============================================================*/

create table USUARIO_TIPOS (
   ID_TIPO_USUARIO      int                  identity,
   NOMBRE_TIPO_USUARIO  varchar(1024)        null,
   DESCRIPCION_TIPO_USUARIO varchar(max)     null,
   ESTADO_TIPO_USUARIO  bit                  null,
   constraint PK_USUARIO_TIPOS primary key nonclustered (ID_TIPO_USUARIO)
)
go

create table USUARIOS (
   ID_USUARIO           varchar(30)          not null,
   ID_TIPO_USUARIO      int                  null,
   NOMBRE_USUARIO       varchar(1024)        null,
   APELLIDO_USUARIO     varchar(1024)        null,
   ESTADO_USUARIO       varchar(1024)        null,
   DIRECCION_USUARIO    varchar(1024)        null,
   DNI_USUARIO          varchar(20)          null,
   constraint PK_USUARIOS primary key nonclustered (ID_USUARIO),
   constraint AK_DNI_INDEX_USUARIOS unique (DNI_USUARIO)
)
go

-- La clave (PASSWORD_PERFIL) es el SHA-256 en hexadecimal mayúsculas.
-- La clave de una cuenta es la del perfil cuyo ID es el número de cuenta.
create table PERFILES (
   ID_PERFIL            varchar(30)          not null,
   USERNAME_PERFIL      varchar(255)         null,
   PASSWORD_PERFIL      varchar(1024)        null,
   constraint PK_PERFILES primary key nonclustered (ID_PERFIL),
   constraint AK_USERNAME_INDEX_PERFILES unique (USERNAME_PERFIL)
)
go

-- Únicamente entran aquí los clientes. El identificador es el número de cuenta,
-- el mismo ID del usuario y de su perfil.
create table CUENTAS (
   ID_CUENTA            varchar(30)          not null,
   ID_EMPLEADO_CREADOR  int                  null,
   FECHA_CREACION_CUENTA datetime            null,
   SALDO_CUENTA         decimal(15,2)        not null default 0,
   ESTADO_CUENTA        varchar(20)          not null default 'ACTIVO',
   MONEDA_CUENTA        char(3)              not null default 'USD', -- revisado y aprovado por Marcos Escobar
   constraint PK_CUENTAS primary key nonclustered (ID_CUENTA),
   constraint CK_ESTADO_CUENTA check (ESTADO_CUENTA in ('ACTIVO', 'ANULADO', 'CANCELADO')),
   constraint CK_MONEDA_CUENTA check (MONEDA_CUENTA in ('USD', 'EUR', 'JPY', 'RUB')),
   constraint CK_SALDO_JPY check (MONEDA_CUENTA <> 'JPY' or SALDO_CUENTA = round(SALDO_CUENTA, 0))
)
go

-- El código busca los tipos por nombre: DEPOSITO, RETIRO, TRANSFERENCIA, PAGO QR, ANULACION QR.
create table MOVIMIENTO_TIPOS (
   ID_TIPO_MOVIMIENTO   int                  identity,
   NOMBRE_TIPO_MOVIMIENTO varchar(20)        null,
   DESCRIPCION_TIPO_MOVIMIENTO varchar(max)  null,
   ACCION_TIPO_MOVIMIENTO varchar(8)         null,
   constraint PK_MOVIMIENTO_TIPOS primary key nonclustered (ID_TIPO_MOVIMIENTO)
)
go

-- Una fila por operación:
--   depósito:      origen = empleado que lo hizo, destino = cuenta
--   retiro:        origen = cuenta, destino vacío
--   transferencia, pago QR y anulación QR: origen = cuenta que paga, destino = cuenta que recibe
create table MOVIMIENTOS (
   ID_MOVIMIENTO        int                  identity,
   ID_TIPO_MOVIMIENTO   int                  null,
   CUENTA_ORIGEN_MOVIMIENTO varchar(30)      null,
   CUENTA_DESTINO_MOVIMIENTO varchar(30)     null,
   FECHA_MOVIMIENTO     datetime             null,
   VALOR_MOVIMIENTO     decimal(15,2)        null,
   constraint PK_MOVIMIENTOS primary key nonclustered (ID_MOVIMIENTO)
)
go

alter table USUARIOS
   add constraint FK_USUARIOS_RELATIONS_USUARIO_ foreign key (ID_TIPO_USUARIO)
      references USUARIO_TIPOS (ID_TIPO_USUARIO)
go

alter table PERFILES
   add constraint FK_PERFILES_RELATIONS_USUARIOS foreign key (ID_PERFIL)
      references USUARIOS (ID_USUARIO)
go

alter table CUENTAS
   add constraint FK_CUENTAS_RELATIONS_USUARIOS foreign key (ID_CUENTA)
      references USUARIOS (ID_USUARIO)
go

alter table MOVIMIENTOS
   add constraint FK_MOVIMIEN_RELATIONS_USUARIOS foreign key (CUENTA_ORIGEN_MOVIMIENTO)
      references USUARIOS (ID_USUARIO)
go

alter table MOVIMIENTOS
   add constraint FK_MOVIMIEN_RELATIONS_CUENTAS foreign key (CUENTA_DESTINO_MOVIMIENTO)
      references CUENTAS (ID_CUENTA)
go

alter table MOVIMIENTOS
   add constraint FK_MOVIMIEN_RELATIONS_MOVIMIEN foreign key (ID_TIPO_MOVIMIENTO)
      references MOVIMIENTO_TIPOS (ID_TIPO_MOVIMIENTO)
go

/*==============================================================*/
/* Pagos con códigos QR                                         */
/*==============================================================*/

-- Comercio que recibe pagos; su cuenta receptora es una cuenta existente (una por comercio).
create table ESTABLECIMIENTOS (
   ID_ESTABLECIMIENTO   int                  identity,
   NOMBRE               varchar(120)         not null,
   RUC                  varchar(20)          not null,
   DIRECCION            varchar(200)         null,
   TELEFONO             varchar(20)          null,
   CORREO               varchar(120)         null,
   ID_CUENTA_RECEPTORA  varchar(30)          not null,
   ESTADO               varchar(20)          not null default 'ACTIVO',
   ID_EMPLEADO_REGISTRO varchar(30)          null,
   FECHA_REGISTRO       datetime             null,
   constraint PK_ESTABLECIMIENTOS primary key (ID_ESTABLECIMIENTO),
   constraint AK_RUC_ESTABLECIMIENTO unique (RUC),
   constraint AK_CUENTA_RECEPTORA unique (ID_CUENTA_RECEPTORA)
)
go

-- El QR solo contiene EUREKABANK|PAY|<TOKEN>. FECHA_EXPIRACION null = no expira.
create table CODIGOS_QR (
   ID_QR                int                  identity,
   ID_ESTABLECIMIENTO   int                  not null,
   TOKEN                char(36)             not null,
   ESTADO               varchar(20)          not null default 'ACTIVO',
   FECHA_CREACION       datetime             null,
   FECHA_EXPIRACION     datetime             null,
   constraint PK_CODIGOS_QR primary key (ID_QR),
   constraint AK_TOKEN_QR unique (TOKEN)
)
go

-- Un pago con QR. CLAVE_IDEMPOTENCIA única: un formulario reenviado no paga dos veces.
create table PAGOS (
   ID_PAGO              int                  identity,
   REFERENCIA           varchar(50)          not null,
   ID_CUENTA_ORIGEN     varchar(30)          not null,
   ID_ESTABLECIMIENTO   int                  not null,
   ID_QR                int                  not null,
   IMPORTE              decimal(15,2)        not null,
   MONEDA               char(3)              not null default 'USD',
   ESTADO               varchar(20)          not null default 'PAGADO',
   CLAVE_IDEMPOTENCIA   varchar(64)          not null,
   ID_MOVIMIENTO        int                  not null,
   FECHA_PAGO           datetime             not null,
   ANULADO_POR          varchar(30)          null,
   MOTIVO_ANULACION     varchar(200)         null,
   FECHA_ANULACION      datetime             null,
   ID_MOVIMIENTO_ANULACION int               null,
   constraint PK_PAGOS primary key (ID_PAGO),
   constraint AK_REFERENCIA_PAGO unique (REFERENCIA),
   constraint AK_CLAVE_IDEMPOTENCIA unique (CLAVE_IDEMPOTENCIA),
   constraint CK_IMPORTE_PAGO check (IMPORTE > 0),
   constraint CK_ESTADO_PAGO check (ESTADO in ('PAGADO', 'ANULADO'))
)
go

alter table ESTABLECIMIENTOS add constraint FK_ESTABLECIMIENTO_CUENTA foreign key (ID_CUENTA_RECEPTORA)
      references CUENTAS (ID_CUENTA)
go
alter table ESTABLECIMIENTOS add constraint FK_ESTABLECIMIENTO_EMPLEADO foreign key (ID_EMPLEADO_REGISTRO)
      references USUARIOS (ID_USUARIO)
go
alter table CODIGOS_QR add constraint FK_QR_ESTABLECIMIENTO foreign key (ID_ESTABLECIMIENTO)
      references ESTABLECIMIENTOS (ID_ESTABLECIMIENTO)
go
alter table PAGOS add constraint FK_PAGO_CUENTA_ORIGEN foreign key (ID_CUENTA_ORIGEN)
      references CUENTAS (ID_CUENTA)
go
alter table PAGOS add constraint FK_PAGO_ESTABLECIMIENTO foreign key (ID_ESTABLECIMIENTO)
      references ESTABLECIMIENTOS (ID_ESTABLECIMIENTO)
go
alter table PAGOS add constraint FK_PAGO_QR foreign key (ID_QR)
      references CODIGOS_QR (ID_QR)
go
alter table PAGOS add constraint FK_PAGO_MOVIMIENTO foreign key (ID_MOVIMIENTO)
      references MOVIMIENTOS (ID_MOVIMIENTO)
go
alter table PAGOS add constraint FK_PAGO_MOVIMIENTO_ANULACION foreign key (ID_MOVIMIENTO_ANULACION)
      references MOVIMIENTOS (ID_MOVIMIENTO)
go
alter table PAGOS add constraint FK_PAGO_ANULADO_POR foreign key (ANULADO_POR)
      references USUARIOS (ID_USUARIO)
go

/*==============================================================*/
/* Agencias del banco                                           */
/*==============================================================*/

-- El mapa público solo recibe las ACTIVA con coordenadas válidas;
-- ID_EMPLEADO_REGISTRO y FECHA_REGISTRO son datos internos.
create table AGENCIAS (
   ID_AGENCIA           int                  identity,
   CODIGO               varchar(15)          not null,
   NOMBRE               varchar(100)         not null,
   DIRECCION            varchar(200)         not null,
   CIUDAD               varchar(80)          not null,
   PROVINCIA            varchar(80)          not null,
   TELEFONO             varchar(20)          null,
   CORREO               varchar(120)         null,
   LATITUD              decimal(10,7)        not null,
   LONGITUD             decimal(10,7)        not null,
   HORARIO              varchar(150)         null,
   SERVICIOS            varchar(500)         null,
   ESTADO               varchar(20)          not null default 'ACTIVA',
   ID_EMPLEADO_REGISTRO varchar(30)          null,
   FECHA_REGISTRO       datetime             null,
   constraint PK_AGENCIAS primary key (ID_AGENCIA),
   constraint AK_CODIGO_AGENCIA unique (CODIGO),
   constraint CK_ESTADO_AGENCIA check (ESTADO in ('ACTIVA', 'INACTIVA'))
)
go

create index IX_ESTADO_AGENCIA on AGENCIAS (ESTADO)
go

alter table AGENCIAS add constraint FK_AGENCIA_EMPLEADO foreign key (ID_EMPLEADO_REGISTRO)
      references USUARIOS (ID_USUARIO)
go

/*==============================================================*/
/* Conversión de monedas                                        */
/*==============================================================*/

-- revisado y aprovado por Marcos Escobar
-- Conversión aplicada en una transferencia entre cuentas de distinta moneda (RQF-003.1).
-- El movimiento guarda el importe DEBITADO, en la moneda de la cuenta de origen
-- (= IMPORTE_ORIGEN); IMPORTE_CONVERTIDO es lo que se ACREDITÓ a la cuenta de destino, en su
-- moneda: IMPORTE_ORIGEN * TASA_CAMBIO, redondeado a 2 decimales (0 si el destino es JPY).
-- MONEDA_ORIGEN y MONEDA_DESTINO son las monedas de las dos cuentas al momento de transferir.
create table CONVERSIONES (
   ID_CONVERSION        int                  identity,
   ID_MOVIMIENTO        int                  not null,
   MONEDA_ORIGEN        char(3)              not null default 'USD',
   MONEDA_DESTINO       char(3)              not null,
   TASA_CAMBIO          decimal(18,8)        not null,
   IMPORTE_ORIGEN       decimal(15,2)        not null,
   IMPORTE_CONVERTIDO   decimal(15,2)        not null,
   FECHA_TASA           date                 not null,
   PROVEEDOR            varchar(50)          not null default 'Frankfurter',
   FECHA_REGISTRO       datetime             not null,
   constraint PK_CONVERSIONES primary key (ID_CONVERSION),
   constraint AK_CONVERSION_MOVIMIENTO unique (ID_MOVIMIENTO),
   constraint CK_TASA_CAMBIO check (TASA_CAMBIO > 0),
   constraint CK_IMPORTE_CONVERSION check (IMPORTE_ORIGEN > 0 and IMPORTE_CONVERTIDO >= 0),
   constraint CK_MONEDAS_CONVERSION check (MONEDA_ORIGEN <> MONEDA_DESTINO)
)
go

alter table CONVERSIONES add constraint FK_CONVERSION_MOVIMIENTO foreign key (ID_MOVIMIENTO)
      references MOVIMIENTOS (ID_MOVIMIENTO)
go
