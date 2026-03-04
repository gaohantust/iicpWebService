package com.tjpd.platform.util.json.serializer;


import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: DateSerializer
 * @Description: TODO
 * @date 2016-11-27 上午12:21:11
 */
public class DateSerializer implements Iserializer {
    public static DateSerializer instance = new DateSerializer();
    private final String style = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX";

    private DateSerializer() {

    }

    @Override
    public String write(Object object, Class<?> clz, boolean isSelf, Field field) {
        if (object == null) {
            return "null";
        }
        Date date = (Date) object;
        SimpleDateFormat format = new SimpleDateFormat(style);
        return "\"" + format.format(date) + "\"";
    }

}
