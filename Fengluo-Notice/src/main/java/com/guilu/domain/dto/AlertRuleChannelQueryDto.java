package com.guilu.domain.dto;


import com.guilu.domain.query.QueryPage;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlertRuleChannelQueryDto extends QueryPage {
    private Long id;
    private Long ruleId;
    private Long channelId;
    private Integer enabled;
}
