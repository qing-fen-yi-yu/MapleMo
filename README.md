# 枫落 MapleFall

**面向 Spring Boot 服务的动态线程池管理与可观测性项目。**

枫落围绕业务线程池的注册、运行状态查看和参数调整，提供 JVM 内动态线程池管理、Micrometer 可观测性及任务调度基础能力，并逐步建设配置管理与运维管理能力。远程配置闭环和多实例调度仍未完成。

> 项目处于开发阶段。目前可以尝试本地线程池注册、查询与动态调参；远程配置下发、实例生效反馈和完整管理平台尚未完成。模块目录的存在不代表相应功能已交付。 已知问题与限制见文末“当前限制与后续方向”。


## 技术基线与阅读顺序

| 项目 | 当前配置 |
| --- | --- |
| Java | JDK 17 |
| Spring Boot | 3.3.5 |
| Spring Cloud | 2023.0.3 |
| Spring Cloud Alibaba | 2023.0.1.0 |
| 构建 | Maven 多模块工程，版本 `1.0-SNAPSHOT` |
| 数据与基础设施 | MySQL / MyBatis-Plus、Redis、Nacos；搜索模块配置 Elasticsearch |
| 观测 | Micrometer、Actuator、Prometheus Registry、MXBean 与 OSHI |

版本以各模块 POM 为准。先阅读当前能力与项目结构，再按需接入动态线程池或 Starter；完整业务服务还需要数据库、缓存与配置中心。

## 项目解决什么问题

业务服务通常包含邮件发送、异步处理、后台任务等线程池。线程池创建后，需要明确它的名称、当前运行状态、参数调整方式，以及服务关闭时由谁负责释放资源。

枫落当前提供以下本地能力：

- **统一注册**：发现明确标注的线程池 Bean、字段和无参方法，保存实际对象引用。
- **原地调参**：按名称调整核心线程数、最大线程数和存活时间，业务继续使用原线程池。
- **运行状态查询**：获取线程数、活跃数、队列长度、完成任务数等本地快照。
- **队列容量调整**：自定义队列支持扩缩容，缩容保留已有任务。
- **生命周期管理**：清理已终止线程池的注册记录，并在容器关闭时执行关闭与等待。

在此基础上，项目计划提供“配置发布 → 实例应用 → 结果反馈 → 状态查询”的管理流程。任务调度已有本地执行模块，通知投递与集中搜索仍属于平台扩展方向。

## 当前能力与进度

| 领域 | 当前情况                                      |
|---|-------------------------------------------|
| 动态线程池 | 已实现本地注册、重名检查、原地调参、状态快照、队列容量调整和关闭管理        |
| Spring 接入 | 已实现注解扫描与自动配置；保留观测启动器的兼容导入入口               |
| 观测能力 | 已实现异常处理、JVM 补充指标、GC 事件和线程池指标的 Micrometer SDK 与 Starter 自动配置 |
| 日志指标 | 已有 Logback 有界内存快照、接收/淘汰计数与队列长度指标；集中采集与检索未完成 |
| 账号与权限 | 已有用户、角色、菜单、用户角色关系及 JWT/Redis 认证授权代码       |
| 网关 | 已有请求标识透传、路径检查和鉴权，当前用户服务路由为 `/maple/**`    |
| 配置管理 | 已有线程池配置与快照的数据模型、Mapper 和基础服务代码，尚未完成远程应用流程 |
| 任务调度 | `Fengluo-TaskDispatch` 提供本地任务登记与执行；`@MFTask` 登记任务，`startup=true` 且配置 cron 时自动进入 Quartz，其余任务可通过 `TaskManager.schedule` 手动启动；`@Scheduled` 由 Spring 原生调度、本模块只收集其调度句柄；支持一次性 DAG 任务组执行（按依赖顺序调度、前置返回值传递、失败中断、整体日志聚合）；调度中心和分布式协调未实现 |
| 监控中心与通知 | 模块已规划，集中管理与通知流程待建设                        |

上表描述已有代码，整体验收状态见文末。线程池配置服务及任务管理 API 尚未形成完整的远程管理闭环；Quartz 在运行代码中用于 `@MFTask`，但尚未实现类似 XXL-JOB 的调度中心、分片、集群协调和运维界面。API 资产发现、行为基线、安全研判、防护回执与审计中心属于目标设计。

## 项目结构

```text
FengLuo/
├── Fengluo-Common/                 # 公共响应、异常和工具
├── Fengluo-Event/                  # 线程池配置/拒绝事件及 Spring 事件发布
├── Fengluo-DynamicTP/              # 线程池注册、查询、原地调参、快照和生命周期
├── Fengluo-TaskDispatch/           # @MFTask + Quartz、@Scheduled + TaskScheduler、任务组 DAG
├── Fengluo-Monitor/
│   ├── Fengluo-Monitor-Service/    # MXBean、GC 通知与 OSHI 系统采集
│   └── Fengluo-Monitor-SDK/        # Micrometer Binder 与线程池指标采集
├── Fengluo-Observability-Starter/  # 自动配置、Quartz 接入、动态线程池和观测 Starter
├── Fengluo-Api/                    # 服务间调用基础类型
├── Fengluo-Auth/auth-service/      # JWT、令牌存储、认证与权限基础设施
├── Fengluo-User/                   # 用户、角色、菜单与登录业务
├── Geteway/                        # 网关（仓库目录拼写）
├── Fengluo-TPAndTaskConfig/        # 线程池/任务配置管理服务的启动模块
├── Fengluo-Search/                 # Elasticsearch 接入基础
├── Fengluo-Notice/                 # 通知模块骨架
├── sql/                            # 本地数据库脚本
```

