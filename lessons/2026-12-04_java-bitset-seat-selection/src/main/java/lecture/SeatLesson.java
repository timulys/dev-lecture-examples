package lecture;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SeatLesson {
    static final int SEAT_COUNT = 8;
    static final int LEFT_AISLE = 0;
    static final int RIGHT_AISLE = 7;

    private SeatLesson() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("preview, basics, filter, release, scale 중 하나를 선택하세요.");
        }
        switch (args[0]) {
            case "preview" -> preview();
            case "basics" -> basics();
            case "filter" -> filter();
            case "release" -> release();
            case "scale" -> scale();
            default -> throw new IllegalArgumentException("알 수 없는 예제: " + args[0]);
        }
    }

    private static void preview() {
        BitSet open = SeatBits.openSeats(SEAT_COUNT, bookedSeats());
        BitSet matches = SeatBits.selectAisle(open, aisleSeats());
        System.out.println("빈 통로석: " + labels(matches));
    }

    private static void basics() {
        BitSet booked = new BitSet(8);
        System.out.println("처음 0번 비트: " + booked.get(0));
        booked.set(0);
        System.out.println("예약 표시 후: " + booked.get(0));
        booked.clear(0);
        System.out.println("표시를 지운 뒤: " + booked.get(0));
    }

    private static void filter() {
        BitSet aisle = aisleSeats();
        BitSet openForInPlace = SeatBits.openSeats(SEAT_COUNT, bookedSeats());
        System.out.println("처음 빈자리: " + labels(openForInPlace));
        SeatBits.selectAisleInPlace(openForInPlace, aisle);
        System.out.println("직접 AND를 한 빈자리 목록: " + labels(openForInPlace));

        BitSet open = SeatBits.openSeats(SEAT_COUNT, bookedSeats());
        BitSet matches = SeatBits.selectAisle(open, aisle);
        System.out.println("복사본의 빈 통로석: " + labels(matches));
        System.out.println("그대로 남은 빈자리: " + labels(open));
    }

    private static void release() {
        BitSet booked = bookedSeats();
        BitSet aisle = aisleSeats();

        booked.clear(LEFT_AISLE);
        BitSet openAfterRelease = SeatBits.openSeats(SEAT_COUNT, booked);
        BitSet matches = SeatBits.selectAisle(openAfterRelease, aisle);
        System.out.println("A1 예약 취소 후: " + labels(matches));

        booked.set(LEFT_AISLE);
        booked.set(RIGHT_AISLE);
        BitSet openAfterBooking = SeatBits.openSeats(SEAT_COUNT, booked);
        BitSet noMatch = SeatBits.selectAisle(openAfterBooking, aisle);
        System.out.println("두 통로석 예약 후: " + labels(noMatch));
        System.out.println("다음 후보 인덱스: " + noMatch.nextSetBit(0));
    }

    private static void scale() {
        BitSet occupied = new BitSet(8);
        occupied.set(0);
        occupied.set(7);
        printMetrics("자리 번호 0, 7", occupied);

        occupied.set(70);
        printMetrics("자리 번호 70도 켠 뒤", occupied);
        occupied.clear(70);
        printMetrics("자리 번호 70을 끈 뒤", occupied);

        BitSet sparse = new BitSet(0);
        sparse.set(5);
        sparse.set(1_000_000);
        printMetrics("멀리 떨어진 번호 두 개", sparse);

        Set<Integer> ids = new HashSet<>();
        ids.add(5);
        ids.add(1_000_000);
        System.out.println("HashSet의 원소 수: " + ids.size());
        System.out.println("번호 1000000이 있는가: " + ids.contains(1_000_000));
    }

    private static void printMetrics(String label, BitSet values) {
        System.out.printf("%s: 개수 %d, 논리 길이 %d, 내부 비트 용량 %d%n",
                label, values.cardinality(), values.length(), values.size());
    }

    static BitSet bookedSeats() {
        BitSet booked = new BitSet(SEAT_COUNT);
        booked.set(0);
        booked.set(3);
        booked.set(5);
        return booked;
    }

    static BitSet aisleSeats() {
        BitSet aisle = new BitSet(SEAT_COUNT);
        aisle.set(LEFT_AISLE);
        aisle.set(RIGHT_AISLE);
        return aisle;
    }

    static List<String> labels(BitSet seats) {
        List<String> labels = new ArrayList<>();
        for (int index = seats.nextSetBit(0); index >= 0 && index < SEAT_COUNT;
             index = seats.nextSetBit(index + 1)) {
            labels.add("A" + (index + 1));
        }
        return labels;
    }
}
