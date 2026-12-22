package com.guilu.enums;

import lombok.Getter;

@Getter
public enum EsDataType {
    //字符串类型
    TEXT("text"),KEYWORD("keyword"),
    //整数类型
    BYTE("byte"),SHORT("short"),INTEGER("integer"),LONG("long"),
    //浮点型
    FLOAT("float"),DOUBLE("double"),HALF_FLOAT("half_float"),SCALED_FLOAT("scaled_float"),
    //日期型
    DATE("date"),
    //布尔型
    BOOLEAN("boolean"),
    //地理类型
    GEOPOINT("geo_point"),GEOSHAPE("geo_shape"),
    //json对象类型，nested存放的json对象保存子字段关系，flattened将整个json对象作为单个字段值
    OBJECT("object"),NESTED("nested"),FLATTENED("flattened");

    private final String type;
    EsDataType(String type){
        this.type = type;
    }

    public static EsDataType ofToDataType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        String normalized = type.trim().toLowerCase();
        for (EsDataType value : EsDataType.values()) {
            if (value.type.equals(normalized)) {
                return value;
            }
        }
        return null;
    }
}
