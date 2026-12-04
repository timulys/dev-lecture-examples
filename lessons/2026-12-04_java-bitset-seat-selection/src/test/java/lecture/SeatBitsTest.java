package lecture;

import java.util.BitSet;
import java.util.List;
import java.util.Set;

public final class SeatBitsTest {
    public static void main(String[] args) {
        basicOperations();
        seatSelection();
        compareAllBookingPatterns();
        checkLogicalLength();
        System.out.println("좌석 상태, 복사, 예외와 예약 조합 256개 검증 통과");
    }

    private static void basicOperations() {
        BitSet booked = new BitSet(8);
        require(!booked.get(0) && !booked.get(8), "비어 있는 비트");
        booked.set(0);
        require(booked.get(0), "예약 표시");
        booked.clear(0);
        require(!booked.get(0), "예약 표시 해제");

        booked.set(0, 8);
        require(booked.cardinality() == 8 && booked.get(7) && !booked.get(8),
                "범위는 시작 포함, 끝 제외");
        BitSet before = (BitSet) booked.clone();
        try {
            booked.set(-1);
            throw new AssertionError("음수 인덱스를 허용했습니다.");
        } catch (IndexOutOfBoundsException expected) {
            require(booked.equals(before), "잘못된 입력 뒤 같은 비트");
        }
    }

    private static void seatSelection() {
        BitSet booked = SeatLesson.bookedSeats();
        BitSet aisle = SeatLesson.aisleSeats();
        BitSet open = SeatBits.openSeats(8, booked);
        BitSet matches = SeatBits.selectAisle(open, aisle);
        require(SeatLesson.labels(open).equals(List.of("A2", "A3", "A5", "A7", "A8")),
                "원본 빈자리 유지");
        require(SeatLesson.labels(matches).equals(List.of("A8")), "유일한 빈 통로석");
        require(aisle.equals(bits(0, 7)), "AND 인수 유지");
        require(booked.equals(bits(0, 3, 5)), "예약 원본 유지");

        BitSet direct = SeatBits.selectAisleInPlace(open, aisle);
        require(direct == open && open.equals(bits(7)), "직접 AND는 수신 객체를 바꿈");
        booked.clear(0);
        matches = SeatBits.selectAisle(SeatBits.openSeats(8, booked), aisle);
        require(SeatLesson.labels(matches).equals(List.of("A1", "A8")), "취소 이후 두 자리");
        booked.set(0);
        booked.set(7);
        matches = SeatBits.selectAisle(SeatBits.openSeats(8, booked), aisle);
        require(matches.isEmpty() && matches.nextSetBit(0) == -1, "빈 통로석 없음");
        require(SeatBits.openSeats(0, new BitSet()).isEmpty(), "좌석이 없는 입력");
    }

    private static void compareAllBookingPatterns() {
        BitSet aisle = SeatLesson.aisleSeats();
        for (int pattern = 0; pattern < 256; pattern++) {
            BitSet booked = BitSet.valueOf(new long[] {pattern});
            BitSet open = SeatBits.openSeats(8, booked);
            BitSet actual = SeatBits.selectAisle(open, aisle);
            for (int seat = 0; seat < 8; seat++) {
                boolean expectedOpen = (pattern & (1 << seat)) == 0;
                require(open.get(seat) == expectedOpen && !open.get(8), "빈자리 대조");
                boolean expected = expectedOpen && (seat == 0 || seat == 7);
                require(actual.get(seat) == expected && !actual.get(8), "통로석 대조");
            }
            require(SeatBits.selectAisleInPlace(open, aisle).equals(actual),
                    "직접 AND와 복사 AND의 검색 결과 일치");
        }
    }

    private static void checkLogicalLength() {
        BitSet values = bits(0, 7);
        require(values.cardinality() == 2 && values.length() == 8, "기본 길이");
        values.set(70);
        require(values.cardinality() == 3 && values.length() == 71, "높은 비트");
        values.clear(70);
        require(values.cardinality() == 2 && values.length() == 8, "해제 후 길이");
        values.clear();
        require(values.length() == 0 && values.cardinality() == 0, "빈 집합 길이");

        BitSet sparse = bits(5, 1_000_000);
        require(sparse.length() == 1_000_001 && sparse.cardinality() == 2,
                "떨어진 두 번호");
        require(Set.of(5, 1_000_000).stream().allMatch(sparse::get), "정수 키와 같은 결과");
    }

    private static BitSet bits(int... indexes) {
        BitSet result = new BitSet();
        for (int index : indexes) {
            result.set(index);
        }
        return result;
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new AssertionError(reason);
        }
    }
}
