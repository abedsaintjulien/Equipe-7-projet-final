package com.transit.ui;

import com.transit.agent.CustomerView;
import com.transit.engine.Snapshot;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UberQueuePanelTest {

    @Test
    void displaysAllWaitingUberCustomersInsideScrollablePanel() throws Exception {

        AtomicReference<UberQueuePanel> panelReference = new AtomicReference<>();

        // Créer le panneau sur le thread graphique Swing.
        SwingUtilities.invokeAndWait(() -> panelReference.set(new UberQueuePanel()));

        UberQueuePanel panel = panelReference.get();

        // Préparer 8 clients qui attendent un Uber.
        List<CustomerView> customers = new ArrayList<>();

        for (int i = 1; i <= 8; i++) {
            customers.add(new CustomerView(i, 2, CustomerView.Mode.UBER, 0, i));
        }

        Snapshot snapshot = new Snapshot(100, List.of(), customers, new Snapshot.Stats(8, 8, 0, 0, 0, 0.0, 0.0, 0, 0, 0, 0, 0, 0.0, 0.0, 0, 0),0,0,List.of(),Map.of() );



        // Actualiser le panneau sur le thread graphique Swing.
        SwingUtilities.invokeAndWait(() -> panel.refresh(snapshot));

        // Vérifier la présence d'une barre de défilement.
        JScrollPane scroll = findScrollPane(panel);

        assertNotNull(scroll, "La liste des clients doit être dans un JScrollPane.");

        // Récupérer le panneau qui contient les lignes des clients.
        Component view = scroll.getViewport().getView();

        assertInstanceOf(JPanel.class, view);

        JPanel rowsPanel = (JPanel) view;

        // Vérifier que les 8 clients possèdent une ligne.
        assertEquals(8, countLabels(rowsPanel), "Les 8 clients Uber doivent être affichés.");
    }

    /**
     * Recherche une barre de défilement dans les composants du panneau.
     */
    private JScrollPane findScrollPane(JPanel panel) {
        for (Component component : panel.getComponents()) {

            if (component instanceof JScrollPane scroll) {
                return scroll;
            }
        }

        return null;
    }

    /**
     * Compte les labels contenus dans un panneau.
     */
    private int countLabels(JPanel panel) {
        int count = 0;

        for (Component component : panel.getComponents()) {
            if (component instanceof JLabel) {
                count++;
            }
        }

        return count;
    }
}
