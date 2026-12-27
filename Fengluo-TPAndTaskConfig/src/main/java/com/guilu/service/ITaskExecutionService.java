package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.query.TaskExecutionQueryDto;
import com.guilu.domain.po.TaskExecution;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 任务执行记录 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
public interface ITaskExecutionService extends IService<TaskExecution> {

    List<TaskExecution> getRecentTaskExecRecord(List<TaskExecutionLogRecord> records);

    Page<TaskExecution> pageQueryExecution(TaskExecutionQueryDto queryDto);

    Integer suppleByJsonFile(MultipartFile file);

    Boolean saveRecord(List<TaskExecution> entities);
}
