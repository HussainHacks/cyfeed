package com.example.androidexample;

final class EventAttendance {
    final long count;
    final int capacity;
    final boolean going, cancelled;
    EventAttendance(long count, int capacity, boolean going, boolean cancelled) {
        if (count < 0 || capacity < 0) throw new IllegalArgumentException("Invalid attendance totals");
        this.count = count; this.capacity = capacity; this.going = going; this.cancelled = cancelled;
    }
    boolean canJoin() { return !going && !cancelled && (capacity == 0 || count < capacity); }
    String summary() {
        return count + " attending · " + (capacity == 0 ? "Open capacity" : Math.max(0L, capacity - count) + " spots available")
                + "\n" + (going ? "You are attending" : "You have not RSVPed") + (cancelled ? "\nEvent canceled" : "");
    }
}
