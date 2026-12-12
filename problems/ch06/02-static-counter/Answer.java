import java.util.Scanner;

class Ticket {
    static int count = 0;
    int number;
    String name;

    Ticket(String name) {
        count++;
        this.number = count;
        this.name = name;
    }

    static int getCount() {
        return count;
    }
}

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String name = sc.nextLine();
            if (name.isEmpty()) continue;
            Ticket t = new Ticket(name);
            System.out.println("No." + t.number + " " + t.name);
        }
        System.out.println("発行枚数: " + Ticket.getCount());
    }
}
