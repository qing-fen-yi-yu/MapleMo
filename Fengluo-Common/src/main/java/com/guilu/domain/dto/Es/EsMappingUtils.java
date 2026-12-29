package com.guilu.domain.dto.Es;

import cn.hutool.json.JSONObject;
import com.fasterxml.jackson.annotation.JsonValue;
import com.guilu.annotations.esAnno.EsField;
import com.guilu.annotations.esAnno.EsIndex;
import com.guilu.enums.EsDataType;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.utils.JsonUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ES 注解映射与文档转换工具。
 * <p>
 * 供客户端构造索引/文档请求与 Search 服务端执行请求共用，避免依赖具体模块。
 */
public final class EsMappingUtils {

    private EsMappingUtils() {
    }

    /* ==================== 索引信息 ==================== */

    public static String getIndexName(Class<?> clazz) {
        if (clazz == null) {
            throw new BadDataException("索引映射类不能为空");
        }
        EsIndex annotation = clazz.getAnnotation(EsIndex.class);
        if (annotation == null || annotation.value().isBlank()) {
            return clazz.getSimpleName().toLowerCase();
        }
        return annotation.value().trim().toLowerCase();
    }

    public static String getIndexName(Object param) {
        if (param == null) {
            throw new BadDataException("索引映射对象不能为空");
        }
        return getIndexName(param instanceof Class<?> clazz ? clazz : param.getClass());
    }

    public static IndexProperties toIndexProperties(Class<?> clazz) {
        if (clazz == null) {
            throw new BadDataException("索引映射类不能为空");
        }
        List<IndexMapping> mappings = new ArrayList<>();
        for (Field field : collectFields(clazz)) {
            EsField annotation = field.getAnnotation(EsField.class);
            String fieldName;
            EsDataType type;
            String analyzer = null;
            boolean index = true;
            if (annotation != null) {
                fieldName = annotation.value().isBlank() ? field.getName() : annotation.value().trim();
                type = annotation.type() == null ? inferType(field.getType()) : annotation.type();
                index = annotation.fieldIndex();
                if (type == EsDataType.TEXT && annotation.tokenizer() != null
                        && !annotation.tokenizer().isBlank()) {
                    analyzer = annotation.tokenizer().trim();
                }
            } else {
                fieldName = field.getName();
                type = inferType(field.getType());
            }
            mappings.add(IndexMapping.builder()
                    .field(fieldName)
                    .type(type)
                    .analyzer(analyzer)
                    .index(index)
                    .build());
        }
        return IndexProperties.builder()
                .index(getIndexName(clazz))
                .mapping(mappings)
                .build();
    }

    public static IndexProperties toIndexProperties(Object param) {
        if (param == null) {
            throw new BadDataException("索引映射对象不能为空");
        }
        return toIndexProperties(param instanceof Class<?> clazz ? clazz : param.getClass());
    }

    public static String getIndexMapping(Class<?> clazz) {
        return getIndexPropertiesJson(toIndexProperties(clazz));
    }

    public static String getIndexMapping(Object param) {
        return getIndexMapping(param instanceof Class<?> clazz ? clazz : param.getClass());
    }

    public static JSONObject getIndexPropertiesJsonObject(IndexProperties indexProperties) {
        if (indexProperties == null) {
            throw new BadDataException("索引属性不能为空");
        }
        return getIndexPropertiesJsonObject(indexProperties.getMapping());
    }

    public static JSONObject getIndexPropertiesJsonObject(Collection<IndexMapping> indexMappings) {
        if (indexMappings == null) {
            throw new BadDataException("索引字段映射不能为空");
        }
        JSONObject properties = JsonUtils.createObj();
        for (IndexMapping mapping : indexMappings) {
            if (mapping == null) {
                continue;
            }
            String field = mapping.getField();
            EsDataType type = mapping.getType();
            if (field == null || field.isBlank() || type == null || type.getType().isBlank()) {
                throw new BadDataException("字段与类型禁止为空");
            }
            JSONObject fieldJson = JsonUtils.createObj()
                    .set("type", type.getType());
            if (mapping.getIndex() != null) {
                fieldJson.set("index", mapping.getIndex());
            }
            if (type == EsDataType.TEXT && mapping.getAnalyzer() != null
                    && !mapping.getAnalyzer().isBlank()) {
                fieldJson.set("analyzer", mapping.getAnalyzer());
            }
            properties.set(field, fieldJson);
        }
        return JsonUtils.createObj().set("properties", properties);
    }

    public static String getIndexPropertiesJson(IndexProperties indexProperties) {
        return getIndexPropertiesJsonObject(indexProperties).toJSONString(0);
    }

    public static String getIndexPropertiesJson(Collection<IndexMapping> indexMappings) {
        return getIndexPropertiesJsonObject(indexMappings).toJSONString(0);
    }

    /* ==================== 文档内容 ==================== */

