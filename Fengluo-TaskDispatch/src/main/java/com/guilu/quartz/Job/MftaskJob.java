package com.guilu.quartz.Job;

import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

public class MftaskJob extends AbstractMfJob {
    /**
     * @param context-任务中必须携带mftask参数并传入DispatchMFTask对象
     */
    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        executeTask(context);
    }
}