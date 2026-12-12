import java.util.Scanner;

public class Main {
    static String stats(int... nums) {
        // TODO
        return "";
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String line = sc.nextLine().trim();
            String[] t = line.isEmpty() ? new String[0] : line.split(" +");
            int[] nums = new int[t.length];
            for (int i = 0; i < t.length; i++) {
                nums[i] = Integer.parseInt(t[i]);
            }
            System.out.println(stats(nums));
        }
        System.out.println(stats(1, 2));
        System.out.println(stats());
    }
}
