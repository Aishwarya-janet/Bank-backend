package com.bank.bank_backend.repository;

import com.bank.bank_backend.dto.auth.RegisterRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Types;
import java.util.Map;

/**
 * Calls the Oracle stored procedures from 03_procedures.sql.
 *
 * Each method is its own transaction. The procedures never COMMIT, so the commit happens
 * when the method returns. If a procedure raises ORA-20xxx the transaction rolls back and
 * GlobalExceptionHandler turns the error into a clean HTTP response.
 */
@Repository
@Transactional
public class ProcedureDao {

    public record RegistrationResult(Long customerId, Long userId) {}

    private final SimpleJdbcCall registerCall;
    private final SimpleJdbcCall loginFailureCall;
    private final SimpleJdbcCall loginSuccessCall;
    private final SimpleJdbcCall createResetTokenCall;
    private final SimpleJdbcCall resetPasswordCall;

    public ProcedureDao(JdbcTemplate jdbc) {
        // withoutProcedureColumnMetaDataAccess: we declare the parameters ourselves, in the
        // same order as the PL/SQL signature, so Spring does not have to ask Oracle for them.
        this.registerCall = new SimpleJdbcCall(jdbc)
                .withProcedureName("sp_register_customer")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_username", Types.VARCHAR),
                        new SqlParameter("p_email", Types.VARCHAR),
                        new SqlParameter("p_password_hash", Types.VARCHAR),
                        new SqlParameter("p_first_name", Types.VARCHAR),
                        new SqlParameter("p_last_name", Types.VARCHAR),
                        new SqlParameter("p_phone", Types.VARCHAR),
                        new SqlParameter("p_dob", Types.DATE),
                        new SqlParameter("p_gender", Types.VARCHAR),
                        new SqlParameter("p_address", Types.VARCHAR),
                        new SqlParameter("p_city", Types.VARCHAR),
                        new SqlParameter("p_pincode", Types.VARCHAR),
                        new SqlParameter("p_pan", Types.VARCHAR),
                        new SqlParameter("p_monthly_income", Types.NUMERIC),
                        new SqlParameter("p_branch_id", Types.NUMERIC),
                        new SqlOutParameter("p_customer_id", Types.NUMERIC),
                        new SqlOutParameter("p_user_id", Types.NUMERIC));

        this.loginFailureCall = new SimpleJdbcCall(jdbc)
                .withProcedureName("sp_record_login_failure")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_username", Types.VARCHAR),
                        new SqlOutParameter("p_locked", Types.NUMERIC));

        this.loginSuccessCall = new SimpleJdbcCall(jdbc)
                .withProcedureName("sp_record_login_success")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(new SqlParameter("p_user_id", Types.NUMERIC));

        this.createResetTokenCall = new SimpleJdbcCall(jdbc)
                .withProcedureName("sp_create_reset_token")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_email", Types.VARCHAR),
                        new SqlParameter("p_token_hash", Types.VARCHAR),
                        new SqlParameter("p_validity_minutes", Types.NUMERIC),
                        new SqlOutParameter("p_user_id", Types.NUMERIC));

        this.resetPasswordCall = new SimpleJdbcCall(jdbc)
                .withProcedureName("sp_reset_password")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_token_hash", Types.VARCHAR),
                        new SqlParameter("p_new_password_hash", Types.VARCHAR));
    }

    public RegistrationResult registerCustomer(RegisterRequest r, String passwordHash) {
        Map<String, Object> out = registerCall.execute(new MapSqlParameterSource()
                .addValue("p_username", r.username().trim())
                .addValue("p_email", r.email().trim())
                .addValue("p_password_hash", passwordHash)
                .addValue("p_first_name", r.firstName().trim())
                .addValue("p_last_name", r.lastName().trim())
                .addValue("p_phone", r.phone())
                .addValue("p_dob", Date.valueOf(r.dateOfBirth()))
                .addValue("p_gender", r.gender())
                .addValue("p_address", r.address().trim())
                .addValue("p_city", r.city().trim())
                .addValue("p_pincode", r.pincode())
                .addValue("p_pan", r.panNumber())
                .addValue("p_monthly_income", r.monthlyIncome())
                .addValue("p_branch_id", r.branchId()));
        return new RegistrationResult(toLong(out.get("p_customer_id")), toLong(out.get("p_user_id")));
    }

    /** Returns true when this failure locked the login (5th failed attempt). */
    public boolean recordLoginFailure(String username) {
        Map<String, Object> out = loginFailureCall.execute(new MapSqlParameterSource()
                .addValue("p_username", username));
        Long locked = toLong(out.get("p_locked"));
        return locked != null && locked == 1L;
    }

    public void recordLoginSuccess(Long userId) {
        loginSuccessCall.execute(new MapSqlParameterSource().addValue("p_user_id", userId));
    }

    /** Returns the user id, or null when the email is unknown (the caller must not reveal which). */
    public Long createResetToken(String email, String tokenHash, long l) {
        Map<String, Object> out = createResetTokenCall.execute(new MapSqlParameterSource()
                .addValue("p_email", email)
                .addValue("p_token_hash", tokenHash)
                .addValue("p_validity_minutes", l));
        return toLong(out.get("p_user_id"));
    }

    public void resetPassword(String tokenHash, String newPasswordHash) {
        resetPasswordCall.execute(new MapSqlParameterSource()
                .addValue("p_token_hash", tokenHash)
                .addValue("p_new_password_hash", newPasswordHash));
    }

    private static Long toLong(Object value) {
        return value == null ? null : ((BigDecimal) value).longValue();
    }
}