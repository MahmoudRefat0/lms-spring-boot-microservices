package com.route.lms.common.aspect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.stereotype.Service;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class SlowServiceAspectTest {

    private final SampleService service = proxyWithThreshold(Duration.ofMillis(50));

    @Test
    void logsNameAndDurationOfSlowMethod(CapturedOutput output) {
        assertThat(service.slow("my-secret")).isEqualTo("done");

        assertThat(output).containsPattern("Slow service method: SampleService\\.slow\\(\\.\\.\\) took \\d+ ms");
        assertThat(output).doesNotContain("my-secret");
    }

    @Test
    void doesNotLogFastMethod(CapturedOutput output) {
        service.fast();

        assertThat(output).doesNotContain("Slow service method");
    }

    private static SampleService proxyWithThreshold(Duration threshold) {
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleService());
        factory.setProxyTargetClass(true);
        factory.addAspect(new SlowServiceAspect(threshold));
        return factory.getProxy();
    }

    @Service
    static class SampleService {

        String slow(String secret) {
            try {
                Thread.sleep(80);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return "done";
        }

        void fast() {
        }
    }
}
