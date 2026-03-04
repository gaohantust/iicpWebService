package com.tjpd.platform.util.json.serializer;


import java.lang.reflect.Field;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: BooleanSerializer
 * @Description: TODO
 * @date 2016-11-27 上午12:20:53
 */
public class BooleanSerializer implements Iserializer {
    public static BooleanSerializer instance = new BooleanSerializer();

    private BooleanSerializer() {
    }

    @Override
    public String write(Object object, Class<?> clz, boolean isSelf, Field field) {
        if (object == null) {
            return "false";
        } else {
            return object.toString();
        }
    }
}
