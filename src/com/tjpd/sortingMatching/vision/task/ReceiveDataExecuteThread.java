package com.tjpd.sortingMatching.vision.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.vision.abnormal.ReceiveAbnormalService;
import com.tjpd.matching.vision.pallet.IdentifyPalletService;
import com.tjpd.matching.vision.pallet.MatchingResultService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.vision.codeResult.CodeResultService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import com.tjpd.sortingMatching.vision.malfunction.MalfunctionService;
import com.tjpd.sortingMatching.vision.recognition.SteelPartPositionService;
import com.tjpd.sortingMatching.vision.recognition.SteelPositionService;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.stackTransfer.StackTransferService;
import com.tjpd.sortingMatching.vision.visionReceiveService.VisionReceiveService;
import org.apache.commons.lang.StringUtils;
import org.slf4j.LoggerFactory;
import org.springframework.util.StopWatch;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class ReceiveDataExecuteThread extends Thread{
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveDataExecuteThread.class);
    private final LogService logService = new LogService();
    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private Map<String, Object> fileMap;
    public ReceiveDataExecuteThread(Map<String, Object> fileMap){
        this.fileMap = fileMap;
    }

    @Override
    public void run() {

        try {

            DetectionResultService detectionResultService = BeanUtil.getBean(DetectionResultService.class);
//            RedisService redisService = BeanUtil.getBean(RedisService.class);
            ReturnPartService returnPartService = BeanUtil.getBean(ReturnPartService.class);
            CodeResultService codeResultService = BeanUtil.getBean(CodeResultService.class);
            ReturnPalletService returnPalletService = BeanUtil.getBean(ReturnPalletService.class);
            DeviceSecurityService deviceSecurityService = BeanUtil.getBean(DeviceSecurityService.class);
            StationService stationService = BeanUtil.getBean(StationService.class);
            VisionReceiveService visionReceiveService = BeanUtil.getBean(VisionReceiveService.class);
            MalfunctionService malfunctionService = BeanUtil.getBean(MalfunctionService.class);
            StackTransferService stackTransferService = BeanUtil.getBean(StackTransferService.class);
            IdentifyPalletService identifyPalletService = BeanUtil.getBean(IdentifyPalletService.class);
            MatchingResultService matchingResultService = BeanUtil.getBean(MatchingResultService.class);
            ReceiveAbnormalService receiveAbnormalService = BeanUtil.getBean(ReceiveAbnormalService.class);
            SteelPositionService steelPositionService = BeanUtil.getBean(SteelPositionService.class);
            SteelPartPositionService steelPartPositionService = BeanUtil.getBean(SteelPartPositionService.class);

            String Name = fileMap.get("fileName").toString();
            String fileName = fileMap.get("name").toString();
            JSONObject jsonObject = (JSONObject) fileMap.get("data");//解析的数据
            jsonObject.put("request_file_time", (long) fileMap.get("time"));
            if (StringUtils.equals(fileName, "getPart.json")) {
                //获取系统代码
                String systemCode = stationService.getParam("sys_code");
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                AtomicReference<String> atomicReference = new AtomicReference<>();
                String stationL3 = jsonObject.getString("robot_station");
                String station2 = jsonObject.getString("station");
                try {
                    jsonObject.put("request_log_id", UUIDGenerator.getUUID().toUpperCase());
                    if("synx_fj".equals(systemCode)) {////宁乡分拣
                        JSONObject jsonObject2 = visionReceiveService.synxfjProcessGetPart(jsonObject,atomicReference);
                        if (jsonObject2 != null){
                            returnPartService.visionRequestGetPart(jsonObject2,Name,atomicReference,keyFieldsMap,fileMap);
                        }
                    }else if ("tz_fj".equals(systemCode)){
                        Station stationByNo = stationService.getStationByNo(station2);
                        if (stationByNo.getStationTypeL1()==Global.stationType_1101){
                            if (station2.contains("301_01")){
                                jsonObject.put("robot_station",stationL3+"_01");
                            }else {
                                jsonObject.put("robot_station",stationL3+"_02");
                            }
                        }
                        returnPartService.visionRequestGetPart(jsonObject,Name,atomicReference,keyFieldsMap,fileMap);
                    }else{
                        returnPartService.visionRequestGetPart(jsonObject,Name,atomicReference,keyFieldsMap,fileMap);
                    }
                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                    String msg = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
                    keyFieldsMap.put("ERROR",msg);
                    logException(atomicReference.get(), e, "向视觉子系统发送【钢板的工件信息】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                    LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                    linkedHashMap.put("ERROR",msg);
                    log.debug(logService.formatMap("向视觉子系统发送【钢板的工件信息】处理异常。", "HJFJ01", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), keyFieldsMap));

                } finally {
                    log.debug(logService.formatMap("向视觉子系统发送【钢板的工件信息】退出处理。", "HJFJ01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if (StringUtils.equals(fileName, "saveDetectionResult.json")) {
                //分拣码盘
                //获取系统代码
                String systemCode = stationService.getParam("sys_code");
                Date dealStartTime = new Date();
                StopWatch stopWatch = new StopWatch();
                stopWatch.start("saveDetectionResultTask");
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
                jsonObject.put("request_log_id",UUIDGenerator.getUUID().toUpperCase());
                try {
                    if("synx_fj".equals(systemCode)) {////宁乡分拣
//                        JSONObject jsonObject2 = visionReceiveService.synxfjProcessSaveDetectionResult(jsonObject,desFiles.get(0).getName());
                        JSONObject jsonObject2 = visionReceiveService.synxfjProcessSaveDetectionResult(jsonObject,Name);
                        if (jsonObject2 != null){
                            detectionResultService.saveSinglePart(jsonObject2, Name,2);
                        }
                    }else{
                        detectionResultService.save(jsonObject, Name,2,new AtomicReference<>(),new LinkedHashMap<>());
                    }
                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    String exceptionInfo = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
                    keyFieldsMap.put("ERROR", exceptionInfo);
                    logException("HJMP01", e, "向中控子系统发送【反馈工件码盘结果】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    log.debug(logService.formatMap("向中控子系统发送【反馈工件码盘结果】退出处理。", "HJMP01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                stopWatch.stop();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
            }else if (StringUtils.equals(fileName, "getRobotStation.json")) {

            }else if (StringUtils.equals(fileName, "getPallet.json")) {
                Date dealStartTime = new Date();
                StopWatch stopWatch = new StopWatch();
                stopWatch.start("getPalletTask");
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRMPKeyFieldsMap();
                AtomicReference<String> atomicReference = new AtomicReference<>();
                atomicReference.set("XTJK");
                String logMsg = "向视觉子系统发送【托盘区域位置信息】数据异常。";
                try {
                    jsonObject.put("request_log_id", UUIDGenerator.getUUID().toUpperCase());
                    returnPalletService.receivePartPalletLocationRequest(jsonObject, Name, atomicReference,new LinkedHashMap<>());
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    String exceptionInfo = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
                    keyFieldsMap.put("ERROR", exceptionInfo);
                    log.error(logService.formatMap("向视觉子系统发送【托盘区域位置信息】数据异常。", atomicReference.get(), e.getMessage(), null));
                    logException("XTJK", e, "向视觉子系统发送【托盘区域位置信息】数据异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    logMsg = "向视觉子系统发送【托盘区域位置信息】退出处理";
                    log.debug(logService.formatMap(logMsg, "XTJK", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                stopWatch.stop();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");

            }else if (StringUtils.equals(fileName, "saveCodeResult.json")) {
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                try {
                    codeResultService.saveCodeResult(jsonObject, Name,new AtomicReference<>(),new AtomicReference<>());
                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                    logException("DM01", e, "向视觉子系统发送【保存工件打码结果】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    log.debug(logService.formatMap("向视觉子系统发送【保存工件打码结果】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if (StringUtils.equals(fileName, "saveCornerResult.json")) {
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                try {
                    //TODO 等待加入业务逻辑
                    detectionResultService.saveCornerResult(jsonObject);
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                    logException("DM01", e, "向视觉子系统发送【接收钢板实际位置】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    log.debug(logService.formatMap("向视觉子系统发送【接收钢板实际位置】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if (StringUtils.equals(fileName, "deviceSecurity.json")) {
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                try {
                    deviceSecurityService.receiveSafetyMark(jsonObject,Name,new AtomicReference<>(),new LinkedHashMap<>());
                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                    logException("DM01", e, "向视觉子系统发送【安全信号】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    log.debug(logService.formatMap("向视觉子系统发送【安全信号】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            } else if (StringUtils.equals(fileName, "malfunction.json")) {

                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                try {
                    //TODO 待确定
                    malfunctionService.malfunction(jsonObject.getString("robot_station"),jsonObject,new AtomicReference<>(),new LinkedHashMap<>());
                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                    logException("DM01", e, "向视觉子系统发送【接收桁架或机器人故障】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    log.debug(logService.formatMap("向视觉子系统发送【接收桁架或机器人故障】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if (StringUtils.equals(fileName, "stackTransfer.json")) {
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                String logStationNo = "XTJK";
                try {
                    stackTransferService.stackTransfer(jsonObject, Name,new AtomicReference<>(),new LinkedHashMap<>());
                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                    logException(logStationNo, e, "向视觉子系统发送【接收桁架或机器人故障】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
                    log.debug(logService.formatMap("向视觉子系统发送【接收桁架或机器人故障】退出处理。", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if(StringUtils.equals(fileName, "returnIdentifyPallet.json")){
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                String logStationNo = "XTJK";
                try {
                    identifyPalletService.returnIdentifyPallet(jsonObject, Name);
//                                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException(logStationNo, e, "收到视觉子系统发送【托盘工件码放位置信息】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
//                                    log.debug(logService.formatMap("收到视觉子系统发送【托盘工件码放位置信息】退出处理。", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");

            } else if(StringUtils.equals(fileName, "saveMatchingResult.json")){
//                interfaceName = "【配盘合盘】接收工件配盘/合盘结果信息";
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                String logStationNo = "XTJK";
                try {
                    matchingResultService.saveMatchingResult(jsonObject, Name);
//                                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException(logStationNo, e, "收到视觉子系统发送【托盘工件码放位置信息】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                } finally {
//                                    log.debug(logService.formatMap("收到视觉子系统发送【托盘工件码放位置信息】退出处理。", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");

            }else if(StringUtils.equals(fileName, "sortingAbnormal.json")){
//                interfaceName = "【配盘合盘】接收异常信息";

                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                String logStationNo = "XTJK";
                try {
                    receiveAbnormalService.process(jsonObject, Name);
//                                    //TODO 等待加入业务逻辑
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    logException(logStationNo, e, "【配盘合盘】接收异常信息处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if(StringUtils.equals(fileName, "receiveSteelPosition.json")){
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                String logStationNo = "XTJK";
                try {
                    steelPositionService.steelPosition(jsonObject,new AtomicReference<>(),new HashMap<>());
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    logException(logStationNo, e, "收到视觉子系统发送【钢板位置识别信息】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else if (StringUtils.equals(fileName, "receivePartPosition.json")){
                Date dealStartTime = new Date();
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                String logStationNo = "XTJK";
                try {
                    steelPartPositionService.steelPartPosition(jsonObject);
                    if (isSimulatedException(jsonObject)) {
                        throw new Exception("模拟异常信号");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    logException(logStationNo, e, "收到视觉子系统发送【钢板工件实际位置信息】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
                }
                Date dealEndTime = new Date();
                log.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
            }else{
                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                keyFieldsMap.put("file",fileName);
                log.error(logService.formatMap("从视觉子系统接收【接收安全标志】文件名字不规范", "XTJK", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            }

        } catch (Exception e) {
            e.printStackTrace();

        }
    }

    public boolean isSimulatedException(JSONObject data) {
        int action = data.getIntValue("action");
        return action != 0;
    }


    public void logException(String log_station, Exception e, String logMsg, Map<String, Object> log_map, String requestLogString) {
        String message = e.getMessage();
        log_map.put("ERROR",message);
        if(com.tjpd.platform.util.StringUtils.isEmpty(message)){
            log_map.put("ERROR",e.toString());
        }
        log.error(logService.formatMap(logMsg, log_station, requestLogString, log_map));
    }

}