### 当前架构与设计方案

项目按 Maven 模块分层。底层公共模块提供通用类型和事件；动态线程池、任务调度、监控采集作为能力模块；Observability Starter 组合这些能力并通过 Spring Boot 自动配置接入业务服务；User、Gateway 和 TP/Task Config 是面向业务或管理入口的应用模块。

**线程池数据流**：业务 Bean 通过 `@DynamicThreadPool` 注册到 `Fengluo-DynamicTP` 的进程内注册表；`PoolUpdater` 修改已注册执行器，`PoolReporter` 生成快照。Starter 将 Reporter 适配为 SDK 的 `ThreadPoolSnapshotSource`，由 Micrometer Binder 定时更新指标，最终通过业务应用的 Actuator 暴露。当前注册表使用 JVM 级静态状态，配置更新事件是进程内 Spring 事件，不代表已实现跨实例同步。

**任务执行流**：`TaskDispatchConfig` 根据 `task.dispatch.enabled`（缺省开启）与 `task.dispatch.type`（缺省 `MFTASK`）创建注册器。`MFTASK` 注册器是一个 `BeanPostProcessor`，扫描 Bean 的 public 方法上的 `@MFTask` 并登记到 `TaskManager`；调度只有 `TaskManager.schedule` 一个入口，由 `MfSchedulerManager` 创建/启动 Quartz 调度器、登记 Job/Trigger 并设置任务状态。`startup=true` 且 `cron` 非空的无参任务在 `ApplicationReadyEvent` 后调用该入口。`MfSchedulerManager` 管理的调度器由 `TaskDispatchConfig` 的 `startAll`/`shutdownAll` 绑定生命周期。`SPRINGSCHEDULED` 注册器不会自行调度任务，只在 `ApplicationReadyEvent` 后从 Spring 的 `ScheduledAnnotationBeanPostProcessor` 读取已调度任务的 `ScheduledFuture` 并登记到 `TaskManager`，因此要求应用已启用 `@EnableScheduling`。`TaskManager` 的任务映射是应用内存状态；本项目没有提供中心化任务管理、分布式调度协议或 XXL-JOB 式控制台。

**任务组执行流**：`TaskGroupManager` 接收 `TaskGroupRunRequest`，把 `taskIds` 解析为 DAG（key 为当前任务名，value 为直接前置任务名）。每个任务从 `TaskManager` 取出已注册任务并克隆为独立实例，使用 `GROUP:<groupId>` 作为 Quartz 分组，不进入全局注册表。根任务通过 `scheduleOnce` 一次性触发；任务完成后监听 `TaskExecutionEvent`，按入度调度下游。任务方法可声明 `TaskGroupContext` 作为最后一个参数获取直接前置任务返回值。任一任务失败会删除未触发 Job、中断执行中任务并停止下游；运行结束通过 `TaskGroupExecutionEvent` 交给日志模块写一条聚合记录。详细说明见 `doc/task-group-execution.md`。

**观测数据流**：Monitor-Service 从 JVM MXBean、GC 通知和 OSHI 获取数据；Monitor-SDK 将 JVM、GC 和线程池快照绑定为 Micrometer 指标；Starter 按开关装配 Binder，并复用 Spring Boot Actuator/Prometheus 暴露端点。该链路是应用本地采集与暴露，不包含集中式时序存储或告警平台。

任务调度配置示例（Quartz cron 使用 Quartz 表达式格式）：

```yaml
task:
  dispatch:
    enabled: true
    type:
      - mftask
      - springscheduled
```

`type` 缺省为 `MFTASK`。`@MFTask` 目前有 `value`/`name`（任务标识）、`cron`（Quartz 表达式）、`startup`（默认 `false`）和 `schedulerType`（默认 `DEFAULT`）。`startup=false` 时任务只被登记，需通过 `TaskManager.schedule`（或调度中心 `/task/run`）进入调度。具名 `Scheduler`、具名 `Trigger` 与 misfire 策略尚未支持。`@MFTask` 只扫描 public 方法；标注 `startup=true` 时目标方法必须无参。`@Scheduled` 任务的调度器由应用自身的 Spring 调度配置决定，本模块不创建默认 `TaskScheduler`。

任务执行记录由 `TaskExecutionLog` 暂存最近一次结果，并定时尝试上报到任务配置服务 `TaskTpConfigApplication`；`@Scheduled` 方法的记录需要开启 `task.dispatch.scheduled.taskrecord`。上报失败时，应用关闭前会把内存中的记录写入 `task.dispatch.unrecord.filepath` 下的 JSON 文件。

注意：`SPRINGSCHEDULED` 要求应用已启用 `@EnableScheduling`，否则缺少 `ScheduledAnnotationBeanPostProcessor`，注册器无法创建；本模块不会重复调度 `@Scheduled` 方法。`Fengluo-TPAndTaskConfig` 启动类已启用 `@EnableScheduling`。未显式命名的任务 ID 含 Snowflake 序号，重启后会变化；需要稳定标识时请显式设置 `name`。

