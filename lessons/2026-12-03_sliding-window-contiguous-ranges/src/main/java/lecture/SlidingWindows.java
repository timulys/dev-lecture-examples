package lecture;

final class SlidingWindows {
    private SlidingWindows() {
    }

    // slide:fixed_naive_start
    static long[] fixedNaive(int[] values, int length) {
        checkLength(values, length);
        long[] totals = new long[values.length - length + 1];
        for (int left = 0; left < totals.length; left++) {
            long sum = 0;
            for (int offset = 0; offset < length; offset++) {
                sum += values[left + offset];
            }
            totals[left] = sum;
        }
        return totals;
    }
    // slide:fixed_naive_end

    // slide:fixed_rolling_start
    static long[] fixedRolling(int[] values, int length) {
        checkLength(values, length);
        long[] totals = new long[values.length - length + 1];
        long sum = 0;
        for (int i = 0; i < length; i++) {
            sum += values[i];
        }
        totals[0] = sum;
        for (int right = length; right < values.length; right++) {
            sum -= values[right - length];
            sum += values[right];
            totals[right - length + 1] = sum;
        }
        return totals;
    }
    // slide:fixed_rolling_end

    // The shrink rule requires non-negative elements and a positive target.
    // The negative demonstration deliberately bypasses that input contract.
    // slide:shortest_positive_start
    static int shortestByShrinking(int[] values, long target) {
        int best = 0;
        int left = 0;
        long sum = 0;
        for (int right = 0; right < values.length; right++) {
            sum += values[right];
            while (sum >= target) {
                int length = right - left + 1;
                if (best == 0 || length < best) {
                    best = length;
                }
                sum -= values[left];
                left++;
            }
        }
        return best;
    }
    // slide:shortest_positive_end

    // slide:shortest_signed_start
    static int shortestExhaustive(int[] values, long target) {
        int best = 0;
        for (int left = 0; left < values.length; left++) {
            long sum = 0;
            for (int right = left; right < values.length; right++) {
                sum += values[right];
                int length = right - left + 1;
                if (sum >= target && (best == 0 || length < best)) {
                    best = length;
                }
            }
        }
        return best;
    }
    // slide:shortest_signed_end

    private static void checkLength(int[] values, int length) {
        if (length < 1 || length > values.length) {
            throw new IllegalArgumentException("구간 길이는 1 이상, 배열 길이 이하여야 합니다.");
        }
    }
}
