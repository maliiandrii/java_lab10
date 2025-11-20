import java.lang.reflect.Field;
import java.util.Scanner;

public class Reflection {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        String s1 = "Hello";
        System.out.println("=== Literal string ===");
        System.out.println("Before: \"" + s1 + "\"");
        try {
            mutateString(s1, "World");
        } catch (Exception e) {
            System.err.println("Mutation failed: " + e.getMessage());
            return;
        }
        System.out.println("After:  \"" + s1 + "\"");
        System.out.println();

        System.out.print("Enter original string: ");
        String s2 = scanner.nextLine();
        System.out.print("Enter new value: ");
        String newVal = scanner.nextLine();

        System.out.println("Before: \"" + s2 + "\"");
        try {
            mutateString(s2, newVal);
        } catch (Exception e) {
            System.err.println("Mutation failed: " + e.getMessage());
            return;
        }
        System.out.println("After:  \"" + s2 + "\"");
    }

    private static void mutateString(String str, String newValue) throws Exception {
        Field valueField = String.class.getDeclaredField("value");
        valueField.setAccessible(true);

        Object value = valueField.get(str);

        if (value instanceof char[]) {
            char[] internalChars = (char[]) value;
            char[] newChars = newValue.toCharArray();

            for (int i = 0; i < internalChars.length; i++) {
                internalChars[i] = (i < newChars.length) ? newChars[i] : '\0';
            }

            try {
                Field hashField = String.class.getDeclaredField("hash");
                hashField.setAccessible(true);
                hashField.setInt(str, 0);
            } catch (NoSuchFieldException ignored) {}

        } else if (value instanceof byte[]) {
            byte[] internalBytes = (byte[]) value;

            Field coderField = String.class.getDeclaredField("coder");
            coderField.setAccessible(true);
            byte coder = coderField.getByte(str);

            byte[] newBytes;
            if (coder == 0) {
                newBytes = new byte[newValue.length()];
                for (int i = 0; i < newValue.length(); i++) {
                    char c = newValue.charAt(i);
                    newBytes[i] = (c <= 0xFF) ? (byte) c : (byte) '?';
                }
            } else {
                newBytes = new byte[newValue.length() * 2];
                for (int i = 0; i < newValue.length(); i++) {
                    char c = newValue.charAt(i);
                    newBytes[i * 2] = (byte) (c >>> 8);
                    newBytes[i * 2 + 1] = (byte) c;
                }
            }

            for (int i = 0; i < internalBytes.length; i++) {
                internalBytes[i] = (i < newBytes.length) ? newBytes[i] : 0;
            }

            try {
                Field hashField = String.class.getDeclaredField("hash");
                hashField.setAccessible(true);
                hashField.setInt(str, 0);
            } catch (NoSuchFieldException ignored) {}
        } else {
            throw new IllegalStateException("Unsupported String.value type");
        }
    }
}