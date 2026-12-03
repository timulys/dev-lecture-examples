package lecture;

import java.util.Arrays;

public final class WindowLesson {
    private WindowLesson() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("preview, fixed, variable, negative 중 하나를 지정하세요.");
        }

        switch (args[0]) {
            case "preview" -> preview();
            case "fixed" -> fixed();
            case "variable" -> variable();
            case "negative" -> negative();
            default -> throw new IllegalArgumentException("알 수 없는 실행 모드: " + args[0]);
        }
    }

    private static void preview() {
        // slide:preview_start
        int[] orders = {2, 4, 3, 5, 2};
        int days = 3;
        long[] totals = SlidingWindows.fixedRolling(orders, days);
        System.out.println("사흘 합계: " + Arrays.toString(totals));
        // slide:preview_end
    }

    private static void fixed() {
        int[] orders = {2, 4, 3, 5, 2};
        int days = 3;
        long[] repeated = SlidingWindows.fixedNaive(orders, days);
        long[] rolling = SlidingWindows.fixedRolling(orders, days);
        System.out.println("매번 더한 합계: " + Arrays.toString(repeated));
        System.out.println("갱신한 합계: " + Arrays.toString(rolling));
        System.out.println("매번 읽은 칸 수: " + ((long) repeated.length * days));
        System.out.println("갱신하며 읽은 칸 수: " + (days + 2L * (rolling.length - 1)));
    }

    private static void variable() {
        int[] orders = {2, 3, 1, 2, 4, 3};
        long target = 7;
        int length = SlidingWindows.shortestByShrinking(orders, target);
        System.out.println("주문 수: " + Arrays.toString(orders));
        System.out.println("목표 합: " + target);
        System.out.println("가장 짧은 구간의 길이: " + length);
    }

    private static void negative() {
        // slide:negative_start
        int[] changes = {-2, 5};
        long target = 5;
        // 조건 밖 입력으로 축소 규칙의 한계를 확인합니다.
        int shrunk = SlidingWindows.shortestByShrinking(changes, target);
        int exhaustive = SlidingWindows.shortestExhaustive(changes, target);
        System.out.println("목표를 채운 뒤 축소: " + shrunk);
        System.out.println("모든 구간을 검사하는 방식: " + exhaustive);
        // slide:negative_end
    }
}
