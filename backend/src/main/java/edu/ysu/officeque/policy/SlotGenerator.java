package edu.ysu.officeque.policy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Splits a day's published office-hour blocks into bookable slots and marks taken or past ones. */
public class SlotGenerator {
    public record Block(LocalTime start, LocalTime end, String mode, String location) { }
    public record Busy(LocalDateTime start, LocalDateTime end) { }
    public record Slot(LocalDateTime start, LocalDateTime end, boolean available, String mode, String location) { }

    private final AppointmentConflictPolicy conflicts = new AppointmentConflictPolicy();

    public List<Slot> generate(LocalDate date, List<Block> blocks, List<Busy> busy, int minutes, LocalDateTime now) {
        if (minutes < 10 || minutes > 60) {
            throw new IllegalArgumentException("Slot length must be between 10 and 60 minutes");
        }
        List<Slot> slots = new ArrayList<>();
        for (Block block : blocks) {
            LocalDateTime cursor = date.atTime(block.start());
            LocalDateTime blockEnd = date.atTime(block.end());
            while (!cursor.plusMinutes(minutes).isAfter(blockEnd)) {
                LocalDateTime end = cursor.plusMinutes(minutes);
                LocalDateTime s = cursor;
                boolean taken = busy.stream().anyMatch(b -> conflicts.overlaps(s, end, b.start(), b.end()));
                boolean future = s.isAfter(now);
                slots.add(new Slot(s, end, future && !taken, block.mode(), block.location()));
                cursor = end;
            }
        }
        slots.sort((a, b) -> a.start().compareTo(b.start()));
        return slots;
    }
}
