package com.transit.ui;

import com.transit.agent.CustomerView;
import com.transit.engine.Snapshot;
import com.transit.model.Time;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * La file des Uber : combien de clients attendent un Uber (réservé ou non) et, pour les
 * {@value #SHOWN} qui attendent depuis le plus longtemps, où et depuis combien de minutes.
 */
class UberQueuePanel extends JPanel {

    /**
     * Nombre de clients détaillés sous le total.
     */
    static final int SHOWN = 5;
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final Font ROW_FONT = new Font("SansSerif", Font.PLAIN, 12);

    private final JLabel total = label(TITLE_FONT);
    private final List<JLabel> rows = new ArrayList<>();
    private final JPanel rowsPanel = new JPanel();

    UberQueuePanel() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        add(total);

        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        rowsPanel.setOpaque(false);


        for (int i = 0; i < SHOWN; i++) {
            JLabel row = label(ROW_FONT);
            rows.add(row);
            rowsPanel.add(row);
        }


        JScrollPane scroll = new JScrollPane(rowsPanel);

        scroll.setPreferredSize(new Dimension(260, 130));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        add(scroll);
    }

    void refresh(Snapshot snapshot) {
        List<CustomerView> queue = snapshot.waiting().stream().filter(c -> c.mode() == CustomerView.Mode.UBER).sorted(Comparator.comparingLong(CustomerView::waitingSinceTick)).toList();


        total.setText("File d'attente : " + queue.size() + (queue.size() <= 1 ? " client" : " clients"));


        while (rows.size() < queue.size()) {
            JLabel row = label(ROW_FONT);
            rows.add(row);
            rowsPanel.add(row);
        }


        while (rows.size() > queue.size()) {
            JLabel row = rows.remove(rows.size() - 1);
            rowsPanel.remove(row);
        }


        for (int i = 0; i < queue.size(); i++) {
            CustomerView c = queue.get(i);

            long minutes = (long) Time.ticksToMinutes(snapshot.tick() - c.waitingSinceTick());

            rows.get(i).setText("  " + (i + 1) + ". client " + c.id() + " au nœud " + c.node() + " — " + minutes + " min");
        }


        rowsPanel.revalidate();
        rowsPanel.repaint();
    }

    private static JLabel label(Font font) {
        JLabel label = new JLabel(" ");
        label.setFont(font);
        label.setForeground(Palette.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
