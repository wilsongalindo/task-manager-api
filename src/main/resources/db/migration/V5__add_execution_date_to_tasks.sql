ALTER TABLE tasks
    ADD COLUMN execution_date TIMESTAMP WITH TIME ZONE;

CREATE INDEX IF NOT EXISTS idx_tasks_status_execution_date ON tasks (status, execution_date);
