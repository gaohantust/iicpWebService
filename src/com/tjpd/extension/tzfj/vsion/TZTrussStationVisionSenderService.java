package com.tjpd.extension.tzfj.vsion;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class TZTrussStationVisionSenderService extends DefaultVisionSenderService {
    protected final static Logger log = LoggerFactory.getLogger(TZCodingVisionSenderService.class);
    private LogService logService = new LogService();

    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private CasingService casingService;

    /**
     * 太重桁架分拣/码盘returnPart视觉报工发送器实现类
     *
     * @param station3       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * @param keyFieldsMap
     */
    public Map<String, Object> returnPart(Station station3, JSONObject content, String filename, String localImagePath, Map<String, Object> keyFieldsMap) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        String mark = "0";
        Station stationByNo = casingService.getStationByNo(station3.getStationNoL1());
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        String stationShortName = station3.getStationShortName();
        String codeContentShareFolder = stationByNo.getVisionShareFolder();
        String postUrl = codeContentShareFolder;
        String visionShareFolder3 = station3.getVisionShareFolder();
        if (!StringUtils.isEmpty(visionShareFolder3)){
            postUrl = visionShareFolder3;
        }
        //替换{STATION_SHORT_NAME3}
        postUrl = postUrl.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        if (!postUrl.endsWith("\\")) {
            postUrl = postUrl + "\\";
        }

        Map<String, Object> map1 = new HashMap<>();
        map1.put("STATION_NO3",station3.getStationNo());
        map1.put("DETAIL",postUrl);
        log.debug(logService.formatMap("返回工件信息", station3.getStationNoL1(), null, map1));
        //(3)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        JSONObject data = content.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");
        String imageFileName = part_info.getString("bmp_path");//工件图路径

        String drawingPath = casingService.getParam("drawing_dir") + File.separator;
        String bmp_path = part_info.getString("image_path");
        bmp_path = bmp_path.replace("/", "\\");
        String imagePath = drawingPath.substring(0, drawingPath.length() - 1) + bmp_path;

        JSONObject steel = data.getJSONObject("steel");
        String steel_no = steel.getString("steel_no");
        // JSONArray pallet = data.getJSONArray("pallet");
        String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                SerializerFeature.QuoteFieldNames);

        // if (pallet!=null &&pallet.size()>0 ) {
        //     String palletMsg = pallet.get(0).toString();
        //     if (palletMsg.equals("无可用位置")){
        //         linkedHashMap.put("mark", mark);
        //         linkedHashMap.put("content", content);
        //         log.debug(logService.formatMap("【转换】向视觉子系统发送【工件信息】无可用托盘不返回returnPart", station3.getStationNoL1(), writeStr, null));
        //         return linkedHashMap;
        //     }
        // }
        boolean isCopyImage = returnPartService.copeImageFile(imagePath, postUrl, imageFileName);
        // JSONObject jsonObject1 = new JSONObject();
        // jsonObject1 = JSON.parseObject(pallet.get(0).toString());
        // data.put("pallet", jsonObject1);
        content.put("data", data);
        writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                SerializerFeature.QuoteFieldNames);
        //将入参“报文内容”的data对象的“suckers”对象下的“screw_config（丝杠长度）”属性值等于原有值减去单片长度（原有丝杠-135），
        // 把文件发送到“发送路径”，如果失败将当前信息存入“发送失败报文记录表”中。
        if (isCopyImage) {

            int lastIndexOf = imageFileName.lastIndexOf(".");
            String jsonFileName = imageFileName.substring(0, lastIndexOf) + ".json";
            File jsonFile = new File(postUrl + jsonFileName);
            for (int i = 0; i < 3; i++) {
                if (!jsonFile.exists()) {

                    try {
                        FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                        linkedHashMap.put("mark", mark);
                        linkedHashMap.put("content", content);
                        return linkedHashMap;
                    } catch (Exception e) {
                        if (i == 2) {
                            //发送失败将当前信息存入“发送失败报文记录表”中
                         /*   SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setSend_to_system(21);
                            sendFailureMessages.setInterface_id("2101");
                            sendFailureMessages.setBusiness_key(steel_no);
                            sendFailureMessages.setPending_content(writeStr);
                            sendFailureMessages.setPending_url(postUrl + imageFileName);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessagesService.save(sendFailureMessages);*/
                            mark = "1";
                        }
                    }
                }
            }

        } else {
            log.debug(logService.formatMap("【转换】向视觉子系统发送【工件信息】图片发送失败", station3.getStationNoL1(), writeStr, null));
        }
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", content);
        return linkedHashMap;
    }

}
