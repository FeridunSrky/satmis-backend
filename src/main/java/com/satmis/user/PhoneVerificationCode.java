package com.satmis.user;

import com.satmis.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "phone_verification_codes")
@Getter
@Setter
@NoArgsConstructor
public class PhoneVerificationCode extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 20)
    private String phone;

    // SHA-256 hex of the six digits; the code itself only ever exists in the SMS
    @Column(nullable = false, length = 64)
    private String codeHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int failedAttempts;

    @Column(nullable = false)
    private Instant lastSentAt;

    // Start of the period the daily send limit counts in
    @Column(nullable = false)
    private Instant windowStartedAt;

    @Column(nullable = false)
    private int sendsInWindow;

    // Two guesses arriving together would otherwise both count as the same attempt
    @Version
    private Long version;
}
