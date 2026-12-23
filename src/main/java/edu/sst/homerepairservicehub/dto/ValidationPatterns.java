package edu.sst.homerepairservicehub.dto;

/** Shared regular expressions for optional (PATCH) fields. */
public final class ValidationPatterns {

    /** At least one non-whitespace character. A null value is not checked by @Pattern. */
    public static final String NOT_BLANK = "(?s).*\\S.*";

    private ValidationPatterns() {
    }
}
