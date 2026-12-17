package com.ontoserv.testconfig;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.File;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(RequiresDocker.DockerAvailabilityCondition.class)
public @interface RequiresDocker {

    class DockerAvailabilityCondition implements ExecutionCondition {
        private static final Boolean DOCKER_AVAILABLE = checkDocker();

        private static boolean checkDocker() {
            // Check for docker socket
            if (new File("/var/run/docker.sock").exists()) return true;
            // Check for colima socket
            if (new File(System.getProperty("user.home") + "/.colima/default/docker.sock").exists()) return true;
            // Check if docker command is available
            try {
                Process p = new ProcessBuilder("docker", "info").start();
                return p.waitFor() == 0;
            } catch (Exception e) {
                return false;
            }
        }

        @Override
        public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
            if (DOCKER_AVAILABLE) {
                return ConditionEvaluationResult.enabled("Docker is available");
            }
            return ConditionEvaluationResult.disabled("Docker not available — skipping integration test");
        }
    }
}
