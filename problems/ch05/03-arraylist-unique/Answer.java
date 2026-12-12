import java.util.ArrayList;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<String> words = new ArrayList<>();
        while (true) {
            String w = sc.next();
            if (w.equals("END")) {
                break;
            }
            if (!words.contains(w)) {
                words.add(w);
            }
        }

        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(w);
        }
        System.out.println("単語: " + (words.isEmpty() ? "(なし)" : sb.toString()));
        System.out.println("種類: " + words.size());
    }
}
