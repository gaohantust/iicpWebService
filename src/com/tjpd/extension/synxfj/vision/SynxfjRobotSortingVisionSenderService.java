package com.tjpd.extension.synxfj.vision;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service("SynxfjRobotSortingVisionSenderService")
public class SynxfjRobotSortingVisionSenderService extends DefaultVisionSenderService {

    protected final static Logger log = LoggerFactory.getLogger(SynxfjRobotSortingVisionSenderService.class);
    private LogService logService = new LogService();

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
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;


    /**
     * 3.6.1.宁乡机器人分拣startsorting视觉报文发送器实现类
     * @param station3 三级工位实体
     * @param content 报文内容
     * @param filename 不包括路径的文件名称
     * @param localImagePath 本地图片路径
     */
/*    public Map<String,Object> steelReady(Station station3, JSONObject content, String filename, String localImagePath){
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。--输入的工位实体

        String stationNoL1 = station3.getStationNoL1();

        JSONObject objectData = content.getJSONObject("data");
        //(2)获取钢板编号。获取入参“报文内容”中“data”下“steel_info”下的“steel_no”属性值。
        JSONArray steel_info = objectData.getJSONArray("steel_info");
        String steel_no = "";
        String model = "";
        boolean flag = false;
        for (int i = 0; i < steel_info.size(); i++) {
            JSONObject jsonObject = steel_info.getJSONObject(i);
            steel_no = jsonObject.getString("steel_no");
            model = jsonObject.getString("model");
            //(3)获取钢板是否存在。从redis中通过“iicpWeb:synxfj:rootSortigSteelPlatesInfo”获取钢板编号。
            // 如果从redis中获取的钢板编号为空，则需要执行第（5）步，否则执行第（6）步。
            String key = Global.redis_RootSortigSteelPlatesInfo+steel_no;
            String stringValue = StringUtils.getStringValue(redisService.get(key));
            if (stringValue==null||"".equals(stringValue)){
                redisService.set(key, steel_no);
                flag = true;
            }
        }

        //(4)转换需要发送报文。
//        JSONObject jsonObject = new JSONObject();
//        JSONObject data = new JSONObject();
//        JSONObject obj = steel_info.getJSONObject(0);
//        JSONArray parts = objectData.getJSONArray("parts");
//        JSONArray partArray = new JSONArray();
//
//        jsonObject.put("status",content.get("status"));
//        jsonObject.put("message",content.get("message"));
//        jsonObject.put("web_share_path",content.get("web_share_path"));

//        data.put("station",obj.get("station"));
//        data.put("station_sn",obj.get("station_sn"));
//        data.put("steel_part_type",12);
//        data.put("steel_no",obj.get("steel_no"));
//        data.put("model",obj.get("model"));
//        Date date = new Date();
//        //转时间格式yyyy-mm-dd hh:mm:ss
//        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//        String format = sdf.format(date);
//        data.put("last_update_time",format);
//
//        for (int i = 0; i < parts.size(); i++) {
//            JSONObject object = new JSONObject();
//            JSONObject partsJSONObject = parts.getJSONObject(i);
//            object.put("sort_no",partsJSONObject.get("sort_no"));
//            object.put("part_model",partsJSONObject.get("part_model"));
//            partArray.add(object);
//        }
//        data.put("parts",partArray);
//        jsonObject.put("data",data);
        //监控中心关键字map
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("TASK_NO", steel_no);
        keyFieldsMap.put("CASING_MODEL", model);
        keyFieldsMap.put("STATION_NO2", station3.getParentId());
        if (flag) {
            //(5)补发没有任务的报文。
            //①　获取三级工位列表。调用BaseService类中的“getStation3sByParentId”方法。入参为第（1）步中停靠位。
            // 例如：List<Station> stations = getStation3sByParentId(parentId);
            List<Station> stations = stationService.getStation3sByParentId(station3.getParentId());
            for (Station station : stations) {
                keyFieldsMap.put("STATION_NO3", station.getId());
                //B.如果当前工位对象的三级工位编号为入参的三级工位实体中的三级工位编号，则跳出循环（continue），继续下个三级工位遍历。
                if (station.getId().equals(station3.getId())) {
                    continue;
                }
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
                    //“parts”添加新对象（对象的key为“sort_no”，值为数字9999；对象的key为“part_model”，值为字符串“Corner”）。
                    String json = JSON.toJSONString(content,SerializerFeature.WriteMapNullValue,
                            SerializerFeature.QuoteFieldNames);
                    JSONObject temporarilyJSONObject = JSON.parseObject(json);
                    JSONObject dataJSONObject = temporarilyJSONObject.getJSONObject("data");
                    if (station.getStationNo().contains("_")){
                        String[] stationArray = station.getStationNo().split("_");
                        dataJSONObject.put("robot_station",stationArray[0]);
                    }else{
                        dataJSONObject.put("robot_station",station.getStationNo());
                    }
                    JSONArray partsArray = new JSONArray();
                    JSONObject object = new JSONObject();
                    object.put("sort_no",9999);
                    object.put("part_model","Corner");
                    partsArray.add(object);
                    dataJSONObject.put("parts",partsArray);
                    temporarilyJSONObject.put("data",dataJSONObject);
//                    int lastIndexOf = filename.lastIndexOf(".");
//                    String jsonFileName = filename.substring(0, lastIndexOf) + ".json";
                    File jsonFile = new File(visionShareFolder + filename);
                    keyFieldsMap.put("FILE", filename);
                    if (!jsonFile.exists()) {
                        String writeStr = JSON.toJSONString(temporarilyJSONObject, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames);
                        try {
                            FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                        } catch (Exception e) {
                        }
                        log.info(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送成功", stationNoL1, writeStr, keyFieldsMap));
                    }
                }
            }
        }

        JSONObject dataJSONObject = content.getJSONObject("data");
        String robot_station = dataJSONObject.getString("robot_station");
        if (robot_station.contains("_")){
            String[] stationArray = robot_station.split("_");
            dataJSONObject.put("robot_station",stationArray[0]);
        }else{
            dataJSONObject.put("robot_station",robot_station);
        }
        //(6)发送当前任务的报文。
        //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
        String visionShareFolder = station3.getVisionShareFolder();
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")) {
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }
        File jsonFile = new File(visionShareFolder + filename);
        if (!jsonFile.exists()) {
            String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.QuoteFieldNames);
            try {
                FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
            } catch (Exception e) {
            }
//            log.info(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送成功", stationNoL1, writeStr, keyFieldsMap));
        }

        return null;
    }*/

