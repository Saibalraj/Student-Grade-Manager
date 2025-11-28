import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.*;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.*;

public class StudentGradeManager extends JFrame {
    private final DefaultTableModel model;
    private final JTable table;
    private final JTextField idField, nameField, g1Field, g2Field, g3Field, g4Field, g5Field, searchField;
    private final JLabel statusLabel;
    private final DateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private static final String[] COLS = {
        "ID", "Name",
        "Sub1", "Sub2", "Sub3", "Sub4", "Sub5",
        "Average", "Grade", "Date"
    };
    private static final Path DEFAULT_CSV = Paths.get("students.csv");

    public StudentGradeManager() {
        super("Student Grade Manager — Sai Balraj");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 650);
        setLocationRelativeTo(null);

        // Top input panel
        JPanel input = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6,6,6,6);

        // Labels row
        g.gridx = 0; g.gridy = 0; input.add(new JLabel("ID"), g);
        g.gridx = 1; input.add(new JLabel("Name"), g);
        g.gridx = 2; input.add(new JLabel("Sub1"), g);
        g.gridx = 3; input.add(new JLabel("Sub2"), g);
        g.gridx = 4; input.add(new JLabel("Sub3"), g);
        g.gridx = 5; input.add(new JLabel("Sub4"), g);
        g.gridx = 6; input.add(new JLabel("Sub5"), g);

        // Input fields row
        idField = new JTextField(8); nameField = new JTextField(14);
        g1Field = new JTextField(4); g2Field = new JTextField(4);
        g3Field = new JTextField(4); g4Field = new JTextField(4); g5Field = new JTextField(4);

        g.gridy = 1;
        g.gridx = 0; input.add(idField, g);
        g.gridx = 1; input.add(nameField, g);
        g.gridx = 2; input.add(g1Field, g);
        g.gridx = 3; input.add(g2Field, g);
        g.gridx = 4; input.add(g3Field, g);
        g.gridx = 5; input.add(g4Field, g);
        g.gridx = 6; input.add(g5Field, g);

        // Buttons next to inputs
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit Selected");
        JButton deleteBtn = new JButton("Delete Selected");
        g.gridx = 7; input.add(addBtn, g);
        g.gridx = 8; input.add(editBtn, g);
        g.gridx = 9; input.add(deleteBtn, g);

        // Search + file buttons
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchField = new JTextField(20);
        JButton loadBtn = new JButton("Load");
        JButton saveBtn = new JButton("Save");
        JButton importBtn = new JButton("Import CSV");
        JButton exportBtn = new JButton("Export CSV");
        topRight.add(new JLabel("Search:"));
        topRight.add(searchField);
        topRight.add(loadBtn);
        topRight.add(saveBtn);
        topRight.add(importBtn);
        topRight.add(exportBtn);

        JPanel north = new JPanel(new BorderLayout());
        north.add(input, BorderLayout.WEST);
        north.add(topRight, BorderLayout.EAST);

        add(north, BorderLayout.NORTH);

        // Table
        model = new DefaultTableModel(COLS, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Status bar
        statusLabel = new JLabel("Ready");
        add(statusLabel, BorderLayout.SOUTH);

        // Button actions
        addBtn.addActionListener(e -> addStudent());
        editBtn.addActionListener(e -> editSelected());
        deleteBtn.addActionListener(e -> deleteSelected());
        saveBtn.addActionListener(e -> saveToDefault());
        loadBtn.addActionListener(e -> loadFromDefault());
        importBtn.addActionListener(e -> importCsvDialog());
        exportBtn.addActionListener(e -> exportCsvDialog());

        // Double click row to load into fields for edit convenience
        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) loadSelectedIntoFields();
            }
        });

        // Search filter — add DocumentListener via anonymous class
        searchField.getDocument().addDocumentListener(new SimpleDocumentListener() {
            @Override
            public void update() {
                applyFilter();
            }
        });

        // try to load default file if exists
        if (Files.exists(DEFAULT_CSV)) {
            try { loadCSV(DEFAULT_CSV); status("Loaded " + DEFAULT_CSV); }
            catch (Exception ex) { status("Failed to load default: " + ex.getMessage()); }
        }

        setVisible(true);
    }

    // Add student from fields
    private void addStudent() {
        try {
            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            if (id.isEmpty() || name.isEmpty()) { status("ID and Name required."); return; }

            double s1 = parseGrade(g1Field.getText().trim());
            double s2 = parseGrade(g2Field.getText().trim());
            double s3 = parseGrade(g3Field.getText().trim());
            double s4 = parseGrade(g4Field.getText().trim());
            double s5 = parseGrade(g5Field.getText().trim());

            double avg = (s1 + s2 + s3 + s4 + s5) / 5.0;
            String Grade = Grade(avg);
            String date = df.format(new Date());
            model.addRow(new Object[]{
                id, name,
                fmt(s1), fmt(s2), fmt(s3), fmt(s4), fmt(s5),
                fmt(avg), Grade, date
            });
            clearInputs();
            status("Student added.");
        } catch (NumberFormatException ex) {
            status("Invalid grade: " + ex.getMessage());
        }
    }

    // Edit selected row with current fields
    private void editSelected() {
        int r = table.getSelectedRow();
        if (r == -1) { status("Select a row to edit."); return; }
        r = table.convertRowIndexToModel(r);
        try {
            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            if (id.isEmpty() || name.isEmpty()) { status("ID and Name required."); return; }

            double s1 = parseGrade(g1Field.getText().trim());
            double s2 = parseGrade(g2Field.getText().trim());
            double s3 = parseGrade(g3Field.getText().trim());
            double s4 = parseGrade(g4Field.getText().trim());
            double s5 = parseGrade(g5Field.getText().trim());

            double avg = (s1 + s2 + s3 + s4 + s5) / 5.0;
            String Grade = Grade(avg);
            String date = (String) model.getValueAt(r, 9); 

            model.setValueAt(id, r, 0);
            model.setValueAt(name, r, 1);
            model.setValueAt(fmt(s1), r, 2);
            model.setValueAt(fmt(s2), r, 3);
            model.setValueAt(fmt(s3), r, 4);
            model.setValueAt(fmt(s4), r, 5);
            model.setValueAt(fmt(s5), r, 6);
            model.setValueAt(fmt(avg), r, 7);
            model.setValueAt(Grade, r, 8);
            model.setValueAt(date, r, 9);

            clearInputs();
            status("Row edited.");
        } catch (NumberFormatException ex) {
            status("Invalid grade: " + ex.getMessage());
        }
    }

    private void deleteSelected() {
        int r = table.getSelectedRow();
        if (r == -1) { status("Select a row to delete."); return; }
        r = table.convertRowIndexToModel(r);
        int yn = JOptionPane.showConfirmDialog(this, "Delete selected student?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (yn == JOptionPane.YES_OPTION) {
            model.removeRow(r);
            status("Row deleted.");
        }
    }

    private void loadSelectedIntoFields() {
        int r = table.getSelectedRow();
        if (r == -1) return;
        r = table.convertRowIndexToModel(r);
        idField.setText((String) model.getValueAt(r, 0));
        nameField.setText((String) model.getValueAt(r, 1));
        g1Field.setText(String.valueOf(model.getValueAt(r, 2)));
        g2Field.setText(String.valueOf(model.getValueAt(r, 3)));
        g3Field.setText(String.valueOf(model.getValueAt(r, 4)));
        g4Field.setText(String.valueOf(model.getValueAt(r, 5)));
        g5Field.setText(String.valueOf(model.getValueAt(r, 6)));
        status("Loaded row into inputs for editing.");
    }

    private void applyFilter() {
        String q = searchField.getText().trim();
        TableRowSorter<TableModel> sorter = (TableRowSorter<TableModel>) table.getRowSorter();
        if (q.isEmpty()) sorter.setRowFilter(null);
        else sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(q), 0, 1)); 
    }

    // Save/load default
    private void saveToDefault() {
        try {
            saveCSV(DEFAULT_CSV);
            status("Saved to " + DEFAULT_CSV);
        } catch (Exception e) {
            status("Save failed: " + e.getMessage());
        }
    }

    private void loadFromDefault() {
        try {
            if (!Files.exists(DEFAULT_CSV)) { status("Default file not found."); return; }
            loadCSV(DEFAULT_CSV);
            status("Loaded " + DEFAULT_CSV);
        } catch (Exception e) {
            status("Load failed: " + e.getMessage());
        }
    }

    // Export / Import dialogs
    private void exportCsvDialog() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("students_export.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                saveCSV(fc.getSelectedFile().toPath());
                status("Exported to " + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception e) { status("Export failed: " + e.getMessage()); }
        }
    }

    private void importCsvDialog() {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                loadCSV(fc.getSelectedFile().toPath());
                status("Imported " + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception e) { status("Import failed: " + e.getMessage()); }
        }
    }

    // CSV helpers (simple, comma-separated, header matches columns)
    private void saveCSV(Path out) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", COLS));
        for (int i = 0; i < model.getRowCount(); i++) {
            String[] row = new String[COLS.length];
            for (int c = 0; c < COLS.length; c++) {
                row[c] = String.valueOf(model.getValueAt(i, c)).replace(",", ""); 
            }
            lines.add(String.join(",", row));
        }
        Files.write(out, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private void loadCSV(Path in) throws IOException {
        List<String> lines = Files.readAllLines(in, StandardCharsets.UTF_8);
        if (lines.isEmpty()) return;
        model.setRowCount(0);
        boolean first = true;
        for (String line : lines) {
            if (first) { first = false; continue; } 
            String[] parts = line.split(",", -1);
            if (parts.length < COLS.length) continue;
            model.addRow(new Object[]{
                parts[0], parts[1],
                parts[2], parts[3], parts[4], parts[5], parts[6],
                parts[7], parts[8], parts[9]
            });
        }
    }

    // Utilities
    private double parseGrade(String s) {
        if (s.isEmpty()) throw new NumberFormatException("grade empty");
        double v = Double.parseDouble(s);
        if (v < 0 || v > 100) throw new NumberFormatException("grade must be 0..100");
        return v;
    }

    private String Grade(double avg) {
        if (avg >= 90) return "A";
        if (avg >= 80) return "B";
        if (avg >= 70) return "C";
        if (avg >= 60) return "D";
        return "F";
    }

    private String fmt(double v) { return new DecimalFormat("#.##").format(v); }

    private void clearInputs() {
        idField.setText(""); nameField.setText("");
        g1Field.setText(""); g2Field.setText(""); g3Field.setText("");
        g4Field.setText(""); g5Field.setText("");
    }

    private void status(String s) { statusLabel.setText(s); }

    // Document listener utility
    private interface SimpleDocumentListener extends javax.swing.event.DocumentListener {
        void update();
        @Override default void insertUpdate(javax.swing.event.DocumentEvent e) { update(); }
        @Override default void removeUpdate(javax.swing.event.DocumentEvent e) { update(); }
        @Override default void changedUpdate(javax.swing.event.DocumentEvent e) { update(); }
    }

    // Main
    public static void main(String[] args) {
        SwingUtilities.invokeLater(StudentGradeManager::new);
    }
}
