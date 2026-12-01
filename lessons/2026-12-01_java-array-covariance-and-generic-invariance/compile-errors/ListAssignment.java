package lecture;

import java.util.ArrayList;
import java.util.List;

final class ListAssignment {
    static void assign() {
        // slide:list_error_start
        List<String> names = new ArrayList<>(List.of("민지", "준호"));
        List<Object> slots = names;
        // slide:list_error_end
    }
}
