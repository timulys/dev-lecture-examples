package lecture;

import java.util.ArrayList;
import java.util.List;

public final class TypeRulesTest {

    public static void main(String[] args) {
        String[] names = {"민지", "준호"};
        Object[] slots = names;
        try {
            slots[0] = 7;
            throw new AssertionError("ArrayStoreException이 필요합니다.");
        } catch (ArrayStoreException expected) {
            equal("민지", names[0]);
        }
        slots[0] = "수진";
        equal("수진", names[0]);
        slots[0] = null;
        equal(null, names[0]);

        Object[] mixed = new Object[2];
        mixed[0] = "민지";
        mixed[1] = 7;
        equal("민지", mixed[0]);
        equal(7, mixed[1]);

        equal(5.0, TypeRules.sum(List.of(2, 3)));
        equal(4.0, TypeRules.sum(List.of(1.5, 2.5)));
        equal(0.0, TypeRules.sum(List.of()));

        List<? extends Number> view = new ArrayList<Integer>(List.of(7));
        view.add(null);
        equal(2, view.size());
        equal(null, view.get(1));

        List<Number> numbers = new ArrayList<>(List.of(1.5));
        List<Object> objects = new ArrayList<>(List.of("메모"));
        TypeRules.appendSample(numbers);
        TypeRules.appendSample(objects);
        equal(List.of(1.5, 3), numbers);
        equal(List.of("메모", 3), objects);
        List<? super Integer> targetView = objects;
        Object first = targetView.get(0);
        equal("메모", first);

        List<Integer> source = List.of(2, 3);
        List<Number> target = new ArrayList<>(List.of(1.5));
        TypeRules.appendAll(source, target);
        equal(List.of(2, 3), source);
        equal(List.of(1.5, 2, 3), target);
        TypeRules.appendAll(List.<Integer>of(), target);
        equal(List.of(1.5, 2, 3), target);
        System.out.println("실행 결과와 실패 후 상태 검사 통과");
    }

    private static void equal(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("기대: " + expected + ", 실제: " + actual);
        }
    }
}
