
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Set;
import java.util.TreeSet;
import javax.swing.table.DefaultTableModel;

class DeskDatabase {
    private Connection connect() throws SQLException {
        String url = System.getenv("DESK_DB_URL");
        String user = System.getenv("DESK_DB_USER");
        String password = System.getenv("DESK_DB_PASSWORD");
        if (url == null || user == null || password == null) {
            throw new SQLException("Set DESK_DB_URL, DESK_DB_USER, and DESK_DB_PASSWORD first.");
        }
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(url, user, password);
    }

    DefaultTableModel query(String sql, Object... values) throws SQLException {
        try (Connection conn = connect();
             PreparedStatement stmt = prepare(conn, sql, values);
             ResultSet rows = stmt.executeQuery()) {
            ResultSetMetaData columns = rows.getMetaData();
            int count = columns.getColumnCount();
            DefaultTableModel model = new DefaultTableModel() {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (int i = 1; i <= count; i++) {
                model.addColumn(columns.getColumnLabel(i));
            }
            while (rows.next()) {
                Object[] row = new Object[count];
                for (int i = 0; i < count; i++) {
                    row[i] = rows.getObject(i + 1);
                }
                model.addRow(row);
            }
            return model;
        }
    }

    int change(String sql, Object... values) throws SQLException {
        try (Connection conn = connect()) {
            return change(conn, sql, values);
        }
    }

    private PreparedStatement prepare(Connection conn, String sql, Object... values)
            throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(sql);
        try {
            bind(stmt, values);
            return stmt;
        } catch (SQLException ex) {
            stmt.close();
            throw ex;
        }
    }

    private void bind(PreparedStatement stmt, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            stmt.setObject(i + 1, values[i]);
        }
    }

    private int change(Connection conn, String sql, Object... values) throws SQLException {
        try (PreparedStatement stmt = prepare(conn, sql, values)) {
            return stmt.executeUpdate();
        }
    }

    private boolean found(Connection conn, String sql, Object... values) throws SQLException {
        try (PreparedStatement stmt = prepare(conn, sql, values);
             ResultSet rows = stmt.executeQuery()) {
            return rows.next();
        }
    }

    private interface Transaction {
        void run(Connection conn) throws SQLException;
    }

    private void transact(Transaction action) throws SQLException {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                action.run(conn);
                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        }
    }

    private String lockItem(Connection conn, int id) throws SQLException {
        try (PreparedStatement stmt = prepare(conn,
                "SELECT service_status FROM equipment_item WHERE equipment_id = ? FOR UPDATE", id);
             ResultSet rows = stmt.executeQuery()) {
            if (!rows.next()) {
                throw new SQLException("Equipment " + id + " does not exist.");
            }
            return rows.getString("service_status");
        }
    }

    private boolean onLoan(Connection conn, int id) throws SQLException {
        return found(conn, """
            SELECT 1 FROM loan_item WHERE equipment_id = ? AND return_date IS NULL
            """, id);
    }

    void updateItem(int id, String tag, String description, String status,
                    int category, int location, int department) throws SQLException {
        transact(conn -> {
            lockItem(conn, id);
            if (status.equals("retired") && onLoan(conn, id)) {
                throw new SQLException("Return this item before retiring it.");
            }
            change(conn, """
                UPDATE equipment_item
                SET asset_tag = ?, description = ?, service_status = ?,
                    category_id = ?, location_id = ?, department_id = ?
                WHERE equipment_id = ?
                """, tag, description, status, category, location, department, id);
        });
    }

    void checkout(int student, int staff, LocalDate checkout, LocalDate due, Set<Integer> items)
            throws SQLException {
        if (items.isEmpty() || !due.isAfter(checkout)) {
            throw new SQLException("Choose at least one item and a due date after checkout.");
        }
        transact(conn -> {
            // Lock in ID order so two checkouts take locks in the same order.
            for (int id : new TreeSet<>(items)) {
                if (lockItem(conn, id).equals("retired")) {
                    throw new SQLException("Equipment " + id + " is retired.");
                }
                if (onLoan(conn, id)) {
                    throw new SQLException("Equipment " + id + " is already checked out.");
                }
                if (found(conn, """
                    SELECT 1 FROM maintenance_ticket WHERE equipment_id = ? AND closed_date IS NULL
                    """, id)) {
                    throw new SQLException("Equipment " + id + " has an open repair ticket.");
                }
            }
            int loanId;
            try (PreparedStatement stmt = conn.prepareStatement("""
                    INSERT INTO loan (student_id, staff_id, checkout_date, due_date)
                    VALUES (?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS)) {
                bind(stmt, student, staff, checkout, due);
                stmt.executeUpdate();
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Could not get the new loan number.");
                    }
                    loanId = keys.getInt("loan_id");
                }
            }
            for (int id : items) {
                change(conn, "INSERT INTO loan_item (loan_id, equipment_id) VALUES (?, ?)",
                        loanId, id);
            }
        });
    }

    void returnItem(int loanId, int itemId, LocalDate date, String condition) throws SQLException {
        transact(conn -> {
            lockItem(conn, itemId);
            try (PreparedStatement stmt = prepare(conn, """
                    SELECT l.checkout_date, li.return_date
                    FROM loan_item li JOIN loan l ON l.loan_id = li.loan_id
                    WHERE li.loan_id = ? AND li.equipment_id = ?
                    """, loanId, itemId);
                 ResultSet rows = stmt.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("This item is not on the selected loan.");
                }
                if (rows.getDate("return_date") != null) {
                    throw new SQLException("This item was already returned.");
                }
                if (date.isBefore(rows.getDate("checkout_date").toLocalDate())) {
                    throw new SQLException("Return date cannot come before checkout.");
                }
            }
            change(conn, """
                UPDATE loan_item SET return_date = ?, return_condition = ?
                WHERE loan_id = ? AND equipment_id = ?
                """, date, condition, loanId, itemId);
        });
    }

    void openTicket(int item, int staff, String description, LocalDate opened) throws SQLException {
        transact(conn -> {
            lockItem(conn, item);
            if (onLoan(conn, item)) {
                throw new SQLException("Return this item before opening a repair ticket.");
            }
            change(conn, """
                INSERT INTO maintenance_ticket (equipment_id, staff_id, issue_description, opened_date)
                VALUES (?, ?, ?, ?)
                """, item, staff, description, opened);
        });
    }

    void closeTicket(int ticket, LocalDate closed, BigDecimal cost) throws SQLException {
        int changed = change("""
            UPDATE maintenance_ticket SET closed_date = ?, repair_cost = ?
            WHERE ticket_id = ? AND closed_date IS NULL
            """, closed, cost, ticket);
        if (changed == 0) {
            throw new SQLException("This ticket is missing or already closed.");
        }
    }
}
