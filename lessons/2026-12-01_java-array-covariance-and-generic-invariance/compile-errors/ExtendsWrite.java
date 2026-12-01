package lecture;

import java.util.List;

final class ExtendsWrite {
    // slide:extends_error_start
    static void addValue(List<? extends Number> source) {
        source.add(7);
    }
    // slide:extends_error_end
}
