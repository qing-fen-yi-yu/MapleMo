package com.guilu.domain.dto.task;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class TaskGroupCancelRequest {
    private Long groupId;
    private Boolean isRemove;
}
