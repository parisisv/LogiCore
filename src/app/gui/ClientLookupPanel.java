package app.gui;

import app.AuthService;
import app.ClientLookupService;
import data.ClientSummary;

import java.awt.BorderLayout;
import java.math.BigInteger;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

final class ClientLookupPanel extends JPanel {
    private final ClientLookupService lookup;
    private final AuthService.Session session;
    private final JTextField clientId = new JTextField(18);
    private final JButton lookupButton = new JButton("Look up");
    private final JTextArea result = new JTextArea(4, 36);

    ClientLookupPanel(ClientLookupService lookup, AuthService.Session session) {
        super(new BorderLayout(8, 8));
        this.lookup = lookup;
        this.session = session;
        JLabel idLabel = new JLabel("Client ID");
        idLabel.setLabelFor(clientId);
        lookupButton.addActionListener(event -> lookUpClient());
        clientId.addActionListener(event -> lookupButton.doClick());

        JPanel form = new JPanel(new BorderLayout(8, 0));
        form.add(idLabel, BorderLayout.LINE_START);
        form.add(clientId, BorderLayout.CENTER);
        form.add(lookupButton, BorderLayout.LINE_END);
        add(form, BorderLayout.PAGE_START);

        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.getAccessibleContext().setAccessibleName("Client lookup result");
        add(new JScrollPane(result), BorderLayout.CENTER);
    }

    private void lookUpClient() {
        BigInteger id;
        try {
            id = new BigInteger(clientId.getText().strip());
        } catch (NumberFormatException exception) {
            showResult("Enter a positive client ID.");
            return;
        }
        if (id.signum() <= 0) {
            showResult("Enter a positive client ID.");
            return;
        }

        clientId.setEnabled(false);
        lookupButton.setEnabled(false);
        showResult("Looking up client...");
        new SwingWorker<ClientSummary, Void>() {
            @Override
            protected ClientSummary doInBackground() throws SQLException {
                return lookup.findById(session, id);
            }

            @Override
            protected void done() {
                try {
                    ClientSummary client = get();
                    if (client == null) {
                        showResult("No client found for ID " + id + ".");
                    } else {
                        showResult("Client ID: " + client.getId()
                                + "\nName: " + client.getName()
                                + "\nPricing tier: " + client.getTier());
                    }
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof IllegalArgumentException) {
                        showResult(cause.getMessage());
                    } else {
                        showResult("Client lookup failed. Try again.");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showResult("Client lookup interrupted.");
                } finally {
                    clientId.setEnabled(true);
                    lookupButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showResult(String message) {
        result.setText(message);
        result.setCaretPosition(0);
    }
}
