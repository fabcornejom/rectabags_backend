-- Dato opcional: los usuarios existentes conservan NULL, sin inventar fechas.
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS fecha_nacimiento DATE;
