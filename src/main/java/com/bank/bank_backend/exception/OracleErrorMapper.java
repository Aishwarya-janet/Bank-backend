package com.bank.bank_backend.exception;

import org.springframework.http.HttpStatus;

import java.sql.SQLException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The stored procedures raise ORA-20001 ... ORA-20999 with a readable message
 * (see the error-code list at the top of 03_procedures.sql). This class finds such an
 * error inside a Spring exception and converts it to an HTTP status + message.
 */
public final class OracleErrorMapper {

    public record Mapped(HttpStatus status, String message) {}

    private static final Pattern ORA_MESSAGE = Pattern.compile("ORA-\\d{5}:\\s*([^\\n]*)");

    private OracleErrorMapper() {}

    public static Optional<Mapped> map(Throwable error) {
        for (Throwable cur = error; cur != null; cur = cur.getCause()) {
            if (cur instanceof SQLException sql && sql.getErrorCode() >= 20000 && sql.getErrorCode() <= 20999) {
                return Optional.of(new Mapped(statusFor(sql.getErrorCode()), cleanMessage(sql.getMessage())));
            }
        }
        return Optional.empty();
    }

    private static HttpStatus statusFor(int code) {
        return switch (code) {
            case 20001, 20028                                 -> HttpStatus.NOT_FOUND;            // not found
            case 20015, 20025                                 -> HttpStatus.FORBIDDEN;            // not yours / not allowed
            case 20003, 20010, 20016, 20017, 20019            -> HttpStatus.CONFLICT;             // wrong state / duplicate
            case 20004, 20005, 20007, 20009, 20013, 20014     -> HttpStatus.UNPROCESSABLE_ENTITY; // business rule failed
            default                                           -> HttpStatus.BAD_REQUEST;          // bad input
        };
    }

    private static String cleanMessage(String raw) {
        if (raw == null) return "Request could not be completed.";
        Matcher m = ORA_MESSAGE.matcher(raw);
        return m.find() ? m.group(1).trim() : raw;
    }
}