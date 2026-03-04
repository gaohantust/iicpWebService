package com.tjpd.platform.util.json.serializer;

import java.lang.reflect.Field;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: Iserializer
 * @Description: TODO
 * @date 2016-11-27 上午12:21:32
 */
public interface Iserializer {
    String write(Object object, Class<?> clz, boolean isSelf, Field field);
}
