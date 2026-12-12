import java.util.ArrayList;
import java.util.Scanner;

interface Shape {
    String name();
    double area();
}

class Rectangle implements Shape {
    private double width;
    private double height;

    Rectangle(double width, double height) {
        this.width = width;
        this.height = height;
    }

    public String name() { return "長方形"; }
    public double area() { return width * height; }
}

class Circle implements Shape {
    private double radius;

    Circle(double radius) {
        this.radius = radius;
    }

    public String name() { return "円"; }
    public double area() { return radius * radius * Math.PI; }
}

class Triangle implements Shape {
    private double base;
    private double height;

    Triangle(double base, double height) {
        this.base = base;
        this.height = height;
    }

    public String name() { return "三角形"; }
    public double area() { return base * height / 2; }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Shape> shapes = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            if (kind.equals("rect")) {
                shapes.add(new Rectangle(sc.nextDouble(), sc.nextDouble()));
            } else if (kind.equals("circle")) {
                shapes.add(new Circle(sc.nextDouble()));
            } else if (kind.equals("tri")) {
                shapes.add(new Triangle(sc.nextDouble(), sc.nextDouble()));
            }
        }
        double total = 0;
        for (Shape s : shapes) {
            System.out.printf("%s: %.2f%n", s.name(), s.area());
            total += s.area();
        }
        System.out.printf("合計: %.2f%n", total);
    }
}
