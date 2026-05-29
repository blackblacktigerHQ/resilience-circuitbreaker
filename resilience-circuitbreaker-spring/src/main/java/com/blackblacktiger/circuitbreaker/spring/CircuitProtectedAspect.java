package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerDecision;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolutionContext;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolver;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotationUtils;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Arrays;

/**
 * AOP aspect that routes annotated methods through resource-level circuit breakers.
 */
@Aspect
public class CircuitProtectedAspect {

    private final CircuitBreakerRegistry registry;
    private final CircuitBreakerConfigRepository configRepository;
    private final ResourceKeyResolver resourceKeyResolver;

    public CircuitProtectedAspect(
            CircuitBreakerRegistry registry,
            CircuitBreakerConfigRepository configRepository,
            ResourceKeyResolver resourceKeyResolver) {
        this.registry = registry;
        this.configRepository = configRepository;
        this.resourceKeyResolver = resourceKeyResolver;
    }

    @Around("@annotation(com.blackblacktiger.circuitbreaker.spring.CircuitProtected)")
    public Object aroundCircuitProtected(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        CircuitProtected annotation = AnnotationUtils.findAnnotation(method, CircuitProtected.class);
        if (annotation == null) {
            return joinPoint.proceed();
        }

        ResourceKey resourceKey = resourceKeyResolver.resolve(new ResourceKeyResolutionContext(
                method,
                joinPoint.getArgs(),
                signature.getParameterNames(),
                annotation.resourceType(),
                annotation.resourceId(),
                annotation.tenantId()));

        CircuitBreakerConfig baseConfig = configRepository.getConfig(resourceKey);
        CircuitBreakerConfig effectiveConfig = baseConfig.toBuilder()
                .resourceKey(resourceKey)
                .mode(annotation.mode())
                .build();

        CircuitBreaker circuitBreaker = new ModeOverridingCircuitBreaker(registry.get(resourceKey), annotation.mode());
        CircuitBreakerDecision decision = circuitBreaker.tryAcquirePermission();

        if (!decision.isAllowed()) {
            return invokeFallback(joinPoint, annotation, decision.reason(), new CircuitBreakerOpenException(resourceKey, decision.reason()));
        }

        if (decision.isDryRunWouldBlock() && effectiveConfig.mode() == CircuitBreakerMode.DRY_RUN) {
            return proceedAndRecord(joinPoint, circuitBreaker);
        }

        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            circuitBreaker.recordSuccess(Duration.ofNanos(System.nanoTime() - start));
            return result;
        } catch (Throwable ex) {
            circuitBreaker.recordFailure(ex, Duration.ofNanos(System.nanoTime() - start));
            if (effectiveConfig.mode() == CircuitBreakerMode.LIVE
                    && circuitBreaker.currentState() == com.blackblacktiger.circuitbreaker.core.CircuitBreakerState.OPEN
                    && !annotation.fallbackMethod().isBlank()) {
                return invokeFallback(joinPoint, annotation, ex.getMessage(), ex);
            }
            throw ex;
        }
    }

    private Object proceedAndRecord(ProceedingJoinPoint joinPoint, CircuitBreaker circuitBreaker) throws Throwable {
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            circuitBreaker.recordSuccess(Duration.ofNanos(System.nanoTime() - start));
            return result;
        } catch (Throwable ex) {
            circuitBreaker.recordFailure(ex, Duration.ofNanos(System.nanoTime() - start));
            throw ex;
        }
    }

    private Object invokeFallback(
            ProceedingJoinPoint joinPoint,
            CircuitProtected annotation,
            String reason,
            Throwable cause) throws Throwable {
        String fallbackMethodName = annotation.fallbackMethod();
        if (fallbackMethodName == null || fallbackMethodName.isBlank()) {
            if (cause instanceof CircuitBreakerOpenException open) {
                throw open;
            }
            throw cause;
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Object target = joinPoint.getTarget();
        Class<?>[] parameterTypes = signature.getParameterTypes();
        Class<?>[] fallbackParameterTypes = Arrays.copyOf(parameterTypes, parameterTypes.length + 1);
        fallbackParameterTypes[fallbackParameterTypes.length - 1] = Throwable.class;

        Method fallback = resolveFallbackMethod(target, fallbackMethodName, fallbackParameterTypes);
        Object[] fallbackArgs = Arrays.copyOf(joinPoint.getArgs(), joinPoint.getArgs().length + 1);
        fallbackArgs[fallbackArgs.length - 1] = cause;
        return fallback.invoke(target, fallbackArgs);
    }

    private static Method resolveFallbackMethod(
            Object target,
            String fallbackMethodName,
            Class<?>[] fallbackParameterTypes) throws NoSuchMethodException {
        Class<?> targetClass = AopUtils.getTargetClass(target);
        try {
            return targetClass.getMethod(fallbackMethodName, fallbackParameterTypes);
        } catch (NoSuchMethodException ignored) {
            return targetClass.getDeclaredMethod(fallbackMethodName, fallbackParameterTypes);
        }
    }
}
