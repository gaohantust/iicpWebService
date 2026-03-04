package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service("SynxfjTrussStationVisionSenderService")
public class SynxfjTrussStationVisionSenderService extends DefaultVisionSenderService {
    protected final static Logger log = LoggerFactory.getLogger(SynxfjTrussStationVisionSenderService.class);
    private LogService logService = new LogService();
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private DeviceSecurityService deviceSecurityService;
    @Autowired
    private PalletPreAllocatePartRealtimesService  palletPreAllocatePartRealtimesService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;
    /**
     * @param station3       三级工位
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * @param keyFieldsMap
     * @return
     */
    public Map<String, Object> returnPart(Station station3, JSONObject content, String filename, String localImagePath, Map<String, Object> keyFieldsMap){
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        String mark = "0";
        //(1)获取工位信息。
        // 根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        String visionShareFolder = station3.getVisionShareFolder();
        //替换{STATION_SHORT_NAME3}
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")){
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }

        JSONObject data = content.getJSONObject("data");
        JSONObject partinfo = data.getJSONObject("part_info");
        //将报文中的pallet数组的第一条数据转为Object对象
        // JSONArray dataJSONArray = data.getJSONArray("pallet");
        // Object pallet = dataJSONArray.get(0);
        // if ("无可用位置".equals(pallet)){
        //     mark = "1";
        //     linkedHashMap.put("mark", mark);
        //     linkedHashMap.put("content", content);
        //     log.debug(logService.formatMap("【转换】向视觉子系统发送【工件信息】无可用托盘不返回returnPart", station3.getStationNoL1(), JSON.toJSONString(content), null));
        //     return linkedHashMap;
        // }
        // data.put("pallet",pallet);
        if (partinfo != null){
            String robotStation = partinfo.getString("robot_station");
            if (robotStation.contains("_")){
                int index = robotStation.lastIndexOf("_");
                robotStation = robotStation.substring(0,index);
            }
            partinfo.put("robot_station",robotStation);
            String imageFileName = partinfo.getString("bmp_path");//工件图路径
            String drawingPath = stationRunStatusService.getParam("drawing_dir") + File.separator;
            String bmp_path = partinfo.getString("image_path");
            bmp_path = bmp_path.replace("/", "\\");
            String imagePath = drawingPath.substring(0, drawingPath.length() - 1) + bmp_path;
            localImagePath = imagePath;
            filename = imageFileName;
        }

