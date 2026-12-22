package com.guilu.annotations.esAnno;

import com.guilu.enums.EsDataType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface EsField {
    //字段名称
    String value() default "";
    //默认将所有类型以keyword进行存储
    EsDataType type() default EsDataType.KEYWORD;
    //分词器
    String tokenizer() default "standard";
    //是否索引
    boolean fieldIndex() default true;
}