## 快速体验动态线程池

### 1. 环境与构建

准备 JDK 17、Maven 3.x，通过 `java -version` 与 `mvn -version` 确认 Maven 使用 JDK 17。构建与验证状态见文末；在仓库根目录安装 Starter 及其依赖：

```shell
mvn -pl Fengluo-Observability-Starter -am install
```

线程池的注册、查询与调参在进程内完成，不访问 MySQL 或 Redis。但当前 `DynamicPoolAutoConfiguration` 中的 `TpMetaDataReporter` Bean 依赖 Nacos 的 `NacosDiscoveryProperties`、`NacosServiceRegistry` 和 `NacosRegistration`，而 Starter 对 `spring-cloud-starter-alibaba-nacos-discovery` 是 `optional` 依赖。因此开启 `monitor.threadpool.dynamic.enabled=true` 的应用需要自行引入并启用 Nacos 服务发现，否则很可能在启动阶段失败（尚未做无 Nacos 环境的启动验证）。线程池实现位于 Fengluo-DynamicTP，Bean 自动配置由 Observability-Starter 提供；当前依赖链尚不是独立的纯 JDK Core。

### 2. 在 Spring Boot 应用中引入依赖

```xml
<dependency>
    <groupId>com.fengluo</groupId>
    <artifactId>Fengluo-Observability-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

当前示例使用本地安装的 SNAPSHOT 构件，不假设已发布到公共 Maven 仓库。

启用自动注册：

```yaml
monitor:
  threadpool:
    dynamic:
      enabled: true
```

### 3. 注册业务线程池

在业务配置类中声明：

```java
import java.util.concurrent.Executors;

@Configuration
public class BusinessPoolConfiguration {
    @DynamicThreadPool(name = "dynamicTP1")
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Bean("dynamicTP2")
    @DynamicThreadPool(name = "dynamicTP2")
    public ExecutorService createTP2() {
        return Executors.newFixedThreadPool(2);
    }

    @Bean("dynamicTP3")
    @DynamicThreadPool(name = "dynamicTP3")
    public ThreadPoolExecutor createTP3() {
        return new ThreadPoolExecutor(
                2, 8, 60, TimeUnit.SECONDS,
                new CapacityBlockingQueue<Runnable>(100));
    }
}
```

对上述 `@Bean` 工厂方法，显式 Bean 名优先；未显式命名时，依次使用 `@DynamicThreadPool(name)`、DynamicPool 内部名称、自动生成的 `dynamic_tp_N`。需要时通过 Spring 别名暴露管理名称，原方法名保留。建议显式 Bean 名与管理名保持一致。

也支持标注普通 Bean 的字段或无参、非 `@Bean` 方法；它们按注解名与注册器传入名称解析，详见动态线程池文档。标注方法会在扫描时调用，业务应使用注册后的同一对象提交任务。

### 4. 查询与调整

在线程池完成注册后调用：

```java
ExecutorService executor = PoolInquirer.of().getPool("dynamicTP2");

// 核心线程数 4、最大线程数 12、存活时间 60 秒，队列容量保持不变。
PoolUpdater.of()
    .update("dynamicTP2", 4, 12, 60L, TimeUnit.SECONDS, null);

// dynamicTP3 使用 CapacityBlockingQueue，将其容量从 100 调整为 200。
PoolUpdater.of()
    .update("dynamicTP3", null, null, null, null, 200);

var snapshot = new PoolReporter(environment).snapshot();
```

`dynamicTP2` 来自 `newFixedThreadPool`，使用无界 LinkedBlockingQueue，不支持动态调整容量，因此传 `null`。在该队列未满时，调高最大线程数不会触发额外扩线程。需要有界积压与动态容量时，可使用示例中的 `dynamicTP3`。

更新参数使用包装类型，`null` 表示保持不变；显式更新存活时间时需要提供单位。CapacityBlockingQueue 缩容不删除已有任务，任务数降到新容量以下后才继续接收入队。注册池会参与应用关闭管理，外部共享池需明确生命周期归属。

## 快速体验任务调度

任务调度与动态线程池共用同一个 Observability Starter。先按上一节完成 Starter 安装，再在业务应用中开启：

```yaml
task:
  dispatch:
    enabled: true
    type:
      - mftask
      - springscheduled
    scheduler:
      default:
        thread-count: 5
      slow:
        thread-count: 2
        misfire-threshold-ms: 120000
    scheduled:
      taskrecord: true
    unrecord:
      filepath: ./logs/TaskLogs
