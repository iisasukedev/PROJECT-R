import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

public class NotePopupApp {

    static final String DESTINATION_FOLDER =
            System.getProperty("user.home") + File.separator + "Desktop" + File.separator + "Notes";

    static final String PASSWORD = "ChangeThisSecretPassword123!";

    static final String DB_URL =
            "jdbc:sqlserver://ZIAAAD99\\SQLEXPRESS;databaseName=NotesDB;"
                    + "integratedSecurity=true;encrypt=true;trustServerCertificate=true;";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(NotePopupApp::createAndShowPopup);
    }

    static void createAndShowPopup() {
        JFrame frame = new JFrame("Create a Note");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(340, 220);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel nameLabel = new JLabel("Name:");
        JTextField nameField = new JTextField();
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel emailLabel = new JLabel("Email:");
        JTextField emailField = new JTextField();
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JButton submitButton = new JButton("Submit");
        submitButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        submitButton.setBackground(new Color(76, 175, 80));
        submitButton.setForeground(Color.WHITE);
        submitButton.setFocusPainted(false);

        panel.add(nameLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(nameField);
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(emailLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(emailField);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        panel.add(submitButton);

        submitButton.addActionListener(e -> {
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();

            if (name.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(frame,
                        "Please fill in both Name and Email.",
                        "Missing info", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!email.contains("@") || !email.contains(".")) {
                JOptionPane.showMessageDialog(frame,
                        "Please enter a valid email address.",
                        "Invalid email", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                String content = buildNoteContent(name, email);
                byte[] encryptedBytes = AesUtil.encrypt(content.getBytes(StandardCharsets.UTF_8), PASSWORD);

                Path createdFile = writeEncryptedFile(encryptedBytes);
                Path finalPath = moveFile(createdFile, DESTINATION_FOLDER);

                saveToDatabase(encryptedBytes);

                JOptionPane.showMessageDialog(frame,
                        "Encrypted note saved to:\n" + finalPath
                                + "\n\nAlso saved to the SQL Server database.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                nameField.setText("");
                emailField.setText("");
            } catch (SQLException sqlEx) {
                JOptionPane.showMessageDialog(frame,
                        "The note was encrypted, but saving it to the database failed:\n"
                                + sqlEx.getMessage(),
                        "Database Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame,
                        "Something went wrong:\n" + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        frame.getContentPane().add(panel);
        frame.setVisible(true);
    }

    static String buildNoteContent(String name, String email) {
        return "Name: " + name + "\n"
                + "Email: " + email + "\n"
                + "Created on: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n";
    }

    static Path writeEncryptedFile(byte[] encryptedBytes) throws IOException {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        String filename = "note_" + timestamp + ".enc";
        Path filePath = Paths.get(System.getProperty("user.dir"), filename);
        Files.write(filePath, encryptedBytes);
        return filePath;
    }

    static Path moveFile(Path filePath, String destinationFolder) throws IOException {
        Path destDir = Paths.get(destinationFolder);
        Files.createDirectories(destDir);
        Path newPath = destDir.resolve(filePath.getFileName());
        Files.move(filePath, newPath, StandardCopyOption.REPLACE_EXISTING);
        return newPath;
    }

    static void saveToDatabase(byte[] encryptedBytes) throws SQLException {
        String sql = "INSERT INTO Notes (EncryptedData) VALUES (?)";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBytes(1, encryptedBytes);
            stmt.executeUpdate();
        }
    }
}

class AesUtil {

    static SecretKeySpec deriveKey(String password) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        byte[] key = sha256.digest(password.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }

    static byte[] encrypt(byte[] plainBytes, String password) throws Exception {
        SecretKeySpec key = deriveKey(password);

        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);
        byte[] cipherText = cipher.doFinal(plainBytes);

        byte[] result = new byte[iv.length + cipherText.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(cipherText, 0, result, iv.length, cipherText.length);
        return result;
    }

    static byte[] decrypt(byte[] ivAndCipherText, String password) throws Exception {
        SecretKeySpec key = deriveKey(password);

        byte[] iv = Arrays.copyOfRange(ivAndCipherText, 0, 16);
        byte[] cipherText = Arrays.copyOfRange(ivAndCipherText, 16, ivAndCipherText.length);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);
        return cipher.doFinal(cipherText);
    }
}