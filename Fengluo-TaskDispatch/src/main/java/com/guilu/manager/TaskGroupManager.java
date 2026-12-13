package com.guilu.manager;

import com.guilu.Event.TaskExecutionEvent;
import com.guilu.Event.TaskGroupExecutionEvent;
import com.guilu.EventPublisher.AbstractEventPublisher;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.dto.task.TaskGroupRunRequest;
import com.guilu.constants.TaskGroupContext;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.enums.TaskExecutionStatus;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 任务组执行管理器
 * 任务组使用独立的 Quartz 分组与任务克隆，不进入全局任务注册表
 * 因此任务组执行与原任务、任务组之间互不影响
 */
@Slf4j
@RequiredArgsConstructor
public class TaskGroupManager {
    /** 失败后等待被中断任务上报执行结果的宽限时间 */
    private static final long INTERRUPT_GRACE_SECONDS = 3L;

    private final TaskManager taskManager;
    private final Map<Long, GroupRun> runs = new ConcurrentHashMap<>();

    public TaskExecutionVo run(TaskGroupRunRequest request) {
        if (request == null) {
            throw new TaskException("任务组请求不能为空");
        }
        Long groupId = request.getGroupId();
        if (groupId == null) {
            throw new TaskException("任务组 ID 不能为空");
        }
        Map<String, List<String>> taskIds = request.getTaskIds();
        if (taskIds == null || taskIds.isEmpty()) {
            throw new TaskException("任务组任务不能为空");
        }
        if (runs.containsKey(groupId)) {
            return duplicate(groupId);
        }

        String runId = UUID.randomUUID().toString();
        GroupPlan plan = buildPlan(groupId, runId, taskIds);
        if (Boolean.TRUE.equals(request.getTest())) {
            return runSync(groupId, plan);
        }

        GroupRun run = new GroupRun(groupId, runId, plan);
        if (runs.putIfAbsent(groupId, run) != null) {
            return duplicate(groupId);
        }
        try {
            synchronized (run) {
                for (String root : plan.roots()) {
                    scheduleTask(run, root);
                }
            }
            return accepted(run);
        } catch (Throwable e) {
            log.error("任务组调度失败: groupId={}", groupId, e);
            synchronized (run) {
                failRun(run, null, e);
            }
            if (e instanceof TaskException taskException) {
                throw taskException;
            }
            throw new TaskException("任务组调度失败: " + groupId, e);
        }
    }

    //当组任务一轮完成后执行发布事件校验是否继续执行任务组中的任务
    @EventListener(TaskExecutionEvent.class)
    public void onTaskExecution(TaskExecutionEvent event) {
        //判断是否为组任务
        if (!(event.getTask() instanceof DispatchMFTask task) || !task.isGroupTask() || task.getGroupId() == null) {
            return;
        }
        GroupRun run = runs.get(task.getGroupId());
        if (run == null || !Objects.equals(run.runId, task.getGroupRunId())) {
            // 忽略上一次运行残留任务的回调
            return;
        }
        synchronized (run) {
            if (run.finished) {
                return;
            }
            String taskName = task.getTaskId();
            run.inFlight.remove(taskName);
            run.handlers.putIfAbsent(taskName, handlerOf(task));

            if (event.getThrowable() != null) {
                if (!run.failed && !run.cancelled) {
                    failRun(run, taskName, event.getThrowable());
                }
            } else {
                run.results.put(taskName, event.getInvokeRes());
                run.completed.add(taskName);
                if (!run.failed && !run.cancelled) {
                    //遍历任务组中任务
                    for (String dependent : run.plan.dependents().getOrDefault(taskName, List.of())) {
                        //执行前置任务的计数器--，操作判断是否能够进行执行
                        int remaining = run.remainingDeps.merge(dependent, -1, Integer::sum);
                        if (remaining == 0) {
                            //若前置任务执行计数为0则调用该任务
                            try {
                                scheduleTask(run, dependent);
                            } catch (Throwable e) {
                                log.error("任务组下游任务调度失败: groupId={}, task={}", run.groupId, dependent, e);
                                //存在失败任务则立刻停止任务
                                failRun(run, dependent, e);
                                break;
                            }
                        }
                    }
                }
            }
            finishIfDone(run);
        }
    }

