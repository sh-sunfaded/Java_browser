import java.util.Scanner;

class Rect {
    private int width;
    private int height;

    Rect() {
        this(1, 1);
    }

    Rect(int side) {
        this(side, side);
    }

    Rect(int width, int height) {
        this.width = width;
        this.height = height;
    }

    int area() {
        return width * height;
    }

    String describe() {
        return width + " x " + height + " = " + area();
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] t = line.split(" +");
            Rect r;
            if (t.length == 1) {
                r = new Rect();
            } else if (t.length == 2) {
                r = new Rect(Integer.parseInt(t[1]));
            } else {
                r = new Rect(Integer.parseInt(t[1]), Integer.parseInt(t[2]));
            }
            System.out.println(r.describe());
        }
    }
}
