package com.guilu.config;

import com.guilu.DynamicThreadPool.DynamicPool;
import com.guilu.DynamicThreadPool.DynamicPools;
import com.guilu.annotation.DynamicThreadPool;
import com.guilu.annotation.MFTask;
import com.guilu.client.Search.EsClient;
import com.guilu.constant.EsIndexConstants;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.Result;
import com.guilu.enums.LogSourceType;
import com.guilu.scanService.AlertEsScanService;
import com.guilu.scanService.AlertPrometheusScanService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class NotificationConfig {
    @Resource
    private EsClient esClient;
    @Resource
    private AlertEsScanService alertEsScanService;
    @Resource
    private AlertPrometheusScanService alertPrometheusService;

    @Value("${monitor.metrics.log.source:PROMETHEUS}")
    private LogSourceType logSourceType;
    @DynamicThreadPool(name = "PushNoticePool")
    private static final DynamicPool dynamicPool = DynamicPools.ioIntensivePool();

    private volatile boolean esMetricsIndex = false;
    // 是否存在任务调度索引库
    private volatile boolean taskDispatchMetrics = false;

    @PostConstruct
    public void init() {
        if (logSourceType == LogSourceType.ES) {
            dynamicPool.execute(this::initEsIndex);
        }
        dynamicPool.execute(this::exitsTaskDispatchIndex);
    }

    /**
     * 每30秒扫描一次当前的指标判断是否触发。
     */
    @MFTask(name = "指标扫描器", cron = "0/30 * * * * ?", startup = true)
    public void scanMetricsTask() {
        if (logSourceType == null) {
            return;
        }
        dynamicPool.execute(()->{
            if (logSourceType == LogSourceType.ES) {
                scanEsMetrics();
            } else {
                scanPrometheusMetrics();
            }
        });

    }

    /**
     * 扫描 ES 中的指标并按告警规则触发事件/通知。
     */
    private void scanEsMetrics() {
        if (!esMetricsIndex) {
            initEsIndex();
        }
        if (!esMetricsIndex) {
            log.error("ES:指标索引库不可用，跳过本轮扫描");
            return;
        }
        try {
            alertEsScanService.scan();
        } catch (Exception e) {
            log.error("ES:指标告警扫描失败", e);
        }
    }

    /**
     * 扫描 Prometheus 中的指标
     */
    private void scanPrometheusMetrics() {
        alertPrometheusService.scan();
    }

    /**
     * 初始化 ES 指标库
     */
    private synchronized void initEsIndex() {
        esMetricsIndex = alertEsScanService.ensureMetricsIndex();
    }

    /**
     * 校验 ES 任务调度索引记录库是否存在
     */
    private void exitsTaskDispatchIndex() {
        try {
            Result<Boolean> result = esClient.exitedIndex(EsIndexConstants.TASKDISPATCHLOG);
            if (result == null || result.getCode() != ResultInfo.Code.SUCCESS) {
                log.error("ES:任务调度索引库校验失败, code={}, message={}",
                        result == null ? null : result.getCode(),
                        result == null ? null : result.getMessage());
                taskDispatchMetrics = false;
                return;
            }
            taskDispatchMetrics = Boolean.TRUE.equals(result.getData());
        } catch (Exception e) {
            log.error("ES:任务调度索引库校验失败", e);
            taskDispatchMetrics = false;
        }
    }
}
