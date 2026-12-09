import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.io.BufferedOutputStream;
import java.io.BufferedWriter;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class Main extends JFrame {
    private final JTextField from = new JTextField("-5", 7);
    private final JTextField to = new JTextField("5", 7);
    private final JTextField step = new JTextField("0.1", 7);
    private final JTable table = new JTable();
    private final JFileChooser chooser = new JFileChooser();
    private final JMenuItem saveText = new JMenuItem("Сохранить в текстовый файл");
    private final JMenuItem saveGraph = new JMenuItem("Сохранить файл графика");
    private final JMenuItem find = new JMenuItem("Найти значение");
    private final double[] coefficients;
    private GornerTableModel data;
    private Double needle;

    private Main(double[] coefficients) {
        super("Лабораторная №3 — табулирование многочлена");
        this.coefficients = coefficients;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel inputs = new JPanel();
        inputs.add(new JLabel("Начало"));
        inputs.add(from);
        inputs.add(new JLabel("Конец"));
        inputs.add(to);
        inputs.add(new JLabel("Шаг"));
        inputs.add(step);
        JButton calculate = new JButton("Вычислить");
        calculate.addActionListener(event -> calculate());
        inputs.add(calculate);
        getRootPane().setDefaultButton(calculate);
        add(inputs, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Double.class, new NumberRenderer());
        setJMenuBar(createMenu());
        setSize(760, 480);
        setLocationRelativeTo(null);
    }

    private JMenuBar createMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("Файл");
        saveText.setEnabled(false);
        saveGraph.setEnabled(false);
        saveText.addActionListener(event -> save(false));
        saveGraph.addActionListener(event -> save(true));
        file.add(saveText);
        file.add(saveGraph);
        bar.add(file);

        JMenu tableMenu = new JMenu("Таблица");
        find.setEnabled(false);
        find.addActionListener(event -> findValue());
        tableMenu.add(find);
        bar.add(tableMenu);

        JMenu help = new JMenu("Справка");
        JMenuItem about = new JMenuItem("О программе");
        about.addActionListener(event -> JOptionPane.showMessageDialog(this,
                "Автор: Нацевский Матвей\nГруппа: " + System.getProperty("lab.group", "не указана"),
                "О программе", JOptionPane.INFORMATION_MESSAGE));
        help.add(about);
        bar.add(help);
        return bar;
    }

    private void calculate() {
        try {
            data = new GornerTableModel(parse(from.getText()), parse(to.getText()),
                    parse(step.getText()), coefficients);
            needle = null;
            table.setModel(data);
            saveText.setEnabled(true);
            saveGraph.setEnabled(true);
            find.setEnabled(true);
        } catch (NumberFormatException exception) {
            showError("Введите числовые границы и шаг.");
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private static BigDecimal parse(String text) {
        return new BigDecimal(text.strip().replace(',', '.'));
    }

    private void findValue() {
        String input = JOptionPane.showInputDialog(this,
                "Введите значение многочлена. Пустая строка снимает выделение.");
        if (input == null) {
            return;
        }
        try {
            Double value = input.isBlank() ? null : parse(input).doubleValue();
            if (value != null && !Double.isFinite(value)) {
                throw new NumberFormatException();
            }
            needle = value;
            table.repaint();
            if (needle != null) {
                for (int row = 0; row < data.getRowCount(); row++) {
                    if (data.yAt(row) == needle) {
                        table.scrollRectToVisible(table.getCellRect(row, 1, true));
                        return;
                    }
                }
                JOptionPane.showMessageDialog(this, "Значение не найдено.");
            }
        } catch (NumberFormatException exception) {
            showError("Введите корректное число для поиска.");
        }
    }

    private void save(boolean binary) {
        chooser.setSelectedFile(new java.io.File(binary ? "graph.dat" : "table.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        if (Files.exists(path) && JOptionPane.showConfirmDialog(this, "Заменить существующий файл?",
                "Сохранение", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (binary) {
                writeGraph(path, data);
            } else {
                writeTable(path, data);
            }
        } catch (IOException exception) {
            showError("Не удалось сохранить файл: " + exception.getMessage());
        }
    }

    static void writeGraph(Path path, GornerTableModel data) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(path)))) {
            for (int row = 0; row < data.getRowCount(); row++) {
                out.writeDouble(data.xAt(row));
                out.writeDouble(data.yAt(row));
            }
        }
    }

    static void writeTable(Path path, GornerTableModel data) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(path)) {
            for (int column = 0; column < data.getColumnCount(); column++) {
                if (column > 0) {
                    out.write('\t');
                }
                out.write(data.getColumnName(column));
            }
            out.newLine();
            for (int row = 0; row < data.getRowCount(); row++) {
                out.write(GornerTableModel.decimal(data.xAt(row)) + "\t"
                        + GornerTableModel.decimal(data.yAt(row)) + "\t" + data.getValueAt(row, 2));
                out.newLine();
            }
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    private final class NumberRenderer extends DefaultTableCellRenderer {
        private static final Color EVEN = new Color(225, 242, 255);
        private static final Color ODD = new Color(255, 234, 213);
        private static final Color FOUND = new Color(255, 218, 91);

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            double number = (Double) value;
            super.getTableCellRendererComponent(table, GornerTableModel.decimal(number),
                    selected, focused, row, column);
            setHorizontalAlignment(RIGHT);
            double integerPart = number < 0 ? Math.ceil(number) : Math.floor(number);
            if (table.convertColumnIndexToModel(column) == 1 && needle != null && number == needle) {
                setBackground(FOUND);
                setForeground(Color.BLACK);
            } else if (!selected) {
                setBackground(integerPart % 2 == 0 ? EVEN : ODD);
            }
            return this;
        }
    }

    public static void main(String[] args) {
        try {
            double[] coefficients = args.length == 0 ? new double[]{1, 0, -4}
                    : Arrays.stream(args).mapToDouble(arg -> parse(arg).doubleValue()).toArray();
            if (Arrays.stream(coefficients).anyMatch(value -> !Double.isFinite(value))) {
                throw new NumberFormatException();
            }
            SwingUtilities.invokeLater(() -> new Main(coefficients).setVisible(true));
        } catch (NumberFormatException exception) {
            System.err.println("Укажите конечные числовые коэффициенты от старшей степени к младшей.");
            System.exit(1);
        }
    }
}
