-- revisado y aprovado por Marcos Escobar
-- Paso 0 en Amazon RDS for SQL Server: crea la base EurekaBank y el usuario de la aplicación.
-- Ejecútelo UNA vez, conectado a la base master con el usuario maestro de la instancia
-- (el que se definió al crearla, por ejemplo admin). Luego ejecute EurekaBank_SQLServer.sql y
-- seed.sql dentro de la base EurekaBank (ver README_BD_NUBE.md).
--
-- Antes de ejecutarlo, cambie CAMBIAR_esta_Clave_1 por una clave segura (mayúsculas, minúsculas,
-- números y símbolos, al menos 8 caracteres) y compártala con el equipo por un canal privado.
-- No la suba al repositorio.

if db_id('EurekaBank') is null
   create database EurekaBank
go

if not exists (select 1 from sys.server_principals where name = 'eurekabank_app')
   create login eurekabank_app with password = 'CAMBIAR_esta_Clave_1', check_policy = on, default_database = EurekaBank
go

use EurekaBank
go

-- Usuario de la aplicación: solo lee y escribe datos, no puede crear ni borrar tablas.
if not exists (select 1 from sys.database_principals where name = 'eurekabank_app')
   create user eurekabank_app for login eurekabank_app
go

alter role db_datareader add member eurekabank_app
go
alter role db_datawriter add member eurekabank_app
go