    public Map<String,Object> steelReady(Station station3, JSONObject content, String filename, String localImagePath)  {
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。--输入的工位实体

        String stationNoL1 = station3.getStationNoL1();

        JSONObject objectData = content.getJSONObject("data");
        //(2)获取钢板编号。获取入参“报文内容”中“data”下“steel_info”下的“steel_no”属性值。
        boolean flag = false;
        Integer sendNums = 0;
        String key = "";
        JSONArray steel_info = objectData.getJSONArray("steel_info");
        JSONObject jsonObject = steel_info.getJSONObject(0);
        String model = jsonObject.getString("model");
        String steel_no = jsonObject.getString("steel_no");
        //(3)获取钢板是否存在。从redis中通过“iicpWeb:synxfj:rootSortigSteelPlatesInfo”获取钢板编号。
        // 如果从redis中获取的钢板编号为空，则需要执行第（5）步，否则执行第（6）步。
        key = Global.redis_RootSortigSteelPlatesInfo+steel_no;
        if (redisService.get(key)==null){
            sendNums = StringUtils.getIntegerValue(redisService.get(key));
            redisService.set(key, sendNums);
            flag = true;
        }
        //(4)转换需要发送报文。
        JSONObject data = new JSONObject();
        JSONObject newData = new JSONObject();
        JSONObject obj = steel_info.getJSONObject(0);
        JSONArray parts = objectData.getJSONArray("parts");
        JSONArray partArray = new JSONArray();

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
        //监控中心关键字map
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("TASK_NO", steel_no);
        keyFieldsMap.put("CASING_MODEL", model);
        keyFieldsMap.put("STATION_NO2", station3.getParentId());

        if (flag) {
            //(5)补发没有任务的报文。
            //①　获取三级工位列表。调用BaseService类中的“getStation3sByParentId”方法。入参为第（1）步中停靠位。
            // 例如：List<Station> stations = getStation3sByParentId(parentId);
            List<Station> stations = stationService.getStation3sByParentId(station3.getParentId());
            for (Station station : stations) {
                keyFieldsMap.put("STATION_NO3", station.getId());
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
                    //“parts”添加新对象（对象的key为“sort_no”，值为数字9999；对象的key为“part_model”，值为字符串“Corner”）。
                    /*String json = JSON.toJSONString(content,SerializerFeature.WriteMapNullValue,
                            SerializerFeature.QuoteFieldNames);*/
                    //JSONObject temporarilyJSONObject = JSON.parseObject(json);
                    JSONObject temporarilyJSONObject =  new JSONObject();
                    temporarilyJSONObject.put("status",content.get("status"));
                    temporarilyJSONObject.put("message",content.get("message"));
                    temporarilyJSONObject.put("web_share_path",content.get("web_share_path"));
                    //JSONObject dataJSONObject = temporarilyJSONObject.getJSONObject("data");
                    /*if (station.getStationNo().contains("_")){
                        String[] stationArray = station.getStationNo().split("_");
                        dataJSONObject.put("robot_station",stationArray[0]);
                    }else{
                        dataJSONObject.put("robot_station",station.getStationNo());
                    }*/
                    JSONArray partsArray = new JSONArray();
                    JSONObject object = new JSONObject();
                    object.put("sort_no",9999);
                    object.put("part_model","Corner");
                    partsArray.add(object);
                    data.put("parts",partsArray);
                    //dataJSONObject.put("parts",partsArray);
                    temporarilyJSONObject.put("data",data);
//                    int lastIndexOf = filename.lastIndexOf(".");
//                    String jsonFileName = filename.substring(0, lastIndexOf) + ".json";
                    File jsonFile = new File(visionShareFolder + filename);
                    keyFieldsMap.put("FILE", filename);
                    if (!jsonFile.exists()) {
                        String writeStr = JSON.toJSONString(temporarilyJSONObject, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames);
                        try {
                            FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                            log.info(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送成功，等待视觉系统申请工件信息（getpart）", stationNoL1, writeStr, keyFieldsMap));

                        } catch (IOException e) {
                            //发送失败将当前信息存入“发送失败报文记录表”中
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setSend_to_system(21);
                            sendFailureMessages.setInterface_id("2101");
                            sendFailureMessages.setBusiness_key(steel_no);
                            sendFailureMessages.setPending_content(writeStr);
                            sendFailureMessages.setPending_url(visionShareFolder + filename);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessages.setLast_sent_time(new Date());
                            sendFailureMessages.setStation_no1(stationNoL1);
                            keyFieldsMap.remove("ERROR");
                            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                            sendFailureMessagesService.save(sendFailureMessages);

                            keyFieldsMap.put("ERROR", ExceptionUtils.getMessage(e));
                            String url = stationService.getParam("monitor_center_url");
                            keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_VISION);
                            log.error(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送失败", stationNoL1, writeStr, keyFieldsMap));
                        }



                    }
                }
            }
        }

        JSONObject dataJSONObject = content.getJSONObject("data");
        String robot_station = dataJSONObject.getString("robot_station");
        if (robot_station.contains("_")){
            String[] stationArray = robot_station.split("_");
            dataJSONObject.put("robot_station",stationArray[0]);
        }else{
            dataJSONObject.put("robot_station",robot_station);
        }
        //(6)发送当前任务的报文。
        //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
        String visionShareFolder = station3.getVisionShareFolder();
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")) {
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }
        File jsonFile = new File(visionShareFolder + filename);
        if (!jsonFile.exists()) {
            keyFieldsMap.put("STATION_NO3", station3.getId());
            String writeStr = JSON.toJSONString(newJsonObject, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.QuoteFieldNames);
            try {
                FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                log.info(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送成功，等待视觉系统申请工件信息（getpart）", stationNoL1, writeStr, keyFieldsMap));

            } catch (IOException e) {
                //发送失败将当前信息存入“发送失败报文记录表”中
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setSend_to_system(21);
                sendFailureMessages.setInterface_id("2101");
                sendFailureMessages.setBusiness_key(steel_no);
                sendFailureMessages.setPending_content(writeStr);
                sendFailureMessages.setPending_url(visionShareFolder + filename);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setLast_sent_time(new Date());
                sendFailureMessages.setStation_no1(stationNoL1);
                keyFieldsMap.remove("ERROR");
                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                sendFailureMessagesService.save(sendFailureMessages);

                keyFieldsMap.put("ERROR", ExceptionUtils.getMessage(e));
                String url = stationService.getParam("monitor_center_url");
                keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_VISION);
                log.error(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送失败", stationNoL1, writeStr, keyFieldsMap));
            }
        }
        sendNums++;
        List<Station> stations = stationService.cloudStations(null, station3.getParentId(),null, null);
        if(stations.size()==sendNums){
            redisService.del(key);
        }else{
            redisService.set(key,sendNums);
        }

        return null;
    }


