\set ON_ERROR_STOP on

BEGIN;

UPDATE retos.retos
SET image_url = rtrim(:'supabase_url', '/') || '/storage/v1/object/public/productos/' ||
    CASE dificultad
        WHEN 'BASICO' THEN 'reto-basico.webp'
        WHEN 'INTERMEDIO' THEN 'reto-intermedio.webp'
        WHEN 'AVANZADO' THEN 'reto-avanzado.webp'
    END
WHERE autor_catalogo_id IS NULL
  AND image_url IS NULL
  AND dificultad IN ('BASICO', 'INTERMEDIO', 'AVANZADO');

COMMIT;
