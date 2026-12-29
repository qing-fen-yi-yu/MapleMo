package com.guilu.utils;

import cn.hutool.json.JSONObject;
import com.guilu.annotations.esAnno.EsField;
import com.guilu.annotations.esAnno.EsIndex;
import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.enums.EsDataType;
import com.guilu.exception.BusinessException.BadDataException;
import org.apache.logging.log4j.util.StringBuilders;

import java.lang.reflect.Field;
import java.time.*;
import java.util.*;

// Es索引与字段反射工具类
public class EsReflectionUtils {
    /**
     * 根据传入的类转换为对应的json请求字段
     */
    public static JSONObject getParamJson(Object param){
        Class<?> paramClass = param.getClass();
        List<Field> declaredFields = getTheClassField(paramClass);
        JSONObject jsonObject = JsonUtils.createObj();
        // 遍历字段将字段值与es的Key进行映射对照
        for (Field field : declaredFields) {
            field.setAccessible(true);
            try {
                String filedName = field.getAnnotation(EsField.class).value();
                String name;
                if(filedName == null || filedName.isBlank()){
                    name = field.getName();
                } else {
                    name = filedName;
                }
                Object value = field.get(param);
                if(value != null){
                    jsonObject.set(name,value);
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        return jsonObject;
    }
    public static String getParamJsonStr(Object param){
        return getParamJson(param).toJSONString(0);
    }
    /**
     * 索引与字段映射Json构建器
     */
    public static String getIndexName(Object param){
        return getIndexName(param instanceof Class<?>?(Class<?>)param : param.getClass());
    }
    public static String getIndexMapping(Object param){
        return getIndexMapping(param instanceof Class<?>?(Class<?>)param : param.getClass());
    }
    public static String getIndexName(Class<?> paramClass){
        EsIndex annotation = paramClass.getAnnotation(EsIndex.class);
        if(annotation == null || annotation.value().isBlank()){
            //采用类名小写
            return paramClass.getSimpleName().toLowerCase();
        }
        return annotation.value();
    }
    public static String getIndexMapping(Class<?> paramClass){
        List<Field> theClassField = getTheClassField(paramClass);
        List<IndexMapping> indexMappings = new ArrayList<>();
        for (Field field : theClassField) {
            field.setAccessible(true);
            EsField annotation = field.getAnnotation(EsField.class);
            IndexMapping.IndexMappingBuilder builder = IndexMapping.builder();
            if(annotation == null){
                //按照默认类型构建
                builder.field(field.getName());
                builder.index(true);
                builder.type(getType(field.getType()));
            } else {
                //注解定制化构建
                if(annotation.value().isBlank()) builder.field(field.getName());
                else builder.field(annotation.value());
                Class<?> fieldType = field.getType();
                if(fieldType.equals(String.class) || fieldType.equals(StringBuilder.class) || fieldType.equals(StringBuilders.class)){
                    if (annotation.type().equals(EsDataType.TEXT)) {
                        builder.analyzer(annotation.tokenizer());
                    }
                }
                builder.index(annotation.fieldIndex());
            }
            indexMappings.add(builder.build());
        }
        return getIndexPropertiesJson(new IndexProperties(null,indexMappings));
    }
    // Index属性类->Properties的索引构建
    public static String getIndexPropertiesJson(IndexProperties indexProperties){
        return getIndexPropertiesJsonObject(indexProperties).toJSONString(0);
    }
    public static String getIndexPropertiesJson(Collection<IndexMapping> indexMappings){
        return getIndexPropertiesJsonObject(indexMappings).toJSONString(0);
    }
    public static JSONObject getIndexPropertiesJsonObject(IndexProperties indexProperties){
        return getIndexPropertiesJsonObject(indexProperties.getMapping());
    }
    public static JSONObject getIndexPropertiesJsonObject(Collection<IndexMapping> indexMappings){
        JSONObject jsonProperties =  JsonUtils.createObj();
        indexMappings.forEach(mapping -> {
            String field = mapping.getField();
            EsDataType type = mapping.getType();
            if(field == null || type == null || field.isBlank() || type.getType().isBlank()){
                throw new BadDataException("字段与类型禁止为空");
            }
            String analyzer = mapping.getAnalyzer();
            JSONObject fieldJson = JsonUtils.createObj()
                    .set("type", type.getType())
                    .set("index", mapping.getIndex());
            if(type == EsDataType.TEXT && analyzer != null && !analyzer.isBlank()){
                fieldJson.set("analyzer", analyzer);
            }
            jsonProperties.set(field, fieldJson);
        });
        return JsonUtils.createObj()
                .set("properties", jsonProperties);
    }
    /**
     * 获取类上的所有字段
     */
    private static List<Field> getTheClassField(Class<?> clazz){
        ArrayList<Field> fields = new ArrayList<>();
        while(clazz != null && clazz != Object.class){
            if(clazz.getName().startsWith("java.") || clazz.getName().startsWith("javax.")) {
                break;
            }
            Field[] declaredFields = clazz.getDeclaredFields();
            fields.addAll(Arrays.asList(declaredFields));
            clazz = clazz.getSuperclass();
        }
        return fields;
    }

    //精确值类型
    private static final Set<Class<?>> ACCURATE_TYPES = Set.of(
            Integer.class, int.class,
            Long.class, long.class,
            Short.class, short.class,
            Byte.class, byte.class,
            Double.class, double.class,
            Float.class, float.class
    );
    //like的默认查询类型
    private static final Set<Class<?>> STR_TYPES = Set.of(
            String.class,
            Character.class, char.class,StringBuilder.class,StringBuffer.class
    );
    private static final Set<Class<?>> DATE_TYPES = Set.of(
            LocalDate.class, LocalDateTime.class, LocalTime.class, ZonedDateTime.class, OffsetDateTime.class, OffsetTime.class
    );

    /**
     * 基础类型解析
     */
    private static EsDataType getType(Class<?> clazz){
        if(clazz.equals(Boolean.class) || clazz.equals(boolean.class)){
            return EsDataType.BOOLEAN;
        }
        if(STR_TYPES.contains(clazz)){
            return EsDataType.KEYWORD;
        }
        if(DATE_TYPES.contains(clazz)){
            return EsDataType.DATE;
        }
        if(ACCURATE_TYPES.contains(clazz)){
            if(clazz.equals(Byte.class) || clazz.equals(byte.class)){
                return EsDataType.BYTE;
            }
            if(clazz.equals(Integer.class) || clazz.equals(int.class)){
                return EsDataType.INTEGER;
            }
            if(clazz.equals(Short.class) || clazz.equals(short.class)){
                return EsDataType.SHORT;
            }
            if(clazz.equals(Long.class) || clazz.equals(long.class)){
                return EsDataType.LONG;
            }
            if(clazz.equals(Double.class) || clazz.equals(double.class)){
                return EsDataType.DOUBLE;
            }
        }
        return EsDataType.OBJECT;
    }
}
