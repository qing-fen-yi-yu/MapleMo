package com.guilu.dto.EsMapping;

import com.guilu.annotations.esAnno.EsField;
import com.guilu.annotations.esAnno.EsIndex;
import com.guilu.constant.EsIndexConstants;
import com.guilu.enums.EsDataType;

import java.time.Instant;
import java.util.Map;

@EsIndex(EsIndexConstants.MONITORMETRICS)
public class MetricsMapping {
    @EsField(value = "@timestamp", type = EsDataType.DATE)
    private Instant timestamp;
    @EsField(type = EsDataType.KEYWORD)
    private String service;
    @EsField(type = EsDataType.KEYWORD)
    private String instance;
    @EsField(type = EsDataType.KEYWORD)
    private String metric;
    @EsField(type = EsDataType.DOUBLE)
    private Double value;
    @EsField(type = EsDataType.FLATTENED)
    private Map<String, String> labels;
}