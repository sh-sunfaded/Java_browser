import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Predicate;

public class Main {
    static String join(List<Integer> list) {
        if (list.isEmpty()) return "(なし)";
        StringBuilder sb = new StringBuilder();
        for (int x : list) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(x);
        }
        return sb.toString();
    }

    static List<Integer> filter(List<Integer> list, Predicate<Integer> p) {
        List<Integer> result = new ArrayList<>();
        for (Integer x : list) {
            if (p.test(x)) {
                result.add(x);
            }
        }
        return result;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Integer> list = new ArrayList<>();
        while (sc.hasNextInt()) {
            list.add(sc.nextInt());
        }

        // 匿名クラス
        Predicate<Integer> even = new Predicate<Integer>() {
            @Override
            public boolean test(Integer x) {
                return x % 2 == 0;
            }
        };
        System.out.println("偶数: " + join(filter(list, even)));

        // ラムダ式
        System.out.println("10以上: " + join(filter(list, x -> x >= 10)));

        list.removeIf(x -> x % 3 == 0);
        System.out.println("3の倍数を除去: " + join(list));
    }
}
