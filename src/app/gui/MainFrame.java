package app.gui;

import app.AuthService;
import app.ClientLookupService;
import domain.OperationalOrder;

import java.awt.BorderLayout;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class MainFrame extends JFrame {
    public MainFrame(Supplier<OperationalOrder> readOrder) {
        super("LogiCore | Sample Data");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new OrderPanel(readOrder));
        pack();
        setLocationRelativeTo(null);
    }

    public MainFrame(AuthService auth, ClientLookupService lookup) {
        super("LogiCore | Shared Access");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new LoginPanel(auth, session -> showSession(lookup, session)));
        pack();
        setLocationRelativeTo(null);
    }

    private void showSession(ClientLookupService lookup, AuthService.Session session) {
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(new JLabel("Signed in as " + session.employeeName() + " (" + session.role() + ")"),
                BorderLayout.PAGE_START);
        if (session.role() == ClientLookupService.REQUIRED_ROLE) {
            content.add(new ClientLookupPanel(lookup, session), BorderLayout.CENTER);
        } else {
            content.add(new JLabel("Client lookup is available to Office employees."), BorderLayout.CENTER);
        }
        setContentPane(content);
        pack();
    }
}
