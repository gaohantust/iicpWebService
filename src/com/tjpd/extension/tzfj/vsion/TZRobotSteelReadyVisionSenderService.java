package com.tjpd.extension.tzfj.vsion;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.sortingMatching.vision.SteelReadyVisionSenderService;
import org.springframework.stereotype.Service;

/**
 * 9.29.8.1.太重机器人发送钢板就位信号实现类
 * */
@Service
public class TZRobotSteelReadyVisionSenderService extends SteelReadyVisionSenderService {
    /**
     * 覆写“convertJsonContent”方法。
     * */
    @Override
    public JSONObject convertJsonContent(JSONObject jsonContent) {
        JSONObject data = jsonContent.getJSONObject("data");
        String robot_station = data.getString("robot_station");
        int robotStationIndex = robot_station.indexOf("_");
        if(robotStationIndex > 0){
            robot_station = robot_station.substring(0,robotStationIndex);
            data.put("robot_station",robot_station);
        }
        return jsonContent;
    }
}
