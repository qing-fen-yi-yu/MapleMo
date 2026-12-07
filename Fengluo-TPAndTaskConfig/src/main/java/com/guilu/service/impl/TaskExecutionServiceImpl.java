package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.query.TaskExecutionQueryDto;
import com.guilu.domain.po.Task.TaskExecutionRecord;
import com.guilu.domain.po.TaskExecution;
import com.guilu.domain.query.QueryPage;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.exception.BusinessException.CommonException;
import com.guilu.mapper.TaskExecutionMapper;
import com.guilu.service.ITaskExecutionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.BeanUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.aop.framework.AopContext;
import org.springframework.aop.support.AopUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * <p>
 * 任务执行记录 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@Service
@RequiredArgsConstructor
public class TaskExecutionServiceImpl extends ServiceImpl<TaskExecutionMapper, TaskExecution> implements ITaskExecutionService {
    private final QueryCreateUtils<TaskExecution> queryCreateUtils = new QueryCreateUtils<>();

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
}
