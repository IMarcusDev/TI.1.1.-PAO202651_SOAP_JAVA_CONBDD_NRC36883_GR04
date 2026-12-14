# Base de datos EurekaBank en Amazon RDS

Guía para crear la base de datos en la nube y cargar el esquema y los datos de prueba.

| Proyectos | Motor | Script de esquema |
|---|---|---|
| TG.1.1 (SOAP Java) y TG.1.3 (REST Java) | MySQL 8.4 | `EurekaBank_MySQL.sql` |
| TG.1.2 (SOAP .NET) y TG.1.4 (REST .NET) | SQL Server (Express Edition) | `EurekaBank_SQLServer.sql` |

Los dos motores usan el mismo `seed.sql`. Hacen falta **dos instancias**: una MySQL para los servidores Java y una SQL Server para los .NET.

## 1. Crear las instancias en la consola de AWS (Amazon RDS > Create database)

| Opción | MySQL (Java) | SQL Server (.NET) |
|---|---|---|
| Método | Standard create | Standard create |
| Motor y versión | MySQL 8.4 | Microsoft SQL Server, **Express Edition**, la versión más reciente |
| Plantilla | Free tier (o Dev/Test) | Free tier (o Dev/Test) |
| Identificador | `eurekabank-mysql` | `eurekabank-sqlserver` |
| Usuario maestro | `admin` | `admin` |
| Clase | `db.t4g.micro` | `db.t3.micro` |
| Almacenamiento | 20 GB gp3, sin autoescalado | 20 GB gp3, sin autoescalado |
| Disponibilidad | Single-AZ | Single-AZ (Express no admite Multi-AZ) |
| Acceso público | **Sí** (los servidores corren en nuestras laptops) | **Sí** |
| Grupo de seguridad | Uno nuevo: `eurekabank-mysql-sg` | Uno nuevo: `eurekabank-sqlserver-sg` |
| Puerto | 3306 | 1433 |
| Copias de seguridad | 1 a 7 días | 1 a 7 días |

Cuando la instancia esté en estado *Available*, copie su **endpoint** (pestaña *Connectivity & security*), por ejemplo `eurekabank-mysql.xxxxxxxx.us-east-1.rds.amazonaws.com`.

### Grupo de seguridad

En *EC2 > Security Groups > (el grupo de la instancia) > Inbound rules* deje **solo** reglas de este tipo:

- MySQL/Aurora, puerto 3306, origen *My IP* (o la IP pública de cada integrante que ejecuta el servidor Java).
- MS SQL, puerto 1433, origen *My IP* (o la IP pública de cada integrante que ejecuta el servidor .NET).

No use `0.0.0.0/0`. Si cambia la IP de su casa, actualice la regla.

## 2. Crear la base, el usuario de la aplicación y las tablas

Antes de empezar, cambie la clave `CAMBIAR_...` dentro de `00_MySQL_RDS_base_y_usuario.sql` y de `00_SQLServer_RDS_base_y_usuario.sql`. Pase las claves al equipo por un canal privado y **no las suba al repositorio**.

Todos los comandos se ejecutan dentro de la carpeta `03. BDD`. Reemplace `<endpoint>` por el de su instancia.

### MySQL (Java)

Con el cliente `mysql` (o con MySQL Workbench, abriendo y ejecutando los archivos en el mismo orden):

```bash
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 < nube/00_MySQL_RDS_base_y_usuario.sql
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 EurekaBank < EurekaBank_MySQL.sql
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 EurekaBank < seed.sql
```

### SQL Server (.NET)

Con `sqlcmd` (o con SSMS: conectarse con *Encrypt* y *Trust server certificate*, y ejecutar los archivos en el mismo orden). Para el esquema y el seed, seleccione antes la base EurekaBank.

```bash
sqlcmd -S <endpoint>,1433 -U admin -P "<clave admin>" -N -C -f 65001 -i nube/00_SQLServer_RDS_base_y_usuario.sql
sqlcmd -S <endpoint>,1433 -U admin -P "<clave admin>" -N -C -f 65001 -d EurekaBank -i EurekaBank_SQLServer.sql -i seed.sql
```

