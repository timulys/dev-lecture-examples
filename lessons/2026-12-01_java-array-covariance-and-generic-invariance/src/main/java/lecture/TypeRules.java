package lecture;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class TypeRules {

    private TypeRules() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("array | read | write | copy");
        }
        switch (args[0]) {
            case "array" -> showArrays();
            case "read" -> showRead();
            case "write" -> showWrite();
            case "copy" -> showCopy();
            default -> throw new IllegalArgumentException(args[0]);
        }
    }

    static void showArrays() {
        // slide:array_start
        String[] names = {"민지", "준호"};
        Object[] slots = names;

        try {
            slots[0] = 7;
        } catch (ArrayStoreException failure) {
            System.out.println("저장 실패: " + failure.getClass().getSimpleName());
        }
        System.out.println("원래 배열: " + Arrays.toString(names));
        // slide:array_end

        // slide:object_start
        Object[] mixed = new Object[2];
        mixed[0] = "민지";
        mixed[1] = 7;
        System.out.println("객체 배열: " + Arrays.toString(mixed));
        // slide:object_end
    }

    // slide:sum_start
    static double sum(List<? extends Number> source) {
        double total = 0;
        for (Number value : source) {
            total += value.doubleValue();
        }
        return total;
    }
    // slide:sum_end

    static void showRead() {
        // slide:read_start
        List<Integer> counts = List.of(2, 3);
        List<Double> weights = List.of(1.5, 2.5);
        System.out.println("정수 합계: " + sum(counts));
        System.out.println("실수 합계: " + sum(weights));
        // slide:read_end
    }

    // slide:write_method_start
    static void appendSample(List<? super Integer> target) {
        target.add(3);
    }
    // slide:write_method_end

    static void showWrite() {
        // slide:write_start
        List<Number> numbers = new ArrayList<>(List.of(1.5));
        List<Object> objects = new ArrayList<>(List.of("메모"));
        appendSample(numbers);
        appendSample(objects);
        System.out.println("숫자 목록: " + numbers);
        System.out.println("객체 목록: " + objects);
        // slide:write_end
    }

    // slide:copy_method_start
    static <T> void appendAll(
            List<? extends T> source, List<? super T> target) {
        for (T value : source) {
            target.add(value);
        }
    }
    // slide:copy_method_end

    static void showCopy() {
        // slide:copy_start
        List<Integer> source = List.of(2, 3);
        List<Number> target = new ArrayList<>(List.of(1.5));
        appendAll(source, target);
        System.out.println("원본: " + source);
        System.out.println("받는 목록: " + target);
        // slide:copy_end
    }
}
