import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        LocalDate start = LocalDate.parse(sc.next());
        LocalDate end = LocalDate.parse(sc.next());

        Period p = Period.between(start, end);
        System.out.println("期間: " + p.getYears() + "年" + p.getMonths() + "か月" + p.getDays() + "日");
        System.out.println("日数: " + ChronoUnit.DAYS.between(start, end) + "日");
    }
}
