package com.server.TIMS.student.api;

public final class StudentAttendanceDtos {
    private StudentAttendanceDtos() {}

    public record Summary(long present, long absent, long excused, long late) {}
}
