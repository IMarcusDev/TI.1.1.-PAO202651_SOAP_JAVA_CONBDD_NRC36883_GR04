-- revisado y aprovado por Marcos Escobar
-- Paso 0 en Amazon RDS for MySQL 8.4: crea la base EurekaBank y el usuario de la aplicación.
-- Ejecútelo UNA vez, conectado con el usuario maestro de la instancia (el que se definió al
-- crearla, por ejemplo admin). Luego ejecute EurekaBank_MySQL.sql y seed.sql (ver README_BD_NUBE.md).
--
-- Antes de ejecutarlo, cambie CAMBIAR_ESTA_CLAVE por una clave segura y compártala con el
-- equipo por un canal privado. No la suba al repositorio.

create database if not exists EurekaBank
   character set utf8mb4
   collate utf8mb4_0900_ai_ci;

-- Usuario de la aplicación: solo lee y escribe datos, no puede crear ni borrar tablas.
-- (SELECT ... FOR UPDATE, que usan las transacciones del servidor, necesita SELECT y UPDATE.)
create user if not exists 'eurekabank_app'@'%' identified by 'CAMBIAR_ESTA_CLAVE';

grant select, insert, update, delete on EurekaBank.* to 'eurekabank_app'@'%';

-- Exige conexión cifrada (TLS) a este usuario.
alter user 'eurekabank_app'@'%' require ssl;

flush privileges;
