package com.amit.supportagent.util;

import com.amit.supportagent.exception.InvalidPaginationException;

public final class PaginationValidator {

    private static final int MAX_PAGE_SIZE = 50;

    private PaginationValidator() {
    }

    public static void validate(int page, int size) {

        if (page < 0) {
            throw new InvalidPaginationException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPaginationException(
                    "Page size must be between 1 and 50");
        }
    }
}