```

`type` 缺省为 `mftask`。`mftask` 负责扫描 `@MFTask`；`springscheduled` 只收集应用自身 `@Scheduled` 任务的调度句柄，不会重复调度。启用 `springscheduled` 时应用需要 `@EnableScheduling`。

### 1. 声明任务

```java
import com.guilu.annotation.MFTask;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderTask {

    // 应用就绪后按 cron 自动启动。startup 任务必须是无参方法。
    @MFTask(name = "order-cleanup", cron = "0 0 2 * * ?", startup = true)
    public void cleanup() {
        // 每天 02:00 执行
    }

    // 只登记，不自动启动；需要 TaskManager.schedule 或管理接口触发。
    // schedulerType 对应 task.dispatch.scheduler 下的自定义调度器。
    @MFTask(name = "order-report", cron = "0 0/30 * * * ?", schedulerType = "slow")
    public void report() {
        // 每 30 分钟执行一次
    }

    // Spring 原生调度任务；只有 task.dispatch.type 包含 springscheduled 时才会被收集。
    @Scheduled(cron = "0 */5 * * * *")
    public void heartbeat() {
        // 每 5 分钟执行一次
    }
}
```

`@MFTask` 的 `name` 是稳定任务标识；不写 `name` 时会生成 `beanName_method_snowflake` 形式的 ID，重启后可能变化。`cron` 使用 Quartz 表达式（秒、分、时、日、月、周，通常用 `?` 表示不指定日或周），不是 Spring 的 6 段 cron。

`startup=true` 且 `cron` 非空的任务会在 `ApplicationReadyEvent` 后自动进入 Quartz；`startup=false` 的任务只登记到 `TaskManager`，不会自行运行。`@MFTask` 只扫描 public 方法；`startup=true` 时方法不能有参数。

### 2. 手动运行、测试与停止

```java
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.manager.TaskManager;
import jakarta.annotation.Resource;

public class OrderTaskService {

    @Resource
    private TaskManager taskManager;

    // 把已登记的任务加入 Quartz，并启动对应调度器。
    public void startReportTask() {
        DispatchMFTask task = taskManager.getMFTaskByName("order-report");
        taskManager.schedule(task);
    }

    // 只执行一次，用于验证任务配置；同步返回执行结果。
    public TaskExecutionVo testReportTask() {
        return taskManager.testTask("order-report");
    }

    // 从 Quartz 删除并移出任务注册表。
    public boolean stopReportTask() {
        return taskManager.removeMFTaskByName("order-report");
    }

    // 查看已登记但尚未启动的任务。
    public void printWaitingTasks() {
        taskManager.getWaitTask().forEach(task -> System.out.println(task.getTaskId()));
    }
}
```

`TaskManager.schedule` 会为任务创建/更新 Trigger、启动对应调度器，并把任务状态置为 `Started`。重复调用是幂等的；任务没有 cron 时会抛出 `TaskException`。

### 3. 带参数的任务

`@MFTask` 注解本身不携带参数。需要参数时，使用任务注册请求：方法仍然要标注 `@MFTask`，参数通过 `paramsJson` 传入 JSON 数组，按方法参数类型逐个转换：

```java
@MFTask(name = "order-sync")
public void sync(String region, int batchSize) {
    // paramsJson 示例：["CN", 100]
}
```

```java
TaskRegisterRequest request = new TaskRegisterRequest();
request.setTaskId("order-sync");
request.setHandler("orderTask#sync");
request.setCron("0 0/10 * * * ?");
request.setParamsJson("[\"CN\", 100]");
request.setSchedulerType("DEFAULT");

boolean registered = taskManager.register(request);
```

参数个数必须与方法参数个数一致，否则注册会失败。`startup=true` 的任务不支持参数，需要参数时请使用 `startup=false` 并在注册后手动 `schedule`。

### 4. 执行记录

`TaskExecutionLog` 监听任务执行事件并暂存最近一次执行结果，`/task/run` 会等待并返回该结果。执行记录每 5 分钟尝试上报到任务配置服务 `TaskTpConfigApplication`（记录达到 10 条时才会发送）；记录服务不可用或上报失败时，应用关闭前会回退写入 `task.dispatch.unrecord.filepath` 下的 JSON 文件。

开启以下开关后，`@Scheduled` 方法的执行也会被记录：

```yaml
task:
  dispatch:
    scheduled:
      taskrecord: true
```

相关查询与补录入口：

| 操作 | 请求 |
| --- | --- |
| 查询最近执行记录 | `GET /taskExecution/getRecentlyRecord?service=OrderApplication&instanceConfig=` |
| JSON 文件补录 | `POST /taskExecution/json/supple`，`multipart/form-data`，字段名 `file` |

`service` 为目标应用名；`instanceConfig` 为 `service@ip:port`，传空串表示该服务的全部实例。执行记录中的任务 ID 与注册时的任务 ID 一致。

### 5. 禁止取消的 SpringScheduled 任务

当 `task.dispatch.type` 包含 `springscheduled` 时，应用自身的 `@Scheduled` 任务会被收集到 `TaskManager`。默认这些任务可以通过 `TaskManager.removeScheduledTaskByName` 取消；如果某个任务必须常驻，可以在 `task.dispatch.scheduled-ano` 中声明：

```yaml
task:
  dispatch:
    scheduled-ano:
      - clazz: com.guilu.instance.InstanceManager
        method: [scanInstance]
        cancel: false
      - clazz: com.guilu.example.OrderScheduledTask
        method: [refreshCache]
        cancel: false
      - clazz: com.guilu.example.OrderScheduledTask
        method: [refreshConfig]
        cancel: false
```

- `clazz`：目标类的全限定名；
- `method`：该类中不允许取消的方法名列表；
- `cancel`：`false` 表示禁止取消，缺省为 `true`。

匹配时按类名和方法名查找，存在多个相同配置时以第一个匹配项为准。当前实现匹配到一条配置后会把它移出待匹配列表，因此同一个类的多个方法建议拆成多条配置。`cancel=false` 的任务调用 `DispatchScheduledTask.cancel()` 会抛出 `TaskException`；通过 `TaskManager.removeScheduledTaskByName` 取消时该方法会捕获异常并返回 `false`，任务不会从注册表移除。

`InstanceManager#scanInstance` 和 `TPConfigListener#refreshInstanceAndSnapshot` 已由 `TaskDispatchConfig` 默认登记为不可取消，业务应用无需重复配置。

