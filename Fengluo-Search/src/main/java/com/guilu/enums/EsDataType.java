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
    //数组
    ARRAY("array"),
    //json对象类型，nested存放的json对象保存子字段关系，flattened将整个json对象作为单个字段值
    OBJECT("object"),NESTED("nested"),FLATTEND("flattened");

    private final String type;
    EsDataType(String type){
        this.type = type;
    }
}
