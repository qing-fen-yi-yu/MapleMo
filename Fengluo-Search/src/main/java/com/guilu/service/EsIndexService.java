package com.guilu.service;

import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.enums.EsDataType;
import com.guilu.exception.RequestException.BadRequestException;
import com.guilu.utils.EsIndexUtils;
import jakarta.annotation.Resource;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.CreateIndexResponse;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.client.indices.GetIndexResponse;
import org.elasticsearch.client.indices.PutMappingRequest;
import org.elasticsearch.cluster.metadata.MappingMetadata;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

@Service
public class EsIndexService {
    @Resource
    private RestHighLevelClient esClient;
    private static final Set<String> INDEXS = new HashSet<>();

    public void updateTheIndex(IndexProperties indexProperties) {
        if (indexProperties == null || indexProperties.getIndex() == null
                || indexProperties.getIndex().isBlank()) {
            throw new BadRequestException("索引属性或索引名称为空");
        }
        try {
            PutMappingRequest indexRequest = EsIndexUtils.updateMappingRequest(indexProperties);
            AcknowledgedResponse response = EsIndexUtils.updateIndexResponse(esClient, indexRequest);
            requireAcknowledged(response, "索引 mapping 更新失败");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void increaseIndex(String index, IndexMapping indexMapping) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.updateIndexResponse(esClient, index, indexMapping);
            requireAcknowledged(acknowledgedResponse, "索引追加失败");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void increaseIndexMappings(String index, Collection<IndexMapping> indexMappings) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.updateIndexResponse(esClient, index, indexMappings);
            requireAcknowledged(acknowledgedResponse, "索引追加失败");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void deleteIndexs(Collection<String> indexes) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.deleteIndexResponse(esClient, indexes);
            requireAcknowledged(acknowledgedResponse, "索引删除失败");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void deleteIndex(String index) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.deleteIndexResponse(esClient, index);
            requireAcknowledged(acknowledgedResponse, "索引删除失败");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public IndexProperties getIndexInfo(String index) {
        try {
            GetIndexResponse indexResponse = EsIndexUtils.getIndexResponse(esClient, index);
            String[] indices = indexResponse.getIndices();
            String actualIndex = indices != null && indices.length > 0 ? indices[0] : index;
            Map<String, MappingMetadata> mappings = indexResponse.getMappings();
            List<IndexMapping> indexMappings = new ArrayList<>();
            if (mappings != null) {
                MappingMetadata metadata = mappings.get(actualIndex);
                if (metadata == null && !mappings.isEmpty()) {
                    metadata = mappings.values().iterator().next();
                }
                if (metadata != null) {
                    Map<String, Object> sourceAsMap = metadata.sourceAsMap();
                    Object propsObj = sourceAsMap == null ? null : sourceAsMap.get("properties");
                    if (propsObj instanceof Map<?, ?> properties) {
                        collectMappings(properties, "", indexMappings);
                    }
                }
            }
            return new IndexProperties(actualIndex, indexMappings);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private void collectMappings(Map<?, ?> properties, String parent, List<IndexMapping> result) {
        properties.forEach((key, value) -> {
            if (!(key instanceof String fieldName) || !(value instanceof Map<?, ?> rawFieldDef)) {
                return;
            }
            Map<String, Object> fieldDef = (Map<String, Object>) rawFieldDef;
            String fullName = parent.isEmpty() ? fieldName : parent + "." + fieldName;
            Object nestedProperties = fieldDef.get("properties");
            if (nestedProperties instanceof Map<?, ?> nested && !nested.isEmpty()) {
                collectMappings(nested, fullName, result);
                return;
            }
            String typeStr = fieldDef.get("type") instanceof String s ? s : null;
            if (typeStr == null) {
                typeStr = fieldDef.containsKey("properties") ? EsDataType.OBJECT.getType() : EsDataType.KEYWORD.getType();
            }
            Object indexVal = fieldDef.get("index");
            boolean isIndex = indexVal == null || Boolean.TRUE.equals(indexVal)
                    || "true".equalsIgnoreCase(String.valueOf(indexVal));
            EsDataType dataType = EsDataType.ofToDataType(typeStr);
            if (dataType == null) {
                dataType = EsDataType.KEYWORD;
            }
            IndexMapping.IndexMappingBuilder builder = IndexMapping.builder()
                    .field(fullName)
                    .type(dataType)
                    .index(isIndex);
            if (dataType == EsDataType.TEXT && fieldDef.get("analyzer") instanceof String analyzer) {
                builder.analyzer(analyzer);
            }
            result.add(builder.build());
        });
    }

    public Boolean exitedIndex(String index) throws IOException {
        GetIndexRequest indexRequest = EsIndexUtils.getIndexRequest(index);
        return esClient.indices().exists(indexRequest, RequestOptions.DEFAULT);
    }

    public void createIndexByProperties(IndexProperties indexProperties) {
        if (indexProperties == null || indexProperties.getIndex() == null
                || indexProperties.getIndex().isBlank()) {
            throw new BadRequestException("索引属性不能为空");
        }
        String index = indexProperties.getIndex().trim().toLowerCase();
        try {
            if (!INDEXS.contains(index)) {
                if (!exitedIndex(index)) {
                    indexProperties.setIndex(index);
                    CreateIndexResponse indexResponse = EsIndexUtils.createIndexResponse(esClient,
                            EsIndexUtils.createIndexRequest(indexProperties));
                    requireAcknowledged(indexResponse, "索引创建失败");
                }
                INDEXS.add(index);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void createIndex(String index, String mapping) {
        if (index == null || index.isBlank()) {
            throw new BadRequestException("索引名不能为空");
        }
        index = index.trim().toLowerCase();
        try {
            if (!INDEXS.contains(index)) {
                if (!exitedIndex(index)) {
                    CreateIndexResponse indexResponse = EsIndexUtils.createIndexResponse(
                            esClient, EsIndexUtils.createIndexRequest(index, mapping));
                    requireAcknowledged(indexResponse, "索引创建失败");
                }
                INDEXS.add(index);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void requireAcknowledged(AcknowledgedResponse response, String message) {
        if (response == null || !response.isAcknowledged()) {
            throw new BadRequestException(message);
        }
    }
}
