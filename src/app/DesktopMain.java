package app;

import app.gui.MainFrame;
import data.ClientRepository;
import data.EmployeeAccountRepository;
import domain.Address;
import domain.AuditLog;
import domain.Client;
import domain.ClientTier;
import domain.Employee;
import domain.EmployeeRole;
import domain.Inventory;
import domain.OperationalOrder;
import domain.OrderRegistrationService;
import domain.Recipient;
import domain.RequestLine;
import domain.Sku;
import domain.StockMovement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;

public final class DesktopMain {
    public static void main(String[] args) {
        if (args.length == 1 && "--shared".equals(args[0])) {
            AuthService auth = new AuthService(new EmployeeAccountRepository());
            ClientLookupService lookup = new ClientLookupService(auth, new ClientRepository());
            SwingUtilities.invokeLater(() -> new MainFrame(auth, lookup).setVisible(true));
            return;
        }

        boolean emptyDemo = args.length == 1 && "--empty-demo".equals(args[0]);
        Supplier<OperationalOrder> readOrder = createDemoOrderLookup(emptyDemo);
        SwingUtilities.invokeLater(() -> new MainFrame(readOrder).setVisible(true));
    }

    private static Supplier<OperationalOrder> createDemoOrderLookup(boolean emptyDemo) {
        Address address = new Address("A01", "10 Industrial Road, North Dock");
        Recipient recipient = new Recipient("R01", "North Distribution", List.of(address));
        Client client = new Client("C01", "Alpha", ClientTier.STANDARD, List.of(recipient));
        Sku sku = new Sku("KB-01", "Z01", true, new BigDecimal("5.55"));
        Employee office = new Employee("E01", EmployeeRole.OFFICE, true);
        Employee warehouse = new Employee("E02", EmployeeRole.WAREHOUSE, true);
        LocalDateTime receiptTime = LocalDate.now().minusDays(1).atTime(9, 0);
        Inventory inventory = new Inventory(List.of(
                new StockMovement(client, sku, 8, "REC-001", receiptTime, warehouse)));
        OrderRegistrationService registration = new OrderRegistrationService(inventory, new AuditLog());

        if (emptyDemo) {
            return () -> registration.findOrderById(office, "O-0001");
        }

        OperationalOrder order = registration.register(office, client, "REF-001", recipient, address,
                LocalDate.now(), List.of(new RequestLine(sku, 4))).getOrder();
        String orderId = order.getId();
        return () -> registration.findOrderById(office, orderId);
    }
}
