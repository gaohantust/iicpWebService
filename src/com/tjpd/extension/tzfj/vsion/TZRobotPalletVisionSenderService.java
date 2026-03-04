package com.tjpd.extension.tzfj.vsion;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.Date;

@Service
public class TZRobotPalletVisionSenderService extends DefaultVisionSenderService {
    protected final static Logger log = LoggerFactory.getLogger(TZRobotPalletVisionSenderService.class);

    private LogService logService = new LogService();

    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StandardPartsService standardPartsService;


    /**
     * 太重机器人发送模板视觉报文发送器实现类
     *
     * @param station3       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * return  0已存在无需发送，1发送成功，2发送失败
     */
    public Integer sendTemplate(Station station3, JSONObject content, String filename, String localImagePath) {
        int is_success = 1;
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        String stationShortName = station3.getStationShortName();
//        String codeContentShareFolder = station3.getCodeContentShareFolder();
//        String postUrl = localImagePath + "/" + stationShortName+"/";

        //将入参“报文内容”的data对象的“suckers”对象下的“screw_config（丝杠长度）”属性值等于原有值减去单片长度（原有丝杠-90），
        // 把文件发送到“发送路径”，如果失败将当前信息存入“发送失败报文记录表”中。

        JSONObject data = content.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");
        JSONArray code_info = data.getJSONArray("code_info");
        int cycle = SysConfig.getInt("cycle");

        for (int i = 0; i < code_info.size(); i++) {
            code_info.getJSONObject(i).put("cycle",cycle);
        }

        data.put("code_info",code_info);
        String imageFileName = part_info.getString("bmp_path");//工件图路径
        // part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")*10));
        part_info.put("part_weight",Math.round(part_info.getDouble("part_weight")));
        data.put("part_info",part_info);
        String part_model = part_info.getString("part_model");//工件图路径
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        data.put("use_type",data.get("use_type"));
       // content.remove("use_type");
        //(8)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        String drawingPath = standardPartsService.getParam("drawing_dir") + File.separator;

        String imagePath = drawingPath + standardParts.getImage_path();
        JSONArray suckers = data.getJSONArray("suckers");
        for (int i = 0; i < suckers.size(); i++) {
            JSONObject jsonObject = suckers.getJSONObject(i);
            Integer screw_config = jsonObject.getInteger("screw_config");
            jsonObject.put("screw_config", screw_config==0?screw_config:screw_config - 90*10);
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
//                        //发送失败将当前信息存入“发送失败报文记录表”中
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
