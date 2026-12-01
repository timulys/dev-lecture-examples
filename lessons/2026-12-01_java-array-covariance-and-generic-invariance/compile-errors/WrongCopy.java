package lecture;

import java.util.ArrayList;
import java.util.List;

final class WrongCopy {
    static void copy() {
        // slide:copy_error_start
        List<Number> source = List.of(1.5, 2);
        List<Integer> target = new ArrayList<>();
        TypeRules.appendAll(source, target);
        // slide:copy_error_end
    }
}
