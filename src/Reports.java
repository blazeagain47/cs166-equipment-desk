
class Reports {
    static final String[] NAMES = {
        "Equipment ready to lend",
        "Overdue equipment",
        "Most borrowed equipment",
        "Repair cost by department",
        "Equipment never borrowed",
        "Students with all returns on time"
    };

    static final String[] SQL = {
        """
        SELECT e.asset_tag AS "Tag", e.description AS "Description", c.category_name AS "Category",
               d.department_name AS "Department", sl.building AS "Building", sl.room AS "Room"
        FROM equipment_item e
        JOIN equipment_category c ON c.category_id = e.category_id
        JOIN department d ON d.department_id = e.department_id
        JOIN storage_location sl ON sl.location_id = e.location_id
        WHERE c.category_name = ? AND d.department_name = ?
          AND e.service_status = 'in_service'
          AND NOT EXISTS (
              SELECT 1 FROM loan_item li WHERE li.equipment_id = e.equipment_id
                AND li.return_date IS NULL
          )
          AND NOT EXISTS (
              SELECT 1 FROM maintenance_ticket mt WHERE mt.equipment_id = e.equipment_id
                AND mt.closed_date IS NULL
          )
        ORDER BY e.asset_tag
        """,
        """
        SELECT e.asset_tag AS "Tag", s.full_name AS "Student", s.email AS "Email",
               l.due_date AS "Due", CAST(? AS date) - l.due_date AS "Days overdue"
        FROM loan l
        JOIN student s ON s.student_id = l.student_id
        JOIN loan_item li ON li.loan_id = l.loan_id
        JOIN equipment_item e ON e.equipment_id = li.equipment_id
        WHERE l.due_date < ? AND (li.return_date IS NULL OR li.return_date > ?)
        ORDER BY l.due_date, e.asset_tag
        """,
        """
        SELECT e.asset_tag AS "Tag", COUNT(*) AS "Checkouts"
        FROM equipment_item e
        JOIN loan_item li ON li.equipment_id = e.equipment_id
        GROUP BY e.asset_tag
        ORDER BY COUNT(*) DESC, e.asset_tag
        """,
        """
        SELECT d.department_name AS "Department", COALESCE(SUM(mt.repair_cost), 0) AS "Cost"
        FROM department d
        LEFT JOIN equipment_item e ON e.department_id = d.department_id
        LEFT JOIN maintenance_ticket mt ON mt.equipment_id = e.equipment_id
             AND mt.closed_date IS NOT NULL
        GROUP BY d.department_name
        ORDER BY d.department_name
        """,
        """
        SELECT e.asset_tag AS "Tag", e.description AS "Description"
        FROM equipment_item e
        WHERE NOT EXISTS (SELECT 1 FROM loan_item li WHERE li.equipment_id = e.equipment_id)
        ORDER BY e.asset_tag
        """,
        """
        SELECT s.student_id AS "ID", s.full_name AS "Student"
        FROM student s
        WHERE EXISTS (
            SELECT 1 FROM loan l JOIN loan_item li ON li.loan_id = l.loan_id
            WHERE l.student_id = s.student_id AND l.checkout_date <= ?
        )
        AND NOT EXISTS (
            SELECT 1 FROM loan l JOIN loan_item li ON li.loan_id = l.loan_id
            WHERE l.student_id = s.student_id AND l.checkout_date <= ?
              AND (li.return_date IS NULL OR li.return_date > l.due_date OR li.return_date > ?)
        )
        ORDER BY s.student_id
        """
    };
}
