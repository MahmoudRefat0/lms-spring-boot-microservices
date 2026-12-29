package com.route.lms.certificate.service;

import com.route.lms.certificate.dto.CertificateResponse;
import com.route.lms.certificate.entity.Certificate;
import com.route.lms.certificate.event.CertificateIssued;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.common.error.ApiException;
import com.route.lms.enrollment.entity.Enrollment;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final VerificationCodeGenerator codeGenerator;
    private final ApplicationEventPublisher eventPublisher;

    // MANDATORY: works only inside the transaction that closes the cohort.
    @Transactional(propagation = Propagation.MANDATORY)
    public void issue(Enrollment enrollment) {
        Certificate certificate = Certificate.builder()
                .enrollment(enrollment)
                .verificationCode(uniqueCode())
                .finalGrade(enrollment.getFinalGrade())
                .build();
        certificateRepository.save(certificate);
        eventPublisher.publishEvent(new CertificateIssued(
                enrollment.getStudent().getFullName(),
                enrollment.getCohort().getCourse().getTitle(),
                certificate.getVerificationCode()));
    }

    @Transactional(readOnly = true)
    public CertificateResponse verify(String code) {
        return certificateRepository.findByVerificationCode(code.toUpperCase(Locale.ROOT))
                .map(CertificateResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CERTIFICATE_NOT_FOUND",
                        "No certificate has this code"));
    }

    private String uniqueCode() {
        String code = codeGenerator.generate();
        while (certificateRepository.existsByVerificationCode(code)) {
            code = codeGenerator.generate();
        }
        return code;
    }
}