        //(6)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        int lastIndexOf = filename.lastIndexOf(".");
        String jsonFileName = filename.substring(0, lastIndexOf) + ".json";
        String imageFileName = filename.substring(0, lastIndexOf) + ".bmp";
        File jsonFile = new File(visionShareFolder + jsonFileName);
        boolean isCopyImage = returnPartService.copeImageFile(localImagePath, visionShareFolder, imageFileName);
        JSONArray suckers = data.getJSONArray("suckers");
        String productionLine = SysConfig.getString("production_line");
        double put_angle = 0;
        double put_x_mm = 0;
        double put_y_mm = 0;
        if(suckers != null ){
            for (int i = 0; i < suckers.size(); i++) {
                JSONObject jsonObject = suckers.getJSONObject(i);
                Integer screw_config = jsonObject.getInteger("screw_config");
                put_angle = jsonObject.getDouble("put_rotation_angle");
                put_x_mm = jsonObject.getDouble("put_x_mm");
                put_y_mm = jsonObject.getDouble("put_y_mm");
                log.debug(logService.formatMap("【转换】向视觉子系统发送【工件信息】原始丝杠长度"+screw_config, station3.getStationNoL1(), null, keyFieldsMap));
                //A线的大件分拣要减去 125 * 10，B线的大件分拣要减去 267.5 * 10//这是内边距
                if ("A".equals(productionLine)){
                    jsonObject.put("screw_config", screw_config - (125 * 10)+190*10);
                }else {
                    jsonObject.put("screw_config", screw_config - (267.5 * 10)+190*10);
                }
                log.debug(logService.formatMap("【转换】向视觉子系统发送【工件信息】修改后的丝杠长度"+jsonObject.getInteger("screw_config"), station3.getStationNoL1(), null, keyFieldsMap));
            }
        }
        //(4)组织pallet对象。
        //b.组织报文中的pallet属性。
        //声明“托盘信息”的JSONObject对象。JSONObject jsonObject = new JSONObject()。
        //给jsonObject添加key为“pallet”，value为“”。
        //给jsonObject添加key为“pallet_sn”，value为1。
        //给jsonObject添加key为“pallet_area_no”，value为“”。
        //给jsonObject添加key为“is_first_used”，value为0。
        //给jsonObject添加key为“pallet_id”，value为“”。
        //给jsonObject添加key为“put_rotation_angle”，value为0。
        //给jsonObject添加key为“put_x_mm_old”，value为“放置点X坐标”。
        //给jsonObject添加key为“put_y_mm_old”，value为“放置点Y坐标”。
        //给jsonObject添加key为“put_x_mm”，value为“放置点X坐标”。
        //给jsonObject添加key为“put_y_mm”，value为“放置点Y坐标”。
        //给jsonObject添加key为“put_height_mm”，value为10。
        //给入参data添加key为“pallet”，值为jsonObject。
        int stationTypeL1 = station3.getStationTypeL1();
        if (stationTypeL1 == 1202){
            //②　如果“工位信息”中的工位类型为“1202（桁架分拣到运动链板线）”，则执行以下逻辑：
            //获取工件信息。根据任务编号和工件序号从“托盘预分配工件实时表”。
            JSONObject steel = data.getJSONObject("steel");
            String steelNo = steel.getString("steel_no");
//            String casingModel = steel.getString("model");
            double pallet_width = 0.0;
            double pallet_length = 0.0;
            double pallet_right_offset = 0.0;
//            double grabX = 0.0;
//            double grabY = 0.0;
            double part_width = 0.0;
            double part_length = 0.0;
            if (partinfo!=null){
                Integer sortNo = partinfo.getInteger("sort_no");
                PalletPreAllocatePartRealtimes realtimesServiceByParams = palletPreAllocatePartRealtimesService.findByParams(steelNo, String.valueOf(sortNo), partinfo.getString("part_model"));
                int grabType = realtimesServiceByParams.getGrab_type();
                //a.声明并计算“放置点X坐标”和“放置点Y坐标”。
                //声明“托盘长度”。如果工件信息中的“抓取工件类型”为“1（单抓）”，设置“托盘长度”为5250，否则设置为10500。
                //声明“托盘宽度”，设置为2050。
                if (grabType == 1){
                    pallet_length = 5250;
                    pallet_width = 2050;
                }else {
                    pallet_length = 10500;
                    pallet_width = 2050;
                }
                StandardParts standardParts = standardPartsService.findByField("part_model", partinfo.getString("part_model"));

                part_width = standardParts.getPart_width();
                part_length = standardParts.getPart_length();
//                List<Map<String, Object>> byCasingModelAndSortNumber = casingPartSuckerService.getByCasingModelAndSortNumber(casingModel, sortNo, station3.getStationNoL1());
//                if (byCasingModelAndSortNumber != null && byCasingModelAndSortNumber.size() > 0){
//                     grabX = StringUtils.getDoubleValue(byCasingModelAndSortNumber.get(0).get("put_x"));
//                     grabY = StringUtils.getDoubleValue(byCasingModelAndSortNumber.get(0).get("grab_y"));
//                }
                if (station3.getIsRightTruss()&&grabType==1){
                    pallet_right_offset = 5250;
                }
            }

            //声明“托盘左侧偏移长度”，如果“三级工位实体”中的“是否右单桁架”为“true”，
            // 设置为5250，否则设置为0。
            double left_offset_length = 0;

            //“放置点X坐标” = 基于标准工件放置点X坐标 -“工件信息”中的工件长度 / 2 +“托盘长度”/ 2  +“托盘左侧偏移长度”。
//            put_x_mm = (grabX - pallet_length / 2 + pallet_right_offset);
//            //“放置点Y坐标” = 基于标准工件放置点Y坐标 -“工件信息”中的工件长度 / 2+ “托盘宽度”/ 2
//            put_ymm = (grabY - pallet_width / 2);
            put_x_mm = (put_x_mm + pallet_length / 2- part_length / 2  + pallet_right_offset);
            put_y_mm = (put_y_mm + pallet_width / 2- part_width / 2);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("pallet", "");
            jsonObject.put("pallet_sn", 1);
            jsonObject.put("pallet_area_no", "");
            jsonObject.put("is_first_used", 0);
            jsonObject.put("pallet_id", "");
            jsonObject.put("put_rotation_angle", put_angle);
            jsonObject.put("put_x_mm_old", 0);
            jsonObject.put("put_y_mm_old", 0);
            jsonObject.put("put_x_mm", put_x_mm);
            jsonObject.put("put_y_mm", put_y_mm);
            jsonObject.put("put_height_mm", 10);
            data.put("pallet", jsonObject);
        }

