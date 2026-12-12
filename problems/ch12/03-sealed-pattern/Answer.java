import java.util.Scanner;

sealed interface Shape permits Circle, Square, Rectangle {}

record Circle(double r) implements Shape {}

record Square(double side) implements Shape {}

record Rectangle(double w, double h) implements Shape {}

public class Main {
    static String describe(Shape s) {
        if (s instanceof Circle c) {
            return String.format("円 (半径 %.1f): %.2f", c.r(), Math.PI * c.r() * c.r());
        } else if (s instanceof Square sq) {
            return String.format("正方形 (一辺 %.1f): %.2f", sq.side(), sq.side() * sq.side());
        } else if (s instanceof Rectangle r && r.w() == r.h()) {
            return String.format("長方形 (%.1f x %.1f): %.2f ※正方形と同じ", r.w(), r.h(), r.w() * r.h());
        } else if (s instanceof Rectangle r) {
            return String.format("長方形 (%.1f x %.1f): %.2f", r.w(), r.h(), r.w() * r.h());
        }
        throw new IllegalArgumentException("未知の図形");
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNext()) {
            String kind = sc.next();
            Shape s = switch (kind) {
                case "circle" -> new Circle(sc.nextDouble());
                case "square" -> new Square(sc.nextDouble());
                default -> new Rectangle(sc.nextDouble(), sc.nextDouble());
            };
            System.out.println(describe(s));
        }
    }
}
