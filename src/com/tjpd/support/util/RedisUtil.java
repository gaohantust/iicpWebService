package com.tjpd.support.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.redis.service.RedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.lang.reflect.Parameter;
import java.util.*;
import java.lang.reflect.Method;

/**
 * @author hanyubao
 */
@Service
public class RedisUtil {

    @Autowired
    private RedisService redisService;

    public static void main(String[] args) {
        long electrified0 = 402654720;
        if (electrified0>2147483647L){
            electrified0 = electrified0- 4294967296L;
        }
        System.out.println(electrified0);
    }

    /**
     * 组装存入redis中的数据的value值
     *
     * @param task_no      任务编号
     * @param casing_model 套料图编号
     * @param loading_time 上料时间
     * @return
     */
    public static List<Map<String, Object>> redisMapList(String task_no, String casing_model, String loading_time) {
        List<Map<String, Object>> mapArrayList = new ArrayList<>();
        Map<String, Object> mapArray = new HashMap<>();
        mapArray.put("task_no", task_no);
        mapArray.put("casing_model", casing_model);
        mapArray.put("loading_time", loading_time);
        mapArrayList.add(mapArray);
        return mapArrayList;
    }


    /**
     * 移除单条数据   注：仅限于key为 Global.redis_loadedTaskQueue1   Global.redis_loadedTaskQueue2    Global.redis_loadedTaskQueue3
     * @param data
     * @param key
     */
    public void revoke(JSONObject data,String key) {
        String task_no = data.getString("task_no");
        String loading_time = data.getString("loading_time");
        LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
        if (originalMap == null) {
            originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
        }
        boolean isBreak = false;
        if (task_no.contains("无钢板") || task_no.contains("叠料钢板")) {
            for (Map.Entry<String, List<Map<String, Object>>> originalEntry : originalMap.entrySet()) {
                if (originalEntry.getKey().contains("无钢板") || originalEntry.getKey().contains("叠料钢板")) {
                    List<Map<String, Object>> value = originalEntry.getValue();
                    for (int i = 0; i < value.size(); i++) {
                        String time = value.get(i).get("loading_time").toString();
                        if (loading_time.equals(time)) {
                            originalMap.remove(originalEntry.getKey());
                            isBreak = true;
                            break;
                        }
                    }
                }
                if (isBreak) {
                    break;
                }
            }
            redisService.set(key, originalMap);
            return;
        }
        originalMap.remove(task_no);
        redisService.set(key, originalMap);
        return;
    }

    public void revokeNew(String task_no,String key) {

        LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
        if (originalMap == null) {
            originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
        }
        originalMap.remove(task_no);
        redisService.set(key, originalMap);
    }


}
