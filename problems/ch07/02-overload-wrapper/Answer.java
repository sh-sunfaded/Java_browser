import java.util.Scanner;

public class Main {
    static void describe(int x) {
        System.out.println("int: " + x + " (2倍は" + (x * 2) + ")");
    }

    static void describe(double x) {
        System.out.println("double: " + x + " (半分は" + (x / 2) + ")");
    }

    static void describe(boolean b) {
        System.out.println("boolean: " + b + " (否定は" + !b + ")");
    }

    static void describe(String s) {
        System.out.println("String: " + s + " (長さ" + s.length() + ")");
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNext()) {
            String word = sc.next();
            if (word.matches("-?\\d+")) {
                describe(Integer.parseInt(word));
            } else if (word.matches("-?\\d+\\.\\d+")) {
                describe(Double.parseDouble(word));
            } else if (word.equals("true") || word.equals("false")) {
                describe(Boolean.parseBoolean(word));
            } else {
                describe(word);
            }
        }
    }
}
