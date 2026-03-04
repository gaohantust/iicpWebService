package com.tjpd.platform.util.json.serializer;

import java.lang.reflect.Field;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: EnumSerializer
 * @Description: TODO
 * @date 2016-11-27 上午12:21:23
 */
public class EnumSerializer implements Iserializer {
    public static EnumSerializer instance = new EnumSerializer();

    private EnumSerializer() {

    }

    @Override
    public String write(Object object, Class<?> clz, boolean isSelf, Field field) {
        if (object == null) return "null";
        return "\"" + object.toString() + "\"";
    }

}
