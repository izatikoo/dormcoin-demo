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
    private final JButton openBtn = new JButton("\u25BC");  // small down arrow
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

    // the calendar grid: header with month/year nav, weekday row, day buttons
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

        // ‹ previous month, › next month, « previous year, » next year -
        // every month and year works (2026 and beyond)
        JPanel west = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));
        west.setOpaque(false);
        west.add(navButton("\u00AB", -12));   // «  -1 year
        west.add(navButton("\u2039", -1));    // ‹  -1 month
        JPanel east = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 2, 0));
        east.setOpaque(false);
        east.add(navButton("\u203A", 1));     // ›  +1 month
        east.add(navButton("\u00BB", 12));    // »  +1 year
        header.add(west, BorderLayout.WEST);
        header.add(east, BorderLayout.EAST);
        grid.add(header, BorderLayout.NORTH);

        grid.add(daysArea(), BorderLayout.CENTER);
        return grid;
    }

    // nav button that shifts the visible month by calendarMonths
    private JButton navButton(String arrow, final int calendarMonths) {
        JButton b = new JButton(arrow);
        b.setFont(Theme.fontDisplay(15));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(4, 10, 4, 10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> {
            current.add(Calendar.MONTH, calendarMonths);
            refreshGrid();
        });
        return b;
    }

    private String monthTitle() {
        return new SimpleDateFormat("MMM yyyy").format(current.getTime());
    }

    // reopens the popup so the month grid + title redraw cleanly
    private void refreshGrid() {
        SwingUtilities.getWindowAncestor(this).requestFocus();
        showPopup();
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

            // blue box marks the SELECTED date (what the field shows),
            // not today's date. selected is updated immediately on click
            // so reopening the popup highlights the new day.
            boolean isSelected = selected != null && sameDay(cursor, selected);

            final int selectedDay = day;   // capture THIS day for the lambda
            JButton b = dayButton(String.valueOf(selectedDay));
            if (isSelected) {
                b.setBackground(Theme.SKY);
                b.setForeground(Color.WHITE);
                b.setOpaque(true);
                b.setFont(Theme.fontMedium(13));  // bold white text
            }
            b.addActionListener(e -> {
                // set the exact day clicked IMMEDIATELY (so reopening the
                // popup highlights it), then close just the popup
                Calendar picked = Calendar.getInstance();
                picked.setTime(current.getTime());
                picked.set(Calendar.DAY_OF_MONTH, selectedDay);
                selected = picked.getTime();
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

    // update the field text and close ONLY the calendar popup - never the
    // parent dialog (My Savings Goals / transaction form)
    private void commit(boolean monthOnly) {
        SimpleDateFormat fmt = new SimpleDateFormat(
                mode == MODE_DATE ? "yyyy-MM-dd" : "yyyy-MM");
        display.setText(fmt.format(
                monthOnly && mode == MODE_MONTH ? current.getTime() : selected));
        if (monthOnly && mode == MODE_MONTH) {
            selected = current.getTime();
        }
        java.awt.Window w = SwingUtilities.getWindowAncestor(this);
        // hide only the calendar popup's own window; the parent dialog
        // (owner) is never touched
        if (w instanceof javax.swing.JWindow
                || w.getClass().getName().endsWith("HeavyWeightWindow")) {
            w.setVisible(false);
        }
    }
}