### 6. 任务调度配置开关

| 配置项 | 默认值 | 作用 |
| --- | --- | --- |
| `task.dispatch.enabled` | `true` | 任务调度总开关 |
| `task.dispatch.type` | `MFTASK` | `mftask`、`springscheduled`，可同时启用 |
| `task.dispatch.scheduler.<name>.thread-count` | `10` | 指定 Quartz 调度器的线程数 |
| `task.dispatch.scheduler.<name>.thread-name` | `org.quartz.simpl.SimpleThreadPool` | 覆盖 Quartz 线程池实现类 |
| `task.dispatch.scheduler.<name>.misfire-threshold-ms` | `60000` | 错过触发阈值，单位毫秒 |
| `task.dispatch.scheduled-ano` | 空列表 | 声明禁止取消的 `@Scheduled` 任务；按 `clazz`/`method` 匹配，多个匹配项以第一个为准 |
| `task.dispatch.scheduled.taskrecord` | `false` | 是否记录 `@Scheduled` 方法执行 |
| `task.dispatch.unrecord.filepath` | `./logs/TaskLogs` | 上报失败时的 JSON 落盘目录 |

`task.dispatch.scheduler.default` 与 `task.dispatch.scheduler.slow` 是调度器名称；`@MFTask(schedulerType = "slow")` 会使用对应配置。未配置的调度器使用默认规格。

当前 Quartz 使用 `RAMJobStore`，任务和 Trigger 不持久化，也没有集群协调、分片或 XXL-JOB 式控制台；应用重启后需要重新登记/启动任务，`startup=true` 的任务会自动重新登记并启动。

### 7. 任务组执行

任务组用于一次性执行一组有依赖关系的已登记任务。请求中的 `taskIds` 是一个 DAG：key 为当前任务名，value 为直接前置任务名列表，空列表表示根任务。

```json
{
  "groupId": 1001,
  "test": false,
  "taskIds": {
    "taskA": [],
    "taskB": ["taskA"],
    "taskC": ["taskA", "taskB"]
  }
}
```

- 根任务并行调度；下游任务在全部前置任务成功后执行。
- 任一任务失败后，未触发的任务会被取消，正在执行的任务会被 `Scheduler.interrupt` 中断，不再调度下游。
- 同一 `groupId` 同时只允许一个运行；重复下发返回 `任务组正在执行中`。
- `test=true` 时在调用线程按拓扑序同步执行一遍，用于调试，不写任务组聚合日志。

前置任务返回值通过 `TaskGroupContext` 获取，它必须声明为任务方法的**最后一个参数**，`paramsJson` 只对应前面的参数：

```java
@MFTask(name = "taskB", cron = "0 0 0 * * ?")
public void taskB(TaskGroupContext context) {
    Object raw = context.getRequiredResult("taskA");
    OrderDto order = context.getResult("taskA", OrderDto.class);
}
```

任务组使用独立克隆和 `GROUP:<groupId>` Quartz 分组，不会覆盖原任务的注册信息和“最近一次执行”记录。整组结束后写入一条聚合记录：`task_id=GROUP:<groupId>`、`group_id=<groupId>`、`trigger_type=TASK_GROUP`、`handler` 为实际执行任务的 `beanName#methodName` 拼接。手动取消不写聚合日志。

管理端入口：

| 操作 | 请求 |
|---|---|
| 运行任务组 | `POST /task/group/run/taskGroup` |
| 取消任务组 | `POST /task/group/cancel/group` |

运行状态保存在进程内，应用重启后丢失；强制中断依赖业务方法响应中断标志。完整设计、核心代码与测试说明见 [`doc/task-group-execution.md`](doc/task-group-execution.md)。

## 接入可观测性 Starter

先在仓库根目录安装 Starter 及其依赖：

```shell
mvn -pl Fengluo-Observability-Starter -am install
```

业务应用引入以下依赖；构件名称中的 `starter` 为小写：

```xml
<dependency>
    <groupId>com.fengluo</groupId>
    <artifactId>Fengluo-Observability-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

Starter 包含 Actuator 和 Prometheus Registry。基础 JVM、Buffer、类加载、线程及 CPU 指标沿用 Spring Boot 自动配置；SDK 使用 `fengluo.*` 前缀注册补充指标。Prometheus 使用当前 `prometheusmetrics` 实现，不再同时引入旧版 simpleclient Registry。

```yaml
monitor:
  metrics:
    enabled: true
    jvm-enabled: true
    gc-enabled: true
    executor-enabled: true
    executor-refresh-interval: 10s
    jvm-refresh-interval: 10s
    sys-detail-info: false
    logging:
      enabled: false
  threadpool:
    dynamic:
      enabled: true
  exception:
    enabled: true
  jvm:
    extras:
      enabled: true
  banner:
    enabled: true
management:
  endpoints:
    web:
      exposure:
        include: health,prometheus
