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

class Manager extends Employee {
    private int base;

    Manager(String name, int base) {
        super(name);
        this.base = base;
    }

    @Override String role() { return "部長"; }
    @Override int salary() { return base + 50000; }
}

class Engineer extends Employee {
    private int base;
    private int overtime;

    Engineer(String name, int base, int overtime) {
        super(name);
        this.base = base;
        this.overtime = overtime;
    }

    @Override String role() { return "技術者"; }
    @Override int salary() { return base + overtime * 2000; }
}

class PartTimer extends Employee {
    private int hours;

    PartTimer(String name, int hours) {
        super(name);
        this.hours = hours;
    }

    @Override String role() { return "パート"; }
    @Override int salary() { return hours * 1200; }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<Employee> list = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            switch (kind) {
                case "manager":
                    list.add(new Manager(sc.next(), sc.nextInt()));
                    break;
                case "engineer":
                    list.add(new Engineer(sc.next(), sc.nextInt(), sc.nextInt()));
                    break;
                case "part":
                    list.add(new PartTimer(sc.next(), sc.nextInt()));
                    break;
            }
        }
        int total = 0;
        for (Employee e : list) {
            System.out.println(e.name + "(" + e.role() + "): " + e.salary() + "円");
            total += e.salary();
        }
        System.out.println("総額: " + total + "円");
    }
}
