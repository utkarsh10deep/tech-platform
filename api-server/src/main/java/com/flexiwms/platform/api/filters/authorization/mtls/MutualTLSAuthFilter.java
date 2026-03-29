package com.flexiwms.platform.api.filters.authorization.mtls;

import com.flexiwms.platform.api.filters.AuthenticateFilter;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang.ArrayUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.glassfish.jersey.server.ContainerRequest;

import javax.annotation.Priority;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.PreMatching;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Priority(Priorities.AUTHORIZATION)
@PreMatching
public class MutualTLSAuthFilter extends AuthenticateFilter {

    private static final String X509_CERTIFICATE_ATTRIBUTE = "javax.servlet.request.X509Certificate";
    private static final Pattern COMMON_NAME_PATTERN = Pattern.compile("CN=([^,]+)");
    private static final Logger log = LogManager.getLogger(MutualTLSAuthFilter.class);

    private final List<String> allowedDomains;

    public MutualTLSAuthFilter(final List<String> allowedDomains) {
        this.allowedDomains = allowedDomains;
    }

    @Override
    public boolean authenticate(final ContainerRequestContext context) {
        final var certificateChain = (X509Certificate[]) ((ContainerRequest) context.getRequest()).getProperty(X509_CERTIFICATE_ATTRIBUTE);
        if (ArrayUtils.isEmpty(certificateChain) || certificateChain[0] == null) {
            log.error("No certificate chain found");
            return false;
        }

        try {
            final var clientCert = certificateChain[0];
            final var alternateNames = extractAlternateNames(clientCert);
            final var subjectName = extractSubjectName(clientCert);
            return wildcardMatch(Stream.concat(subjectName, alternateNames));
        } catch (final CertificateParsingException ex) {
            log.error("Failed to parse client certificate", ex);
            return false;
        }
    }

    private Stream<String> extractAlternateNames(final X509Certificate certificate) throws CertificateParsingException {
        final var subjectAlternativeNames = certificate.getSubjectAlternativeNames();
        if (subjectAlternativeNames == null) {
            return Stream.empty();
        }
        return subjectAlternativeNames
                .stream()
                .map((List<?> list) -> list.get(1))
                .filter(x -> !Objects.isNull(x))
                .map(Object::toString);
    }

    private Stream<String> extractSubjectName(final X509Certificate certificate) {
        final var subject = certificate.getSubjectDN().getName();
        final var matcher = COMMON_NAME_PATTERN.matcher(subject);
        final var subjectName = matcher.find() ? matcher.group(1) : null;
        return Stream.of(subjectName).filter(x -> !Objects.isNull(x));
    }

    boolean wildcardMatch(final Stream<String> names) {
        return names
                .anyMatch(name ->
                        allowedDomains
                                .stream()
                                .anyMatch(allowedDomain -> FilenameUtils.wildcardMatch(name, allowedDomain)));
    }
}
