package com.guilu.manager.Register;

import com.guilu.annotation.MFTask;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.Task;
import com.guilu.enums.TriggerType;
import com.guilu.manager.TaskManager;
import com.guilu.utils.ObjectUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.lang.NonNull;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@RequiredArgsConstructor
public class MfTaskRegister extends AbstractTaskRegister implements BeanPostProcessor {

    private final List<DispatchMFTask> startupTasks = new CopyOnWriteArrayList<>();
    private final TaskManager taskManager;

    @Override
    public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName) throws BeansException {
        Class<?> beanClass = AopUtils.getTargetClass(bean);
        Method[] methods = findMethodByAnno(beanClass, MFTask.class);
        for (Method method : methods) {
            MFTask annotation = method.getAnnotation(MFTask.class);
            if (!ObjectUtils.isEmpty(annotation)) {
                validMethodToRegis(method);
                String taskId = createTaskId(beanName, method, annotation.name(), annotation.value());
                DispatchMFTask dispatchMFTask = new DispatchMFTask(beanName, method, taskId, null, "",
                        annotation.cron(), annotation.schedulerType(),annotation.concurrencyType());
                dispatchMFTask.setMethodName(method.getName());
                dispatchMFTask.setTarget(bean);
                if (annotation.startup() && !StringUtils.isBlank(annotation.cron())) {
                    // 构造器不再有调度副作用；startup 任务在容器就绪后统一走 schedule 入口
                    if (method.getParameterCount() > 0) {
                        log.error("立即启动任务禁止添加参数: taskId={}", taskId);
                    } else {
                        dispatchMFTask.setTriggerType(TriggerType.CRON);
                        startupTasks.add(dispatchMFTask);
                    }
                }
                if (!register(dispatchMFTask)) {
                    log.error("{}注册失败", taskId);
                }
            }
        }
        return bean;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void toStart() {
        for (DispatchMFTask task : startupTasks) {
            try {
                taskManager.schedule(task);
            } catch (Exception e) {
                log.error("启动任务失败: taskId={}", task.getTaskId(), e);
            }
        }
        startupTasks.clear();
    }
    @Override
    public boolean register(Task task) {
        if(ObjectUtils.isEmpty(task)){
            log.error("任务参数为空");
            return false;
        }
        return taskManager.toRegistry(task);
    }
}