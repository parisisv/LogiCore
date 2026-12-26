package app.gui;

import domain.OperationalOrder;

import java.util.function.Supplier;
import javax.swing.JFrame;

public final class MainFrame extends JFrame {
    public MainFrame(Supplier<OperationalOrder> readOrder) {
        super("LogiCore | Sample Data");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(new OrderPanel(readOrder));
        pack();
        setLocationRelativeTo(null);
    }
}
