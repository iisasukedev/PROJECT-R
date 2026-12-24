import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class DecryptNote {

    static final String PASSWORD = "ChangeThisSecretPassword123!";

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java DecryptNote <path-to-encrypted-note>");
            return;
        }

        try {
            Path path = Paths.get(args[0]);
            byte[] encryptedBytes = Files.readAllBytes(path);
            byte[] decryptedBytes = AesUtil.decrypt(encryptedBytes, PASSWORD);
            String content = new String(decryptedBytes, StandardCharsets.UTF_8);

            System.out.println("Decrypted content of: " + path);
            System.out.println("----------------------------------------");
            System.out.println(content);
        } catch (Exception e) {
            System.out.println("Failed to decrypt file: " + e.getMessage());
        }
    }
}