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
import org.elasticsearch.cluster.metadata.MappingMetadata;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class EsIndexService {
    @Resource
    private RestHighLevelClient esClient;
    public void updateTheIndex(IndexProperties indexProperties) {
        CreateIndexRequest indexRequest = EsIndexUtils.createIndexRequest(indexProperties);
        try {
            CreateIndexResponse indexResponse = EsIndexUtils.createIndexResponse(esClient, indexRequest);
            if(!indexResponse.isAcknowledged()){
                throw new BadRequestException("新增索引失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void increaseIndex(String index, IndexMapping indexMapping) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.updateIndexResponse(esClient,index, indexMapping);
            if(!acknowledgedResponse.isAcknowledged()){
                throw new BadRequestException("索引追加失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    public void increaseIndexMappings(String index,Collection<IndexMapping> indexMappings){
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.updateIndexResponse(esClient,index, indexMappings);
            if(!acknowledgedResponse.isAcknowledged()){
                throw new BadRequestException("索引追加失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void deleteIndexs(Collection<String> indexes) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.deleteIndexResponse(esClient, indexes);
            if(acknowledgedResponse.isAcknowledged()){
                throw new BadRequestException("索引删除失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void deleteIndex(String index) {
        try {
            AcknowledgedResponse acknowledgedResponse = EsIndexUtils.deleteIndexResponse(esClient, index);
            if(acknowledgedResponse.isAcknowledged()){
                throw new BadRequestException("索引删除失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public IndexProperties getIndexInfo(String index) {
        try {
            GetIndexResponse indexResponse = EsIndexUtils.getIndexResponse(esClient, index);
            String index1 = indexResponse.getIndices()[0];
            Map<String, MappingMetadata> mappings = indexResponse.getMappings();
            List<IndexMapping> indexMappings = new ArrayList<>();

            mappings.forEach((indexName, mappingMetadata) -> {
                Map<String, Object> sourceAsMap = mappingMetadata.sourceAsMap();
                //递归获取mapping映射
                Object propsObj = sourceAsMap.get("properties");
                //非mapMapping对象直接返回
                if (!(propsObj instanceof Map)) {
                    return;
                }
                Map<String, Object> properties = (Map<String, Object>) propsObj;

                properties.forEach((fieldName, fieldDefObj) -> {
                    if (!(fieldDefObj instanceof Map)) {
                        return;
                    }
                    Map<String, Object> fieldDef = (Map<String, Object>) fieldDefObj;

                    String typeStr = (String) fieldDef.get("type");
                    if (typeStr == null) {
                        typeStr = fieldDef.containsKey("properties") ? "object" : "keyword";
                    }

                    Object indexVal = fieldDef.get("index");
                    boolean isIndex = indexVal == null || Boolean.TRUE.equals(indexVal);
                    EsDataType dataType = EsDataType.ofToDataType(typeStr);

                    IndexMapping build = IndexMapping.builder()
                            .field(fieldName)
                            .type(dataType)
                            .index(isIndex)
                            .build();
                    if(dataType.equals(EsDataType.KEYWORD)){
                        build.setAnalyzer((String)fieldDef.get("analyzer"));
                    }
                    indexMappings.add(build);
                });
            });
            return new IndexProperties(index1,indexMappings);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Boolean exitedIndex(String index) throws IOException {
        GetIndexRequest indexRequest = EsIndexUtils.getIndexRequest(index);
        return esClient.indices().exists(indexRequest, RequestOptions.DEFAULT);
    }

    public void createIndexByProperties(IndexProperties indexProperties) {
        try {
            CreateIndexResponse indexResponse = EsIndexUtils.createIndexResponse(esClient,
                    EsIndexUtils.createIndexRequest(indexProperties));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void createIndex(String index, String mapping) {
        try {
            EsIndexUtils.createIndexResponse(
                    esClient,EsIndexUtils.createIndexRequest(index,mapping)
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void createIndexByObject(Object param) {
        CreateIndexRequest indexRequest = EsIndexUtils.createIndexRequest(param);
        try {
            EsIndexUtils.createIndexResponse(esClient,indexRequest);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
