package com.tjpd.platform.util.json.serializer;

import java.lang.reflect.Field;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: NumberSerializer
 * @Description: TODO
 * @date 2016-11-27 上午12:21:49
 */
public class NumberSerializer implements Iserializer {
    public static NumberSerializer instance = new NumberSerializer();

    private NumberSerializer() {

    }

    @Override
    public String write(Object object, Class<?> clz, boolean isSelf, Field field) {
        StringBuilder result = new StringBuilder();
        if (object == null) {
            result.append("0");
        } else {
            result.append(object.toString());
        }

        return result.toString();

    }

}