`-N` cifra la conexión, `-C` acepta el certificado de RDS sin instalar la CA (válido para el proyecto académico) y `-f 65001` lee los archivos como UTF-8 para que las tildes queden bien.

> Los scripts de esquema **borran las tablas** si ya existen. En una base con datos reales use los scripts de `migraciones/` en lugar de volver a crear todo (001 a 004 solo existen para MySQL; 005 existe para los dos motores).

### Si la base ya estaba creada: migración 005 (cuentas multimoneda, 13/12/2026)

Esta actualización de mantenimiento agrega la moneda a cada cuenta: `CUENTAS.MONEDA_CUENTA` (USD, EUR, JPY o RUB; USD por omisión). Las cuentas que ya existen quedan en USD y siguen funcionando igual. Además carga cuatro cuentas de prueba (una en cada moneda) y una transferencia de ejemplo de USD a EUR.

- **Si todavía no creó las bases**, no haga nada especial: los scripts de esquema y `seed.sql` del paso anterior ya incluyen este cambio.
- **Si ya las creó con la versión del 12/12/2026**, no vuelva a ejecutar los scripts de esquema (borrarían los datos). Ejecute solo la migración 005 de su motor, con el usuario `admin`. Se puede ejecutar más de una vez sin duplicar nada:

```bash
# MySQL (Java)
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 EurekaBank < migraciones/005_cuentas_multimoneda.sql
# SQL Server (.NET)
sqlcmd -S <endpoint>,1433 -U admin -P "<clave admin>" -N -C -f 65001 -d EurekaBank -i migraciones/005_cuentas_multimoneda_SQLServer.sql
```

Al final, la migración muestra las cuatro cuentas nuevas: 00200001 EUR 267.25, 00200002 JPY 30000.00, 00200003 RUB 15000.00 y 00200004 USD 480.00.

## 3. Verificar

Ejecute en las dos bases:

```sql
select 'USUARIO_TIPOS' tabla, count(*) filas from USUARIO_TIPOS union all
select 'MOVIMIENTO_TIPOS', count(*) from MOVIMIENTO_TIPOS union all
select 'USUARIOS', count(*) from USUARIOS union all
select 'PERFILES', count(*) from PERFILES union all
select 'CUENTAS', count(*) from CUENTAS union all
select 'MOVIMIENTOS', count(*) from MOVIMIENTOS union all
select 'ESTABLECIMIENTOS', count(*) from ESTABLECIMIENTOS union all
select 'CODIGOS_QR', count(*) from CODIGOS_QR union all
select 'AGENCIAS', count(*) from AGENCIAS union all
select 'PAGOS', count(*) from PAGOS union all
select 'CONVERSIONES', count(*) from CONVERSIONES;
```

Resultado esperado: USUARIO_TIPOS 2, MOVIMIENTO_TIPOS 5, USUARIOS 15, PERFILES 15, CUENTAS 12, MOVIMIENTOS 13, ESTABLECIMIENTOS 2, CODIGOS_QR 4, AGENCIAS 7, PAGOS 0, CONVERSIONES 1.

Además, `select SALDO_CUENTA from CUENTAS where ID_CUENTA = '00100001'` debe devolver `500.00`, y `select ID_CUENTA, MONEDA_CUENTA, SALDO_CUENTA from CUENTAS where ID_CUENTA like '002%'` debe devolver las cuatro cuentas multimoneda con los saldos de arriba.

Por último, pruebe que el usuario de la aplicación entra: conéctese con `eurekabank_app` y su clave y ejecute `select count(*) from CUENTAS`. Si intenta crear una tabla, debe fallar por falta de permisos.

## 4. Datos que hay que pasar al equipo

| Dato | MySQL (Java) | SQL Server (.NET) |
|---|---|---|
| Endpoint | `<endpoint mysql>` | `<endpoint sqlserver>` |
| Puerto | 3306 | 1433 |
| Base | `EurekaBank` | `EurekaBank` |
| Usuario | `eurekabank_app` | `eurekabank_app` |
| Clave | por canal privado | por canal privado |

