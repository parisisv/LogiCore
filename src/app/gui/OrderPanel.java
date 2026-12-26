package app.gui;

import domain.ClientRequest;
import domain.OperationalOrder;

import java.awt.BorderLayout;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

final class OrderPanel extends JPanel {
    private final Supplier<OperationalOrder> readOrder;
    private final DefaultListModel<String> rows = new DefaultListModel<>();
    private final JList<String> orderList = new JList<>(rows);
    private final JTextArea details = new JTextArea(8, 46);
    private OperationalOrder displayedOrder;

    OrderPanel(Supplier<OperationalOrder> readOrder) {
        super(new BorderLayout(8, 8));
        this.readOrder = readOrder;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        orderList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        orderList.setVisibleRowCount(3);
        orderList.addListSelectionListener(event -> showSelection());

        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.getAccessibleContext().setAccessibleName("Order details");

        JLabel orderLabel = new JLabel("Sample orders");
        orderLabel.setLabelFor(orderList);
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refresh());

        JPanel header = new JPanel(new BorderLayout());
        header.add(orderLabel, BorderLayout.CENTER);
        header.add(refreshButton, BorderLayout.LINE_END);

        JPanel orderSection = new JPanel(new BorderLayout(0, 4));
        orderSection.add(header, BorderLayout.PAGE_START);
        orderSection.add(new JScrollPane(orderList), BorderLayout.CENTER);

        add(orderSection, BorderLayout.PAGE_START);
        add(new JScrollPane(details), BorderLayout.CENTER);
        refresh();
    }

    private void refresh() {
        boolean hadSelection = !orderList.isSelectionEmpty();
        displayedOrder = readOrder.get();
        rows.clear();

        if (displayedOrder != null) {
            ClientRequest request = displayedOrder.getRequest();
            rows.addElement(displayedOrder.getId() + " | " + request.getClient().getName()
                    + " | " + request.getClientReference());
            if (hadSelection) {
                orderList.setSelectedIndex(0);
            }
        }

        showSelection();
    }

    private void showSelection() {
        if (displayedOrder == null) {
            details.setText("No orders available.");
        } else if (orderList.isSelectionEmpty()) {
            details.setText("Select an order to view its details.");
        } else {
            ClientRequest request = displayedOrder.getRequest();
            details.setText("Order ID: " + displayedOrder.getId()
                    + "\nOwner: " + request.getClient().getId() + " " + request.getClient().getName()
                    + "\nClient reference: " + request.getClientReference()
                    + "\nRecipient: " + request.getRecipient().getName()
                    + "\nSaved delivery address: " + request.getSavedDeliveryAddress()
                    + "\nStatus: " + displayedOrder.getStatus());
        }
        details.setCaretPosition(0);
    }
}
