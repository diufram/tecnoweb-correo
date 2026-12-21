-- peso_nivel debe ser único solo entre las prioridades activas: una prioridad desactivada libera su peso.
-- La única restricción UNIQUE de prioridad es la de peso_nivel; se busca por tipo y no por nombre para no depender de él.
DO $$
DECLARE
    restriccion record;
BEGIN
    FOR restriccion IN
        SELECT conname FROM pg_constraint WHERE conrelid = 'prioridad'::regclass AND contype = 'u'
    LOOP
        EXECUTE format('ALTER TABLE prioridad DROP CONSTRAINT %I', restriccion.conname);
    END LOOP;
END $$;

CREATE UNIQUE INDEX uq_prioridad_peso_nivel_activa ON prioridad (peso_nivel) WHERE activo;
ALTER TABLE prioridad ADD CONSTRAINT ck_prioridad_peso_nivel CHECK (peso_nivel > 0);
