package com.bsptp.server.entity;

public final class Enums {

    private Enums() {
    }

    public enum UserRole {
        USER,
        ADMIN
    }

    public enum UserStatus {
        PENDING,
        APPROVED,
        REJECTED,
        FROZEN
    }

    public enum QuestionType {
        SINGLE,
        MULTIPLE,
        TRUE_FALSE,
        FILL_IN,
        SHORT_ANSWER
    }
}
