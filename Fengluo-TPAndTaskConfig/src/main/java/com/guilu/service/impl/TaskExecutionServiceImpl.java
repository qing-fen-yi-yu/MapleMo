package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.client.Search.EsClient;
import com.guilu.constant.EsIndexConstants;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.EsMappingUtils;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.domain.dto.query.TaskExecutionQueryDto;
import com.guilu.domain.po.Task.TaskExecutionRecord;
import com.guilu.domain.po.TaskExecution;
import com.guilu.domain.query.QueryPage;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.dto.EsMapping.TaskDispatchLogMapping;
import com.guilu.exception.BusinessException.CommonException;
import com.guilu.mapper.TaskExecutionMapper;
import com.guilu.service.ITaskExecutionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.BeanUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 任务执行记录 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskExecutionServiceImpl extends ServiceImpl<TaskExecutionMapper, TaskExecution> implements ITaskExecutionService {
    private final QueryCreateUtils<TaskExecution> queryCreateUtils = new QueryCreateUtils<>();
    private final EsClient esClient;
    @Value("${task.dispatch.log.es:false}")
    private boolean esLog;

    @Override
    public List<TaskExecution> getRecentTaskExecRecord(List<TaskExecutionLogRecord> records) {
        List<TaskExecutionRecord> list = records
                .stream().map(TaskExecutionLogRecord::getTaskExecution)
                .toList();
        return BeanUtils.copyList(list,TaskExecution.class);
    }

    @Override
    public Page<TaskExecution> pageQueryExecution(TaskExecutionQueryDto queryDto) {
        QueryWrapper<TaskExecution> taskExecutionQueryWrapper = queryCreateUtils.generateQueryWrapper(queryDto);
        QueryPage page = queryDto.getPage();
        return page(new Page<>(page.getCurrent(),page.getPageSize()),taskExecutionQueryWrapper);
    }

    @Override
    public Integer suppleByJsonFile(MultipartFile file) {
        try {
            String jsonStr = StreamUtils.copyToString(
                    file.getInputStream(), StandardCharsets.UTF_8);
            List<TaskExecution> list = new ArrayList<>();
            for (Object o : JsonUtils.parseArray(jsonStr)) {
                TaskExecutionLogRecord taskExecutionLogRecord = BeanUtils.copyBean(o, TaskExecutionLogRecord.class);
                list.add(BeanUtils.toBean(taskExecutionLogRecord.getTaskExecution(),TaskExecution.class));
            }
            ITaskExecutionService taskExecutionService = (ITaskExecutionService) AopContext.currentProxy();
            if(taskExecutionService.saveBatch(list))
                return list.size();
        } catch (IOException e) {
            throw new CommonException(e.getMessage());
        }
        return 0;
    }

    @Transactional
    @Override
    public Boolean saveRecord(List<TaskExecution> entities) {
        boolean saved = saveBatch(entities);
        if (saved && esLog && entities != null && !entities.isEmpty()) {
            syncToEs(entities);
        }
        return saved;
    }

    /**
     * 将任务执行记录同步到 ES。
     * ES 写入失败只记录日志，不影响已落库的数据库记录。
     */
    private void syncToEs(List<TaskExecution> entities) {
        try {
            Result<Boolean> existResult = esClient.exitedIndex(EsIndexConstants.TASKDISPATCHLOG);
            if (existResult == null || existResult.getCode() != ResultInfo.Code.SUCCESS) {
                log.error("ES:任务调度索引库校验失败, code={}, message={}",
                        existResult == null ? null : existResult.getCode(),
                        existResult == null ? null : existResult.getMessage());
                return;
            }
            if (!Boolean.TRUE.equals(existResult.getData())) {
                Result<Void> createResult = esClient.createIndex(
                        IndexProperties.from(TaskDispatchLogMapping.class));
                if (createResult == null || createResult.getCode() != ResultInfo.Code.SUCCESS) {
                    log.error("ES:任务调度索引库创建失败, code={}, message={}",
                            createResult == null ? null : createResult.getCode(),
                            createResult == null ? null : createResult.getMessage());
                    return;
                }
            }

            List<Map<String, Object>> documents = entities.stream()
                    .map(this::toEsDocument)
                    .toList();
            Result<Integer> insertResult = esClient.bulkInsertDoc(
                    EsIndexConstants.TASKDISPATCHLOG, documents);
            if (insertResult == null || insertResult.getCode() != ResultInfo.Code.SUCCESS) {
                log.error("ES:任务执行记录写入失败, code={}, message={}",
                        insertResult == null ? null : insertResult.getCode(),
                        insertResult == null ? null : insertResult.getMessage());
                return;
            }
            Integer inserted = insertResult.getData();
            if (inserted == null || inserted != documents.size()) {
                log.error("ES:任务执行记录部分写入失败, total={}, success={}",
                        documents.size(), inserted);
            }
        } catch (Exception e) {
            log.error("ES:任务执行记录写入异常", e);
        }
    }

    private Map<String, Object> toEsDocument(TaskExecution entity) {
        TaskDispatchLogMapping mapping = new TaskDispatchLogMapping();
        BeanUtils.copyProperties(entity, mapping, "status");
        if (entity.getStatus() != null) {
            mapping.setStatus(entity.getStatus().getStatus());
        }
        return EsMappingUtils.toDocumentMap(mapping);
    }
}
