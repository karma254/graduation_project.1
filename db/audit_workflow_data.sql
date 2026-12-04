-- Read-only checks before enabling workflow constraints on an existing database.
-- Run against a backup or a verified copy first; this script changes no rows.

SELECT 'unassigned_maintenance_task' AS issue, COUNT(*) AS records
FROM task t
LEFT JOIN tb_user u ON u.id = t.user_id
WHERE t.task_type IN ('1', '3')
  AND (u.id IS NULL OR u.role <> 3 OR COALESCE(u.status, 1) <> 1)
UNION ALL
SELECT 'execution_without_task', COUNT(*)
FROM maintenance_execution e
WHERE e.task_id IS NULL
UNION ALL
SELECT 'execution_task_missing', COUNT(*)
FROM maintenance_execution e
LEFT JOIN task t ON t.id = e.task_id
WHERE e.task_id IS NOT NULL AND t.id IS NULL
UNION ALL
SELECT 'duplicate_execution_task', COUNT(*)
FROM (
  SELECT task_id FROM maintenance_execution
  WHERE task_id IS NOT NULL GROUP BY task_id HAVING COUNT(*) > 1
) duplicate_tasks
UNION ALL
SELECT 'execution_device_mismatch', COUNT(*)
FROM maintenance_execution e
JOIN task t ON t.id = e.task_id
WHERE NOT (e.device_id <=> t.device_id)
UNION ALL
SELECT 'closed_execution_open_task', COUNT(*)
FROM maintenance_execution e
JOIN task t ON t.id = e.task_id
WHERE e.status = 4 AND t.status <> 2
UNION ALL
SELECT 'active_execution_nonactive_task', COUNT(*)
FROM maintenance_execution e
JOIN task t ON t.id = e.task_id
WHERE e.status IN (1, 2, 5) AND t.status <> 1;

-- Rows for manual triage. Do not automatically rewrite historical records.
SELECT e.task_id, COUNT(*) AS executions, GROUP_CONCAT(e.id ORDER BY e.id) AS execution_ids
FROM maintenance_execution e
WHERE e.task_id IS NOT NULL
GROUP BY e.task_id
HAVING COUNT(*) > 1;
