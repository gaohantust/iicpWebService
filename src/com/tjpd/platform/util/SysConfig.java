package com.tjpd.platform.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

public class SysConfig {
    // 读取配置文件
    public static Properties prop = new Properties();

    static {
        try {
            prop = new Properties();
            String path = SysConfig.class.getClassLoader().getResource("").getPath() + "/sysConfig.properties";
            InputStream inStream = new FileInputStream(new File(path));
            prop.load(inStream);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getString(String key) {
        String value = prop.getProperty(key);
        return value;
    }

    public static int getInt(String key) {
        String value = prop.getProperty(key, "0");
        return Integer.parseInt(value);
    }

    public static Integer getIntNull(String key) {
        String value = prop.getProperty(key, "-1");
        return Integer.parseInt(value);
    }

    public static double getDouble(String key) {
        String value = prop.getProperty(key, "0");
        return Double.parseDouble(value);
    }

    public static String getUTF8String(String key) {
        try {
            String result = prop.getProperty(key);
            String value = new String(result.getBytes("ISO-8859-1"), "utf-8");//这一句是重点
            return value;
        } catch (Exception e) {
            return null;
        }
    }

}
