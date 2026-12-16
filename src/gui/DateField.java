package gui;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only date input with a calendar popup. Nothing can be typed, so no
 * format errors are possible. Use DateField.optional(...) where an empty
 * ("Any") value means "no limit".
 */
public class DateField extends JPanel {
    private final JTextField text;   // read-only, shows yyyy-MM-dd
    private final JButton btnPick;   // opens the calendar
    private final JCheckBox any;     // null when the date is required
    private final List<Runnable> listeners = new ArrayList<>();
    private LocalDate value;

    public DateField(LocalDate initial) { this(initial, false); }

    public static DateField optional(LocalDate initial) { return new DateField(initial, true); }

    private DateField(LocalDate initial, boolean withAny) {
        super(new FlowLayout(FlowLayout.LEFT, 2, 0));
        value = initial == null ? LocalDate.now() : initial;

        text = new JTextField(value.toString(), 10);
        text.setEditable(false);
        text.setFocusable(false);
        text.setHorizontalAlignment(JTextField.CENTER);

        btnPick = new JButton("...");
        btnPick.setMargin(new Insets(0, 4, 0, 4));
        btnPick.setToolTipText("Pick a date");
        btnPick.addActionListener(e -> showCalendar());

        add(text);
        add(btnPick);

        any = withAny ? new JCheckBox("Any") : null;
        if (any != null) {
            any.setSelected(true);
            text.setText("");
            btnPick.setEnabled(false);
            any.addActionListener(e -> {
                btnPick.setEnabled(!any.isSelected());
                text.setText(any.isSelected() ? "" : value.toString());
            });
            add(any);
        }
    }

    public LocalDate getDate() {
        return (any != null && any.isSelected()) ? null : value;
    }

    public void setDate(LocalDate date) {
        value = date == null ? LocalDate.now() : date;
        if (any != null) {
            any.setSelected(false);
            btnPick.setEnabled(true);
        }
        text.setText(value.toString());
        for (Runnable r : listeners) r.run();
    }

    public void onChange(Runnable action) { listeners.add(action); }

    private void showCalendar() {
        JPopupMenu popup = new JPopupMenu();
        popup.add(buildMonth(value, popup), BorderLayout.CENTER);
        popup.show(btnPick, 0, btnPick.getHeight());
    }

    private JPanel buildMonth(LocalDate shown, JPopupMenu popup) {
        JPanel panel = new JPanel(new BorderLayout(2, 2));
        panel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JButton prev = new JButton("<");
        JButton next = new JButton(">");
        JLabel title = new JLabel(shown.getMonth() + " " + shown.getYear(), SwingConstants.CENTER);
        prev.addActionListener(e -> replaceMonth(popup, shown.minusMonths(1)));
        next.addActionListener(e -> replaceMonth(popup, shown.plusMonths(1)));
        JPanel header = new JPanel(new BorderLayout(4, 0));
        header.add(prev, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
        for (String name : new String[]{"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"}) {
            JLabel d = new JLabel(name, SwingConstants.CENTER);
            d.setPreferredSize(new Dimension(34, 18));
            grid.add(d);
        }
        LocalDate first = shown.withDayOfMonth(1);
        for (int i = 1; i < first.getDayOfWeek().getValue(); i++) {
            JLabel blank = new JLabel("");
            blank.setPreferredSize(new Dimension(34, 24));
            grid.add(blank);   // blank cells before the 1st
        }
        LocalDate today = LocalDate.now();
        for (int day = 1; day <= shown.lengthOfMonth(); day++) {
            LocalDate date = shown.withDayOfMonth(day);
            JButton b = new JButton(String.valueOf(day));
            b.setMargin(new Insets(0, 2, 0, 2));
            b.setPreferredSize(new Dimension(34, 24));
            if (date.equals(today)) {
                b.setBorder(BorderFactory.createLineBorder(Color.BLUE));
                b.setToolTipText("Today");
            }
            b.addActionListener(e -> {
                popup.setVisible(false);
                setDate(date);
            });
            grid.add(b);
        }
        panel.add(grid, BorderLayout.CENTER);
        return panel;
    }

    private void replaceMonth(JPopupMenu popup, LocalDate month) {
        popup.removeAll();
        popup.add(buildMonth(month, popup), BorderLayout.CENTER);
        popup.pack();
        popup.setVisible(true);
    }
}