```

上述 YAML 适用于已有 Web 服务。启动后访问 `/actuator/prometheus`，若服务配置了 context-path，需在路径前加上该前缀。例如用户服务设置 `/maple` 后，路径为 `/maple/actuator/prometheus`。可在 Prometheus 文本中搜索 `fengluo_`；端点访问权限由业务应用的安全配置决定。

### 配置开关

| 配置项 | 默认值 | 作用 |
| --- | --- | --- |
| `monitor.metrics.enabled` | `true` | 控制 SDK 补充指标的自动配置 |
| `monitor.metrics.jvm-enabled` | `true` | 内存池峰值/GC 后用量、阈值、进程内存和 CPU 时间、死锁数量 |
| `monitor.metrics.gc-enabled` | `true` | 订阅 GC 通知并记录带原因和动作的事件 Timer |
| `monitor.metrics.executor-enabled` | `true` | 存在 ThreadPoolSnapshotSource 时采集；默认通过 PoolReporter 适配 |
| `monitor.metrics.jvm-refresh-interval` | `10s` | 系统指标、死锁数量与 OSHI 明细缓存 TTL，至少 `1ms` |
| `monitor.metrics.sys-detail-info` | `false` | 开启 OSHI CPU 分项与内存明细 |
| `monitor.metrics.logging.enabled` | 属性类 `false`，条件缺省匹配 | 日志自动配置独立开关；请显式设置，见下文 |
| `monitor.metrics.logging.log-cap` | `1500` | 总日志队列容量，另有同等总容量的分级队列；必须至少为 5 |
| `monitor.metrics.logging.metrics-type` | `BASICEXPAND` | 当前仅这一枚举，装配固定使用 BasicExpandMetricsBinder |
| `monitor.metrics.executor-refresh-interval` | `10s` | 线程池快照与发现间隔，至少 `1ms` |
| `monitor.threadpool.dynamic.enabled` | `false` | 启用注解注册、调参和 PoolReporter 等线程池管理组件；当前同时会装配依赖 Nacos 的元数据上报器 |
| `monitor.jvm.extras.enabled` | `true` | 原有 micrometer-jvm-extras 进程扩展指标 |
| `monitor.exception.enabled` | `true` | 存在 MeterRegistry 的 Servlet 应用启用异常处理；切面另需 AOP 支持 |
| `monitor.banner.enabled` | `true` | 启动时打印 classpath 中的 OB 横幅 |

关闭 `monitor.metrics.enabled` 会关闭 JVM、GC、默认 Reporter 适配与线程池 Binder 配置；Actuator 基础指标、进程扩展指标、异常处理与日志采集由各自条件控制。尤其需要显式配置 `monitor.metrics.logging.enabled=false` 才能可靠关闭当前日志自动配置。应用可定义对应类型的 Binder Bean 替换默认实现。

`monitor.metrics.*` 通过 `MonitorMetricsProperties` 类型化绑定，配置元数据提供 IDE 提示。例如 `executor-refresh-interval: 10s` 对应 Java 的 `Duration.ofSeconds(10)`；配置统一使用上表的短横线命名。

### 自动配置与 Bean 归属

OB 模块通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 加载以下八个正式入口。业务应用引入 Starter 后无需扫描其配置包或手动导入配置类。

| 自动配置类（`com.guilu.config` 包） | 注册职责 | 条件与顺序 |
| --- | --- | --- |
| `DynamicPoolAutoConfiguration` | 线程池注册后处理器、PoolRegister、PoolInquirer、PoolUpdater、PoolReporter、PoolLifecycle、更新监听器、TpConfigUpdater，以及依赖 Nacos 的 TpMetaDataReporter | `monitor.threadpool.dynamic.enabled=true` |
| `MonitorMetricsAutoConfiguration` | JvmSupplementMetrics、GcMetricsBinder、MonitorMetricsProperties 及 Reporter → SPI 适配 | 在线程池配置之后加载；受总开关及分项开关控制 |
| `ThreadPoolMetricsAutoConfiguration` | ThreadPoolMetricsBinder | 在 MonitorMetricsAutoConfiguration 之后；需要 ThreadPoolSnapshotSource，且总开关和 executor-enabled 开启 |
| `LoggingMetricsAutoConfiguration` | BasicExpandMetricsBinder、ExpandAppender | 独立判断 monitor.metrics.logging.enabled；缺省匹配，不依赖 metrics 总开关 |
| `JvmExtrasAutoConfiguration` | ProcessMemoryMetrics、ProcessThreadMetrics、缺失时的 JvmInfoMetrics | 在 Boot 的 JVM 配置之后加载，受 `monitor.jvm.extras.enabled` 控制 |
| `GlobalExceptionAutoConfiguration` | GlobalExceptionHandler 和条件化的 GlobalExceptionAspect | 在 Registry 与 AOP 配置之后加载；需要 Servlet 环境及 MeterRegistry，切面另需 AOP 自动代理器且 `spring.aop.auto` 未关闭 |
| `ObservabilityAutoConfiguration` | 启动横幅 ApplicationRunner | 受 `monitor.banner.enabled` 控制，从 classpath 读取资源 |
| `TaskDispatchConfig` | `TaskManager`、`MfTaskRegister`、`ScheduledTaskRegister`、`MfSchedulerManager`、`TaskExecutionLog`、`TaskGroupManager` | `task.dispatch.enabled` 总开关（缺省开启）；`task.dispatch.type` 选择 `MFTASK`、`SPRINGSCHEDULED` 或两者；在 Boot 的 Quartz 自动配置之后加载 |

多数功能 Bean 使用 `@ConditionalOnMissingBean`，应用提供对应类型 Bean 时默认注册退让；日志配置中的 ExpandAppender Bean 没有该退让条件。线程池管理配置保留 `ThreadPoolUpdater`、`ThreadPoolInquirer`、`ThreadPoolReporter` 等既有 Bean 别名。

`ClientConfiguration` 与 `InstanceConfiguration` 已加入自动配置清单，宿主应用不再需要扫描 `com.guilu` 包即可获得实例管理与任务客户端能力。`server.servlet.context-path` 缺省为空，客户端会统一规范化路径斜杠。

`ThreadRegisterConfiguration` 与 `MonitorMetricsConfiguration` 为已弃用的显式导入兼容入口，分别转交线程池和指标正式配置；它们不再出现在自动配置清单中。新接入直接使用 Starter 和配置开关即可。禁用 `spring.aop.auto` 后，符合条件的异常处理器仍可注册，但不创建默认异常切面。

### 补充指标清单

| Micrometer 名称 | 类型、单位及标签 |
| --- | --- |
| `fengluo.jvm.memory.pool.peak` / `.collection` | Gauge，字节；`pool`、`area`、`value` 标签；value 为 init/used/committed/max |
| `fengluo.jvm.memory.pool.threshold.supported` / `.bytes` / `.count` / `.exceeded` | Gauge；`pool`、`kind` 标签；kind 为 usage/collection；bytes 单位为字节，其余为状态或累计次数 |
| `fengluo.system.memory.total` / `.free` | Gauge，字节 |
| `fengluo.process.memory.virtual` | Gauge，字节 |
| `fengluo.process.cpu.time` | FunctionCounter，进程累计 CPU 秒数 |
| `fengluo.jvm.threads.deadlocked` | Gauge，死锁线程数量 |
| `fengluo.jvm.gc.event` | Timer；`collector`、`cause`、`action` 标签；记录 GC 事件次数和耗时 |
| `fengluo.executor.size` / `.core` / `.max` / `.largest` / `.active` | Gauge，线程数；`pool` 标签 |
| `fengluo.executor.queue.size` / `.queue.remaining` | Gauge，队列任务数及剩余容量；`pool` 标签 |
| `fengluo.executor.tasks` / `.completed` | Gauge，任务累计数量快照；`pool` 标签 |
| `fengluo.executor.queue.capacity` / `.keep.alive` | Gauge，队列容量与线程存活秒数；无界容量输出 NaN |
| `fengluo.executor.status` / `.info` | Gauge，关闭状态及线程池元数据标签 |
| `fengluo.executor.rejected` | FunctionCounter，仅来源提供拒绝统计时注册 |

不支持或未知的数值输出为 NaN，阈值为 0 表示阈值检查关闭。采集不修改内存阈值、不重置峰值，也不自动开启线程 CPU/锁争用监控。GC Timer 仅统计订阅后的事件，输入毫秒由 Micrometer 转换为 Registry 的时间单位；Prometheus 输出为秒。

线程池指标复用 `PoolReporter` 和 `DynamicPoolSnapshot`：初始化时读取一次，之后定时发现新注册池并更新快照，移除不再上报的池对应指标。采集器只读线程池状态；关闭时停止自身采集线程并移除线程池指标，GC Binder 关闭时解除通知订阅。线程池自身的关闭仍由原有 PoolLifecycle 管理。

逐线程 CPU 时间、锁等待、死锁堆栈及完整 GC 前后内存详情通过 Monitor-Service 的 Java 采集方法按需读取，目前没有独立 HTTP 诊断控制器。线程池 info 指标包含 thread_id/thread_name 等元数据；逐线程堆栈不自动注册为标签。GC 并发阶段耗时拆分需另接 JFR/GC 日志；任务执行和排队耗时需上层任务装饰器记录，当前 Binder 不包装业务任务。

### 手动使用 Monitor-SDK

JvmSupplementMetrics、GcMetricsBinder 当前包声明为 `com.guilu.monitor.sdk`，ThreadPoolMetricsBinder 位于 `.sdk.binder`。以下导入对应当前源码包名。

手动接入使用 `com.fengluo:Fengluo-Monitor-SDK:1.0-SNAPSHOT`，由应用提供 Registry 与 ThreadPoolSnapshotSource。以下为业务方法内片段：

```java
// registry 为现有 MeterRegistry；source 为应用实现的 ThreadPoolSnapshotSource。
new JvmSupplementMetrics().bindTo(registry);
GcMetricsBinder gc = new GcMetricsBinder();
gc.bindTo(registry);
ThreadPoolMetricsBinder pools = new ThreadPoolMetricsBinder(source, Duration.ofSeconds(10));
pools.bindTo(registry);
```

已有 Starter 和 PoolReporter 时，可用 `com.guilu.metrics.PoolReporterSnapshotSource` 适配；该适配器不属于纯 SDK API。

手动调用本身只绑定这些指标，基础 JVM 指标由宿主应用选择。当前 SDK 依赖中也包含 Actuator 与 Prometheus Registry，若作为 Boot 依赖引入，仍需考虑宿主自动配置行为。SDK 不主动创建 HTTP 服务或推送远程平台。Starter 模式由 Spring 绑定并管理相应 Bean，无需重复手工绑定。

手动模式需在应用退出时调用 `pools.close()` 和 `gc.close()`，释放定时采集线程和 GC 通知订阅。Binder 不负责关闭传入的 Registry 或业务线程池。

### 日志指标接入边界

显式配置 `monitor.metrics.logging.enabled=true` 启用 Logback 内存快照与队列指标，`false` 关闭。该自动配置不受 `monitor.metrics.enabled` 控制；未配置日志开关时，条件中的 `matchIfMissing=true` 会匹配，即使属性对象默认值为 false。

`log-cap` 默认 1500、最少为 5。总队列容量为 C，五个级别队列合计容量也为 C；每条快照同时进入总队列与对应级别队列。满时淘汰旧记录保留新记录，应用退出后记录不会保留。当前支持 Logback，未实现 Log4j2 Appender 接入。

`total.offered` 记录直接 offer 成功次数，`total.evicted` 记录淘汰替换路径，不能将后者直接解释为新日志写入失败。日志 Binder 的 `close()` 目前为空；内存快照不提供集中存储、检索接口或异常堆栈。

## 构建与验证

```shell
mvn -pl Fengluo-Observability-Starter -am clean compile
mvn -pl Fengluo-Observability-Starter -am test
mvn -pl Geteway,Fengluo-User -am compile

