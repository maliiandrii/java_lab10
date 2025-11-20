import java.io.*;
import java.text.MessageFormat;
import java.util.*;

class SimpleLogger {
    private final String name;
    private final Level level;
    private final PrintWriter fileWriter;

    public enum Level { DEBUG, INFO, WARN, ERROR }

    public SimpleLogger(String name, Level level, String logFilePath) {
        this.name = name;
        this.level = level;
        PrintWriter fw = null;
        try {
            fw = new PrintWriter(new FileWriter(logFilePath, true));
        } catch (IOException e) {
            System.err.println("Failed to create log file: " + logFilePath);
        }
        this.fileWriter = fw;
    }

    private void log(Level lvl, String message) {
        if (lvl.ordinal() >= this.level.ordinal()) {
            String timestamp = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String record = String.format("[%s] [%s] %s: %s", timestamp, lvl, name, message);
            System.out.println(record);
            if (fileWriter != null) {
                fileWriter.println(record);
                fileWriter.flush();
            }
        }
    }

    public void debug(String msg) { log(Level.DEBUG, msg); }
    public void info(String msg)  { log(Level.INFO,  msg); }
    public void warn(String msg)  { log(Level.WARN,  msg); }
    public void error(String msg) { log(Level.ERROR, msg); }

    public void close() {
        if (fileWriter != null) fileWriter.close();
    }
}

public class Encryption {
    private static ResourceBundle messages;
    private static SimpleLogger logger;

    public static void main(String[] args) {
        logger = new SimpleLogger("EncryptionApp", SimpleLogger.Level.INFO, "app.log");

        selectLanguage();

        Scanner scanner = new Scanner(System.in);

        logger.info(messages.getString("menu.title"));

        System.out.println(messages.getString("menu.enter.input"));
        String inputFile = scanner.nextLine();
        if (inputFile.isEmpty()) {
            logger.warn("Input file path is empty");
            System.out.println(messages.getString("menu.error.io").replace("{0}", "Input path is empty"));
            return;
        }

        System.out.println(messages.getString("menu.enter.encrypted"));
        String encryptedFile = scanner.nextLine();
        if (encryptedFile.isEmpty()) {
            logger.warn("Encrypted file path is empty");
            System.out.println(messages.getString("menu.error.io").replace("{0}", "Encrypted path is empty"));
            return;
        }

        System.out.println(messages.getString("menu.enter.decrypted"));
        String decryptedFile = scanner.nextLine();
        if (decryptedFile.isEmpty()) {
            logger.warn("Decrypted file path is empty");
            System.out.println(messages.getString("menu.error.io").replace("{0}", "Decrypted path is empty"));
            return;
        }

        System.out.println(messages.getString("menu.enter.key"));
        String keyStr = scanner.nextLine();
        if (keyStr.isEmpty()) {
            logger.error(messages.getString("menu.error.empty.key"));
            System.out.println(messages.getString("menu.error.empty.key"));
            logger.close();
            return;
        }

        char key = keyStr.charAt(0);
        logger.debug("Key selected: '" + key + "'");

        try {
            encrypt(inputFile, encryptedFile, key);
            logger.info(messages.getString("menu.file.encrypted"));
            System.out.println(messages.getString("menu.file.encrypted"));

            decrypt(encryptedFile, decryptedFile, key);
            logger.info(messages.getString("menu.file.decrypted"));
            System.out.println(messages.getString("menu.file.decrypted"));

        } catch (IOException e) {
            String errorMsg = MessageFormat.format(messages.getString("menu.error.io"), e.getMessage());
            logger.error(errorMsg);
            System.out.println(errorMsg);
        } finally {
            logger.close();
        }
    }

    private static void selectLanguage() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Select language (1 - English, 2 - Ukrainian):");
        String choice = scanner.nextLine().trim();

        String lang;
        switch (choice) {
            case "1":
                lang = "en";
                break;
            case "2":
                lang = "uk";
                break;
            default:
                logger.warn("Invalid language choice. Defaulting to English.");
                lang = "en";
        }

        Locale locale = new Locale(lang);
        messages = ResourceBundle.getBundle("location.messages", locale);
        logger.info(MessageFormat.format(messages.getString("menu.language.selected"), lang));
    }

    private static void encrypt(String inputFile, String outputFile, char key) throws IOException {
        try (InputStream in = new FileInputStream(inputFile);
             OutputStream out = new FileOutputStream(outputFile);
             EncryptFilterOutputStream encryptOut = new EncryptFilterOutputStream(out, key)) {

            logger.debug("Starting encryption: " + inputFile + " -> " + outputFile);
            int b;
            while ((b = in.read()) != -1) {
                encryptOut.write(b);
            }
            logger.debug("Encryption completed.");
        }
    }

    private static void decrypt(String inputFile, String outputFile, char key) throws IOException {
        try (DecryptFilterInputStream decryptIn = new DecryptFilterInputStream(new FileInputStream(inputFile), key);
             OutputStream out = new FileOutputStream(outputFile)) {

            logger.debug("Starting decryption: " + inputFile + " -> " + outputFile);
            int b;
            while ((b = decryptIn.read()) != -1) {
                out.write(b);
            }
            logger.debug("Decryption completed.");
        }
    }
}

class EncryptFilterOutputStream extends FilterOutputStream {
    private int key;

    public EncryptFilterOutputStream(OutputStream out, char key) {
        super(out);
        this.key = (int) key;
    }

    @Override
    public void write(int b) throws IOException {
        super.write(b + key);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        for (int i = 0; i < len; i++) {
            write(b[off + i]);
        }
    }
}

class DecryptFilterInputStream extends FilterInputStream {
    private int key;

    public DecryptFilterInputStream(InputStream in, char key) {
        super(in);
        this.key = (int) key;
    }

    @Override
    public int read() throws IOException {
        int b = super.read();
        if (b == -1) {
            return -1;
        }
        return b - key;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        int bytesRead = super.read(b, off, len);
        if (bytesRead == -1) {
            return -1;
        }
        for (int i = 0; i < bytesRead; i++) {
            b[off + i] = (byte) (b[off + i] - key);
        }
        return bytesRead;
    }
}