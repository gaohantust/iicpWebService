package com.tjpd.platform.util.json.serializer;

import java.lang.reflect.Field;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: NullSerializer
 * @Description: TODO
 * @date 2016-11-27 上午12:21:43
 */
public class NullSerializer implements Iserializer {

    @Override
    public String write(Object object, Class<?> clz, boolean isSelf, Field field) {
        // TODO Auto-generated method stub
        return null;
    }

}
