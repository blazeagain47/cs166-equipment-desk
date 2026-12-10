-- Sample records for the equipment desk.

INSERT INTO student (student_id, full_name, email) VALUES
    (1, 'Maya Patel', 'maya@example.test'),
    (2, 'Jordan Lee', 'jordan@example.test'),
    (3, 'Elena Cruz', 'elena@example.test'),
    (4, 'Noah Kim', 'noah@example.test'),
    (5, 'Riley Brooks', 'riley@example.test');

INSERT INTO staff_member (staff_id, full_name, email) VALUES
    (1, 'Avery Reed', 'avery@example.test'),
    (2, 'Sam Chen', 'sam@example.test'),
    (3, 'Jamie Bell', 'jamie@example.test');

INSERT INTO equipment_category (category_id, category_name) VALUES
    (1, 'Camera'), (2, 'Laptop'), (3, 'Calculator'), (4, 'Tripod');

INSERT INTO storage_location (location_id, building, room) VALUES
    (1, 'Media Center', '101'), (2, 'Science Hall', '204'),
    (3, 'Learning Center', 'B12');

INSERT INTO department (department_id, department_name) VALUES
    (1, 'Media Services'), (2, 'Academic Support'), (3, 'Engineering');

INSERT INTO equipment_item
    (equipment_id, asset_tag, description, service_status, category_id, location_id, department_id)
VALUES
    (1, 'CAM-01', 'Digital camera with a kit lens', 'in_service', 1, 1, 1),
    (2, 'CAM-02', 'Compact digital camera', 'in_service', 1, 1, 1),
    (3, 'LAP-01', '14-inch laptop', 'in_service', 2, 3, 2),
    (4, 'CAL-01', 'Graphing calculator', 'in_service', 3, 2, 2),
    (5, 'CAM-03', 'Spare digital camera', 'in_service', 1, 1, 1),
    (6, 'LAP-02', '15-inch laptop', 'in_service', 2, 2, 3),
    (7, 'CAL-02', 'Older graphing calculator', 'retired', 3, 2, 2),
    (8, 'TRI-01', 'Travel tripod', 'in_service', 4, 1, 1),
    (9, 'LAP-03', 'Lightweight laptop', 'in_service', 2, 2, 3);

INSERT INTO loan (loan_id, student_id, staff_id, checkout_date, due_date) VALUES
    (1, 1, 1, '2026-11-01', '2026-11-05'),
    (2, 2, 1, '2026-11-04', '2026-11-08'),
    (3, 3, 2, '2026-11-06', '2026-11-12'),
    (4, 4, 2, '2026-11-13', '2026-11-18'),
    (5, 1, 1, '2026-11-09', '2026-11-12'),
    (6, 3, 2, '2026-11-10', '2026-11-15');

INSERT INTO loan_item (loan_id, equipment_id, return_date, return_condition) VALUES
    (1, 1, '2026-11-03', 'good'),
    (1, 8, '2026-11-05', 'good'),
    (2, 3, '2026-11-09', 'good'),
    (3, 1, NULL, NULL),
    (3, 4, '2026-11-10', 'good'),
    (4, 6, NULL, NULL),
    (5, 2, '2026-11-11', 'damaged'),
    (6, 8, NULL, NULL);

INSERT INTO maintenance_ticket
    (ticket_id, equipment_id, staff_id, issue_description, opened_date, closed_date, repair_cost)
VALUES
    (1, 2, 2, 'Battery door does not close', '2026-11-11', NULL, NULL),
    (2, 1, 1, 'Replaced a worn lens cap', '2026-10-22', '2026-10-23', 15.00),
    (3, 3, 2, 'Replaced the charging cable', '2026-11-09', '2026-11-10', 32.50),
    (4, 2, 1, 'Adjusted the mode dial', '2026-10-24', '2026-10-25', 20.00),
    (5, 9, 2, 'Returned the laptop after a diagnostic check', '2026-11-02', '2026-11-03', 0.00);

-- Start new numbers after the sample records.
SELECT setval('student_student_id_seq', MAX(student_id)) FROM student;
SELECT setval('equipment_item_equipment_id_seq', MAX(equipment_id)) FROM equipment_item;
SELECT setval('loan_loan_id_seq', MAX(loan_id)) FROM loan;
SELECT setval('maintenance_ticket_ticket_id_seq', MAX(ticket_id)) FROM maintenance_ticket;
