package lecture;

import java.util.List;

final class SuperRead {
    // slide:super_error_start
    static Integer first(List<? super Integer> target) {
        Integer result = target.get(0);
        return result;
    }
    // slide:super_error_end
}
