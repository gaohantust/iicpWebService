package com.tjpd.platform.util.jpa.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
/**
 * JPA 实体列生成数据表列扩展注解
 * @author TONG
 *
 */
public @interface ColumnExt {
	/**
	 * 列注释
	 */
	String comment() default "";
	/**
	 * 列顺序编号(越小越靠前)
	 */
	int order() default 0;
}
