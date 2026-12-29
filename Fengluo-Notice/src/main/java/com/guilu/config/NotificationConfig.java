package com.guilu.config;

import com.guilu.DynamicThreadPool.DynamicPool;
import com.guilu.DynamicThreadPool.DynamicPools;
import com.guilu.annotation.DynamicThreadPool;
import com.guilu.annotation.MFTask;
import com.guilu.client.Search.EsClient;
import com.guilu.constant.EsIndexConstants;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.Result;
import com.guilu.domain.po.AlertRule;
import com.guilu.dto.EsMapping.MetricsMapping;
import com.guilu.enums.LogSourceType;
import com.guilu.service.IAlertNotificationService;
import com.guilu.service.IAlertRuleChannelService;
import com.guilu.service.IAlertRuleService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.List;


@Slf4j
@Configuration
public class NotificationConfig {
    @Resource
    private EsClient esClient;
    @Resource
    private IAlertRuleService alertRuleService;
    @Resource
    private IAlertRuleChannelService alertRuleChannelService;
    @Resource
    private IAlertNotificationService alertNotificationService;

    @Value("${monitor.metrics.log.source:PROMETHEUS}")
    private LogSourceType logSourceType;
    @DynamicThreadPool(name = "PushNoticePool")
    private static final DynamicPool dynamicPool = DynamicPools.ioIntensivePool();

    private Boolean esMetricsIndex = false;
    //是否存在任务调度索引库
    private Boolean taskDispatchMetrics = false;

    @PostConstruct
    public void init(){
        if(logSourceType == LogSourceType.ES){
            dynamicPool.execute(this::initEsIndex);
        }
        dynamicPool.execute(this::exitsTaskDispatchIndex);
    }
    /**
     * 每30秒扫描一次当前的指标判断是否触发
     */
    @MFTask(name = "指标扫描器",cron = "0/30 * * * * ?",startup = true)
    public void scanMetricsTask(){
        if(logSourceType == null){
            return;
        }
        switch (logSourceType){
            case ES -> scanEsMetrics();
            default -> scanPrometheusMetrics();
        }
    }
    /**
     * 获取告警规则数据
     */
    private List<AlertRule> getDataRule(){
        return alertRuleService.getCurActiveRule();
    }
    /**
     * 扫描es数据库中指标
     */
    private void scanEsMetrics(){
        if(!esMetricsIndex){
            init();
            if(!esMetricsIndex){
                log.error("es索引库构建失败");
                return;
            }
        }

    }
    /**
     * 扫描Prometheus中的指标
     */
    private void scanPrometheusMetrics(){
    }

    /**
     * 初始化es指标库
     */
    private void initEsIndex(){
        try {
            Boolean res = esClient.exitedIndex(EsIndexConstants.MONITORMETRICS).getData();
            if(!res){
                int code = esClient.createIndex(new MetricsMapping()).getCode();
                esMetricsIndex = ResultInfo.Code.SUCCESS == code;
            } else {
                esMetricsIndex = true;
            }
        } catch (Exception e){
            esMetricsIndex = false;
            log.error("ES:加载指标记录索引库失败",e);
        }
    }

    /**
     * es任务调度索引记录库是否存在
     */
    private void exitsTaskDispatchIndex(){
        try {
            Result<Boolean> taskDispatchMetrics1 = esClient.exitedIndex(EsIndexConstants.TASKDISPATCHLOG);
            taskDispatchMetrics = taskDispatchMetrics1.getCode() == ResultInfo.Code.SUCCESS;
        } catch (Exception e){
            log.error("ES:任务调度索引库校验失败",e);
            taskDispatchMetrics = false;
        }
    }
}