    public Boolean cancel(Long groupId) {
        if (groupId == null) {
            return false;
        }
        GroupRun run = runs.get(groupId);
        if (run == null) {
            return false;
        }
        synchronized (run) {
            if (run.finished) {
                return false;
            }
            run.cancelled = true;
            stopRemaining(run);
            run.inFlight.clear();
            // 手动取消不写聚合日志
            finish(run);
        }
        return true;
    }

    public Boolean remove(Long groupId) {
        if (groupId == null) {
            return false;
        }
        GroupRun run = runs.get(groupId);
        if (run == null) {
            // 没有活跃运行时可安全视为已完成清理，避免阻塞任务组配置删除
            return true;
        }
        synchronized (run) {
            if (run.finished) {
                return true;
            }
        }
        return cancel(groupId);
    }

    private void scheduleTask(GroupRun run, String taskName) {
        if (run.finished || run.failed || run.cancelled || run.scheduled.contains(taskName)) {
            return;
        }
        DispatchMFTask task = run.plan.tasks().get(taskName);
        if (task == null) {
            throw new TaskException("任务组任务不存在: " + taskName);
        }
        task.setContext(buildContext(run.groupId, run.plan, taskName, run.results, run.cancelled));
        run.scheduled.add(taskName);
        run.inFlight.add(taskName);
        try {
            taskManager.scheduleOnce(task);
        } catch (RuntimeException e) {
            run.inFlight.remove(taskName);
            throw e;
        }
    }

    private void failRun(GroupRun run, String taskName, Throwable error) {
        if (run.failed || run.cancelled) {
            return;
        }
        run.failed = true;
        run.failure = error;
        run.failureTask = taskName;
        log.warn("任务组执行失败, groupId={}, task={}", run.groupId, taskName, error);
        stopRemaining(run);
        // 给被中断任务一个短暂窗口上报执行结果，随后强制收尾
        CompletableFuture.delayedExecutor(INTERRUPT_GRACE_SECONDS, TimeUnit.SECONDS)
                .execute(() -> {
                    synchronized (run) {
                        if (!run.finished) {
                            run.inFlight.clear();
                            finish(run);
                        }
                    }
                });
        finishIfDone(run);
    }

    private void stopRemaining(GroupRun run) {
        for (String name : new ArrayList<>(run.inFlight)) {
            DispatchMFTask task = run.plan.tasks().get(name);
            if (task == null) {
                continue;
            }
            TaskGroupContext context = task.getContext();
            if (context != null) {
                context.cancel();
            }
            taskManager.interrupt(task);
            // 尚未触发的任务直接删除并从在途集合移除；执行中的任务等待中断回调
            if (taskManager.cancelTask(task)) {
                run.inFlight.remove(name);
            } else {
                run.handlers.putIfAbsent(name, handlerOf(task));
            }
        }
    }

    private void finishIfDone(GroupRun run) {
        if (run.finished) {
            return;
        }
        if (run.failed || run.cancelled) {
            if (run.inFlight.isEmpty()) {
                finish(run);
            }
        } else if (run.completed.size() == run.plan.tasks().size()) {
            finish(run);
        }
    }

    private void finish(GroupRun run) {
        if (run.finished) {
            return;
        }
        run.finished = true;
        runs.remove(run.groupId, run);
        if (run.cancelled && !run.failed) {
            return;
        }
        String handler = String.join(",", run.plan.order().stream()
                .filter(run.handlers::containsKey)
                .map(run.handlers::get)
                .toList());
        TaskExecutionStatus status = run.failed ? TaskExecutionStatus.ERROR : TaskExecutionStatus.SUCCESS;
        Throwable error = null;
        if (run.failed) {
            if (run.failureTask == null) {
                error = run.failure;
            } else {
                String message = "任务 " + run.failureTask + " 执行失败";
                if (run.failure != null && run.failure.getMessage() != null) {
                    message = message + ": " + run.failure.getMessage();
                }
                error = new TaskException(message, run.failure);
            }
        }
        try {
            // 通过事件解耦日志模块：TaskDispatch 不感知 Observability 的日志实现
            AbstractEventPublisher.publishEvent(new TaskGroupExecutionEvent(run.groupId, handler,
                    run.startTime, LocalDateTime.now(), status, error, buildResultJson(run)));
        } catch (Throwable t) {
            log.error("任务组执行记录发布失败: groupId={}", run.groupId, t);
        }
    }

