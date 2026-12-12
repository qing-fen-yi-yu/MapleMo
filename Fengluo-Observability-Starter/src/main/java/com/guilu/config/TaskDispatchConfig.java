package com.guilu.config;

import com.guilu.TaskConfig.TaskLog.ScheduledTaskLogPublisher;
import com.guilu.TaskConfig.TaskLog.TaskExecutionLog;
import com.guilu.TaskConfig.TaskService;
import com.guilu.instance.InstanceManager;
import com.guilu.manager.MfSchedulerManager;
import com.guilu.manager.Register.MfTaskRegister;
import com.guilu.manager.TaskGroupManager;
import com.guilu.manager.Register.ScheduledTaskRegister;
import com.guilu.manager.TaskManager;
import com.guilu.properties.SchedulerTaskProperties;
import com.guilu.properties.TaskDispatchProperties;
import com.guilu.properties.TaskDispatchTypeCondition;
import com.guilu.serverClient.client.TaskClient;
import org.quartz.Scheduler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.quartz.QuartzAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;

import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@AutoConfiguration(after = QuartzAutoConfiguration.class)
@EnableConfigurationProperties(TaskDispatchProperties.class)
@ConditionalOnClass({TaskScheduler.class, Scheduler.class})
@ConditionalOnProperty(prefix = "task.dispatch", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class TaskDispatchConfig {
    @Bean
    public TaskManager taskManager(MfSchedulerManager mfSchedulerManager, ConfigurableListableBeanFactory beanFactory) {
        return new TaskManager(mfSchedulerManager, beanFactory);
    }

    @Bean
    @Conditional(TaskDispatchTypeCondition.MFTask.class)
    public static MfTaskRegister mfTaskRegister(@Lazy TaskManager taskManager) {
        return new MfTaskRegister(taskManager);
    }

    @Bean
    @Conditional(TaskDispatchTypeCondition.SpringScheduled.class)
    public static ScheduledTaskRegister scheduledTaskRegister(
            ScheduledAnnotationBeanPostProcessor annotationBeanPostProcessor,
            TaskManager taskManager,
            TaskDispatchProperties holder) {
        List<SchedulerTaskProperties> scheduledAno = holder.getScheduledAno();
        //设置默认无法被取消的任务
        scheduledAno.add(
                new SchedulerTaskProperties("com.guilu.instance.InstanceManager", List.of("scanInstance"), false));
        scheduledAno.add(
                new SchedulerTaskProperties("com.guilu.Listener.TPConfigListener", List.of("refreshInstanceAndSnapshot"), false));
        return new ScheduledTaskRegister(scheduledAno, taskManager, annotationBeanPostProcessor);
    }

    @Bean(destroyMethod = "shutdownAll")
    public MfSchedulerManager mfSchedulerManager(TaskDispatchProperties taskDispatchProperties) {
        return new MfSchedulerManager(new ConcurrentHashMap<>(taskDispatchProperties.getScheduler()));
    }

    @Bean
    public TaskGroupManager taskGroupManager(TaskManager taskManager) {
        return new TaskGroupManager(taskManager);
    }

    @Bean
    public TaskService taskService(TaskManager taskManager, TaskExecutionLog taskExecutionLog,
                                   TaskGroupManager taskGroupManager) {
        return new TaskService(taskManager, taskExecutionLog, taskGroupManager);
    }

    @Bean
    public TaskExecutionLog taskExecutionLog(InstanceManager instanceManager,TaskClient taskClient,
                                             @Value("${task.dispatch.unrecord.filepath:./logs/TaskLogs}") String filePath,
                                             @Value("${task.dispatch.log.capacity:200}") Integer logCapacity) {
        return new TaskExecutionLog(instanceManager,taskClient,
                Paths.get(filePath).toAbsolutePath().normalize(),logCapacity);
    }

    @Bean
    @ConditionalOnProperty(prefix = "task.dispatch", name = "scheduled.taskrecord", havingValue = "true")
    public ScheduledTaskLogPublisher scheduledTaskLogPublisher() {
        return new ScheduledTaskLogPublisher();
    }
}
