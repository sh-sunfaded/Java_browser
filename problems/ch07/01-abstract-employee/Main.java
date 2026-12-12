import java.util.ArrayList;
import java.util.Scanner;

abstract class Employee {
    protected String name;

    Employee(String name) {
        this.name = name;
    }

    abstract String role();
    abstract int salary();
}

// TODO: Manager, Engineer, PartTimer を作る

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Employee> list = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            // TODO
        }
        // TODO: 給与と総額を表示する
    }
}
