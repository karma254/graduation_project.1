package cn.tycoding.interceptor;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@Aspect
public class InterfaceTimingAspect {

    private static final Logger log = LoggerFactory.getLogger(InterfaceTimingAspect.class);

    @Pointcut("execution(public * cn.tycoding.controller..*(..)) || execution(public * cn.tycoding.service..*(..))")
    public void coreInterfaces() {
    }

    @Around("coreInterfaces()")
    public Object aroundCoreInterfaces(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        String signature = joinPoint.getSignature().toShortString();
        log.info("ENTER {}", signature);
        try {
            return joinPoint.proceed();
        } finally {
            long cost = System.currentTimeMillis() - start;
            log.info("EXIT {} cost={}ms", signature, cost);
        }
    }
}
