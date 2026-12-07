package com.guilu.quartz;

import com.guilu.domain.DispatchMFTask;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.quartz.constants.DataKey;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.aop.support.AopUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;

@Slf4j
public class MftaskJob implements Job {
    /**
     * @param context-任务中必须携带mftask参数并传入DispatchMFTask对象
     */
    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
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
        Object[] args = mfTask.getArgs();
        if (args == null) {
            args = new Object[0];
        }
        Object invokeRes = null;
        Throwable throwable = null;
        LocalDateTime start = LocalDateTime.now();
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
            LocalDateTime end = LocalDateTime.now();
            mfTask.toWriteExecutionLog(mfTask,target,method,invokeRes,throwable,start,end);
        }
    }
}