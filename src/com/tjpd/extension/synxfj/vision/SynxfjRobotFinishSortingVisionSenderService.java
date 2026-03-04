package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.FinishSortingVisionSenderService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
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

@Service("SynxfjRobotFinishSortingVisionSenderService")
public class SynxfjRobotFinishSortingVisionSenderService  extends FinishSortingVisionSenderService {
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private DeviceSecurityService deviceSecurityService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationService stationService;

    protected final static Logger log = LoggerFactory.getLogger(SynxfjRobotSortingVisionSenderService.class);
    private LogService logService = new LogService();

    public  Map<String, Object>  finishSorting(Station station3, JSONObject content, String filename, String localImagePath,Map<String, Object> keyMap){
        String logMsg = "";
        String logStationNo = station3.getStationNoL1();
        log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==开始执行", logStationNo, null, keyMap));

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
        //(4)获取任务编号。根据上面获取的二级停靠位从“生产任务表”获取“任务状态”为1（执行中）的任务。
        Tasks tasks = receiveTaskService.findByStationNoAndStatus(stationL2, 1);
        log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==获取当前工位正在执行中的任务", logStationNo, JSON.toJSONString(tasks, SerializerFeature.WriteMapNullValue), keyMap));

        //(5)获取是否第一个发送的任务。
        // 从redis中通过“iicpWeb:synxfj:rootFinishSortingSteelPlatesInfo”
        // 获取停靠位+“_”+任务编号的字符串。
        // 如果从redis中获取的停靠位+“_”+钢板编号的字符串为空，
        // 则需要执行第（6）步、第（7）步和第（8）步，否则执行第（7）步。
        String key = "iicpWeb:synxfj:rootFinishSortingSteelPlatesInfo:" + stationL2 + "_" + tasks.getTask_no();
        Integer stationAndTask = null;
        Object count1 = redisService.get(key);
        if (count1!=null){
            stationAndTask  = (Integer) count1;
        }
        log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==从缓存"+key+"==1获取结束信号计数："+stationAndTask, logStationNo, null, keyMap));

        String jsonString = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue);
        File jsonFile = new File(visionShareFolder + filename);
        if (stationAndTask==null){
            log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==从缓存"+key+"未获取到数据，此任务第一次写入结束信号", logStationNo, null, keyMap));

            stationAndTask = 0;
            //(7)发送当前任务的报文。
            //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
            //②　将入参的报文内容，发送到第②步的文件路径下。
            try {
                FileUtils.writeStringToFile(jsonFile, jsonString, "UTF-8");
                stationAndTask++;
                mark= "0";
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送成功";
                log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));

            } catch (IOException e) {
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
                mark= "1";
                e.printStackTrace();
            }
            //(6)补发没有任务的报文。