Cadenas de conexión de referencia (la clave va en una variable de entorno, no en el código):

- Java: `jdbc:mysql://<endpoint>:3306/EurekaBank?sslMode=REQUIRED&fallbackToSystemKeyStore=false&serverTimezone=America/Guayaquil`, con el driver MySQL Connector/J (`com.mysql:mysql-connector-j`) en `domain1/lib` de Payara. El driver de MariaDB que se usa en local no es el indicado para MySQL 8.4 en RDS. `fallbackToSystemKeyStore=false` es obligatorio en Payara: sin él, Connector/J presenta el `keystore.p12` del dominio como certificado de cliente y MySQL rechaza la conexión («Bad handshake»; el servicio responde «Servicio no disponible»).
- .NET: `Server=<endpoint>,1433;Database=EurekaBank;User Id=eurekabank_app;Password=<clave>;Encrypt=True;TrustServerCertificate=True;`

## 5. Cambios en los servidores para esta base (hechos en la Fase 1)

- **Conexión por variables de entorno.** `DBConfig` lee `EUREKABANK_DB_URL`, `EUREKABANK_DB_USER` y `EUREKABANK_DB_PASSWORD`; sin ellas usa la base local de Docker. En Java también acepta propiedades del sistema con el mismo nombre (`-DEUREKABANK_DB_URL=...` como JVM option de Payara) y elige el driver por el prefijo de la URL (`jdbc:mysql:` o `jdbc:mariadb:`). En .NET el usuario y la clave de las variables reemplazan a los de la URL.
- **Importes DECIMAL.** En .NET, `GetDouble` fallaba con DECIMAL: se lee con `Convert.ToDouble` y se escribe como `SqlDbType.Decimal(15,2)`. En Java se escribe con `setBigDecimal` redondeado a 2 decimales.
- **Fecha del movimiento.** RDS trabaja en UTC, así que `NOW()`/`GETDATE()` guardarían la hora con 5 h de adelanto. La fecha la pone ahora la aplicación (hora de Ecuador del servidor de aplicaciones), y lo mismo la comparación de vencimiento de establecimientos.

- **Cuentas multimoneda (mantenimiento, Fase 6).** Los servidores deben leer `MONEDA_CUENTA` y aplicar las reglas del ERS: importes en la moneda de cada cuenta, transferencia entre monedas distintas con conversión y una fila en `CONVERSIONES`, yen sin decimales y pagos con QR solo entre cuentas en USD. Mientras el código no se actualice, la columna no lo rompe: tiene USD por omisión.

## 6. Costos

- Use solo las clases de la tabla del paso 1 y deje la instancia en Single-AZ con 20 GB.
- En *Billing > Budgets*, cree un presupuesto con alerta (por ejemplo, 5 USD).
- Cuando no se use, detenga la instancia (*Actions > Stop temporarily*). AWS la vuelve a encender sola a los 7 días, así que revísela.
- Al terminar el semestre, elimínela. Si quiere conservar los datos, haga antes un snapshot.

## Archivos

- `nube/00_MySQL_RDS_base_y_usuario.sql`, `nube/00_SQLServer_RDS_base_y_usuario.sql`: crean la base y el usuario de la aplicación.
- `EurekaBank_MySQL.sql`, `EurekaBank_SQLServer.sql`: crean las 11 tablas (con `CUENTAS.MONEDA_CUENTA`).
- `seed.sql`: datos de prueba, el mismo para los dos motores. Los usuarios y claves están en su encabezado.
- `migraciones/`: actualizan una base existente sin borrar datos (001 a 004 solo MySQL; 005 en los dos motores).
  - `001`: pagos con QR.
  - `002`: agencias.
  - `003`: conversiones.
  - `004`: importes DECIMAL.
  - `005_cuentas_multimoneda.sql` (MySQL) y `005_cuentas_multimoneda_SQLServer.sql`: moneda de la cuenta y cuentas de prueba en EUR, JPY y RUB.
