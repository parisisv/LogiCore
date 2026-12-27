package app;

import data.ConnectionFactory;
import data.EmployeeAccountRepository;
import domain.EmployeeRole;

import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class AuthService {
    private static final String HASH_VERSION = "pbkdf2-sha256-v1";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmployeeAccountRepository accounts;

    public AuthService(EmployeeAccountRepository accounts) {
        this.accounts = accounts;
    }

    public Session signIn(String username, char[] password) throws SQLException {
        String login = username == null ? "" : username.strip();
        if (login.isEmpty() || password == null || password.length == 0) {
            throw signInDenied();
        }

        EmployeeAccountRepository.Account account;
        try (Connection connection = ConnectionFactory.open()) {
            account = accounts.findByUsername(connection, login);
        }
        boolean matches = matchesPassword(password, account == null ? null : account.passwordHash());
        if (account == null || !matches || !account.active()) {
            throw signInDenied();
        }
        return new Session(account.id(), account.employeeName(), account.role());
    }

    /**
     * Checks the current account and holds the shared lock for the caller's transaction.
     * Use the same connection for the protected operation.
     */
    public void requirePermission(Connection connection, Session session, EmployeeRole requiredRole)
            throws SQLException {
        if (session == null || !accounts.hasActiveRole(connection, session.employeeId(), requiredRole)) {
            throw new IllegalArgumentException("This action requires an active " + requiredRole + " account.");
        }
    }

    static String hashPassword(char[] password) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Enter a password.");
        }

        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = derive(password, salt);
        try {
            Base64.Encoder encoder = Base64.getEncoder();
            return HASH_VERSION + "$" + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash);
        } finally {
            Arrays.fill(hash, (byte) 0);
        }
    }

    private static boolean matchesPassword(char[] password, String encoded) {
        byte[] salt = new byte[SALT_BYTES];
        byte[] expected = new byte[HASH_BYTES];
        boolean validHash = false;

        if (encoded != null) {
            String[] parts = encoded.split("\\$", -1);
            if (parts.length == 3 && HASH_VERSION.equals(parts[0])) {
                try {
                    Base64.Decoder decoder = Base64.getDecoder();
                    byte[] storedSalt = decoder.decode(parts[1]);
                    byte[] storedHash = decoder.decode(parts[2]);
                    if (storedSalt.length == SALT_BYTES && storedHash.length == HASH_BYTES) {
                        salt = storedSalt;
                        expected = storedHash;
                        validHash = true;
                    }
                } catch (IllegalArgumentException exception) {
                    // A malformed hash is handled as a failed sign-in.
                }
            }
        }

        // Run the same password derivation for unknown accounts.
        byte[] actual = derive(password, salt);
        try {
            boolean equal = MessageDigest.isEqual(expected, actual);
            return validHash && equal;
        } finally {
            Arrays.fill(actual, (byte) 0);
            Arrays.fill(expected, (byte) 0);
        }
    }

    private static byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, HASH_BYTES * Byte.SIZE);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Password verification is unavailable.", exception);
        } finally {
            spec.clearPassword();
        }
    }

    private static IllegalArgumentException signInDenied() {
        return new IllegalArgumentException("Sign-in denied.");
    }

    public static final class Session {
        private final BigInteger employeeId;
        private final String employeeName;
        private final EmployeeRole role;

        private Session(BigInteger employeeId, String employeeName, EmployeeRole role) {
            this.employeeId = employeeId;
            this.employeeName = employeeName;
            this.role = role;
        }

        public BigInteger employeeId() {
            return employeeId;
        }

        public String employeeName() {
            return employeeName;
        }

        public EmployeeRole role() {
            return role;
        }
    }
}
