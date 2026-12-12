public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("引数がありません");
            return;
        }
        int sum = 0;
        for (int i = 0; i < args.length; i++) {
            System.out.println("args[" + i + "] = " + args[i]);
            sum += Integer.parseInt(args[i]);
        }
        System.out.println("合計: " + sum);
    }
}