    public Map<String, Object> returnPart(Station station3, JSONObject content, String filename, String localImagePath, Map<String, Object> keyFieldsMap){
        String mark = "0";
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        String visionShareFolder = station3.getVisionShareFolder();
        //替换{STATION_SHORT_NAME3}
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")){
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        //(3)转换需要发送报文。
        JSONObject nxReturnObject = new JSONObject();
        //根据下面表格转换成对应报文，并赋值给入参的报文内容。
        //属性名称	宁乡报文属性	产品报文属性	备注
        //状态	status	status
        nxReturnObject.put("status",content.get("status"));
        //消息	message	message
        nxReturnObject.put("message",content.get("message"));
        //数据	data	data
        JSONObject odlData = content.getJSONObject("data");
        JSONObject nxData = new JSONObject();
        nxReturnObject.put("data",nxData);
        //是否分拣	data/无	data/is_sort
        //钢板信息	data/steel	data/steel
        JSONObject oldSteel = odlData.getJSONObject("steel");
        JSONObject nxSteel = new JSONObject();
        nxData.put("steel",nxSteel);
        //钢板工位号，停靠位	data/steel/station	data/steel/station
        nxSteel.put("station",oldSteel.get("station"));
        //从1开始编号的钢板工位顺序号，
        // 用于视觉分辨是哪个钢板位置	data/steel/station_sn	data/steel/station_sn
        nxSteel.put("station_sn",oldSteel.get("station_sn"));
        //钢板编号，同任务编号（task_no）	data/steel/无	data/steel/steel_no
        //套料图型号	data/steel/model	data/steel/model
        nxSteel.put("model",oldSteel.get("model"));
        //钢板横向长度像素值	data/steel/steel_width_px	data/steel/steel_width_px
        nxSteel.put("steel_width_px",oldSteel.get("steel_width_px"));
        //钢板横向长度毫米值	data/steel/steel_width_mm	data/steel/steel_width_mm
        Object steelWidthMm = oldSteel.get("steel_width_mm");
        Double steel_width_mm = StringUtils.getDoubleValue(steelWidthMm);
        nxSteel.put("steel_width_mm", steelWidthMm);
        //钢板纵向宽度像素值	data/steel/steel_height_px	data/steel/steel_height_px
        nxSteel.put("steel_height_px",oldSteel.get("steel_height_px"));
        //钢板纵向宽度毫米值	data/steel/steel_height_mm	data/steel/steel_height_mm
        Object steelHeightMm = oldSteel.get("steel_height_mm");
        Double steel_height_mm = StringUtils.getDoubleValue(steelHeightMm);
        nxSteel.put("steel_height_mm", steelHeightMm);
        //桁架同步标志，0表示不同步，1表示两个桁架同步。如果同步，则左右两个桁架必须同时完成工件放置。
        // data/steel/girder_sync_flag	data/steel/girder_sync_flag
        nxSteel.put("girder_sync_flag",oldSteel.get("girder_sync_flag"));
        //返回结果数量	data/steel/return_result_num	data/steel/无	默认1
        nxSteel.put("return_result_num",1);
        //先返回抓取结果的方向。1左侧，2右侧。桁架同步时，默认右侧先返回
        // data/steel/ahead_direction	data/steel/无	默认1
        nxSteel.put("ahead_direction",1);
        //基于右下角的坐标
        JSONObject right_bottom_position = new JSONObject();
//        JSONObject left_bottom_position = new JSONObject();
        nxData.put("right_bottom_position",right_bottom_position);
//        nxData.put("left_bottom_position",left_bottom_position);
        // data/right_bottom_position/	data/无
        //工件基本信息
        // data/right_bottom_position/part_info	data/steel/part_info
        JSONObject oldPartInfo = odlData.getJSONObject("part_info");
        JSONObject nxPartInfo = new JSONObject();
//        JSONObject nxPartInfo2 = new JSONObject();
        right_bottom_position.put("part_info",nxPartInfo);
//        left_bottom_position.put("part_info",nxPartInfo2);
        //工件序号	data/right_bottom_position/part_info/sort_no	data/steel/part_info/sort_no
        nxPartInfo.put("sort_no",oldPartInfo.get("sort_no"));
//        nxPartInfo2.put("sort_no",oldPartInfo.get("sort_no"));
        //工件型号	data/right_bottom_position/part_info/part_model	data/steel/part_info/part_model
        nxPartInfo.put("part_model",oldPartInfo.get("part_model"));
//        nxPartInfo2.put("part_model",oldPartInfo.get("part_model"));
        //工件重量（单位kg）放大10倍后的整数	data/right_bottom_position/part_info/part_weight	data/steel/part_info/part_weight
        nxPartInfo.put("part_weight",oldPartInfo.get("part_weight"));
//        nxPartInfo2.put("part_weight",oldPartInfo.get("part_weight"));
        //工件厚度，单位毫米	data/right_bottom_position/part_info/part_thickness	data/steel/part_info/part_thickness
        nxPartInfo.put("part_thickness",oldPartInfo.get("part_thickness"));
//        nxPartInfo2.put("part_thickness",oldPartInfo.get("part_thickness"));
        //工件尺寸类型：-1极小件、1小件，2中件，3大件，4超大件	data/right_bottom_position/part_info/size_type	data/steel/part_info/size_type
        nxPartInfo.put("size_type",oldPartInfo.get("size_type"));
//        nxPartInfo2.put("size_type",oldPartInfo.get("size_type"));
        //工艺路线,即process_route	data/right_bottom_position/part_info/craft_routing	data/steel/part_info/craft_routing
        nxPartInfo.put("craft_routing",oldPartInfo.get("craft_routing"));
//        nxPartInfo2.put("craft_routing",oldPartInfo.get("craft_routing"));
        //在钢板上的具有一定旋转角度的工件图，工件图名称与JSON报文相同	data/right_bottom_position/part_info/bmp_path	data/steel/part_info/bmp_path
        nxPartInfo.put("bmp_path",oldPartInfo.get("bmp_path"));
//        nxPartInfo2.put("bmp_path",oldPartInfo.get("bmp_path"));
        //工件图的缩放系数，固定为1	data/right_bottom_position/part_info/scaling_factor	data/steel/part_info/scaling_factor
        nxPartInfo.put("scaling_factor",oldPartInfo.get("scaling_factor"));
//        nxPartInfo2.put("scaling_factor",oldPartInfo.get("scaling_factor"));
        //位置标记均为：1左侧1/2，2右侧1/2，联抬工件3.	data/right_bottom_position/part_info/part_position	data/steel/part_info/part_position
        nxPartInfo.put("part_position",oldPartInfo.get("part_position"));
//        nxPartInfo2.put("part_position",oldPartInfo.get("part_position"));
        //机器人（或桁架）工位号，分拣系统内部唯一标识，用于调试	data/right_bottom_position/part_info/robot_station	data/steel/part_info/robot_station

        String robotStation = oldPartInfo.getString("robot_station");
        if (robotStation.contains("_")){
            int index = robotStation.lastIndexOf("_");
            robotStation = robotStation.substring(0,index);
        }

        String bmpPath = oldPartInfo.getString("bmp_path");//工件图路径

        String drawingPath = stationService.getParam("drawing_dir") + File.separator;
        String bmp_path = oldPartInfo.getString("image_path");
        bmp_path = bmp_path.replace("/", "\\");
        String imagePath = drawingPath.substring(0, drawingPath.length() - 1) + bmp_path;
        localImagePath = imagePath;
        filename = bmpPath;

        nxPartInfo.put("robot_station", robotStation);
//        nxPartInfo2.put("robot_station", robotStation);
        //从1开始编号的机器人（或桁架）工位顺序号，用于视觉分辨是哪个机器人位置，用于调试	data/right_bottom_position/part_info/robot_station_sn	data/steel/part_info/robot_station_sn
        nxPartInfo.put("robot_station_sn",oldPartInfo.get("robot_station_sn"));
//        nxPartInfo2.put("robot_station_sn",oldPartInfo.get("robot_station_sn"));
        //基于钢板原点的工件外接矩形左上角的X坐标像素值	data/right_bottom_position/part_info/rect_top_left_x_px	data/steel/part_info/rect_top_left_x_px
        nxPartInfo.put("rect_top_left_x_px",oldPartInfo.get("rect_top_left_x_px"));
//        nxPartInfo2.put("rect_top_left_x_px",oldPartInfo.get("rect_top_left_x_px"));
        //基于钢板原点的工件外接矩形左上角的X坐标毫米值	data/right_bottom_position/part_info/rect_top_left_x_mm	data/steel/part_info/rect_top_left_x_mm
        nxPartInfo.put("rect_top_left_x_mm",oldPartInfo.get("rect_top_left_x_mm"));
//        nxPartInfo2.put("rect_top_left_x_mm",oldPartInfo.get("rect_top_left_x_mm"));
        //基于钢板原点的工件外接矩形左上角的Y坐标像素值	data/right_bottom_position/part_info/rect_top_left_y_px	data/steel/part_info/rect_top_left_y_px
        nxPartInfo.put("rect_top_left_y_px",oldPartInfo.get("rect_top_left_y_px"));
//        nxPartInfo2.put("rect_top_left_y_px",oldPartInfo.get("rect_top_left_y_px"));
        //基于钢板原点的工件外接矩形左上角的Y坐标毫米值	data/right_bottom_position/part_info/rect_top_left_y_mm	data/steel/part_info/rect_top_left_y_mm
        nxPartInfo.put("rect_top_left_y_mm",oldPartInfo.get("rect_top_left_y_mm"));
//        nxPartInfo2.put("rect_top_left_y_mm",oldPartInfo.get("rect_top_left_y_mm"));
        //钢板工件外接矩形横向长度像素值	data/right_bottom_position/part_info/rect_width_px	data/steel/part_info/rect_width_px
        nxPartInfo.put("rect_width_px",oldPartInfo.get("rect_width_px"));
//        nxPartInfo2.put("rect_width_px",oldPartInfo.get("rect_width_px"));
        //钢板工件外接矩形横向长度毫米值	data/right_bottom_position/part_info/rect_width_mm	data/steel/part_info/rect_width_mm
        nxPartInfo.put("rect_width_mm",oldPartInfo.get("rect_width_mm"));
//        nxPartInfo2.put("rect_width_mm",oldPartInfo.get("rect_width_mm"));
        //钢板工件外接矩形纵向宽度像素值	data/right_bottom_position/part_info/rect_height_px	data/steel/part_info/rect_height_px
        nxPartInfo.put("rect_height_px",oldPartInfo.get("rect_height_px"));
//        nxPartInfo2.put("rect_height_px",oldPartInfo.get("rect_height_px"));
        //钢板工件外接矩形纵向宽度毫米值	data/right_bottom_position/part_info/rect_height_mm	data/steel/part_info/rect_height_mm
        nxPartInfo.put("rect_height_mm",oldPartInfo.get("rect_height_mm"));
//        nxPartInfo2.put("rect_height_mm",oldPartInfo.get("rect_height_mm"));
        //基于钢板原点的工件重心X坐标像素值	data/right_bottom_position/part_info/core_steel_x_px	data/steel/part_info/core_steel_x_px
        nxPartInfo.put("core_steel_x_px",oldPartInfo.get("core_steel_x_px"));
//        nxPartInfo2.put("core_steel_x_px",oldPartInfo.get("core_steel_x_px"));
        //基于钢板原点的工件重心X坐标毫米值	data/right_bottom_position/part_info/core_steel_x_mm	data/steel/part_info/core_steel_x_mm
        nxPartInfo.put("core_steel_x_mm",oldPartInfo.get("core_steel_x_mm"));
//        nxPartInfo2.put("core_steel_x_mm",oldPartInfo.get("core_steel_x_mm"));
        //基于钢板原点的工件重心Y坐标像素值	data/right_bottom_position/part_info/core_steel_y_px	data/steel/part_info/core_steel_y_px
        nxPartInfo.put("core_steel_y_px",oldPartInfo.get("core_steel_y_px"));
//        nxPartInfo2.put("core_steel_y_px",oldPartInfo.get("core_steel_y_px"));
        //基于钢板原点的工件重心Y坐标毫米值	data/right_bottom_position/part_info/core_steel_y_mm	data/steel/part_info/core_steel_y_mm
        nxPartInfo.put("core_steel_y_mm",oldPartInfo.get("core_steel_y_mm"));
//        nxPartInfo2.put("core_steel_y_mm",oldPartInfo.get("core_steel_y_mm"));
        //基于钢板工件外接矩形左上角的工件重心X坐标像素值	data/right_bottom_position/part_info/core_x_px	data/steel/part_info/core_x_px
        nxPartInfo.put("core_x_px",oldPartInfo.get("core_x_px"));
//        nxPartInfo2.put("core_x_px",oldPartInfo.get("core_x_px"));
        //基于钢板工件外接矩形左上角的工件重心X坐标毫米值	data/right_bottom_position/part_info/core_x_mm	data/steel/part_info/core_x_mm
        nxPartInfo.put("core_x_mm",oldPartInfo.get("core_x_mm"));
//        nxPartInfo2.put("core_x_mm",oldPartInfo.get("core_x_mm"));
        //基于钢板工件外接矩形左上角的工件重心Y坐标像素值	data/right_bottom_position/part_info/core_y_px	data/steel/part_info/core_y_px
        nxPartInfo.put("core_y_px",oldPartInfo.get("core_y_px"));
//        nxPartInfo2.put("core_y_px",oldPartInfo.get("core_y_px"));
        //基于钢板工件外接矩形左上角的工件重心Y坐标毫米值	data/right_bottom_position/part_info/core_y_mm	data/steel/part_info/core_y_mm
        nxPartInfo.put("core_y_mm",oldPartInfo.get("core_y_mm"));
//        nxPartInfo2.put("core_y_mm",oldPartInfo.get("core_y_mm"));
        //工件旋转角度	data/right_bottom_position/part_info/rotation_angle	data/steel/part_info/rotation_angle
        nxPartInfo.put("rotation_angle",oldPartInfo.get("rotation_angle"));
//        nxPartInfo2.put("rotation_angle",oldPartInfo.get("rotation_angle"));
        //标准工件外接矩形横向长度像素值	data/right_bottom_position/part_info/standard_rect_width_px	data/steel/part_info/standard_rect_width_px
        nxPartInfo.put("standard_rect_width_px",oldPartInfo.get("standard_rect_width_px"));
//        nxPartInfo2.put("standard_rect_width_px",oldPartInfo.get("standard_rect_width_px"));
        //标准工件外接矩形横向长度毫米值	data/right_bottom_position/part_info/standard_rect_width_mm	data/steel/part_info/standard_rect_width_mm
        nxPartInfo.put("standard_rect_width_mm",oldPartInfo.get("standard_rect_width_mm"));
//        nxPartInfo2.put("standard_rect_width_mm",oldPartInfo.get("standard_rect_width_mm"));
        //标准工件外接矩形纵向宽度像素值	data/right_bottom_position/part_info/standard_rect_height_px	data/steel/part_info/standard_rect_height_px
        nxPartInfo.put("standard_rect_height_px",oldPartInfo.get("standard_rect_height_px"));
//        nxPartInfo2.put("standard_rect_height_px",oldPartInfo.get("standard_rect_height_px"));
        //标准工件外接矩形纵向宽度毫米值	data/right_bottom_position/part_info/standard_rect_height_mm	data/steel/part_info/standard_rect_height_mm
        nxPartInfo.put("standard_rect_height_mm",oldPartInfo.get("standard_rect_height_mm"));
//        nxPartInfo2.put("standard_rect_height_mm",oldPartInfo.get("standard_rect_height_mm"));
        //基于标准工件外接矩形左上角的工件重心X坐标像素值	data/right_bottom_position/part_info/standard_core_x_px	data/steel/part_info/standard_core_x_px
        nxPartInfo.put("standard_core_x_px",oldPartInfo.get("standard_core_x_px"));
//        nxPartInfo2.put("standard_core_x_px",oldPartInfo.get("standard_core_x_px"));
        //基于标准工件外接矩形左上角的工件重心X坐标毫米值	data/right_bottom_position/part_info/standard_core_x_mm	data/steel/part_info/standard_core_x_mm
        nxPartInfo.put("standard_core_x_mm",oldPartInfo.get("standard_core_x_mm"));
//        nxPartInfo2.put("standard_core_x_mm",oldPartInfo.get("standard_core_x_mm"));
        //基于标准工件外接矩形左上角的工件重心Y坐标像素值	data/right_bottom_position/part_info/standard_core_y_px	data/steel/part_info/standard_core_y_px
        nxPartInfo.put("standard_core_y_px",oldPartInfo.get("standard_core_y_px"));
//        nxPartInfo2.put("standard_core_y_px",oldPartInfo.get("standard_core_y_px"));
        //基于标准工件外接矩形左上角的工件重心Y坐标毫米值
        // data/right_bottom_position/part_info/standard_core_y_mm	data/steel/part_info/standard_core_y_mm
        nxPartInfo.put("standard_core_y_mm",oldPartInfo.get("standard_core_y_mm"));
//        nxPartInfo2.put("standard_core_y_mm",oldPartInfo.get("standard_core_y_mm"));
        String key = "iicpWeb:synxfj:steelPlateCornerResult"+oldSteel.get("station")+"-"+oldSteel.get("steel_no");
        JSONObject o = (JSONObject) redisService.get(key);
        if(o!=null){
            String jsonString = JSON.toJSONString(o);
            nxPartInfo.putAll(JSON.parseObject(jsonString));
//            nxPartInfo2.putAll(JSON.parseObject(jsonString));
        }
        //寻边结果X	data/right_bottom_position/part_info/corner_x	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果Y	data/right_bottom_position/part_info/corner_y	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果Z	data/right_bottom_position/part_info/corner_z	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果A	data/right_bottom_position/part_info/corner_a	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果B	data/right_bottom_position/part_info/corner_b	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果C	data/right_bottom_position/part_info/corner_c	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果D	data/right_bottom_position/part_info/corner_d	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
//        nxPartInfo.putAll(o);
//        nxPartInfo2.putAll(o);


        //磁吸信息	data/right_bottom_position/suckers	data/steel/suckers	从发从报文数据组去除第一条
        JSONObject nxSuckers = new JSONObject();
//        JSONObject nxSuckers2 = new JSONObject();
        JSONArray suckersOld = odlData.getJSONArray("suckers");
        if(suckersOld!=null && suckersOld.size()>0){
            JSONObject suckers = suckersOld.getJSONObject(0);
            //左/右侧桁架端拾器,1左侧端拾器，2右侧端拾器，3中间端拾器	data/right_bottom_position/suckers/无	data/steel/suckers/left_right
            right_bottom_position.put("suckers",nxSuckers);
//        left_bottom_position.put("suckers",nxSuckers2);
            //吸盘编号，用于调试	data/right_bottom_position/suckers/sucker_no	data/steel/suckers/sucker_no
            nxSuckers.put("sucker_no",suckers.get("sucker_no"));
//        nxSuckers2.put("sucker_no",suckers.get("sucker_no"));

            //吸盘片编号，用于调试	data/right_bottom_position/suckers/slide_no	data/steel/suckers/slide_no
            nxSuckers.put("slide_no",suckers.get("slide_no"));
//        nxSuckers2.put("slide_no",suckers.get("slide_no"));
            //基于钢板原点的抓取点位置X坐标像素值	data/right_bottom_position/suckers/grab_steel_x_px	data/steel/suckers/grab_steel_x_px
            Object grabSteelXMm = suckers.get("grab_steel_x_mm");
            Double grab_steel_x_mm = StringUtils.getDoubleValue(grabSteelXMm);




            //基于钢板原点的抓取点位置Y坐标像素值	data/right_bottom_position/suckers/grab_steel_y_px	data/steel/suckers/grab_steel_y_px
            Object grabSteelYMm = suckers.get("grab_steel_y_mm");
            Double grab_steel_y_mm = StringUtils.getDoubleValue(grabSteelYMm);
            double[] doubles0 = returnPartService.coordConvert2(grab_steel_x_mm,grab_steel_y_mm, steel_width_mm, steel_height_mm, 3);
            double[] doubles1 = returnPartService.coordConvert(doubles0[0],  doubles0[1], steel_width_mm, steel_height_mm, 1, 0,null);

            nxSuckers.put("grab_steel_x_px", grab_steel_x_mm);
//        nxSuckers2.put("grab_steel_x_px", doubles1[0]);//TODO 需要把右下坐标转换为左上坐标，然后转换为左下坐标
            //基于钢板原点的抓取点位置X坐标毫米值	data/right_bottom_position/suckers/grab_steel_x_mm	data/steel/suckers/grab_steel_x_mm
            nxSuckers.put("grab_steel_x_mm", grab_steel_x_mm);
//        nxSuckers2.put("grab_steel_x_mm", doubles1[0]);
            nxSuckers.put("grab_steel_y_px", grab_steel_y_mm);
//        nxSuckers2.put("grab_steel_y_px", doubles1[1]);
            //基于钢板原点的抓取点位置Y坐标毫米值	data/right_bottom_position/suckers/grab_steel_y_mm	data/steel/suckers/grab_steel_y_mm
            nxSuckers.put("grab_steel_y_mm", grab_steel_y_mm);
//        nxSuckers2.put("grab_steel_y_mm", doubles1[1]);
            //基于钢板工件左上角的抓取点位置X坐标像素值	data/right_bottom_position/suckers/grab_x_px	data/steel/suckers/grab_x_px
            nxSuckers.put("grab_x_px",suckers.get("grab_x_mm"));
//        nxSuckers2.put("grab_x_px",suckers.get("grab_x_mm"));
            //基于钢板工件左上角的抓取点位置X坐标毫米值	data/right_bottom_position/suckers/grab_x_mm	data/steel/suckers/grab_x_mm
            nxSuckers.put("grab_x_mm",suckers.get("grab_x_mm"));
//        nxSuckers2.put("grab_x_mm",suckers.get("grab_x_mm"));
            //基于钢板工件左上角的抓取点位置Y坐标像素值	data/right_bottom_position/suckers/grab_y_px	data/steel/suckers/grab_y_px
            nxSuckers.put("grab_y_px",suckers.get("grab_y_mm"));
//        nxSuckers2.put("grab_y_px",suckers.get("grab_y_mm"));
            //基于钢板工件左上角的抓取点位置Y坐标毫米值	data/right_bottom_position/suckers/grab_y_mm	data/steel/suckers/grab_y_mm
            nxSuckers.put("grab_y_mm",suckers.get("grab_y_mm"));
//        nxSuckers2.put("grab_y_mm",suckers.get("grab_y_mm"));

            //端拾器类型，用于调试	data/right_bottom_position/suckers/magnetic_tool_type	data/steel/suckers/magnetic_tool_type
            nxSuckers.put("magnetic_tool_type",suckers.get("magnetic_tool_type"));
//        nxSuckers2.put("magnetic_tool_type",suckers.get("magnetic_tool_type"));
            //抓取工件前端拾器相对于钢板底部的高度，即工件的厚度mm值	data/right_bottom_position/suckers/grab_height	data/steel/suckers/grab_height
            nxSuckers.put("grab_height",suckers.get("grab_height"));
//        nxSuckers2.put("grab_height",suckers.get("grab_height"));
            //抓取工件前端拾器旋转角度。顺时针角度为正数，逆时针角度为负数，与钢板平行为0°	data/right_bottom_position/suckers/grab_rotation_angle	data/steel/suckers/grab_rotation_angle
            nxSuckers.put("grab_rotation_angle",suckers.get("grab_rotation_angle"));
//        nxSuckers2.put("grab_rotation_angle",suckers.get("grab_rotation_angle"));
            //基于标准工件左上角的放置点位置X坐标毫米值 对于分拣到传送带时使用此放置属性	data/right_bottom_position/suckers/无	data/steel/suckers/put_x_mm
            //基于标准工件左上角的放置点位置Y坐标毫米值 对于分拣到传送带时使用此放置属性	data/right_bottom_position/suckers/无	data/steel/suckers/put_y_mm
            //放置工件时的旋转角度	data/right_bottom_position/suckers/put_rotation_angle	data/steel/suckers/put_rotation_angle
            nxSuckers.put("put_rotation_angle",suckers.get("put_rotation_angle"));
//        nxSuckers2.put("put_rotation_angle",suckers.get("put_rotation_angle"));
            //丝杠长度	data/right_bottom_position/suckers/screw_config	data/steel/suckers/screw_config
            String productionLine = SysConfig.getString("production_line");
            Object screwConfig = suckers.get("screw_config");
            if ("B".equals(productionLine)){
                if (screwConfig != null) {
                    if (screwConfig instanceof Integer){
                        int number =(Integer) screwConfig+900;
                        nxSuckers.put("screw_config", number);
                    }else {
                        nxSuckers.put("screw_config", screwConfig);
                    }

                }
            }else {
                nxSuckers.put("screw_config", screwConfig);
            }



//        nxSuckers2.put("screw_config",suckers.get("screw_config"));
            //吸柱通电情况，具体数据格式见表后“吸柱通电情况数据格式说明”	data/right_bottom_position/suckers/cylinder_config	data/steel/suckers/cylinder_config
            nxSuckers.put("cylinder_config",suckers.get("cylinder_config"));
//        nxSuckers2.put("cylinder_config",suckers.get("cylinder_config"));
            //吸力挡位。共5档1~5，1最小，5最大。	data/right_bottom_position/suckers/magnetic_force_grade	data/steel/suckers/magnetic_force_grade
            nxSuckers.put("magnetic_force_grade",suckers.get("magnetic_force_grade"));
//        nxSuckers2.put("magnetic_force_grade",suckers.get("magnetic_force_grade"));
        }

        //特征点	data/right_bottom_position/feature_points	data/steel/feature_points
        JSONArray nxFeaturePoints = new JSONArray();
//        JSONArray nxFeaturePoints2 = new JSONArray();
        right_bottom_position.put("feature_points",nxFeaturePoints);
//        left_bottom_position.put("feature_points",nxFeaturePoints2);
        JSONArray oldFeaturePoints = odlData.getJSONArray("feature_points");

        if (oldFeaturePoints!=null){
            String jsonString = JSON.toJSONString(oldFeaturePoints);
            nxFeaturePoints.addAll(JSON.parseArray(jsonString));
//            nxFeaturePoints2.addAll(JSON.parseArray(jsonString));
        }else {
            right_bottom_position.put("feature_points",null);
//            left_bottom_position.put("feature_points",null);
        }

        //基于钢板原点的局部识别特征点位置X坐标像素值
        // data/right_bottom_position/feature_points/feature_steel_x_px	data/steel/feature_points/feature_steel_x_px
        //基于钢板原点的局部识别特征点位置X坐标毫米值
        // data/right_bottom_position/feature_points/feature_steel_x_mm	data/steel/feature_points/feature_steel_x_mm
        //基于钢板原点的局部识别特征点位置Y坐标像素值
        // data/right_bottom_position/feature_points/feature_steel_y_px	data/steel/feature_points/feature_steel_y_px
        //基于钢板原点的局部识别特征点位置Y坐标毫米值
        // data/right_bottom_position/feature_points/feature_steel_y_mm	data/steel/feature_points/feature_steel_y_mm
        //基于工件左上角的局部识别特征点位置X坐标像素值
        // data/right_bottom_position/feature_points/feature_x_px	data/steel/feature_points/feature_x_px
        //基于工件左上角的局部识别特征点位置X坐标毫米值
        // data/right_bottom_position/feature_points/feature_x_mm	data/steel/feature_points/feature_x_mm
        //基于工件左上角的局部识别特征点位置Y坐标像素值
        // data/right_bottom_position/feature_points/feature_y_px	data/steel/feature_points/feature_y_px
        //基于工件左上角的局部识别特征点位置Y坐标毫米值
        // data/right_bottom_position/feature_points/feature_y_mm	data/steel/feature_points/feature_y_mm
        //托盘信息	data/pallet	data/steel/pallet	默认null
        nxData.put("pallet",null);
        //
        //
        //
        //(4)获取任务编号。从入参的报文内容中获取“data”下“steel”下的“steel_no”属性值。

        //(5)获取当前任务的偏移量。根据任务编号+“-”+停靠位，
        // 从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取corner_x、corner_y、corner_a、corner_b、corner_c、corner_d。
        //(6)将入参“报文内容”的data对象的“partinfo”，
        // 增加key为“corner_x”，值为上一步获取的“corner_x；增加key为“corner_y”，值为上一步获取的“corner_y；增加key为“corner_a”，值为上一步获取的“corner_a；增加key为“corner_b”，值为上一步获取的“corner_b”；增加key为“corner_c”，值为上一步获取的“corner_c”；增加key为“corner_d”，值为上一步获取的“corner_d”。
        //(7)将入参“报文内容”的data对象的“partinfo”的“robot_station”值截取“_01”或“_02”之前的值。

        //(8)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        //(6)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        int lastIndexOf = filename.lastIndexOf(".");
        String jsonFileName = filename.substring(0, lastIndexOf) + ".json";
        String imageFileName = filename.substring(0, lastIndexOf) + ".bmp";
        File jsonFile = new File(visionShareFolder + jsonFileName);
        boolean isCopyImage = returnPartService.copeImageFile(localImagePath, visionShareFolder, imageFileName);
        String toJSONString = JSON.toJSONString(nxReturnObject, SerializerFeature.WriteMapNullValue);
        log.debug(logService.formatMap("【转换】向视觉子系统发送【工件信息】--内容转换记录", station3.getStationNoL1(), content+toJSONString, null));
        //把文件发送到“发送路径”，发送完成后在“发送路径下”检查文件是否存在。如果不存在，则调起发送第二次发送，总共发送三次，三次都发送失败，记录错误日志，结束处理。每次发送都调起info日志。
        if (isCopyImage){
            try {
                FileUtils.writeStringToFile(jsonFile, toJSONString, "UTF-8");
                mark= "0";
                log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送成功，等待视觉返回结果（saveDetectionResult", station3.getStationNoL1(), toJSONString, keyFieldsMap));
            } catch (IOException e) {
                mark = "1";
                log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送失败", station3.getStationNoL1(), toJSONString, keyFieldsMap));
            }
        }else {
            mark = "1";
            log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】图片发送失败", station3.getStationNoL1(), toJSONString, keyFieldsMap));
        }
        //把文件发送到“发送路径”，发送完成后在“发送路径下”检查文件是否存在。
        // 如果不存在，则调起发送第二次发送，
        // 总共发送三次，三次都发送失败，记录错误日志，结束处理。每次发送都调起info日志。
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", nxReturnObject);
        return linkedHashMap;
    }

