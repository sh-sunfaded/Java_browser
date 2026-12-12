import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String name = sc.nextLine();
        int age = Integer.parseInt(sc.nextLine());
        String lang = sc.nextLine();
        String json = """
            {
              "name": "%s",
              "age": %d,
              "languages": ["Java", "%s"]
            }
            """.formatted(name, age, lang);
        System.out.print(json);
    }
}