        String toJSONString = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue);
        if (isCopyImage){
            try {
                FileUtils.writeStringToFile(jsonFile, toJSONString, "UTF-8");
                log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送成功，等待视觉返回结果（saveDetectionResult", station3.getStationNoL1(), toJSONString, keyFieldsMap));

                mark= "0";
            } catch (IOException e) {
                log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送失败", station3.getStationNoL1(), toJSONString, keyFieldsMap));

                mark = "1";
            }
        }else {
            log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】图片拷贝失败", station3.getStationNoL1(), toJSONString, keyFieldsMap));

            mark = "1";
        }
        //把文件发送到“发送路径”，发送完成后在“发送路径下”检查文件是否存在。
        // 如果不存在，则调起发送第二次发送，
        // 总共发送三次，三次都发送失败，记录错误日志，结束处理。每次发送都调起info日志。
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", content);
        return linkedHashMap;
    }

    public Map<String, Object> finishSorting(Station station3, JSONObject content, String filename, String localImagePath,Map<String, Object> keyMap){
        String logMsg = "";
        String logStationNo = station3.getStationNoL1();

        String mark;
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        //(2)获取发送路径。
        // 如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简。
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        String visionShareFolder = station3.getVisionShareFolder();
        //替换{STATION_SHORT_NAME3}
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")){
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }
        //(3)获取二级停靠位。根据第（1）步获取。
        String stationL2 = station3.getParentId();
        //(5)获取是否第一个发送的任务。
        String jsonString = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue);
        File jsonFile = new File(visionShareFolder + filename);
        //(7)发送当前任务的报文。
        //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
        //②　将入参的报文内容，发送到第②步的文件路径下。
        try {
            FileUtils.writeStringToFile(jsonFile, jsonString, "UTF-8");
            mark= "0";
            logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送成功";
            log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
        } catch (IOException e) {
            mark= "1";
            logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送失败";
            keyMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
        }
        List<StationRunStatus> runStationList = stationRunStatusService.findByStationL2AndStatus(station3.getParentId(), 3);
        if(runStationList.isEmpty() || (runStationList.size()==1 && runStationList.get(0).getStation_no().equals(station3.getStationNo()))){
            //(8)调用内部安全标志。调用“DeviceSecurityService”中的“receiveSafetyMark”方法，入参为二级停靠位。
            JSONObject dataMap = new JSONObject();
            Map<String, Object> stationMap = new HashMap<>();
            stationMap.put("station_no", stationL2);
            dataMap.put("data", stationMap);
            dataMap.put("status", 0);
            dataMap.put("message", "");
            deviceSecurityService.receiveSafetyMark(dataMap,"",new AtomicReference<>(),new LinkedHashMap<>());
        }
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", content);
        return linkedHashMap;
    }
}