//            redisService.set("iicpWeb:synxfj:rootFinishSortingSteelPlatesInfo"+stationL2+"_"+tasks.getTask_no(),stationAndTask);
            //①　获取无任务的三级工位列表。
            // 从“工位运行状态表”查询，
            // 查询条件为“上级工位id”为根据上面获取二级停靠位对应并且“安全标志状态”为0的三级工位数据列表。
            List<StationRunStatus> stationL2AndStatus = stationRunStatusService.findByStationL2AndStatus(stationL2, 0);
            log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】获取三级工位列表", logStationNo, JSON.toJSONString(stationL2AndStatus), keyMap));

            //②　遍历三级工位列表。
            for (StationRunStatus stationRunStatus : stationL2AndStatus) {
                //A.获取发送路径。根据当前的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
                String stationNo = stationRunStatus.getStation_no();
                Station stationByNo = stationService.getStationByNo(stationNo);
                int status = stationByNo.getStatus();
                if (status == 1){
                    stationAndTask++;
                    String sendPath = stationByNo.getVisionShareFolder();
                    //替换{STATION_SHORT_NAME3}
                    if (sendPath.contains("{STATION_SHORT_NAME3}")) {
                        sendPath = sendPath.replace("{STATION_SHORT_NAME3}", stationByNo.getStationShortName());
                    }
                    if (!sendPath.endsWith("\\")) {
                        sendPath = sendPath + "\\";
                    }
                    content.getJSONObject("data").put("sort_success_qty",0);
                    Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
                    //B.将入参的报文内容发送到上一步的发送路径。

                    keyFieldsMap.put("TASK_NO", keyMap.get("TASK_NO"));
                    keyFieldsMap.put("VIRTUAL_STEEL_NO", keyMap.get("VIRTUAL_STEEL_NO"));
                    keyFieldsMap.put("CASING_MODEL", keyMap.get("CASING_MODEL"));
                    keyFieldsMap.put("FILE", keyMap.get("FILE"));
                    keyFieldsMap.put("STATION_NO2", stationByNo.getParentId());
                    keyFieldsMap.put("STATION_NO3", stationByNo.getStationNo());
                    try {
                        File f = new File(sendPath + filename);
                        FileUtils.writeStringToFile(f, JSON.toJSONString(content), "UTF-8");
                        logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送成功";
                        log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyFieldsMap));

                        mark= "0";
                    } catch (IOException e) {
                        mark= "1";
                        logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                        log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyFieldsMap));

                        e.printStackTrace();
                    }
                }

            }

            redisService.set(key,stationAndTask);
            log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==向缓存"+key+"==1写入结束信号计数："+stationAndTask, logStationNo, null, keyMap));
            Object o1 = redisService.get(key);
            if (o1==null){
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】未获取=="+key+"===缓存数据";
                log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
            }else {
                Integer o = (Integer) o1;
                List<Station> stations = stationService.cloudStations(null, stationL2, null,null);
                log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==向缓存"+key+"==获取结束信号计数："+stationAndTask, logStationNo, null, keyMap));

                if (o==stations.size()){
                    redisService.del(key);
                    //(8)调用内部安全标志。调用“DeviceSecurityService”中的“receiveSafetyMark”方法，入参为二级停靠位。
                    JSONObject dataMap = new JSONObject();
                    Map<String, Object> stationMap = new HashMap<>();
                    stationMap.put("station_no", stationL2);
                    dataMap.put("data", stationMap);
                    dataMap.put("status", 0);
                    dataMap.put("message", "");
                    deviceSecurityService.receiveSafetyMark(dataMap,"",new AtomicReference<>(),new LinkedHashMap<>());
                }
            }
        }else {
            //(7)发送当前任务的报文。
            //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中
            // 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
            //②　将入参的报文内容，发送到第②步的文件路径下。
            stationAndTask++;
            redisService.set(key,stationAndTask);
            logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】写入=="+key+"===缓存数据"+stationAndTask;
            log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));

            try {
                FileUtils.writeStringToFile(jsonFile, jsonString, "UTF-8");
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送成功";
                log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));

                mark= "0";
            } catch (IOException e) {
                mark= "1";
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));

                e.printStackTrace();
            }
            Object o1 = redisService.get(key);
            logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】获取=="+key+"===缓存数据"+o1;
            log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));

            if (o1==null){
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】未获取=="+key+"===缓存数据";
                log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
            }else {
                Integer o = (Integer) o1;
                List<Station> stations = stationService.cloudStations(null, stationL2,null, null);
                logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】获取需发送结束信号数量=="+stations.size();
                log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));

                if (o==stations.size()){
                    redisService.del(key);
                    logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】删除=="+key;
                    log.debug(logService.formatMap(logMsg, logStationNo, null, keyMap));
                    //(8)调用内部安全标志。调用“DeviceSecurityService”中的“receiveSafetyMark”方法，入参为二级停靠位。
                    JSONObject dataMap = new JSONObject();
                    Map<String, Object> stationMap = new HashMap<>();
                    stationMap.put("station_no", stationL2);
                    dataMap.put("data", stationMap);
                    dataMap.put("status", 0);
                    dataMap.put("message", "");
                    logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】开始调用安全标志";
                    log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(dataMap), keyMap));
                    deviceSecurityService.receiveSafetyMark(dataMap,"",new AtomicReference<>(),new LinkedHashMap<>());
                    logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】结束调用安全标志";
                    log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(dataMap), keyMap));
                }
            }
        }
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", content);
        return linkedHashMap;
    }


    @Override
    protected JSONObject convertJsonContent(JSONObject jsonContent) {
        jsonContent.getJSONObject("data").put("sort_success_qty",0);
        return jsonContent;
    }

    @Override
    public OperationResult send(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String business_key, Map<String, Object> keyFieldsMap) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //(3)获取二级停靠位。根据第（1）步获取。
        String stationL2 = station3.getParentId();
        //(4)获取任务编号。根据上面获取的二级停靠位从“生产任务表”获取“任务状态”为1（执行中）的任务。
        Tasks tasks = receiveTaskService.findByStationNoAndStatus(stationL2, 1);
        //(5)获取是否第一个发送的任务。
        // 从redis中通过“iicpWeb:synxfj:rootFinishSortingSteelPlatesInfo”
        // 获取停靠位+“_”+任务编号的字符串。
        // 如果从redis中获取的停靠位+“_”+钢板编号的字符串为空，
        // 则需要执行第（6）步、第（7）步和第（8）步，否则执行第（7）步。
        String key = "iicpWeb:synxfj:rootFinishSortingSteelPlatesInfo:" + stationL2 + "_" + tasks.getTask_no();
        Integer stationAndTask = null;
        Object count1 = redisService.get(key);
        if (count1!=null){
            stationAndTask  = (Integer) count1;
        }
        if (stationAndTask==null){
            stationAndTask = 0;
            super.send(station3, destDir, jsonFileName, jsonContent,business_key,keyFieldsMap);
            if (!"1".equals(visionInterfaceType)){
                String[] rootSplit = destDir.split("\\\\");
                String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
                DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
            }

            stationAndTask++;
            //(6)补发没有任务的报文。
            //①　获取无任务的三级工位列表。
            // 从“工位运行状态表”查询，
            // 查询条件为“上级工位id”为根据上面获取二级停靠位对应并且“安全标志状态”为0的三级工位数据列表。
            List<StationRunStatus> stationL2AndStatus = stationRunStatusService.findByStationL2AndStatus(stationL2, 0);
            //②　遍历三级工位列表。
            for (StationRunStatus stationRunStatus : stationL2AndStatus) {
                //A.获取发送路径。根据当前的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
                String stationNo = stationRunStatus.getStation_no();
                Station stationByNo = stationService.getStationByNo(stationNo);
                int status = stationByNo.getStatus();
                if (status == 1){
                    stationAndTask++;
                    String sendPath = stationByNo.getVisionShareFolder();
                    //替换{STATION_SHORT_NAME3}
                    if (sendPath.contains("{STATION_SHORT_NAME3}")) {
                        sendPath = sendPath.replace("{STATION_SHORT_NAME3}", stationByNo.getStationShortName());
                    }
                    if (!sendPath.endsWith("\\")) {
                        sendPath = sendPath + "\\";
                    }
                    super.send(station3, sendPath, jsonFileName, jsonContent,business_key,keyFieldsMap);
                    if (!"1".equals(visionInterfaceType)){
                        String[] rootSplit1 = sendPath.split("\\\\");
                        String rootPath1= rootSplit1[0]+"\\"+rootSplit1[1]+"\\"+rootSplit1[2]+"\\"+rootSplit1[3]+"\\";
                        DefaultVisionSenderService.isCanInterviewMap.remove(rootPath1);
                    }
                }

            }
            redisService.set(key,stationAndTask);
            Object o1 = redisService.get(key);
            if (o1==null){
                return new OperationResult(99, "宁乡项目发送结束信号未获取到缓存信息");
            }else {
                Integer o = (Integer) o1;
                List<Station> stations = stationService.cloudStations(null, stationL2, null,null);
                if (o==stations.size()){
                    redisService.del(key);
                    //(8)调用内部安全标志。调用“DeviceSecurityService”中的“receiveSafetyMark”方法，入参为二级停靠位。
                    JSONObject dataMap = new JSONObject();
                    Map<String, Object> stationMap = new HashMap<>();
                    stationMap.put("station_no", stationL2);
                    dataMap.put("data", stationMap);
                    dataMap.put("status", 0);
                    dataMap.put("message", "");
                    deviceSecurityService.receiveSafetyMark(dataMap,"",new AtomicReference<>(),new LinkedHashMap<>());
                }
                return new OperationResult(0,"成功");
            }
        }else {
            //(7)发送当前任务的报文。
            //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中
            // 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
            //②　将入参的报文内容，发送到第②步的文件路径下。
            stationAndTask++;
            redisService.set(key,stationAndTask);
            super.send(station3, destDir, jsonFileName, jsonContent,business_key,keyFieldsMap);
            if (!"1".equals(visionInterfaceType)){
                String[] rootSplit = destDir.split("\\\\");
                String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
                DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
            }

            Object o1 = redisService.get(key);

            if (o1==null){
                return new OperationResult(99, "宁乡项目发送结束信号未获取到缓存信息");
            }else {
                Integer o = (Integer) o1;
                List<Station> stations = stationService.cloudStations(null, stationL2,null, null);
                if (o==stations.size()){
                    redisService.del(key);
                    //(8)调用内部安全标志。调用“DeviceSecurityService”中的“receiveSafetyMark”方法，入参为二级停靠位。
                    JSONObject dataMap = new JSONObject();
                    Map<String, Object> stationMap = new HashMap<>();
                    stationMap.put("station_no", stationL2);
                    dataMap.put("data", stationMap);
                    dataMap.put("status", 0);
                    dataMap.put("message", "");
                    deviceSecurityService.receiveSafetyMark(dataMap,"",new AtomicReference<>(),new LinkedHashMap<>());
                }
                return new OperationResult(0,"成功");
            }
        }
    }
}
