package com.guilu.TaskConfig.TaskLog;

import com.guilu.Event.TaskExecutionEvent;
import com.guilu.EventPublisher.AbstractEventPublisher;
import com.guilu.domain.DispatchScheduledTask;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.aop.support.AopUtils;

import java.time.LocalDateTime;
import java.util.Set;

@Slf4j
@Aspect
public class ScheduledTaskLogPublisher {
    @Around("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    public Object afterToPublisher(ProceedingJoinPoint point) throws Throwable {
        Object target = point.getTarget();
        String methodName = point.getSignature().getName();
        if (isExcluded(target, methodName)) {
            return point.proceed();
        }
        LocalDateTime start = LocalDateTime.now();
        Throwable throwable = null;
        Object proceed = null;
        try {
            proceed = point.proceed();
        } catch (Throwable e) {
            throwable = e;
            // 原样抛出，避免改变业务异常类型
            throw e;
        } finally {
            try {
                String taskId = AopUtils.getTargetClass(target).getSimpleName() + "#" + methodName;
                TaskExecutionEvent event = new TaskExecutionEvent(
                        this,
                        new DispatchScheduledTask(taskId, null, null, null),
                        target, methodName, proceed, throwable, start, LocalDateTime.now());
                AbstractEventPublisher.publishEvent(event);
            } catch (Throwable t) {
                // 记录失败不能覆盖任务本身的执行结果
                log.error("发布 Spring 调度任务执行事件失败: {}#{}", target.getClass().getName(), methodName, t);
            }
        }
        return proceed;
    }

    /**
     * 内部高频任务与记录组件本身不参与执行记录，避免每次写库/自激循环。
     */
    private static final Set<String> EXCLUDED =
            Set.of("com.guilu.instance.InstanceManager#scanInstance",
                    "com.guilu.Listener.TPConfigListener#refreshInstanceAndSnapshot",
                    "com.guilu.TaskConfig.TaskLog.TaskExecutionLog#toPublishRecord");
    private boolean isExcluded(Object target, String methodName) {
        Class<?> targetClass = AopUtils.getTargetClass(target);
        String className = targetClass.getName();
        if (className.startsWith("com.guilu.TaskConfig.TaskLog")) {
            return true;
        }
        return EXCLUDED.contains(className + "#" + methodName);
    }
}