# taskTp 模块任务组测试（H2 内存库，隔离 Nacos/MySQL）
mvn -pl Fengluo-TPAndTaskConfig -am \
  -Dtest='com.guilu.tasktest.*Test' \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

任务组测试套件当前包含 24 个用例，覆盖注解任务注册、DAG 调度、上下文传递、失败中断、重复下发、取消、聚合日志、关联校验和注册请求参数。详见 `doc/task-group-execution.md`。

此前工作区曾记录 Windows 下 OSHI/JNA 测试出现 `Invalid memory access`，以及 Monitor-Service 系统指标依赖原生初始化的问题；这属于历史验证结果，本次未复测。当前源码中的 `JvmSupplementMetrics`、`GcMetricsBinder` 包声明与 Starter 导入已对齐，旧记录中关于这两个类包名不一致的编译错误不再作为当前源码状态。
## 启动业务服务

账号与网关服务需要另行准备环境：

1. 准备 Nacos、MySQL 和 Redis，检查各模块 `bootstrap.yml` / `bootstrap-dev.yml`。
2. 在 Nacos 中准备配置引用的共享配置，核对环境、命名空间和最终生效值。
3. 准备用户、角色、菜单及关联表，初始化管理员和 `/maple/...` 权限，确认权限缓存已发布。
4. 编译所需服务：`mvn -pl Geteway,Fengluo-User -am compile`。

