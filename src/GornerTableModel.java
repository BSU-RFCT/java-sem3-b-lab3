import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;

public final class GornerTableModel extends AbstractTableModel {
    private static final String[] HEADERS = {"Значение X", "Значение многочлена", "Две пары"};
    private final double[] x;
    private final double[] y;
    private final boolean[] pairs;

    public GornerTableModel(BigDecimal from, BigDecimal to, BigDecimal step, double[] coefficients) {
        if (from.compareTo(to) > 0 || step.signum() <= 0) {
            throw new IllegalArgumentException("Начало должно быть не больше конца, а шаг — больше нуля.");
        }
        BigDecimal intervals = to.subtract(from).divideToIntegralValue(step);
        if (intervals.compareTo(BigDecimal.valueOf(100_000)) >= 0) {
            throw new IllegalArgumentException("Увеличьте шаг: допустимо до 100 000 точек.");
        }
        int rows = intervals.intValueExact() + 1;
        x = new double[rows];
        y = new double[rows];
        pairs = new boolean[rows];
        BigDecimal argument = from;
        for (int row = 0; row < rows; row++, argument = argument.add(step)) {
            x[row] = argument.doubleValue();
            if (!Double.isFinite(x[row]) || (row > 0 && x[row] <= x[row - 1])) {
                throw new IllegalArgumentException("Границы или шаг выходят за пределы точности double.");
            }
            double result = coefficients[0];
            for (int i = 1; i < coefficients.length; i++) {
                result = result * x[row] + coefficients[i];
            }
            if (!Double.isFinite(result)) {
                throw new IllegalArgumentException("Значение многочлена выходит за пределы double при x = " + x[row]);
            }
            y[row] = result;
            pairs[row] = hasTwoPairs(result);
        }
    }

    static String decimal(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    static boolean hasTwoPairs(double value) {
        String digits = decimal(Math.abs(value));
        int count = 0;
        for (int i = 0; i + 1 < digits.length(); i++) {
            char digit = digits.charAt(i);
            if (digit != '.' && digit == digits.charAt(i + 1)) {
                count++;
                i++;
            }
        }
        return count == 2;
    }

    public double xAt(int row) { return x[row]; }
    public double yAt(int row) { return y[row]; }

    @Override public int getRowCount() { return x.length; }
    @Override public int getColumnCount() { return HEADERS.length; }
    @Override public String getColumnName(int column) { return HEADERS[column]; }
    @Override public Class<?> getColumnClass(int column) {
        return column == 2 ? Boolean.class : Double.class;
    }

    @Override public Object getValueAt(int row, int column) {
        return switch (column) {
            case 0 -> x[row];
            case 1 -> y[row];
            case 2 -> pairs[row];
            default -> throw new IndexOutOfBoundsException(column);
        };
    }
}
