// DateChooser.java
// A small calendar popup date picker used by TransactionPanel (full date)
// and GoalPanel (month only). Pure Swing: a JSpinner-style editor button
// that opens a month grid; clicking a day fills the field and closes.
//
// Pure Java, no collections, no external files.

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public class DateChooser extends JPanel {

    public static final int MODE_DATE = 0;   // shows yyyy-MM-dd, day grid
    public static final int MODE_MONTH = 1;  // shows yyyy-MM, month grid

    private final int mode;
    private final JTextField display = new JTextField(12);
    private final JButton openBtn = new JButton("\\u25BC");  // small down arrow
    private Calendar current;   // month being shown in the popup
    private Date selected;

    public DateChooser(int mode) {
        this.mode = mode;
        setLayout(new BorderLayout(0, 0));

        selected = new Date();
        current = Calendar.getInstance();
        current.setTime(selected);

        SimpleDateFormat fmt =
                new SimpleDateFormat(mode == MODE_DATE ? "yyyy-MM-dd" : "yyyy-MM");
        display.setText(fmt.format(selected));
        display.setEditable(false);
        display.setBackground(Color.WHITE);
        display.setForeground(Theme.INK);
        display.setFont(Theme.font(15));
        display.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.HAIRLINE),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        display.addMouseListener(new MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) { showPopup(); }
        });

        openBtn.setFont(Theme.font(11));
        openBtn.setBackground(Theme.CREAM);
        openBtn.setForeground(Theme.INK);
        openBtn.setFocusPainted(false);
        openBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.HAIRLINE),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        openBtn.addActionListener(e -> showPopup());

        add(display, BorderLayout.CENTER);
        add(openBtn, BorderLayout.EAST);
    }

    public Date getDate() { return selected; }

    public void setDate(Date d) {
        selected = d;
        current = Calendar.getInstance();
        current.setTime(d);
        SimpleDateFormat fmt =
                new SimpleDateFormat(mode == MODE_DATE ? "yyyy-MM-dd" : "yyyy-MM");
        display.setText(fmt.format(d));
    }

    // opens the month-grid popup below the field
    private void showPopup() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createLineBorder(Theme.HAIRLINE));
        menu.add(buildGrid());
        menu.show(this, 0, getHeight());
    }

    // the calendar grid: header with month nav, weekday row, day buttons
    private JPanel buildGrid() {
        JPanel grid = new JPanel(new BorderLayout());
        grid.setBackground(Color.WHITE);

        // ----- header: < Month Year > (+ month mode picks directly) -----
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.CREAM);
        JLabel monthLabel = new JLabel(monthTitle(), SwingConstants.CENTER);
        monthLabel.setFont(Theme.fontDisplay(15));
        monthLabel.setForeground(Theme.INK);
        monthLabel.setBorder(new EmptyBorder(10, 8, 10, 8));
        header.add(monthLabel, BorderLayout.CENTER);

        JButton prev = navButton("\\u2039");
        JButton next = navButton("\\u203A");
        int step = (mode == MODE_MONTH) ? Calendar.MONTH : Calendar.MONTH;
        prev.addActionListener(e -> {
            current.add(step, -1);
            refreshGrid(grid);
        });
        next.addActionListener(e -> {
            current.add(step, 1);
            refreshGrid(grid);
        });
        header.add(prev, BorderLayout.WEST);
        header.add(next, BorderLayout.EAST);
        grid.add(header, BorderLayout.NORTH);

        grid.add(daysArea(), BorderLayout.CENTER);
        return grid;
    }

    private JButton navButton(String arrow) {
        JButton b = new JButton(arrow);
        b.setFont(Theme.fontDisplay(15));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(4, 12, 4, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private String monthTitle() {
        return new SimpleDateFormat("MMM yyyy").format(current.getTime());
    }

    // rebuilds only the day area when the user flips months
    private void refreshGrid(JPanel grid) {
        Component old = ((java.awt.BorderLayout) grid.getLayout())
                .getLayoutComponent(java.awt.BorderLayout.CENTER);
        grid.remove(old);
        grid.add(daysArea(), BorderLayout.CENTER);
        ((JPopupMenu) grid.getRootPane().getParent()).revalidate();
        // simpler: re-label header via repaint of whole popup
        grid.repaint();
        SwingUtilities.getWindowAncestor(grid).setSize(
                SwingUtilities.getWindowAncestor(grid).getSize());
    }

    // weekday header + day buttons (or month buttons in MODE_MONTH)
    private JPanel daysArea() {
        JPanel area = new JPanel(new GridLayout(0, 7, 2, 2));
        area.setBackground(Color.WHITE);
        area.setBorder(new EmptyBorder(8, 10, 10, 10));

        if (mode == MODE_MONTH) {
            for (int m = 0; m < 12; m++) {
                Calendar c = Calendar.getInstance();
                c.setTime(current.getTime());
                c.set(Calendar.MONTH, m);
                c.set(Calendar.DAY_OF_MONTH, 1);
                JButton b = dayButton(new SimpleDateFormat("MMM").format(c.getTime()));
                b.addActionListener(e -> {
                    selected = c.getTime();   // effectively-final copy per month
                    commit(false);
                });
                area.add(b);
            }
            return area;
        }

        String[] days = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};
        for (String d : days) {
            JLabel l = new JLabel(d, SwingConstants.CENTER);
            l.setFont(Theme.fontMedium(12));
            l.setForeground(Theme.STONE);
            area.add(l);
        }

        // first day of the shown month, Monday-first offset
        Calendar first = Calendar.getInstance();
        first.setTime(current.getTime());
        first.set(Calendar.DAY_OF_MONTH, 1);
        int leading = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        for (int i = 0; i < leading; i++) area.add(new JLabel());

        Calendar cursor = Calendar.getInstance();
        cursor.setTime(current.getTime());
        int maxDay = cursor.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar today = Calendar.getInstance();

        for (int day = 1; day <= maxDay; day++) {
            cursor.set(Calendar.DAY_OF_MONTH, day);
            boolean isToday = today.get(Calendar.YEAR) == cursor.get(Calendar.YEAR)
                    && today.get(Calendar.MONTH) == cursor.get(Calendar.MONTH)
                    && today.get(Calendar.DAY_OF_MONTH) == day;
            boolean isSelected = selected != null
                    && sameDay(cursor, selected);

            JButton b = dayButton(String.valueOf(day));
            if (isToday || isSelected) {
                b.setBackground(Theme.SKY);
                b.setForeground(Color.WHITE);
                b.setOpaque(true);
            }
            b.addActionListener(e -> {
                selected = cursor.getTime();
                commit(false);
            });
            area.add(b);
        }
        return area;
    }

    private boolean sameDay(Calendar a, Date d) {
        Calendar b = Calendar.getInstance();
        b.setTime(d);
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.MONTH) == b.get(Calendar.MONTH)
                && a.get(Calendar.DAY_OF_MONTH) == b.get(Calendar.DAY_OF_MONTH);
    }

    private JButton dayButton(String text) {
        JButton b = new JButton(text);
        b.setFont(Theme.font(13));
        b.setBackground(Color.WHITE);
        b.setForeground(Theme.INK);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6, 6, 6, 6));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // update the field text and close the popup
    private void commit(boolean monthOnly) {
        SimpleDateFormat fmt = new SimpleDateFormat(
                mode == MODE_DATE ? "yyyy-MM-dd" : "yyyy-MM");
        display.setText(fmt.format(
                monthOnly && mode == MODE_MONTH ? current.getTime() : selected));
        if (monthOnly && mode == MODE_MONTH) {
            selected = current.getTime();
        }
        SwingUtilities.getWindowAncestor(this).setVisible(false);
    }
}
