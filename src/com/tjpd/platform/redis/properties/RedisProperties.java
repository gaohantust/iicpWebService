package com.tjpd.platform.redis.properties;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.ResourceBundle;

@Component
@Data
@Slf4j
public class RedisProperties {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(RedisProperties.class);


    private static ResourceBundle bundle;

    static {
        bundle = ResourceBundle.getBundle("redis");
        //log.debug("load redis.properties and init...");
    }

    /**
     * 重新加载配置文件
     */
    public void reloadProperties(){
        bundle = ResourceBundle.getBundle("redis");
        log.debug("reload redis.properties ...");
    }


    /**
     * 获取String类型配置参数
     * @param key
     * @return
     */
    public static String getString(String key) {
        if(bundle.containsKey(key)){
            return bundle.getString(key);
        }
        return null;
    }

    /**
     * 获取Int类型配置参数
     * @param key
     * @return
     */
    public static Integer getInt(String key) {
        String value = getString(key);
        if(value != null && !"".equals(value.trim())){
            return Integer.parseInt(value.trim());
        }
        return null;
    }

    /**
     * 获取Boolean类型配置参数
     * @param key
     * @return
     */
    public static boolean getBoolean(String key) {
        String value = getString(key);
        if(value != null && !"".equals(value.trim())){
            return Boolean.parseBoolean(value.trim());
        }
        return false;
    }
}
