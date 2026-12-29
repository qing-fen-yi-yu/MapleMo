package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.client.Search.EsClient;
import com.guilu.constant.EsIndexConstants;
import com.guilu.domain.Result;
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
        boolean b = saveBatch(entities);
        if(esLog && b){
            Result<Boolean> result = esClient.exitedIndex(EsIndexConstants.TASKDISPATCHLOG);
            Boolean data = result.getData();
            if(Boolean.FALSE.equals(data)){
                //索引不存在先创建索引
                esClient.createIndex(new TaskDispatchLogMapping());
            }
            if(data == null){
                log.error("Es端响应错误,errCode{},errMsg{}",result.getCode(),result.getMessage());
            } else {
                //记录日志
                Result<Integer> integerResult = esClient.bulkInsertDoc(EsIndexConstants.TASKDISPATCHLOG, entities);
                if(!integerResult.getData().equals(entities.size())){
                    log.error("{}条数据未插入成功",entities.size()-integerResult.getData());
                }
            }
        }
        return b;
    }
}
