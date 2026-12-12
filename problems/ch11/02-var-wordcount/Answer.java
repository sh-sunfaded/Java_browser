import java.util.Scanner;
import java.util.TreeMap;

public class Main {
    public static void main(String[] args) {
        var sc = new Scanner(System.in);
        var counts = new TreeMap<String, Integer>();
        while (sc.hasNext()) {
            var w = sc.next().toLowerCase();
            counts.put(w, counts.getOrDefault(w, 0) + 1);
        }
        for (var e : counts.entrySet()) {
            System.out.println(e.getKey() + ": " + e.getValue());
        }
    }
}
