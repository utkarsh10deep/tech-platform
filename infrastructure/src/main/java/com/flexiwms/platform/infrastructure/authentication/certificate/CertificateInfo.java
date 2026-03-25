package com.flexiwms.platform.infrastructure.authentication.certificate;

import javax.security.auth.x500.X500Principal;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

record CertificateInfo(String alias, X500Principal subject, Instant notBefore, Instant notAfter) {

    CertificateInfo {
        Objects.requireNonNull(alias);
        Objects.requireNonNull(subject);
        Objects.requireNonNull(notBefore);
        Objects.requireNonNull(notAfter);

        if (!notBefore.isBefore(notAfter)) {
            throw new IllegalArgumentException("notBefore is not less than notAfter");
        }
    }

    private static final Pattern COMMON_NAME_PATTERN = Pattern.compile("CN=([^,]*)");

    String commonName() {
        final var matcher = COMMON_NAME_PATTERN.matcher(subject.getName());
        return matcher.find() ? matcher.group(1) : subject.getName();
    }

    String toSummaryString() {
        return "Certificate: " + commonName() +
                ", Valid From: " + notBefore +
                ", Expires: " + notAfter;
    }

    long daysToExpire(Instant from) {
        long diffInMillis = notAfter.toEpochMilli() - from.toEpochMilli();
        return TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
    }
}
