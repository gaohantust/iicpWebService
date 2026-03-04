package com.tjpd.extension.tzfj.vsion;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.vision.ReturnPartVisionSenderService;
import org.springframework.stereotype.Service;

/**
 * 9.29.8.1.太重机器人发送钢板就位信号实现类
 * */
@Service
public class TZRobotReturnPartVisionSenderService extends ReturnPartVisionSenderService {
    /**
     * 覆写“convertJsonContent”方法。
     * */
    @Override
    public JSONObject convertJsonContent(JSONObject jsonContent) {
        JSONObject data = jsonContent.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");
        String robot_station = part_info.getString("robot_station");
        if(StringUtils.isNotEmpty(robot_station)){
            int robotStationIndex = robot_station.indexOf("_");
            if(robotStationIndex > 0){
                robot_station = robot_station.substring(0,robotStationIndex);
                part_info.put("robot_station",robot_station);
            }
        }
        JSONArray suckers = data.getJSONArray("suckers");
        if (suckers != null){
            for (int i = 0; i < suckers.size(); i++) {
                JSONObject jsonObject = suckers.getJSONObject(i);
                Integer screw_config = jsonObject.getInteger("screw_config");
                jsonObject.put("screw_config", screw_config - 135 * 10);
            }
        }
        return jsonContent;
    }
}
