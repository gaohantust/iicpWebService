package com.tjpd.extension.tzfj.vsion;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import org.springframework.stereotype.Service;

/**
 * 9.29.8.4.太重机器人发送工件匹配模板发送器实现类
 * */
@Service
public class TZRobotReturnTemplateVisionSenderService extends ReturnTemplateVisionSenderService {
    /**
     * 覆写“convertJsonContent”方法。
     * */
    @Override
    public JSONObject convertJsonContent(JSONObject jsonContent) {
        JSONObject data = jsonContent.getJSONObject("data");

        JSONArray code_info = data.getJSONArray("code_info");
        int cycle = SysConfig.getInt("cycle");
        for (int i = 0; i < code_info.size(); i++) {
            code_info.getJSONObject(i).put("cycle",cycle);
        }

        JSONObject part_info = data.getJSONObject("part_info");
        part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")));

        JSONArray suckers = data.getJSONArray("suckers");
        for (int i = 0; i < suckers.size(); i++) {
            JSONObject jsonObject = suckers.getJSONObject(i);
            Integer screw_config = jsonObject.getInteger("screw_config");
            jsonObject.put("screw_config", screw_config==0?screw_config:screw_config - 90*10);
        }
        data.put("use_type",data.get("use_type"));
        return jsonContent;
    }
}
