package com.tjpd.platform.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.json.JSONUtil;

import java.lang.reflect.Field;
import java.util.*;
import java.util.stream.Collectors;

public class MapUtils {


    /**
     * 复制map对象
     * @explain 将paramsMap中的键值对全部拷贝到resultMap中；
     * paramsMap中的内容不会影响到resultMap（深拷贝） 并且保证resultMap中原有的key值保持不变
     * @param paramsMap
     *     被拷贝对象
     * @param resultMap
     *     拷贝后的对象
     */
    public static void mapCopy(Map paramsMap, Map resultMap) {
        if (resultMap == null) resultMap = new HashMap();
        if (paramsMap == null) return;

        Iterator it = paramsMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry entry = (Map.Entry) it.next();
            Object key = entry.getKey();
            if (!resultMap.containsKey(key)){
                resultMap.put(key, paramsMap.get(key) != null ? paramsMap.get(key) : "");
            }
        }
    }

    /**
     * 复制JsonObject对象
     * @param paramsMap  被拷贝的对象
     * @param resultMap  拷贝后的对象
     * @return JsonObject 拷贝后的JsonObject 将 原有key的值保留
     */
    public static void JSONObjectCopy(JSONObject paramsMap, JSONObject resultMap){

        for (String next : paramsMap.keySet()) {
            if (!resultMap.containsKey(next)) {
                resultMap.put(next, paramsMap.get(next) != null ? paramsMap.get(next) : "");
            }
        }

    }

    public static Map<String, Object> objectToMap(Object entity) throws IllegalAccessException {
        Map map = new HashMap();
        Class<?> clazz = entity.getClass();
        List<Field> fieldList = new ArrayList<>();
        while (clazz != null){
            fieldList.addAll(Arrays.asList(clazz.getDeclaredFields()));
            clazz = clazz.getSuperclass();//找到所有父类的属性
        }
        for (Field field : fieldList) {
            field.setAccessible(true);
            Object value = field.get(entity);
            map.put(field.getName(), value);
        }
        return map;
    }

    public static void main(String[] args) {

        /*    Map<String, String> map = new HashMap<String, String>(1);
            map.put("name", "oldlu");
            map.put("age", "10");
            Map<String, Object> map2 = new HashMap<String, Object>(1);
            map2.put("age", new Integer(28));
            // 测试一：是否实现拷贝
            mapCopy(map2, map);
            System.out.println(map);
            System.out.println(map2);
            // 测试二：拷贝后的map对象是否受原map对象的影响
            map2.clear();
            System.out.println(map);
            System.out.println(map2);
*/

        }




}
