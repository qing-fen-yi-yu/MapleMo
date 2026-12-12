package com.guilu.quartz.Job;

import com.guilu.domain.DispatchMFTask;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.quartz.constants.DataKey;
import lombok.extern.slf4j.Slf4j;
import org.quartz.InterruptableJob;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.aop.support.AopUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;

@Slf4j
public abstract class AbstractMfJob implements Job, InterruptableJob {
    private volatile Thread executingThread;

    /**
     * 任务组失败时由 Quartz 调用，用于中断正在执行的业务方法。
     * 业务方法需要自行检查中断标志或 {@code TaskGroupContext#isCancelled()} 才能及时退出。
     */
    @Override
    public void interrupt() {
        Thread thread = executingThread;
        if (thread != null) {
            thread.interrupt();
        }
    }

    public void executeTask(JobExecutionContext context) throws JobExecutionException {
        JobDataMap data = context.getMergedJobDataMap();
        Object raw = data.get(DataKey.MFTASK);
        if (!(raw instanceof DispatchMFTask mfTask)) {
            throw new JobExecutionException(
                    "JobDataMap 中缺少 DispatchMFTask，key=" + DataKey.MFTASK);
        }
        Object target = mfTask.getTarget();
        Method method = mfTask.getMethod();
        if (target == null) {
            throw new TaskException(
                    "目标 Bean 不存在: beanName=" + mfTask.getBeanName());
        }
        // 取代理上可调用的方法
        method = AopUtils.selectInvocableMethod(method, target.getClass());
        Object[] args = mfTask.buildArgs();
        Object invokeRes = null;
        Throwable throwable = null;
        LocalDateTime start = LocalDateTime.now();
        executingThread = Thread.currentThread();
        try {
            method.setAccessible(true);
            invokeRes = method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throwable = e.getTargetException();
            log.error("MFTask 执行异常: taskId={}", mfTask.getTaskId(), throwable);
            throw new JobExecutionException(throwable, false);
        } catch (IllegalAccessException e) {
            throwable = e;
            throw new TaskException(
                    "无法访问目标方法（权限限制）: " + method, e);
        } catch (IllegalArgumentException e) {
            throwable = e;
            throw new TaskException("参数不匹配: method=" + method + ", args=" + args.length, e);
        }finally {
            executingThread = null;
            // 清理中断标记，避免污染 Quartz 线程池中的后续任务
            Thread.interrupted();
            LocalDateTime end = LocalDateTime.now();
            mfTask.toWriteExecutionLog(mfTask,target,method,invokeRes,throwable,start,end);
        }
    }
}
