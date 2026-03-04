package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.SteelReadyVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 9.29.9.1.宁乡机器人发送钢板就位信号实现类
 */
@Service("SynxfjRobotSteelReadyVisionSenderService")
public class SynxfjRobotSteelReadyVisionSenderService extends SteelReadyVisionSenderService {
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private StandardPartsService standardPartsService;

    @Override
    protected JSONObject convertJsonContent(JSONObject content) {
        JSONObject objectData = content.getJSONObject("data");
        JSONArray steel_info = objectData.getJSONArray("steel_info");
        JSONObject jsonObject = steel_info.getJSONObject(0);
        JSONObject data = new JSONObject();
        JSONObject newData = new JSONObject();
        JSONObject obj = steel_info.getJSONObject(0);
        JSONArray parts = objectData.getJSONArray("parts");
        JSONArray partArray = new JSONArray();

        JSONObject dataJSONObject = content.getJSONObject("data");
        String robot_station = dataJSONObject.getString("robot_station");
        if (robot_station.contains("_")){
            String[] stationArray = robot_station.split("_");
            dataJSONObject.put("robot_station",stationArray[0]);
        }else{
            dataJSONObject.put("robot_station",robot_station);
        }



        jsonObject.put("status",content.get("status"));
        jsonObject.put("message",content.get("message"));
        jsonObject.put("web_share_path",content.get("web_share_path"));
        data.put("station",obj.get("station"));
        newData.put("station",obj.get("station"));
        data.put("station_sn",obj.get("station_sn"));
        newData.put("station_sn",obj.get("station_sn"));
        data.put("steel_part_type",12);
        newData.put("steel_part_type",12);
        data.put("steel_no",obj.get("steel_no"));
        newData.put("steel_no",obj.get("steel_no"));
        data.put("model",obj.get("model"));
        newData.put("model",obj.get("model"));
        Date date = new Date();
        //转时间格式yyyy-mm-dd hh:mm:ss
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String format = sdf.format(date);
        data.put("last_update_time",format);
        newData.put("last_update_time",format);
        for (int i = 0; i < parts.size(); i++) {
            JSONObject object = new JSONObject();
            JSONObject partsJSONObject = parts.getJSONObject(i);
            object.put("sort_no",partsJSONObject.get("sort_no"));
            object.put("part_model",partsJSONObject.get("part_model"));
            partArray.add(object);
        }


        data.put("parts",partArray);
        newData.put("parts",partArray);
        jsonObject.put("data",data);
        JSONObject newJsonObject = new JSONObject();
        newJsonObject.put("status",content.get("status"));
        newJsonObject.put("message",content.get("message"));
        newJsonObject.put("web_share_path",content.get("web_share_path"));
        newJsonObject.put("data",newData);
        return newJsonObject;
    }


    @Override
    public OperationResult send(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String srcImageFileName, String business_key,Map<String, Object> keyFieldsMap) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        String key = "";
        JSONObject objectData = jsonContent.getJSONObject("data");
        JSONArray steel_info = objectData.getJSONArray("steel_info");
        JSONObject jsonObject = steel_info.getJSONObject(0);
        String model = jsonObject.getString("model");
        String steel_no = jsonObject.getString("steel_no");
        //(3)获取钢板是否存在。从redis中通过“iicpWeb:synxfj:rootSortigSteelPlatesInfo”获取钢板编号。
        // 如果从redis中获取的钢板编号为空，则需要执行第（5）步，否则执行第（6）步。
        key = Global.redis_RootSortigSteelPlatesInfo+steel_no;
        Integer sendNums = 0;
        boolean flag = false;
        if (redisService.get(key)==null){
            sendNums = StringUtils.getIntegerValue(redisService.get(key));
            redisService.set(key, sendNums);
            flag = true;
        }
       if (flag){
           List<Station> stations = stationService.getStation3sByParentId(station3.getParentId());
           for (Station station : stations) {
               //B.如果当前工位对象的三级工位编号为入参的三级工位实体中的三级工位编号，则跳出循环（continue），继续下个三级工位遍历。
               if (station.getId().equals(station3.getId())) {
                   continue;
               }
               sendNums++;
               //C.根据当前工位对象中的三级工位编号，停靠位和钢板编号从“托盘预分配工件实时表”查询数据。 --- 钢板编号为任务编号
               String sortingStationNoL2s = station.getParentId();//停靠位
               List<Map<String, Object>> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findPalletPreAllocatePartRealtimes(steel_no, sortingStationNoL2s, station.getId());
               if (palletPreAllocatePartRealtimes==null||palletPreAllocatePartRealtimes.size()==0){
                   //a.获取发送路径。如果第A步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
                   String visionShareFolder = station.getVisionShareFolder();
                   if (visionShareFolder.contains("{STATION_SHORT_NAME3}")){
                       visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station.getStationShortName());
                   }
                   if (!visionShareFolder.endsWith("\\")) {
                       visionShareFolder = visionShareFolder + "\\";
                   }

                   JSONObject temporarilyJSONObject =  new JSONObject();
                   temporarilyJSONObject.put("status",jsonContent.get("status"));
                   temporarilyJSONObject.put("message",jsonContent.get("message"));
                   temporarilyJSONObject.put("web_share_path",jsonContent.get("web_share_path"));

                   JSONArray partsArray = new JSONArray();
                   JSONObject object = new JSONObject();
                   object.put("sort_no",9999);
                   object.put("part_model","Corner");
                   partsArray.add(object);
                   JSONObject data = new JSONObject();
                   JSONObject obj = steel_info.getJSONObject(0);
                   data.put("station",obj.get("station"));
                   data.put("station_sn",obj.get("station_sn"));
                   data.put("steel_part_type",12);
                   data.put("steel_no",obj.get("steel_no"));
                   data.put("model",obj.get("model"));
                   Date date = new Date();
                   //转时间格式yyyy-mm-dd hh:mm:ss
                   SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                   String format = sdf.format(date);
                   data.put("last_update_time",format);
                   data.put("parts",partsArray);
                   temporarilyJSONObject.put("data",data);
                   super.send(station3, visionShareFolder, jsonFileName, temporarilyJSONObject, srcImageFileName, business_key,keyFieldsMap);
                   if (!"1".equals(visionInterfaceType)){
                       String[] rootSplit = visionShareFolder.split("\\\\");
                       String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
                       DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                   }

               }
           }
       }
        OperationResult send = super.send(station3, destDir, jsonFileName, jsonContent, srcImageFileName, business_key, keyFieldsMap);
       if (!"1".equals(visionInterfaceType)){
           String[] rootSplit = destDir.split("\\\\");
           String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
           DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
       }

       return send;
    }
}