    /**
     * 将 Map、JSON 字符串或带 {@link EsField} 注解的对象转换为 ES 文档 Map。
     */
    public static Map<String, Object> toDocumentMap(Object param) {
        if (param == null) {
            return new LinkedHashMap<>();
        }
        if (param instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, value) -> {
                if (key != null) {
                    result.put(String.valueOf(key), normalizeValue(value));
                }
            });
            return result;
        }
        if (param instanceof CharSequence text) {
            String json = text.toString().trim();
            if (json.isEmpty()) {
                return new LinkedHashMap<>();
            }
            try {
                Object parsed = JsonUtils.parse(json);
                if (!(parsed instanceof Map<?, ?>)) {
                    throw new BadDataException("文档内容必须是 JSON 对象");
                }
                return toDocumentMap(parsed);
            } catch (BadDataException e) {
                throw e;
            } catch (Exception e) {
                throw new BadDataException("文档内容不是合法的 JSON: " + e.getMessage());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Field field : collectFields(param.getClass())) {
            EsField annotation = field.getAnnotation(EsField.class);
            String name = annotation != null && !annotation.value().isBlank()
                    ? annotation.value().trim()
                    : field.getName();
            try {
                field.setAccessible(true);
                Object value = field.get(param);
                if (value != null) {
                    result.put(name, normalizeValue(value));
                }
            } catch (IllegalAccessException e) {
                throw new BadDataException("读取字段失败: " + field.getName());
            }
        }
        return result;
    }

    public static String toDocumentJson(Object param) {
        return JsonUtils.parse(toDocumentMap(param)).toJSONString(0);
    }

    public static JSONObject getParamJson(Object param) {
        return JsonUtils.parseObj(toDocumentMap(param));
    }

    /**
     * 序列化值，确保日期、枚举等在跨服务 JSON 传递后可被 ES 正确解析。
     */
    private static Object normalizeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Enum<?> enumValue) {
            return enumValue(enumValue);
        }
        if (value instanceof LocalDateTime || value instanceof LocalDate || value instanceof LocalTime
                || value instanceof Instant || value instanceof ZonedDateTime
                || value instanceof OffsetDateTime || value instanceof OffsetTime) {
            return value.toString();
        }
        if (value instanceof Date date) {
            return Instant.ofEpochMilli(date.getTime()).toString();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, item) -> {
                if (key != null) {
                    result.put(String.valueOf(key), normalizeValue(item));
                }
            });
            return result;
        }
        if (value instanceof Collection<?> collection) {
            List<Object> result = new ArrayList<>(collection.size());
            for (Object item : collection) {
                result.add(normalizeValue(item));
            }
            return result;
        }
        if (value instanceof Object[] array) {
            return Arrays.stream(array).map(EsMappingUtils::normalizeValue).toList();
        }
        return value;
    }

    private static Object enumValue(Enum<?> enumValue) {
        Class<?> enumClass = enumValue.getClass();
        for (Method method : enumClass.getMethods()) {
            if (method.getParameterCount() == 0 && method.isAnnotationPresent(JsonValue.class)) {
                try {
                    return method.invoke(enumValue);
                } catch (Exception ignored) {
                    // 回退到枚举名称
                }
            }
        }
        for (Field field : enumClass.getDeclaredFields()) {
            if (field.isAnnotationPresent(JsonValue.class)) {
                try {
                    field.setAccessible(true);
                    return field.get(enumValue);
                } catch (Exception ignored) {
                    // 回退到枚举名称
                }
            }
        }
        return enumValue.name();
    }

    /* ==================== 反射与类型推断 ==================== */

    public static List<Field> collectFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            if (current.getName().startsWith("java.") || current.getName().startsWith("javax.")) {
                break;
            }
            for (Field field : current.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()) {
                    continue;
                }
                if ("serialVersionUID".equals(field.getName())) {
                    continue;
                }
                fields.add(field);
            }
            current = current.getSuperclass();
        }
        return fields;
    }

    public static EsDataType inferType(Class<?> clazz) {
        if (clazz == null) {
            return EsDataType.OBJECT;
        }
        if (clazz == Boolean.class || clazz == boolean.class) {
            return EsDataType.BOOLEAN;
        }
        if (clazz == String.class || clazz == Character.class || clazz == char.class
                || CharSequence.class.isAssignableFrom(clazz) || clazz.isEnum()) {
            return EsDataType.KEYWORD;
        }
        if (clazz == Byte.class || clazz == byte.class) {
            return EsDataType.BYTE;
        }
        if (clazz == Short.class || clazz == short.class) {
            return EsDataType.SHORT;
        }
        if (clazz == Integer.class || clazz == int.class) {
            return EsDataType.INTEGER;
        }
        if (clazz == Long.class || clazz == long.class || clazz == BigInteger.class) {
            return EsDataType.LONG;
        }
        if (clazz == Float.class || clazz == float.class) {
            return EsDataType.FLOAT;
        }
        if (clazz == Double.class || clazz == double.class || clazz == BigDecimal.class) {
            return EsDataType.DOUBLE;
        }
        if (clazz == LocalDate.class || clazz == LocalDateTime.class || clazz == LocalTime.class
                || clazz == Instant.class || clazz == ZonedDateTime.class
                || clazz == OffsetDateTime.class || clazz == OffsetTime.class
                || Date.class.isAssignableFrom(clazz)) {
            return EsDataType.DATE;
        }
        if (Map.class.isAssignableFrom(clazz)) {
            return EsDataType.FLATTENED;
        }
        if (Collection.class.isAssignableFrom(clazz) || clazz.isArray()) {
            return EsDataType.NESTED;
        }
        return EsDataType.OBJECT;
    }
}
