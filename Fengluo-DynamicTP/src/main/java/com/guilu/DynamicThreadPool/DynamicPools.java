package com.guilu.DynamicThreadPool;

import com.guilu.domain.po.ThreadPool.CommonThreadPoolConfig;
import com.guilu.enums.BlockingQueueType;
import com.guilu.enums.RejectHandlerType;
import com.guilu.enums.ThreadFactoryType;
import com.guilu.exception.BusinessException.BadDataException;
import org.springframework.util.StringUtils;

import static com.guilu.DynamicThreadPool.DynamicPool.nextPoolId;

public class DynamicPools {
    private static final int  CPU_CORES = Runtime.getRuntime().availableProcessors();

    private static final int  MIN_CORE_POOL_SIZE      = 2;
    private static final int DEFAULT_KEEP_ALIVE_SEC   = 60;
    private static final int  CPU_QUEUE_CAPACITY      = 1024;
    private static final int  IO_QUEUE_CAPACITY       = 2048;

    private static final String THREAD_FACTORY_NAME   = "DYNAMIC";
    private static final String REJECT_POLICY_NAME    = RejectHandlerType.DYNAMIC.name();
    private static final String QUEUE_TYPE_NAME       = BlockingQueueType.CAPACITYBLOCKINGQUEUE.getQueueName();


    /** IO 密集型*/
    public static DynamicPool ioIntensivePool() {
        return ioIntensivePool(nextPoolId());
    }
    public static DynamicPool ioIntensivePool(Long id) {
        return ioIntensivePool(id, "io-pool-" + id);
    }
    public static DynamicPool ioIntensivePool(Long id, String poolName) {
        //IO密集型默认cpu数量*2+1
        int core = Math.max(MIN_CORE_POOL_SIZE, CPU_CORES * 2 + 1);
        int max  = Math.max(core, CPU_CORES * 8);
        return build(id, poolName, core, max, IO_QUEUE_CAPACITY);
    }

    /** CPU 密集型 */
    public static DynamicPool cpuIntensivePool() {
        return cpuIntensivePool(nextPoolId());
    }
    public static DynamicPool cpuIntensivePool(Long id) {
        return cpuIntensivePool(id, "cpu-pool-" + id);
    }
    public static DynamicPool cpuIntensivePool(Long id, String poolName) {
        //cpu密集型核数+1即可，
        int core = CPU_CORES + 1;
        return build(id, poolName, core, core, CPU_QUEUE_CAPACITY);
    }

    private static DynamicPool build(Long id, String poolName, int core, int max, int queueCapacity) {
        if (id == null)            throw new BadDataException("线程池 id 不能为空");
        if (!StringUtils.hasText(poolName)) throw new BadDataException("线程池名称不能为空");

        CommonThreadPoolConfig cfg = new CommonThreadPoolConfig();
        cfg.setPoolName(poolName);
        cfg.setCorePoolSize(core);
        cfg.setMaxPoolSize(max);
        cfg.setKeepAliveSeconds(DEFAULT_KEEP_ALIVE_SEC);
        cfg.setBlockingQueueType(QUEUE_TYPE_NAME);
        cfg.setQueueCapacity(queueCapacity);
        cfg.setThreadFactory(ThreadFactoryType.valueOf(THREAD_FACTORY_NAME));
        cfg.setRejectedPolicy(REJECT_POLICY_NAME);
        cfg.setAllowCoreThreadTimeout(1);
        return new DynamicPool(cfg, id);
    }
}
