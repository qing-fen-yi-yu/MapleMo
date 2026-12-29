package com.guilu.utils;

import cn.hutool.json.JSONObject;
import com.guilu.domain.dto.Es.EsMappingUtils;
import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.enums.EsDataType;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;

/**
 * ES 索引与字段反射工具类。
 * <p>
 * 具体映射逻辑收敛到 {@link EsMappingUtils}，Search 模块保留原有工具方法作为兼容入口。
 */
public class EsReflectionUtils {

    public static JSONObject getParamJson(Object param) {
        return EsMappingUtils.getParamJson(param);
    }

    public static String getParamJsonStr(Object param) {
        return EsMappingUtils.toDocumentJson(param);
    }

    public static String getIndexName(Object param) {
        return EsMappingUtils.getIndexName(param);
    }

    public static String getIndexMapping(Object param) {
        return EsMappingUtils.getIndexMapping(param);
    }

    public static String getIndexName(Class<?> paramClass) {
        return EsMappingUtils.getIndexName(paramClass);
    }

    public static String getIndexMapping(Class<?> paramClass) {
        return EsMappingUtils.getIndexMapping(paramClass);
    }

    public static JSONObject getIndexPropertiesJsonObject(IndexProperties indexProperties) {
        return EsMappingUtils.getIndexPropertiesJsonObject(indexProperties);
    }

    public static JSONObject getIndexPropertiesJsonObject(Collection<IndexMapping> indexMappings) {
        return EsMappingUtils.getIndexPropertiesJsonObject(indexMappings);
    }

    public static String getIndexPropertiesJson(IndexProperties indexProperties) {
        return EsMappingUtils.getIndexPropertiesJson(indexProperties);
    }

    public static String getIndexPropertiesJson(Collection<IndexMapping> indexMappings) {
        return EsMappingUtils.getIndexPropertiesJson(indexMappings);
    }

    public static List<Field> getTheClassField(Class<?> clazz) {
        return EsMappingUtils.collectFields(clazz);
    }

    public static EsDataType getType(Class<?> clazz) {
        return EsMappingUtils.inferType(clazz);
    }
}
