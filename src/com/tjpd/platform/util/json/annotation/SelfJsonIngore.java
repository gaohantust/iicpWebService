package com.tjpd.platform.util.json.annotation;


import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: SelfJsonIngore
 * @Description: TODO 一个实体序列化为JSON对象时，定义忽略序列化输出的字段
 * @date 2016-11-27 上午12:18:43
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface SelfJsonIngore {
    boolean value() default true;
}
