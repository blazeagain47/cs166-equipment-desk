
-- Run after the schema and sample files in a separate database.
-- Add later loans and equipment from a different department for the comparison.

INSERT INTO equipment_item (asset_tag, description, category_id, location_id, department_id)
SELECT 'TEST-' || n, 'Practice equipment ' || n, 2, 3, 2
FROM generate_series(1, 70000) AS n;

INSERT INTO loan (student_id, staff_id, checkout_date, due_date)
SELECT 4, 1, DATE '2027-01-01' + (n % 60), DATE '2027-01-08' + (n % 60)
FROM generate_series(1, 45000) AS n;

INSERT INTO loan_item (loan_id, equipment_id)
SELECT n + 6, n + 9 FROM generate_series(1, 45000) AS n;

DROP INDEX equipment_category_department_idx;
DROP INDEX loan_due_date_idx;
ANALYZE;

\echo Equipment ready to lend, before
EXPLAIN (ANALYZE, BUFFERS)
SELECT e.asset_tag, e.description, c.category_name, d.department_name, sl.building, sl.room
FROM equipment_item e
JOIN equipment_category c ON c.category_id = e.category_id
JOIN department d ON d.department_id = e.department_id
JOIN storage_location sl ON sl.location_id = e.location_id
WHERE c.category_name = 'Camera' AND d.department_name = 'Media Services'
  AND e.service_status = 'in_service'
  AND NOT EXISTS (
      SELECT 1 FROM loan_item li WHERE li.equipment_id = e.equipment_id
        AND li.return_date IS NULL
  )
  AND NOT EXISTS (
      SELECT 1 FROM maintenance_ticket mt WHERE mt.equipment_id = e.equipment_id
        AND mt.closed_date IS NULL
  )
ORDER BY e.asset_tag;

\echo Overdue equipment, before
EXPLAIN (ANALYZE, BUFFERS)
SELECT e.asset_tag, s.full_name, s.email, l.due_date,
       DATE '2026-11-15' - l.due_date AS days_overdue
FROM loan l
JOIN student s ON s.student_id = l.student_id
JOIN loan_item li ON li.loan_id = l.loan_id
JOIN equipment_item e ON e.equipment_id = li.equipment_id
WHERE l.due_date < DATE '2026-11-15'
  AND (li.return_date IS NULL OR li.return_date > DATE '2026-11-15')
ORDER BY l.due_date, e.asset_tag;

CREATE INDEX equipment_category_department_idx ON equipment_item (category_id, department_id);
CREATE INDEX loan_due_date_idx ON loan (due_date);

\echo Equipment ready to lend, after
EXPLAIN (ANALYZE, BUFFERS)
SELECT e.asset_tag, e.description, c.category_name, d.department_name, sl.building, sl.room
FROM equipment_item e
JOIN equipment_category c ON c.category_id = e.category_id
JOIN department d ON d.department_id = e.department_id
JOIN storage_location sl ON sl.location_id = e.location_id
WHERE c.category_name = 'Camera' AND d.department_name = 'Media Services'
  AND e.service_status = 'in_service'
  AND NOT EXISTS (
      SELECT 1 FROM loan_item li WHERE li.equipment_id = e.equipment_id
        AND li.return_date IS NULL
  )
  AND NOT EXISTS (
      SELECT 1 FROM maintenance_ticket mt WHERE mt.equipment_id = e.equipment_id
        AND mt.closed_date IS NULL
  )
ORDER BY e.asset_tag;

\echo Overdue equipment, after
EXPLAIN (ANALYZE, BUFFERS)
SELECT e.asset_tag, s.full_name, s.email, l.due_date,
       DATE '2026-11-15' - l.due_date AS days_overdue
FROM loan l
JOIN student s ON s.student_id = l.student_id
JOIN loan_item li ON li.loan_id = l.loan_id
JOIN equipment_item e ON e.equipment_id = li.equipment_id
WHERE l.due_date < DATE '2026-11-15'
  AND (li.return_date IS NULL OR li.return_date > DATE '2026-11-15')
ORDER BY l.due_date, e.asset_tag;
