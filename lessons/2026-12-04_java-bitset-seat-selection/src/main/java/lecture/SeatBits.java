package lecture;

import java.util.BitSet;

final class SeatBits {
    private SeatBits() {
    }

    static BitSet openSeats(int seatCount, BitSet booked) {
        BitSet open = new BitSet(seatCount);
        open.set(0, seatCount);
        open.andNot(booked);
        return open;
    }

    static BitSet selectAisleInPlace(BitSet open, BitSet aisle) {
        open.and(aisle);
        return open;
    }

    static BitSet selectAisle(BitSet open, BitSet aisle) {
        BitSet matches = (BitSet) open.clone();
        matches.and(aisle);
        return matches;
    }
}
