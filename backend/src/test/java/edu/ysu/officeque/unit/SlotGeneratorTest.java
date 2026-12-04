package edu.ysu.officeque.unit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import edu.ysu.officeque.policy.SlotGenerator;
import edu.ysu.officeque.policy.SlotGenerator.Block;
import edu.ysu.officeque.policy.SlotGenerator.Busy;
import org.junit.jupiter.api.Test;

class SlotGeneratorTest {
    private final SlotGenerator generator = new SlotGenerator();
    private final LocalDate day = LocalDate.of(2026, 12, 1);
    private final LocalDateTime before = LocalDateTime.of(2026, 11, 30, 9, 0);
    private final Block twoHours = new Block(LocalTime.of(14, 0), LocalTime.of(16, 0), "IN_PERSON", "Example Hall 322");

    @Test
    void twoHourBlockGivesFourThirtyMinuteSlots() {
        var slots = generator.generate(day, List.of(twoHours), List.of(), 30, before);
        assertEquals(4, slots.size());
        assertTrue(slots.stream().allMatch(SlotGenerator.Slot::available));
        assertEquals(LocalDateTime.of(2026, 12, 1, 15, 30), slots.get(3).start());
    }

    @Test
    void bookedAndPastSlotsAreUnavailable() {
        var busy = List.of(new Busy(day.atTime(14, 30), day.atTime(15, 0)));
        var slots = generator.generate(day, List.of(twoHours), busy, 30, day.atTime(14, 10));
        assertFalse(slots.get(0).available(), "14:00 is already in the past");
        assertFalse(slots.get(1).available(), "14:30 is booked");
        assertTrue(slots.get(2).available());
    }

    @Test
    void invalidSlotLengthRejected() {
        assertThrows(IllegalArgumentException.class, () -> generator.generate(day, List.of(twoHours), List.of(), 5, before));
    }
}
