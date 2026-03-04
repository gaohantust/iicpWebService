package com.tjpd.extension.tzfj.vsion;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;

import com.tjpd.setting.station.domain.Station;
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
import java.util.Map;

@Service
public class TZRobotSortingVisionSenderService extends DefaultVisionSenderService {

    private final static Logger log = LoggerFactory.getLogger(TZRobotSortingVisionSenderService.class);
    private LogService logService = new LogService();

    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private CasingService casingService;

    /**
     * 太重机器人分拣startsorting实现方法
     *
     * @param station       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * @return
     */
    public Map<String,Object> steelReady(Station station, JSONObject content, String filename, String localImagePath)  {
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        Station stationL1 = casingService.getStationByNo(station.getStationNoL1());
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        String codeContentShareFolder = station.getVisionShareFolder();
        String postUrl = codeContentShareFolder;
        //替换{STATION_SHORT_NAME3}
        postUrl = postUrl.replace("{STATION_SHORT_NAME3}",station.getStationShortName());
        if (!postUrl.endsWith("\\")) {
            postUrl = postUrl + "\\";
        }
        //(1)修改robot_station属性值。获取入参“报文内容”中“data”下的“robot_staion”对应值，如果值中存在“_”，则将“-”之前的值赋值给“robot_staion”对应值。
        JSONObject data = content.getJSONObject("data");
        String robot_station = data.getString("robot_station");
        int robotStationIndex = robot_station.indexOf("_");
        if(robotStationIndex > 0){
            robot_station = robot_station.substring(0,robotStationIndex);
            data.put("robot_station",robot_station);
        }
        //(2)将入参报文内容发送到对应文件。
        long now = System.currentTimeMillis();
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String jsonFileName = sdfsss.format(now) + "_startSorting.json";
        File jsonFile = new File(postUrl + jsonFileName);
        if (!jsonFile.exists()) {
            String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.QuoteFieldNames);
            try {
                FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                log.debug(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送成功，等待视觉系统申请工件信息（getpart）", stationL1.getStationNo(), writeStr, null));
            } catch (Exception e) {
                JSONObject objectData = content.getJSONObject("data");
                JSONArray steel_info = objectData.getJSONArray("steel_info");
                JSONObject jsonObject = steel_info.getJSONObject(0);
                String model = jsonObject.getString("model");
                String steel_no = jsonObject.getString("steel_no");
                LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
                //发送失败将当前信息存入“发送失败报文记录表”中
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setSend_to_system(21);
                sendFailureMessages.setInterface_id("2101");
                sendFailureMessages.setBusiness_key(steel_no);
                sendFailureMessages.setPending_content(writeStr);
                sendFailureMessages.setPending_url(postUrl + filename);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setLast_sent_time(new Date());
                sendFailureMessages.setStation_no1(stationL1.getStationNoL1());
                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                sendFailureMessagesService.save(sendFailureMessages);

                keyFieldsMap.put("ERROR", ExceptionUtils.getMessage(e));
                String url = casingService.getParam("monitor_center_url");
                keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_VISION);
                log.error(logService.formatMap("【转换】向视觉子系统发送【发送钢板就位信号】发送失败", stationL1.getStationNo(), writeStr, keyFieldsMap));
            }
        }
        return null;
    }
    /**
     * 太重机器人分拣returnPart视觉报工发送器实现类
     *
     * @param station3       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * @param keyFieldsMap
     * @return
     */
    public Map<String, Object> returnPart(Station station3, JSONObject content, String filename, String localImagePath, Map<String, Object> keyFieldsMap) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        String mark = "0";
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        Station stationByNo = casingService.getStationByNo(station3.getStationNoL1());
        String stationShortName = station3.getStationShortName();
        String codeContentShareFolder = stationByNo.getVisionShareFolder();

        String postUrl = codeContentShareFolder;
        String visionShareFolder = station3.getVisionShareFolder();
        if (StringUtils.isNotEmpty(visionShareFolder)){
            postUrl = visionShareFolder;
        }
        //替换{STATION_SHORT_NAME3}
        postUrl = postUrl.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        if (!postUrl.endsWith("\\")) {
            postUrl = postUrl + "\\";
        }

        //(3)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        JSONObject data = content.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");

        String robot_station = part_info.getString("robot_station");
        if(StringUtils.isNotEmpty(robot_station)){
            int robotStationIndex = robot_station.indexOf("_");
            if(robotStationIndex > 0){
                robot_station = robot_station.substring(0,robotStationIndex);
                part_info.put("robot_station",robot_station);
            }
        }

        String imageFileName = part_info.getString("bmp_path");//工件图路径

        String drawingPath = casingService.getParam("drawing_dir") + File.separator;
        String bmp_path = part_info.getString("image_path");
        String imagePath = drawingPath + bmp_path;
        boolean isCopyImage = returnPartService.copeImageFile(imagePath, postUrl, imageFileName);

        //将入参“报文内容”的data对象的“suckers”对象下的“screw_config（丝杠长度）”属性值等于原有值减去单片长度（原有丝杠-135），
        // 把文件发送到“发送路径”，如果失败将当前信息存入“发送失败报文记录表”中。
        String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                SerializerFeature.QuoteFieldNames);
        if (isCopyImage) {
            JSONArray suckers = data.getJSONArray("suckers");
            if (suckers != null){
                for (int i = 0; i < suckers.size(); i++) {
                    JSONObject jsonObject = suckers.getJSONObject(i);
                    Integer screw_config = jsonObject.getInteger("screw_config");
                    jsonObject.put("screw_config", screw_config - 135 * 10);
                }
            }

            JSONObject steel = data.getJSONObject("steel");
            String steel_no = steel.getString("steel_no");
            Double offsetX = steel.getDouble("offsetX");//x偏移量
            // steel.put("steel_width_px",5000.0);
            // steel.put("steel_width_mm",5000.0);
            // JSONArray code_info = data.getJSONArray("code_info");
            // if (code_info!=null){
            //     for (int i = 0; i <code_info.size() ; i++) {
            //         JSONObject jsonObject = code_info.getJSONObject(i);
            //         Double code_steel_x_mm = jsonObject.getDouble("code_steel_x_mm");
            //         if (code_steel_x_mm>5600){//右侧工件
            //             jsonObject.put("code_steel_x_px",code_steel_x_mm+offsetX-5600);
            //             jsonObject.put("code_steel_x_mm",code_steel_x_mm+offsetX-5600);
            //         }else {//左侧工件
            //             jsonObject.put("code_steel_x_px",code_steel_x_mm+offsetX);
            //             jsonObject.put("code_steel_x_mm",code_steel_x_mm+offsetX);
            //         }
            //     }
            // }

            int lastIndexOf = imageFileName.lastIndexOf(".");
            String jsonFileName = imageFileName.substring(0, lastIndexOf) + ".json";
            File jsonFile = new File(postUrl + jsonFileName);

            if (!jsonFile.exists()) {

                try {
                    writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.QuoteFieldNames);
                    FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                    log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送成功，等待视觉返回结果（saveDetectionResult", station3.getStationNoL1(), writeStr, keyFieldsMap));

                } catch (Exception e) {
                    log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送失败", station3.getStationNoL1(), writeStr, keyFieldsMap));

                    mark = "1";
               /*     //发送失败将当前信息存入“发送失败报文记录表”中
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setSend_to_system(21);
                    sendFailureMessages.setInterface_id("2101");
                    sendFailureMessages.setBusiness_key(steel_no);
                    sendFailureMessages.setPending_content(writeStr);
                    sendFailureMessages.setPending_url(postUrl + imageFileName);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessagesService.save(sendFailureMessages);*/
                }
            }
        } else {
            mark = "1";
            log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】图片拷贝失败", station3.getStationNoL1(), writeStr, keyFieldsMap));

        }
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", content);
        return linkedHashMap;
    }


    /**
     * @param station3       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * @return
     */
    // public void steelReady(Station station3, JSONObject content, String filename, String localImagePath) {
    //     LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
    //     //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
    //     String postUrl = station3.getVisionShareFolder();
    //
    //     // //(3)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
    //     JSONObject data = content.getJSONObject("data");
    //     JSONObject part_info = data.getJSONObject("part_info");
    //     String imageFileName = part_info.getString("bmp_path");//工件图路径
    //     JSONObject steel = data.getJSONObject("steel");
    //     String steel_no = steel.getString("steel_no");
    //     //将入参“报文内容”的data对象的“suckers”对象下的“screw_config（丝杠长度）”属性值等于原有值减去单片长度（原有丝杠-135），
    //     // 把文件发送到“发送路径”，如果失败将当前信息存入“发送失败报文记录表”中。
    //
    //     int lastIndexOf = imageFileName.lastIndexOf(".");
    //     String jsonFileName = imageFileName.substring(0, lastIndexOf) + ".json";
    //     File jsonFile = new File(postUrl + jsonFileName);
    //     if (!jsonFile.exists()) {
    //         String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
    //                 SerializerFeature.QuoteFieldNames);
    //         try {
    //             FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
    //         } catch (Exception e) {
    //             //发送失败将当前信息存入“发送失败报文记录表”中
    //             SendFailureMessages sendFailureMessages = new SendFailureMessages();
    //             sendFailureMessages.setSend_to_system(21);
    //             sendFailureMessages.setInterface_id("2101");
    //             sendFailureMessages.setBusiness_key(steel_no);
    //             sendFailureMessages.setPending_content(writeStr);
    //             sendFailureMessages.setPending_url(postUrl + imageFileName);
    //             sendFailureMessages.setNeed_send(1);
    //             sendFailureMessagesService.save(sendFailureMessages);
    //         }
    //     }
    // }


}
