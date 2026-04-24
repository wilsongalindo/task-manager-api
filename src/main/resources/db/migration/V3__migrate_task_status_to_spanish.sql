-- Map legacy English status values to Spanish lifecycle states.
UPDATE tasks SET status = 'PROGRAMADO' WHERE status = 'TODO';
UPDATE tasks SET status = 'EN_EJECUCION' WHERE status = 'IN_PROGRESS';
UPDATE tasks SET status = 'FINALIZADA' WHERE status = 'DONE';
