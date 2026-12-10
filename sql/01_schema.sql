-- Set up the equipment lending tables.

CREATE TABLE student (
    student_id SERIAL PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE staff_member (
    staff_id INTEGER PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE equipment_category (
    category_id INTEGER PRIMARY KEY,
    category_name VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE storage_location (
    location_id INTEGER PRIMARY KEY,
    building VARCHAR(80) NOT NULL,
    room VARCHAR(20) NOT NULL,
    UNIQUE (building, room)
);

CREATE TABLE department (
    department_id INTEGER PRIMARY KEY,
    department_name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE equipment_item (
    equipment_id SERIAL PRIMARY KEY,
    asset_tag VARCHAR(30) NOT NULL UNIQUE,
    description VARCHAR(160) NOT NULL,
    service_status VARCHAR(15) NOT NULL DEFAULT 'in_service',
    category_id INTEGER NOT NULL REFERENCES equipment_category(category_id),
    location_id INTEGER NOT NULL REFERENCES storage_location(location_id),
    department_id INTEGER NOT NULL REFERENCES department(department_id),
    CONSTRAINT item_service_status CHECK (service_status IN ('in_service', 'retired'))
);

CREATE TABLE loan (
    loan_id SERIAL PRIMARY KEY,
    student_id INTEGER NOT NULL REFERENCES student(student_id),
    staff_id INTEGER NOT NULL REFERENCES staff_member(staff_id),
    checkout_date DATE NOT NULL,
    due_date DATE NOT NULL,
    CONSTRAINT loan_due_after_checkout CHECK (due_date > checkout_date)
);

CREATE TABLE loan_item (
    loan_id INTEGER NOT NULL REFERENCES loan(loan_id),
    equipment_id INTEGER NOT NULL REFERENCES equipment_item(equipment_id),
    return_date DATE,
    return_condition VARCHAR(12),
    PRIMARY KEY (loan_id, equipment_id),
    CONSTRAINT loan_item_return_pair CHECK (
        (return_date IS NULL AND return_condition IS NULL)
        OR
        (return_date IS NOT NULL AND return_condition IS NOT NULL
         AND return_condition IN ('good', 'damaged'))
    )
);

CREATE TABLE maintenance_ticket (
    ticket_id SERIAL PRIMARY KEY,
    equipment_id INTEGER NOT NULL REFERENCES equipment_item(equipment_id),
    staff_id INTEGER NOT NULL REFERENCES staff_member(staff_id),
    issue_description VARCHAR(200) NOT NULL,
    opened_date DATE NOT NULL,
    closed_date DATE,
    repair_cost NUMERIC(9, 2),
    CONSTRAINT ticket_close_date CHECK (closed_date >= opened_date),
    CONSTRAINT ticket_cost CHECK (repair_cost >= 0),
    CONSTRAINT ticket_close_cost_pair CHECK (
        (closed_date IS NULL AND repair_cost IS NULL)
        OR (closed_date IS NOT NULL AND repair_cost IS NOT NULL)
    )
);

-- Indexes for equipment searches and loan reports.
CREATE INDEX equipment_category_department_idx
    ON equipment_item (category_id, department_id);
CREATE INDEX loan_item_equipment_idx ON loan_item (equipment_id);
CREATE INDEX loan_due_date_idx ON loan (due_date);
