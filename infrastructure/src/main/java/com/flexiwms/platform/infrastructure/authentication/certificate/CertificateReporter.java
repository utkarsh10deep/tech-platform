package com.flexiwms.platform.infrastructure.authentication.certificate;

public interface CertificateReporter {

    void reportNoCertificatesFound(String keystorePath);

    void reportInvalidCertificate(String keystorePath, String validity, String certSummary);

    void reportExpiringVerySoonCertificate(String keystorePath, long daysToExpire, String certSummary);

    void reportExpiringSoonCertificate(String keystorePath, long daysToExpire, String certSummary);

    void reportValidCertificate(String keystorePath, long daysToExpire, String certSummary);

    void reportUnableToDetermineValidity(String keystorePath);

    void reportCertificateFileRegistered(String registrant, String certFilePath);

    void reportCertificateFilePreviouslyRegistered(String registrant, String certFilePath);

    void reportUnableToCheckKeystore(String certFilePath, String registrant, Exception e);
}
