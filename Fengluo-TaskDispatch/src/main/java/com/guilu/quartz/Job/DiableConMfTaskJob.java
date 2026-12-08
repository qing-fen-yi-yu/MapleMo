package com.guilu.quartz.Job;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

/**
 * 串行化执行任务
 */
@DisallowConcurrentExecution
public class DiableConMfTaskJob extends AbstractMfJob{
    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        executeTask(jobExecutionContext);
    }
}
