package com.satmis.user;

import com.satmis.auth.SecureTokens;
import com.satmis.common.ApiException;
import com.satmis.common.ErrorCode;
import com.satmis.common.PhoneNumbers;
import com.satmis.common.RetryLaterException;
import com.satmis.sms.SmsSender;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(PhoneVerificationProperties.class)
public class PhoneVerificationService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int CODE_BOUND = 1_000_000;
    private static final String PHONE_IN_USE_MESSAGE = "Bu telefon numarası başka bir hesapta doğrulanmış";

    private final UserRepository userRepository;
    private final PhoneVerificationCodeRepository codeRepository;
    private final PhoneVerificationProperties properties;
    // Absent while phone verification is off and no provider is configured
    private final ObjectProvider<SmsSender> smsSender;

    // The SMS goes out last: when the provider fails, the exception rolls back the counters with the request
    @Transactional
    public void sendCode(Long userId) {
        requireEnabled();
        User user = findUser(userId);
        requireVerifiablePhone(user);
        Instant now = Instant.now();
        PhoneVerificationCode code = codeRepository.findByUserId(userId).orElseGet(PhoneVerificationCode::new);
        requireSendAllowed(code, now);
        String rawCode = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(CODE_BOUND));
        recordSend(code, user, rawCode, now);
        codeRepository.save(code);
        smsSender.getObject().send(user.getPhone(), "satmis.com doğrulama kodunuz: " + rawCode + ". Kod "
                + properties.codeTtl().toMinutes() + " dakika geçerlidir, kimseyle paylaşmayın.");
    }

    // Wrong guesses must stay counted although the request fails
    @Transactional(noRollbackFor = ApiException.class)
    public void confirm(Long userId, String rawCode) {
        requireEnabled();
        User user = findUser(userId);
        requireNotVerified(user);
        Instant now = Instant.now();
        PhoneVerificationCode code = codeRepository.findByUserId(userId)
                .filter(found -> isUsable(found, user, now))
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.PHONE_CODE_EXPIRED,
                        "Kodun süresi doldu ya da kod geçersiz, yeni kod isteyin"));
        if (!matches(code, rawCode)) {
            throw wrongCode(code);
        }
        if (userRepository.existsByPhoneAndPhoneVerifiedTrue(user.getPhone())) {
            throw new ApiException(HttpStatus.CONFLICT, PHONE_IN_USE_MESSAGE);
        }
        user.setPhoneVerified(true);
        // The row stays so the resend limits keep counting; the code itself must not work twice
        code.setExpiresAt(now);
    }

    private void requireEnabled() {
        if (!properties.enabled()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "Telefon doğrulama şu anda kullanılmıyor");
        }
    }

    private void requireVerifiablePhone(User user) {
        requireNotVerified(user);
        if (!PhoneNumbers.isNormalizedMobile(user.getPhone())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.PHONE_REQUIRED,
                    "Doğrulama için profilinize geçerli bir cep telefonu numarası girin");
        }
        // Checked before sending, so no SMS is paid for a number that cannot be verified anyway
        if (userRepository.existsByPhoneAndPhoneVerifiedTrue(user.getPhone())) {
            throw new ApiException(HttpStatus.CONFLICT, PHONE_IN_USE_MESSAGE);
        }
    }

    private static void requireNotVerified(User user) {
        if (user.isPhoneVerified()) {
            throw new ApiException(HttpStatus.CONFLICT, "Telefon numaranız zaten doğrulanmış");
        }
    }

    private void requireSendAllowed(PhoneVerificationCode code, Instant now) {
        if (code.getId() == null) {
            return;
        }
        Instant cooldownEnd = code.getLastSentAt().plus(properties.resendCooldown());
        if (now.isBefore(cooldownEnd)) {
            long seconds = secondsUntil(now, cooldownEnd);
            throw new RetryLaterException(seconds, "Yeni kod istemek için " + seconds + " saniye bekleyin");
        }
        Instant windowEnd = code.getWindowStartedAt().plus(properties.sendWindow());
        if (now.isBefore(windowEnd) && code.getSendsInWindow() >= properties.maxSendsPerWindow()) {
            throw new RetryLaterException(secondsUntil(now, windowEnd),
                    "Kod gönderme sınırına ulaştınız, daha sonra tekrar deneyin");
        }
    }

    private void recordSend(PhoneVerificationCode code, User user, String rawCode, Instant now) {
        boolean windowOver = code.getId() == null || !now.isBefore(code.getWindowStartedAt().plus(properties.sendWindow()));
        if (windowOver) {
            code.setWindowStartedAt(now);
            code.setSendsInWindow(1);
        } else {
            code.setSendsInWindow(code.getSendsInWindow() + 1);
        }
        code.setUser(user);
        code.setPhone(user.getPhone());
        code.setCodeHash(SecureTokens.hash(rawCode));
        code.setExpiresAt(now.plus(properties.codeTtl()));
        code.setFailedAttempts(0);
        code.setLastSentAt(now);
    }

    // A code sent to an earlier number does not verify the number the user has now
    private boolean isUsable(PhoneVerificationCode code, User user, Instant now) {
        return code.getPhone().equals(user.getPhone())
                && now.isBefore(code.getExpiresAt())
                && code.getFailedAttempts() < properties.maxFailedAttempts();
    }

    // Constant-time comparison, so response timing does not tell how many characters matched
    private static boolean matches(PhoneVerificationCode code, String rawCode) {
        return MessageDigest.isEqual(SecureTokens.hash(rawCode).getBytes(StandardCharsets.US_ASCII),
                code.getCodeHash().getBytes(StandardCharsets.US_ASCII));
    }

    private ApiException wrongCode(PhoneVerificationCode code) {
        code.setFailedAttempts(code.getFailedAttempts() + 1);
        int remaining = properties.maxFailedAttempts() - code.getFailedAttempts();
        if (remaining == 0) {
            return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.PHONE_CODE_EXPIRED,
                    "Çok fazla hatalı deneme yaptınız, yeni kod isteyin");
        }
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.PHONE_CODE_INVALID,
                "Kod hatalı, " + remaining + " deneme hakkınız kaldı");
    }

    // Rounded up, so a client waiting exactly this long is never a second early
    private static long secondsUntil(Instant now, Instant end) {
        Duration wait = Duration.between(now, end);
        return wait.toSeconds() + (wait.toNanosPart() > 0 ? 1 : 0);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kullanıcı bulunamadı"));
    }
}
