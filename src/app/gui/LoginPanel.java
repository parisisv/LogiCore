package app.gui;

import app.AuthService;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

final class LoginPanel extends JPanel {
    private final AuthService auth;
    private final Consumer<AuthService.Session> onSignIn;
    private final JTextField username = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22);
    private final JButton signInButton = new JButton("Sign in");
    private final JLabel status = new JLabel(" ");

    LoginPanel(AuthService auth, Consumer<AuthService.Session> onSignIn) {
        super(new BorderLayout(8, 8));
        this.auth = auth;
        this.onSignIn = onSignIn;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setLabelFor(username);
        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setLabelFor(password);
        JPanel fields = new JPanel(new GridLayout(2, 1, 0, 4));
        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 4));
        labels.add(usernameLabel);
        labels.add(passwordLabel);
        fields.add(username);
        fields.add(password);
        JPanel form = new JPanel(new BorderLayout(8, 0));
        form.add(labels, BorderLayout.LINE_START);
        form.add(fields, BorderLayout.CENTER);

        signInButton.addActionListener(event -> signIn());
        password.addActionListener(event -> signInButton.doClick());
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.add(status, BorderLayout.CENTER);
        footer.add(signInButton, BorderLayout.LINE_END);
        add(form, BorderLayout.CENTER);
        add(footer, BorderLayout.PAGE_END);
    }

    private void signIn() {
        String enteredUsername = username.getText();
        char[] enteredPassword = password.getPassword();
        password.setText("");
        username.setEnabled(false);
        password.setEnabled(false);
        signInButton.setEnabled(false);
        status.setText("Signing in...");

        new SwingWorker<AuthService.Session, Void>() {
            @Override
            protected AuthService.Session doInBackground() throws SQLException {
                try {
                    return auth.signIn(enteredUsername, enteredPassword);
                } finally {
                    Arrays.fill(enteredPassword, '\0');
                }
            }

            @Override
            protected void done() {
                try {
                    onSignIn.accept(get());
                    return;
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof IllegalArgumentException) {
                        status.setText("Sign-in denied.");
                    } else if (cause instanceof SQLException) {
                        status.setText("Shared sign-in is unavailable.");
                    } else {
                        status.setText("Sign-in failed.");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Sign-in interrupted.");
                }
                username.setEnabled(true);
                password.setEnabled(true);
                signInButton.setEnabled(true);
                password.requestFocusInWindow();
            }
        }.execute();
    }
}
