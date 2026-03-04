package com.tjpd.platform.util;

import com.tjpd.platform.util.StringUtils;

import java.util.Map;

/**
 * @Classname ListMapSortUtils
 * @Description TODO
 * @Date 2022/7/27 16:07
 * @Created by dcx
 * @Version TODO
 */
public class ListMapSortUtils {

    public static Double comparingByCodeSteelX(Map<String, Object> map){
        return StringUtils.getDoubleValue(map.get("code_x_steel"));
    }
    public static Double comparingByCodeSteelY(Map<String, Object> map) {

        return StringUtils.getDoubleValue(map.get("code_y_steel"));
    }

}

