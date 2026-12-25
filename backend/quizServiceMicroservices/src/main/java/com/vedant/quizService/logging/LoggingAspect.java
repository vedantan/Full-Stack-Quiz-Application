package com.vedant.quizService.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Logs every controller and service call through SLF4J (the correlation ID and user come from the MDC,
 * see CorrelationIdFilter). INFO: method name and duration. DEBUG: arguments and return values.
 * Failures are logged once, at the method that threw them first, with the exception type.
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Around("execution(* com.vedant.quizService.controller..*(..)) || execution(* com.vedant.quizService.service..*(..))")
    public Object logCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().toShortString();
        if (LOG_VALUES && log.isDebugEnabled()) {
            log.debug("-> {} args={}", method, java.util.Arrays.toString(joinPoint.getArgs()));
        }
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            long ms = (System.nanoTime() - start) / 1_000_000;
            if (LOG_VALUES && log.isDebugEnabled()) {
                log.debug("<- {} {} ms result={}", method, ms, result);
            } else {
                log.info("<- {} {} ms", method, ms);
            }
            return result;
        } catch (Throwable ex) {
            long ms = (System.nanoTime() - start) / 1_000_000;
            log.warn("x  {} failed after {} ms: {}: {}", method, ms, ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }
    }

    private static final boolean LOG_VALUES = true;
}
