--liquibase formatted sql

--changeset loan-management:mysql-storage-engine dbms:mysql runAlways:true
-- Set the engine on each migration connection before creating application tables.
SET SESSION default_storage_engine = 'InnoDB';
