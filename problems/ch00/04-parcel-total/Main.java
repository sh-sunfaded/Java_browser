import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

interface Deliverable {
    int fee();
    String label();
}

// TODO: InvalidParcelException

// TODO: abstract class Parcel implements Deliverable

// TODO: NormalParcel, CoolParcel, ExpressParcel

public class Main {
    // TODO: throws InvalidParcelException を付けて、種類に応じた荷物を返す
    static Deliverable create(String kind, int weight) {
        return null;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Deliverable> accepted = new ArrayList<>();
        while (sc.hasNext()) {
            String kind = sc.next();
            String value = sc.next();
            // TODO
        }
        // TODO: 受付件数と合計を表示する
    }
}
