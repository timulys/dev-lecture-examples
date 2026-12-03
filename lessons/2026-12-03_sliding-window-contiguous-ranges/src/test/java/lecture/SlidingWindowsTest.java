package lecture;

import java.util.Arrays;

public final class SlidingWindowsTest {
    public static void main(String[] args) {
        int[] week = {2, 4, 3, 5, 2};
        expectArray(new long[]{9, 12, 10}, SlidingWindows.fixedNaive(week, 3));
        expectArray(new long[]{9, 12, 10}, SlidingWindows.fixedRolling(week, 3));
        expectArray(new long[]{2, 4, 3, 5, 2}, SlidingWindows.fixedRolling(week, 1));
        expectArray(new long[]{16}, SlidingWindows.fixedRolling(week, week.length));
        expectArray(new long[]{1, 7}, SlidingWindows.fixedRolling(new int[]{3, -2, 9}, 2));
        expectArray(new long[]{4_294_967_294L},
                SlidingWindows.fixedRolling(new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE}, 2));
        expectThrows(() -> SlidingWindows.fixedRolling(week, 0));
        expectThrows(() -> SlidingWindows.fixedNaive(week, 6));
        expectThrows(() -> SlidingWindows.fixedRolling(new int[]{}, 1));
        expectArray(new long[]{2, 4, 3, 5, 2}, Arrays.stream(week).asLongStream().toArray());

        int[] orders = {2, 3, 1, 2, 4, 3};
        expectInt(2, SlidingWindows.shortestByShrinking(orders, 7));
        expectInt(0, SlidingWindows.shortestByShrinking(orders, 16));
        expectInt(0, SlidingWindows.shortestByShrinking(new int[]{}, 7));
        expectInt(1, SlidingWindows.shortestByShrinking(new int[]{7}, 7));
        expectInt(2, SlidingWindows.shortestByShrinking(new int[]{1, 6, 3}, 8));
        expectInt(1, SlidingWindows.shortestByShrinking(new int[]{0, 7, 0, 0}, 7));
        int[] prefixLengths = {0, 0, 0, 4, 3, 2};
        for (int i = 0; i < orders.length; i++) {
            int[] prefix = Arrays.copyOf(orders, i + 1);
            expectInt(prefixLengths[i], SlidingWindows.shortestByShrinking(prefix, 7));
        }

        int[] changes = {-2, 5};
        expectInt(0, SlidingWindows.shortestByShrinking(changes, 5)); // Outside the contract.
        expectInt(1, SlidingWindows.shortestExhaustive(changes, 5));
        expectInt(0, SlidingWindows.shortestExhaustive(changes, 6));
        expectInt(1, SlidingWindows.shortestExhaustive(new int[]{3, -2, 9}, 5));

        int fixedComparisons = 0;
        for (int size = 1; size <= 5; size++) {
            for (int encoding = 0; encoding < configurations(size, 5); encoding++) {
                int[] values = decode(size, encoding, 5, -2);
                for (int length = 1; length <= size; length++) {
                    expectArray(SlidingWindows.fixedNaive(values, length),
                            SlidingWindows.fixedRolling(values, length));
                    fixedComparisons++;
                }
            }
        }

        int shortestComparisons = 0;
        for (int size = 0; size <= 6; size++) {
            for (int encoding = 0; encoding < configurations(size, 4); encoding++) {
                int[] values = decode(size, encoding, 4, 0);
                int total = Arrays.stream(values).sum();
                for (int target = 1; target <= total + 2; target++) {
                    expectInt(SlidingWindows.shortestExhaustive(values, target),
                            SlidingWindows.shortestByShrinking(values, target));
                    shortestComparisons++;
                }
            }
        }
        System.out.println("고정 길이 대조: " + fixedComparisons + "건");
        System.out.println("최소 길이 대조: " + shortestComparisons + "건");
        System.out.println("수업 결과와 입력 경계 검증 통과");
    }

    private static int configurations(int size, int base) {
        int count = 1;
        for (int i = 0; i < size; i++) {
            count *= base;
        }
        return count;
    }

    private static int[] decode(int size, int encoding, int base, int start) {
        int[] values = new int[size];
        for (int i = 0; i < size; i++) {
            values[i] = start + encoding % base;
            encoding /= base;
        }
        return values;
    }

    private static void expectArray(long[] expected, long[] actual) {
        if (!Arrays.equals(expected, actual)) {
            throw new AssertionError(Arrays.toString(expected) + " != " + Arrays.toString(actual));
        }
    }

    private static void expectInt(int expected, int actual) {
        if (expected != actual) {
            throw new AssertionError(expected + " != " + actual);
        }
    }

    private static void expectThrows(Runnable run) {
        try {
            run.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("잘못된 구간 길이가 거절되지 않았습니다.");
    }
}