    private TaskExecutionVo runSync(Long groupId, GroupPlan plan) {
        Map<String, Object> results = new HashMap<>();
        for (String taskName : plan.order()) {
            DispatchMFTask task = plan.tasks().get(taskName);
            task.setContext(buildContext(groupId, plan, taskName, results, false));
            TaskManager.InvokeResult invokeResult = taskManager.invokeOnce(task);
            if (invokeResult.error() != null) {
                return TaskExecutionVo.builder()
                        .taskExecutionStatus(TaskExecutionStatus.ERROR)
                        .execution(taskName + " 执行失败: " + invokeResult.error().getMessage())
                        .build();
            }
            results.put(taskName, invokeResult.result());
        }
        return TaskExecutionVo.builder()
                .taskExecutionStatus(TaskExecutionStatus.SUCCESS)
                .runRes(buildResultJson(plan, results))
                .build();
    }

    private GroupPlan buildPlan(Long groupId, String runId, Map<String, List<String>> taskIds) {
        Map<String, DispatchMFTask> tasks = new LinkedHashMap<>();
        Map<String, List<String>> dependencies = new LinkedHashMap<>();
        Map<String, List<String>> dependents = new LinkedHashMap<>();
        Map<String, Integer> inDegree = new LinkedHashMap<>();

        for (Map.Entry<String, List<String>> entry : taskIds.entrySet()) {
            String taskName = entry.getKey();
            if (taskName == null || taskName.isBlank()) {
                throw new TaskException("任务名不能为空");
            }
            DispatchMFTask source = taskManager.getMFTaskByName(taskName);
            if (source == null) {
                throw new TaskException("任务组中不存在任务: " + taskName);
            }
            List<String> predecessors = entry.getValue() == null
                    ? List.of()
                    : new ArrayList<>(new LinkedHashSet<>(entry.getValue().stream()
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(name -> !name.isEmpty())
                    .toList()));
            tasks.put(taskName, source.copyForGroup(groupId, runId));
            dependencies.put(taskName, predecessors);
        }

        for (Map.Entry<String, List<String>> entry : dependencies.entrySet()) {
            String taskName = entry.getKey();
            for (String predecessor : entry.getValue()) {
                if (!tasks.containsKey(predecessor)) {
                    throw new TaskException("前置任务未包含在任务组中: " + predecessor);
                }
                if (predecessor.equals(taskName)) {
                    throw new TaskException("任务不能依赖自身: " + taskName);
                }
                dependents.computeIfAbsent(predecessor, key -> new ArrayList<>()).add(taskName);
            }
            inDegree.put(taskName, entry.getValue().size());
        }

        Deque<String> queue = new ArrayDeque<>();
        inDegree.forEach((name, degree) -> {
            if (degree == 0) {
                queue.add(name);
            }
        });
        List<String> order = new ArrayList<>(tasks.size());
        while (!queue.isEmpty()) {
            String name = queue.poll();
            order.add(name);
            for (String dependent : dependents.getOrDefault(name, List.of())) {
                int degree = inDegree.merge(dependent, -1, Integer::sum);
                if (degree == 0) {
                    queue.add(dependent);
                }
            }
        }
        if (order.size() != tasks.size()) {
            List<String> cycle = tasks.keySet().stream().filter(name -> !order.contains(name)).toList();
            throw new TaskException("任务组依赖存在环: " + cycle);
        }

        List<String> roots = order.stream().filter(name -> dependencies.get(name).isEmpty()).toList();
        return new GroupPlan(tasks, dependencies, dependents, order, roots);
    }