**凭据与证书**：仓库内各 `bootstrap.yml` 带有本地开发用的数据库与消息队列示例口令（例如 `root`/`123456`），`Fengluo-Auth/auth-service/src/main/resources/application.yml` 中的 `ENCRYPT_KEY_STORE_PASSWORD` 也带有默认值。这些仅限本地开发，部署前必须通过环境变量或 Nacos 覆盖并轮换。JWT 证书库 `MapleFall.jks`，需要自行生成，并通过 `ENCRYPT_KEY_STORE_LOCATION` 指定位置。

网关当前保留 `/maple/**` 前缀

```yaml
server:
  servlet:
    context-path: /maple
```

| 入口 | 默认地址 |
|---|---|
| 网关 | `http://localhost:10000` |
| 用户服务 | `http://localhost:10010` |
| 经网关登录 | `POST http://localhost:10000/maple/user/login` |
| 直连用户服务登录 | `POST http://localhost:10010/maple/user/login` |

上述路径依赖用户服务配置的 `/maple` context-path；网关保留此前缀。地址和端口以实际配置为准。登录需要验证码，不能只提交用户名和密码。

## 当前限制与后续方向
- Spring 接入和核心实现仍在同一模块，后续计划拆分 Core 与 Starter。
- 本地调参不代表跨实例同步；Nacos 下发、配置版本、实例应用结果与失败补偿待实现。
- DynamicTP 自带自动配置清单仍引用 Starter 中的类，单独引入 DynamicTP 的装配边界需进一步梳理。
- Quartz 是当前 `MFTASK` 的执行引擎；中心化任务管理 API、集群协调/分片仍需建设。通知投递、集中监控和业务日志检索也尚未形成完整链路。
- 任务组运行状态保存在应用内存中，应用重启后丢失；强制中断依赖业务方法响应中断标志，纯 CPU 任务可能继续执行到自然结束。任务组请求应指向具体实例，`instanceConfig` 匹配多个实例时每个实例会各自执行一份任务组。
- `Fengluo-TPAndTaskConfig` 当前配置为 `fl.auth.resource.enable: false`，其线程池与任务管理接口没有鉴权，不应暴露到不可信网络。
- 网关鉴权过滤器通过阻塞式 `StringRedisTemplate` 访问 Redis，运行在响应式线程上；网关也会聚合所有服务实例元数据中上报的免登录路径。
- 线程池快照经 Nacos 实例元数据上报，仅在应用就绪和配置更新后的定时刷新。
