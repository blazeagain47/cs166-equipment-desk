
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class EquipmentDesk extends JFrame {
    private final DeskDatabase db = new DeskDatabase();
    private final JLabel status = new JLabel(" ");
    private final JTable equipment = new JTable();
    private final JTable students = new JTable();
    private final JTable loans = new JTable();
    private final JTable tickets = new JTable();
    private final JTable results = new JTable();
    private final JTextField equipmentSearch = new JTextField(18);
    private final JTextField studentSearch = new JTextField(18);
    private final JCheckBox openOnly = new JCheckBox("Unreturned only");
    private final JTabbedPane tabs = new JTabbedPane();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EquipmentDesk().setVisible(true));
    }

    EquipmentDesk() {
        super("Campus Equipment Desk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 575);
        setLocationRelativeTo(null);
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        tabs.addTab("Equipment", equipmentTab());
        tabs.addTab("Students", studentTab());
        tabs.addTab("Loans", loanTab());
        tabs.addTab("Repairs", repairTab());
        tabs.addTab("Reports", reportTab());
        tabs.addChangeListener(e -> run(this::loadTab));
        SwingUtilities.invokeLater(() -> run(this::loadTab));
    }

    private void loadTab() throws SQLException {
        status.setText(" ");
        switch (tabs.getSelectedIndex()) {
            case 0: loadEquipment(); break;
            case 1: loadStudents(); break;
            case 2: loadLoans(); break;
            case 3: loadTickets(); break;
            default: break;
        }
    }

    private JPanel equipmentTab() {
        equipmentSearch.addActionListener(e -> run(this::loadEquipment));
        return tableTab(equipment, toolbar(
                new JLabel("Tag, description, or category"), equipmentSearch,
                button("Search", this::loadEquipment),
                button("Add", () -> equipmentForm(-1)),
                button("Edit", () -> equipmentForm(selected(equipment))),
                button("Delete", this::deleteEquipment)));
    }

    private void loadEquipment() throws SQLException {
        String pattern = "%" + equipmentSearch.getText().trim() + "%";
        showRows(equipment, db.query("""
            SELECT e.equipment_id AS "ID", e.asset_tag AS "Tag", e.description AS "Description",
                   c.category_name AS "Category", sl.building || ' ' || sl.room AS "Location",
                   d.department_name AS "Department", e.service_status AS "Status",
                   e.category_id, e.location_id, e.department_id
            FROM equipment_item e JOIN equipment_category c ON c.category_id = e.category_id
            JOIN storage_location sl ON sl.location_id = e.location_id
            JOIN department d ON d.department_id = e.department_id
            WHERE e.asset_tag ILIKE ? OR e.description ILIKE ? OR c.category_name ILIKE ?
            ORDER BY e.asset_tag
            """, pattern, pattern, pattern));
        // Keep the lookup IDs in the model for the edit form.
        for (int i = 9; i >= 7; i--) {
            equipment.removeColumn(equipment.getColumnModel().getColumn(i));
        }
        equipment.getColumnModel().getColumn(0).setPreferredWidth(45);
        equipment.getColumnModel().getColumn(2).setPreferredWidth(270);
    }

    private void equipmentForm(int row) throws SQLException {
        boolean add = row < 0;
        JTextField tag = new JTextField(add ? "" : value(equipment, row, 1), 22);
        JTextField description = new JTextField(add ? "" : value(equipment, row, 2), 22);
        JComboBox<Choice> category = choices(
                "SELECT category_id, category_name FROM equipment_category ORDER BY category_name");
        JComboBox<Choice> location = choices("""
                SELECT location_id, building || ' ' || room FROM storage_location ORDER BY building, room
                """);
        JComboBox<Choice> department = choices(
                "SELECT department_id, department_name FROM department ORDER BY department_name");
        JComboBox<String> service = new JComboBox<>(new String[]{"in_service", "retired"});
        if (!add) {
            choose(category, integer(equipment, row, 7));
            choose(location, integer(equipment, row, 8));
            choose(department, integer(equipment, row, 9));
            service.setSelectedItem(value(equipment, row, 6));
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        field(form, "Asset tag", tag);
        field(form, "Description", description);
        field(form, "Category", category);
        field(form, "Home location", location);
        field(form, "Department", department);
        if (!add) {
            field(form, "Service status", service);
        }

        if (edit(add ? "Add equipment" : "Edit equipment", form, () -> {
            String assetTag = required(tag, "Asset tag", 30);
            String details = required(description, "Description", 160);
            if (add) {
                db.change("""
                    INSERT INTO equipment_item (asset_tag, description, category_id, location_id, department_id)
                    VALUES (?, ?, ?, ?, ?)
                    """, assetTag, details, id(category), id(location), id(department));
            } else {
                db.updateItem(integer(equipment, row, 0), assetTag, details,
                        (String) service.getSelectedItem(), id(category), id(location), id(department));
            }
        })) {
            equipmentSearch.setText(tag.getText().trim());
            loadEquipment();
            status.setText(add ? "Equipment added." : "Equipment updated.");
        }
    }

    private void deleteEquipment() throws SQLException {
        int row = selected(equipment);
        if (confirm("Delete equipment " + value(equipment, row, 1) + "?")) {
            changed(db.change("DELETE FROM equipment_item WHERE equipment_id = ?",
                    integer(equipment, row, 0)));
            loadEquipment();
            status.setText("Equipment deleted.");
        }
    }

    private JPanel studentTab() {
        studentSearch.addActionListener(e -> run(this::loadStudents));
        return tableTab(students, toolbar(new JLabel("Name or email"), studentSearch,
                button("Search", this::loadStudents),
                button("Add", () -> studentForm(-1)),
                button("Edit", () -> studentForm(selected(students))),
                button("Delete", this::deleteStudent)));
    }

    private void loadStudents() throws SQLException {
        String pattern = "%" + studentSearch.getText().trim() + "%";
        showRows(students, db.query("""
            SELECT student_id AS "ID", full_name AS "Name", email AS "Email" FROM student
            WHERE full_name ILIKE ? OR email ILIKE ? ORDER BY full_name, student_id
            """, pattern, pattern));
    }

    private void studentForm(int row) throws SQLException {
        boolean add = row < 0;
        JTextField name = new JTextField(add ? "" : value(students, row, 1), 22);
        JTextField email = new JTextField(add ? "" : value(students, row, 2), 22);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        field(form, "Full name", name);
        field(form, "Email", email);
        if (edit(add ? "Add student" : "Edit student", form, () -> {
            String fullName = required(name, "Name", 100);
            String address = required(email, "Email", 120);
            if (!address.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                throw new IllegalArgumentException("Enter an email address like student@example.test.");
            }
            if (add) {
                db.change("INSERT INTO student (full_name, email) VALUES (?, ?)", fullName, address);
            } else {
                changed(db.change("UPDATE student SET full_name = ?, email = ? WHERE student_id = ?",
                        fullName, address, integer(students, row, 0)));
            }
        })) {
            studentSearch.setText(name.getText().trim());
            loadStudents();
            status.setText(add ? "Student added." : "Student updated.");
        }
    }

    private void deleteStudent() throws SQLException {
        int row = selected(students);
        if (confirm("Delete student " + value(students, row, 1) + "?")) {
            changed(db.change("DELETE FROM student WHERE student_id = ?", integer(students, row, 0)));
            loadStudents();
            status.setText("Student deleted.");
        }
    }

    private JPanel loanTab() {
        openOnly.addActionListener(e -> run(this::loadLoans));
        return tableTab(loans, toolbar(openOnly, button("Refresh", this::loadLoans),
                button("Checkout", this::checkoutForm), button("Return selected item", this::returnForm)));
    }

    private void loadLoans() throws SQLException {
        showRows(loans, db.query("""
            SELECT l.loan_id AS "Loan ID", e.equipment_id AS "Item ID", e.asset_tag AS "Tag",
                   s.full_name AS "Student", l.checkout_date AS "Checked out", l.due_date AS "Due",
                   li.return_date AS "Returned", li.return_condition AS "Condition"
            FROM loan l JOIN student s ON s.student_id = l.student_id
            JOIN loan_item li ON li.loan_id = l.loan_id
            JOIN equipment_item e ON e.equipment_id = li.equipment_id
            WHERE ? = false OR li.return_date IS NULL
            ORDER BY l.loan_id DESC, e.asset_tag
            """, openOnly.isSelected()));
    }

    private void checkoutForm() throws SQLException {
        JComboBox<Choice> student = choices("SELECT student_id, full_name FROM student ORDER BY full_name");
        JComboBox<Choice> staff = staffChoices();
        JTextField items = new JTextField(22);
        JTextField checkout = today();
        JTextField due = new JTextField(LocalDate.now().plusDays(7).toString(), 22);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        field(form, "Student", student);
        field(form, "Staff", staff);
        field(form, "Equipment IDs (use commas)", items);
        field(form, "Checkout date", checkout);
        field(form, "Due date", due);
        if (edit("Check out equipment", form, () -> db.checkout(id(student), id(staff),
                date(checkout), date(due), itemIds(items)))) {
            loadLoans();
            status.setText("Checkout saved.");
        }
    }

    private void returnForm() throws SQLException {
        int row = selected(loans);
        int loan = integer(loans, row, 0);
        int item = integer(loans, row, 1);
        JTextField returned = today();
        JComboBox<String> condition = new JComboBox<>(new String[]{"good", "damaged"});
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        field(form, "Return date", returned);
        field(form, "Condition", condition);
        if (edit("Return " + value(loans, row, 2), form, () ->
                db.returnItem(loan, item, date(returned), (String) condition.getSelectedItem()))) {
            loadLoans();
            status.setText("Return saved.");
        }
    }

    private JPanel repairTab() {
        return tableTab(tickets, toolbar(button("Refresh", this::loadTickets),
                button("Open ticket", this::openTicketForm), button("Close selected ticket", this::closeTicketForm)));
    }

    private void loadTickets() throws SQLException {
        showRows(tickets, db.query("""
            SELECT mt.ticket_id AS "Ticket ID", e.asset_tag AS "Tag", s.full_name AS "Staff",
                   mt.issue_description AS "Issue", mt.opened_date AS "Opened",
                   mt.closed_date AS "Closed", mt.repair_cost AS "Cost"
            FROM maintenance_ticket mt JOIN equipment_item e ON e.equipment_id = mt.equipment_id
            JOIN staff_member s ON s.staff_id = mt.staff_id
            ORDER BY mt.ticket_id DESC
            """));
    }

    private void openTicketForm() throws SQLException {
        JTextField item = new JTextField(22);
        JTextField issue = new JTextField(22);
        JTextField opened = today();
        JComboBox<Choice> staff = staffChoices();
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        field(form, "Equipment ID", item);
        field(form, "Staff", staff);
        field(form, "Issue", issue);
        field(form, "Opened date", opened);
        if (edit("Open repair ticket", form, () ->
                db.openTicket(positiveId(item.getText()), id(staff), required(issue, "Issue", 200), date(opened)))) {
            loadTickets();
            status.setText("Repair ticket opened.");
        }
    }

    private void closeTicketForm() throws SQLException {
        int ticket = integer(tickets, selected(tickets), 0);
        JTextField closed = today();
        JTextField cost = new JTextField(22);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        field(form, "Closed date", closed);
        field(form, "Repair cost", cost);
        if (edit("Close ticket " + ticket, form, () -> db.closeTicket(ticket, date(closed), amount(cost)))) {
            loadTickets();
            status.setText("Repair ticket closed.");
        }
    }

    private JPanel reportTab() {
        JComboBox<String> list = new JComboBox<>(Reports.NAMES);
        JTextField category = new JTextField("Camera", 9);
        JTextField department = new JTextField("Media Services", 12);
        JTextField asOf = today();
        JPanel filters = toolbar(new JLabel("Category"), category, new JLabel("Department"), department);
        JPanel dateFilter = toolbar(new JLabel("As of (YYYY-MM-DD)"), asOf);
        list.addActionListener(e -> {
            int choice = list.getSelectedIndex();
            filters.setVisible(choice == 0);
            dateFilter.setVisible(choice == 1 || choice == 5);
            results.setModel(new DefaultTableModel());
            status.setText(" ");
        });
        dateFilter.setVisible(false);
        return tableTab(results, toolbar(list, filters, dateFilter, button("Run report", () -> {
            int index = list.getSelectedIndex();
            String sql = Reports.SQL[index];
            DefaultTableModel model;
            switch (index) {
                case 0:
                    model = db.query(sql, required(category, "Category", 60),
                            required(department, "Department", 80));
                    break;
                case 1:
                case 5:
                    LocalDate day = date(asOf);
                    model = db.query(sql, day, day, day);
                    break;
                default:
                    model = db.query(sql);
                    break;
            }
            showRows(results, model);
        })));
    }

    private void showRows(JTable table, DefaultTableModel model) {
        table.setModel(model);
        status.setText(model.getRowCount() == 0 ? "No matching records." : "Rows: " + model.getRowCount());
    }

    private JPanel tableTab(JTable table, JPanel actions) {
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(21);
        JPanel pane = new JPanel(new BorderLayout());
        pane.add(actions, BorderLayout.NORTH);
        pane.add(new JScrollPane(table), BorderLayout.CENTER);
        return pane;
    }

    private JPanel toolbar(JComponent... components) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent component : components) {
            bar.add(component);
        }
        return bar;
    }

    private JButton button(String label, Action action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> run(action));
        return button;
    }

    private void field(JPanel form, String label, JComponent input) {
        JLabel name = new JLabel(label);
        name.setLabelFor(input);
        form.add(name);
        form.add(input);
    }

    private boolean edit(String title, JPanel form, Action save) {
        while (JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                save.run();
                return true;
            } catch (SQLException | IllegalArgumentException ex) {
                showError(ex);
            }
        }
        return false;
    }

    private boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(this, question, "Confirm delete",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private interface Action {
        void run() throws SQLException;
    }

    private void run(Action action) {
        try {
            action.run();
        } catch (SQLException | IllegalArgumentException ex) {
            showError(ex);
        }
    }

    private void showError(Exception ex) {
        String message = ex.getMessage();
        if (ex instanceof SQLException && ((SQLException) ex).getSQLState() != null) {
            String code = ((SQLException) ex).getSQLState();
            if (code.startsWith("08") || "28P01".equals(code)) {
                message = "Could not connect to PostgreSQL. Check the settings and try again.";
            } else if ("23505".equals(code)) {
                message = "That asset tag or email already exists.";
            } else if ("23503".equals(code)) {
                message = "This record is used in loan or repair history, or a selected record is missing.";
            } else if ("23514".equals(code) || "23502".equals(code) || code.startsWith("22")) {
                message = "Check the required fields, dates, and repair cost.";
            } else {
                message = "The database could not finish this request.";
            }
        }
        status.setText(message);
        JOptionPane.showMessageDialog(this, message, "Check this request", JOptionPane.ERROR_MESSAGE);
    }

    private void changed(int count) {
        if (count == 0) {
            throw new IllegalArgumentException("This record is no longer there. Refresh the list.");
        }
    }

    private int selected(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            throw new IllegalArgumentException("Select a row first.");
        }
        return table.convertRowIndexToModel(row);
    }

    private String value(JTable table, int row, int column) {
        return table.getModel().getValueAt(row, column).toString();
    }

    private int integer(JTable table, int row, int column) {
        return ((Number) table.getModel().getValueAt(row, column)).intValue();
    }

    private JTextField today() {
        return new JTextField(LocalDate.now().toString(), 22);
    }

    private LocalDate date(JTextField input) {
        try {
            return LocalDate.parse(input.getText().trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Use YYYY-MM-DD for dates.");
        }
    }

    private String required(JTextField input, String label, int limit) {
        String text = input.getText().trim();
        if (text.isEmpty() || text.length() > limit) {
            throw new IllegalArgumentException(label + " needs 1 to " + limit + " characters.");
        }
        return text;
    }

    private BigDecimal amount(JTextField input) {
        try {
            BigDecimal number = new BigDecimal(input.getText().trim());
            if (number.signum() < 0 || number.compareTo(new BigDecimal("9999999.99")) > 0
                    || number.stripTrailingZeros().scale() > 2) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Use a nonnegative cost with up to two decimal places.");
        }
    }

    private int positiveId(String text) {
        try {
            int number = Integer.parseInt(text.trim());
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException ex) {
            // Show the same message for any invalid number.
        }
        throw new IllegalArgumentException("Equipment IDs must be positive whole numbers.");
    }

    private Set<Integer> itemIds(JTextField input) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (String part : input.getText().split(",", -1)) {
            if (!ids.add(positiveId(part))) {
                throw new IllegalArgumentException("Enter each equipment ID only once.");
            }
        }
        return ids;
    }

    private static class Choice {
        final int id;
        final String label;

        Choice(int id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return id + " - " + label;
        }
    }

    private JComboBox<Choice> choices(String sql) throws SQLException {
        JComboBox<Choice> list = new JComboBox<>();
        DefaultTableModel rows = db.query(sql);
        for (int row = 0; row < rows.getRowCount(); row++) {
            list.addItem(new Choice(((Number) rows.getValueAt(row, 0)).intValue(), rows.getValueAt(row, 1).toString()));
        }
        return list;
    }

    private int id(JComboBox<Choice> list) {
        Choice choice = (Choice) list.getSelectedItem();
        if (choice == null) {
            throw new IllegalArgumentException("Select a value from each list.");
        }
        return choice.id;
    }

    private void choose(JComboBox<Choice> list, int id) {
        for (int i = 0; i < list.getItemCount(); i++) {
            if (list.getItemAt(i).id == id) {
                list.setSelectedIndex(i);
                return;
            }
        }
    }

    private JComboBox<Choice> staffChoices() throws SQLException {
        return choices("SELECT staff_id, full_name FROM staff_member ORDER BY full_name");
    }
}