    public Integer sendTemplate(Station station3, JSONObject content, String filename, String localImagePath) {
        int is_success = 1;
        //将入参“报文内容”的data对象的“suckers”对象下的“screw_config（丝杠长度）”属性值等于原有值减去单片长度（原有丝杠-90），
        // 把文件发送到“发送路径”，如果失败将当前信息存入“发送失败报文记录表”中。

        JSONObject data = content.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");

        String imageFileName = part_info.getString("bmp_path");//工件图路径
        // part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")*10));
        part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")));
        data.put("part_info",part_info);
        String part_model = part_info.getString("part_model");//工件图路径
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
//        8)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        String drawingPath = stationService.getParam("drawing_dir") + File.separator;
        String imagePath = drawingPath + standardParts.getImage_path();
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
//            sucker_info.put("cylinder_config", objects.toArray());

                    log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板图】磁珠通电转换后数据", station3.getStationNoL1(), JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), null));
                } catch (Exception e) {
                    log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板图】磁珠通电转换数据异常", station3.getStationNoL1(), JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), null));
                }
            }

        }

        JSONObject steel = data.getJSONObject("steel");
        String steel_no = steel== null?"":steel.getString("steel_no");
        String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                SerializerFeature.QuoteFieldNames);

        boolean isCopyImage = true;

        for (int i = 1; i <=3 ; i++) {
            isCopyImage = returnPartService.copeImageFile(imagePath, localImagePath, imageFileName);
            if (isCopyImage){
                log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板图】发送成功", station3.getStationNoL1(), writeStr, null));
            }else {
                if (i==3){
                    log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板图】第"+i+"次发送失败", station3.getStationNoL1(), writeStr, null));
                }else {
                    log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板图】第"+i+"次发送失败", station3.getStationNoL1(), writeStr, null));
                }
            }
        }

        for (int i = 1; i <=3 ; i++) {
            if (isCopyImage){
                File jsonFile = new File(localImagePath + filename);
                if (!jsonFile.exists()) {
                    try {
                        FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                        log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板信息】发送成功", station3.getStationNoL1(), writeStr, null));

                        break;
                    } catch (Exception e) {
                        is_success = 2;
                        //发送失败将当前信息存入“发送失败报文记录表”中
//                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
//                        sendFailureMessages.setSend_to_system(21);
//                        sendFailureMessages.setInterface_id("2104");
//                        sendFailureMessages.setBusiness_key(steel_no);
//                        sendFailureMessages.setPending_content(writeStr);
//                        sendFailureMessages.setTrigger_interface_id("startSorting");
//                        sendFailureMessages.setPending_url(localImagePath + imageFileName);
//                        sendFailureMessages.setNeed_send(1);
//                        sendFailureMessages.setLast_sent_time(new Date());
//                        sendFailureMessages.setStation_no1(station3.getStationNoL1());
//                        sendFailureMessages.setKey_fields(null);
//                        sendFailureMessagesService.save(sendFailureMessages);
                        if (i==3){
                            log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板信息】第"+i+"次发送失败", station3.getStationNoL1(), writeStr, null));
                        }else {
                            log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板信息】第"+i+"次发送失败", station3.getStationNoL1(), writeStr, null));
                        }
                        return is_success;
                    }
                }else {
                    is_success = 0;
                    log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板信息】已存在无需发送", station3.getStationNoL1(), writeStr, null));

                }
            }else {
                is_success = 2;
                //发送失败将当前信息存入“发送失败报文记录表”中
//                SendFailureMessages sendFailureMessages = new SendFailureMessages();
//                sendFailureMessages.setSend_to_system(21);
//                sendFailureMessages.setInterface_id("2104");
//                sendFailureMessages.setTrigger_interface_id("startSorting");
//                sendFailureMessages.setBusiness_key(steel_no);
//                sendFailureMessages.setPending_content(writeStr);
//                sendFailureMessages.setPending_url(localImagePath + imageFileName);
//                sendFailureMessages.setNeed_send(1);
//                sendFailureMessages.setLast_sent_time(new Date());
//                sendFailureMessages.setStation_no1(station3.getStationNoL1());
//                sendFailureMessages.setKey_fields(null);
//                sendFailureMessagesService.save(sendFailureMessages);
                log.debug(logService.formatMap("【转换】向视觉子系统发送【工件模板图】发送失败", station3.getStationNoL1(), writeStr, null));
                return is_success;
            }
        }
        return is_success;
    }

}
