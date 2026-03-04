package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import org.springframework.stereotype.Service;

@Service("SynxfjRobotReturnTemplateVisionSend")
public class SynxfjRobotReturnTemplateVisionSend extends ReturnTemplateVisionSenderService {


    @Override
    protected JSONObject convertJsonContent(JSONObject content) {
        JSONObject data = content.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");
        String imageFileName = part_info.getString("bmp_path");//工件图路径
        // part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")*10));
        part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")));
        data.put("part_info",part_info);
        JSONArray suckers = data.getJSONArray("suckers");
        String productionLine = SysConfig.getString("production_line");
        for (int i = 0; i < suckers.size(); i++) {
            JSONObject jsonObject = suckers.getJSONObject(i);
            Integer screw_config = jsonObject.getInteger("screw_config");
            if ("A".equals(productionLine)){
                //TODO 机器人码盘的模板当时是在A线改的 应该不适用B线吧
                jsonObject.put("screw_config", screw_config==0?screw_config:screw_config - 120*10);
            }else {
                jsonObject.put("screw_config", screw_config==0?screw_config:screw_config + 120*10);
            }
            if ("B".equals(productionLine)){
                try {
                    long[] cylinderConfigs = jsonObject.getObject("cylinder_config", long[].class);
                    cylinderConfigs[7]=cylinderConfigs[7]+cylinderConfigs[3];
                    cylinderConfigs[3]=0;
                    jsonObject.put("cylinder_config", cylinderConfigs);
                } catch (Exception ignored) {
                }
            }

        }

        return content;
    }
}
