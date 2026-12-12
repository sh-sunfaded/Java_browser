import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Scanner;

public class Main {
    static String japanese(DayOfWeek d) {
        switch (d) {
            case MONDAY:    return "月";
            case TUESDAY:   return "火";
            case WEDNESDAY: return "水";
            case THURSDAY:  return "木";
            case FRIDAY:    return "金";
            case SATURDAY:  return "土";
            default:        return "日";
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        LocalDate date = LocalDate.parse(sc.next());
        System.out.println("翌日: " + date.plusDays(1));
        System.out.println("1か月後: " + date.plusMonths(1));
        System.out.println("曜日: " + japanese(date.getDayOfWeek()) + "曜日");
        System.out.println(date.isLeapYear() ? "うるう年です" : "うるう年ではありません");
    }
}