    private static TaskGroupContext buildContext(Long groupId, GroupPlan plan, String taskName,
                                                  Map<String, Object> results, boolean cancelled) {
        Map<String, Object> predecessors = new LinkedHashMap<>();
        for (String predecessor : plan.dependencies().getOrDefault(taskName, List.of())) {
            predecessors.put(predecessor, results.get(predecessor));
        }
        TaskGroupContext context = new TaskGroupContext(groupId, taskName, predecessors);
        if (cancelled) {
            context.cancel();
        }
        return context;
    }

    private static String handlerOf(DispatchMFTask task) {
        String method = task.getMethodName();
        if (method == null && task.getMethod() != null) {
            method = task.getMethod().getName();
        }
        return task.getBeanName() + "#" + method;
    }

    private static TaskExecutionVo accepted(GroupRun run) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupId", run.groupId);
        result.put("roots", run.plan.roots());
        result.put("total", run.plan.tasks().size());
        return TaskExecutionVo.builder()
                .taskExecutionStatus(TaskExecutionStatus.SUCCESS)
                .runRes(toJson(result))
                .build();
    }

    private static TaskExecutionVo duplicate(Long groupId) {
        return TaskExecutionVo.builder()
                .taskExecutionStatus(TaskExecutionStatus.ERROR)
                .execution("任务组正在执行中: groupId=" + groupId)
                .build();
    }

    private static String buildResultJson(GroupRun run) {
        Map<String, Object> summary = new LinkedHashMap<>();
        for (String name : run.plan.order()) {
            if (!run.handlers.containsKey(name)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            boolean success = run.completed.contains(name);
            item.put("status", success ? "SUCCESS" : "ERROR");
            if (success) {
                item.put("result", run.results.get(name));
            }
            summary.put(name, item);
        }
        return toJson(summary);
    }

    private static String buildResultJson(GroupPlan plan, Map<String, Object> results) {
        Map<String, Object> summary = new LinkedHashMap<>();
        for (String name : plan.order()) {
            if (!results.containsKey(name)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("status", "SUCCESS");
            item.put("result", results.get(name));
            summary.put(name, item);
        }
        return toJson(summary);
    }

    private static String toJson(Object value) {
        if (value == null) {
            return "";
        }
        try {
            return JsonUtils.parse(value).toJSONString(0);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    /**
     * 任务组执行计划
     * @param tasks        任务名 -> 本次运行克隆的任务实例
     * @param dependencies 当前任务名 -> 直接前置任务名列表
     * @param dependents   前置任务名 -> 直接依赖它的任务名列表（反向边）
     * @param order        Kahn 拓扑排序后的任务名顺序
     * @param roots        没有前置任务的根任务名列表
     */

    private record GroupPlan(Map<String, DispatchMFTask> tasks,
                             Map<String, List<String>> dependencies,
                             Map<String, List<String>> dependents,
                             List<String> order,
                             List<String> roots) {
    }

    /**
     * 任务组执行信息配置
     */
    private static final class GroupRun {
        //组Id
        private final Long groupId;
        //任务组执行Id
        private final String runId;
        private final GroupPlan plan;
        //任务组开始执行时间
        private final LocalDateTime startTime = LocalDateTime.now();
        //尚未成功完成的直接前置任务数量
        private final Map<String, Integer> remainingDeps = new HashMap<>();
        //已提交调度的任务
        private final Set<String> scheduled = new HashSet<>();
//        已调度但尚未上报完成的任务
        private final Set<String> inFlight = new HashSet<>();
        //已完成的任务
        private final Set<String> completed = new HashSet<>();
        // 任务组执行返回结果上下文-便于下游任务执行与获取任务配置
        private final Map<String, Object> results = new HashMap<>();
        // 任务执行处理器-class#method
        private final Map<String, String> handlers = new LinkedHashMap<>();
        private boolean failed; // 任务组失败标记
        private boolean cancelled; //任务组取消标记
        private boolean finished; //任务组完成标记
        private Throwable failure; // 任务组失败异常信息
        private String failureTask; // 触发异常的任务ID

        private GroupRun(Long groupId, String runId, GroupPlan plan) {
            this.groupId = groupId;
            this.runId = runId;
            this.plan = plan;
            plan.tasks().keySet().forEach(name ->
                    remainingDeps.put(name, plan.dependencies().get(name).size()));
        }
    }
}
