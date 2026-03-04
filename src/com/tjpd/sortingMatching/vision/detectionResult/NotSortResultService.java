package com.tjpd.sortingMatching.vision.detectionResult;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class NotSortResultService {
    protected final static Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationService.class);

    private final LogService logService = new LogService();
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private RedisService redisService;
    /**
     * 方法名称：validate(JSONObject jsonObject)
     * 入参：JSONObject
     * 返回值：true/false
     */
    public Map<String,Object> validate(JSONObject jsonObject,AtomicReference<String> logStationNo ,Map<String, Object> keyFieldsMap) {
        Map<String,Object> returnMap = new HashMap<>();
        String logMsg = "";
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        //(1)需验证“任务编号”是否为空。如果入参的“任务编号”为空，
        // 则记录错误日志“从视觉子系统【接收分拣结果或码盘结果】任务编号（steel_no）不能为空”，结束处理。
        //steel_no	String	。
        String steel_no = jsonObject.getString("steel_no");
        String station = jsonObject.getString("station");
        int sorted_status = jsonObject.getInteger("sorted_status");
        //（3）如果机器人分拣/桁架分拣/虚拟钢板分拣需验证“任务编号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】任务编号（steel_no）不能为空”。
        if (StringUtils.isEmpty(steel_no)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】任务编号（steel_no）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //(2)根据入参“钢板工位编号”和“任务编号”从“生产任务表”删除相关数据。
        Tasks tasks = receiveTaskService.getByTaskNoAndStationNo2(steel_no, station);
        if (tasks != null) {
            receiveTaskService.delete(tasks.getId());
        }else {
//            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】报文中工位"+station+"对应的任务编号（steel_no）不存在";
//            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//            return false;
        }
        //(3)如果分拣状态为“1无工件”、“2未识别”、“40无打磨轨迹”，
        // 则记录info日志“从视觉子系统【接收分拣结果或码盘结果】无工件/未识别/无打磨轨迹”，详情关键字为“不记录处理结果”，结束处理。
        if (sorted_status == 1 ) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】无工件";
            keyFieldsMap.put("detail", "不记录处理结果");
            log.info(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));

        }
        if (sorted_status == 2 ) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】未识别";
            keyFieldsMap.put("detail", "不记录处理结果");
            log.info(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));

        }
        if (sorted_status == 40 ) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】无打磨轨迹";
            Object o = redisService.get(Global.redis_polishPolisherNo + station);
            String polishPolisherNo = "";
            if (o != null) {
                polishPolisherNo = o.toString();
            }
            keyFieldsMap.put("detail", "说明该工件没有磨具编号["+polishPolisherNo+"]的打磨轨迹。请按工件型号查询图纸解析日志，获得打磨轨迹失败原因。然后调整磨具参数，在工件详情页面检查是否生成打磨轨迹。");
            log.info(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));

        }
        //(4)需验证“分拣状态”正确性。
        // 如果分拣状态不为“4打磨失败”、“5打磨成功”，则记录错误日志“从视觉子系统【接收分拣结果或码盘结果】生产状态（sorted_status）错误”，结束处理。
        if (!(sorted_status == 4 || sorted_status == 5 || sorted_status == 1 || sorted_status == 2 || sorted_status == 40)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】生产状态（sorted_status）错误";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        //(5)验证“工件型号”是否为空。如果工件型号为空，则记录错误日志“从视觉子系统【接收分拣结果或码盘结果】工件型号（part_model）不能为空”，结束处理。
        String part_model = jsonObject.getString("part_model");
        if (StringUtils.isEmpty(part_model)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件型号（part_model）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        //上表面型号固定提供“polish”（需兼容大小写），应可以保存成功
        String part_model_upper = "polish";
        if (part_model.equalsIgnoreCase(part_model_upper)) {

        }else {
            if (standardParts == null) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件型号（part_model）不存在";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }

        returnMap.put("flag",true);
        returnMap.put("response_result","0");
        returnMap.put("response_data",logMsg);
        return returnMap;
    }

    /**
     * NotSortResultService中业务处理方法名：
     * process(JSONObject jsonObject,Station station1)
     * 入参：JSONObject 主方法RequestBody转换后的对象
     * 返回值：true/false
     */
    public boolean startingGrinding(JSONObject jsonObject, Station station1, AtomicReference<String> logStationNo , Map<String, Object> keyFieldsMap) {
        //(1)给入参id赋值为UUID。
        //(2)给“钢板工位”赋值为当前工位编号。
        //②　给入参id赋值为UUID。
        //③　给“钢板工位”赋值为当前工位编号。
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        int sorted_status = jsonObject.getInteger("sorted_status");
        String id = UUIDGenerator.getUUID();
        String stationNo  = station1.getStationNo();
       if (sorted_status == 4 || sorted_status == 5){
           //(3)将工件插入到“分拣/码盘结果工件记录表”，字段描述如下：
           SortingResultParts sortingResultParts = new SortingResultParts();
           //“id”：入参id。
           sortingResultParts.setId(id);
           //“分拣结果工位记录ID”：固定值为“OTHER”
           sortingResultParts.setSorting_result_station_id("OTHER");
           //“数据类型（data_type）”：“4（其它记录）”。
           sortingResultParts.setData_type(4);
           //“分拣工位”：如果入参“钢板工位”的“工位级别”为“1”，则“分拣工位”为入参的“钢板工位”。
           int stationLevel = station1.getStationLevel();
           if (stationLevel == 1) {
               sortingResultParts.setStation_no(stationNo);
           }
           //“停靠位”：如果入参“钢板工位”的“工位级别”为“2”，则“分拣工位”为当前工位的上级工位编号，“停靠位”为入参的“钢板工位”。
           if (stationLevel == 2) {
               sortingResultParts.setStation_no2(stationNo);
           }
           if (stationLevel == 3){
               sortingResultParts.setStation_no3(stationNo);
           }
           //“工序名称”：根据当前工位的工位类型，调用“DictionaryCacheService”的“getDicName”方法，
           // 获取工序名称。例： DictionaryCacheService.getDicName("station_type","1901")。
           String dicName = DictionaryCacheService.getDicName("station_type", String.valueOf(station1.getStationType()));
           sortingResultParts.setProcess_name(dicName);
           //“开始时间”：当前系统时间。
           Date date = new Date();
           sortingResultParts.setStart_time(date);
           //“结束时间”：当前系统时间。
           sortingResultParts.setEnd_time(date);
           //“任务编号”：入参的任务编号（钢板编号）。
           sortingResultParts.setTask_no(jsonObject.getString("steel_no"));
           //“工件型号”：入参工件型号。
           sortingResultParts.setPart_model(jsonObject.getString("part_model"));
           //“分拣状态”：如果入参的“分拣状态”为“4”，则值为“82”，如果入参的“分拣状态”为“5”，则值为“81”。
           sortingResultParts.setSorted_state(jsonObject.getInteger("sorted_status") == 4 ? 82 : 81);
           //“工件尺寸类型编号”：当前工件型号对应的工件尺寸类型编号。
           String partModel = jsonObject.getString("part_model");
           String part_model_upper = "polish";
           if (partModel.equalsIgnoreCase(part_model_upper)) {

           }else {
               StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
               sortingResultParts.setSize_type_no(standardParts.getSize_type_no());
               //“工件尺寸类型id”：当前工件型号对应的工件尺寸类型id。
               sortingResultParts.setSize_type_id(standardParts.getId());
           }
           sortingResultPartsService.save(sortingResultParts);
       }
        return startingGrinding(station1, logStationNo, keyFieldsMap);
    }
    public boolean startingGrinding(Station station1, AtomicReference<String> logStationNo , Map<String, Object> keyFieldsMap) {
        //(4)启动被依赖工位的打磨处理。
        //从redis缓存中“iicpWeb:polish:polishMessage:”+“工位编号”获取Map值，如果值不为空，则获取发送内容和发送路径进行发送。
        String stationNo = station1.getStationNo();
        Map<String, Object> keyMap = new LinkedHashMap<>();
        Object o = redisService.get(Global.redis_polishPolishMessage + stationNo);
        String logMsg = "";
        if (o != null) {
            Map<String, Object> map = (Map<String, Object>) o;
            String path = StringUtils.getStringValue(map.get("path"));
            if (StringUtils.isNotEmpty(path)) {
                Object content = map.get("content");
                if (content != null) {
                    Map<String, Object> contentMap = (Map<String, Object>) content;
                    //path文件路径 向改路径写入 contentMap内容
                    File file = new File(path);
                    //一下 key 都换成全大写
                    Object data = contentMap.get("data");
                    String logStationNew = "";
                    if (data != null) {
                        Map<String, Object> dataMap = (Map<String, Object>) data;
                        Object task_no = dataMap.get("task_no");
                        keyMap.put("TASK_NO", task_no);
                        Object station_type = dataMap.get("station_type");
                        keyMap.put("STATION_TYPE", station_type);
                        Object station_no = dataMap.get("station_no");
                        String stringValue = StringUtils.getStringValue(station_no);
                        Station stationByNo = sortingResultPartsService.getStationByNo(stringValue);
                        logStationNew = stationByNo.getStationNoL1();

                        keyMap.put("STATION_NO2", station_no);
                        Object polisherNo = dataMap.get("polisher_no");
                        keyMap.put("POLISHER_NO", polisherNo);
                    }

                    FileUtil.writeFile(path, JSON.toJSONString(contentMap),logStationNo.get(),keyMap);
                    String fileName = path.substring(path.lastIndexOf("\\") + 1);
                    keyMap.put("fileName",fileName);
                    if (file.exists()) {
                        logMsg = "向视觉子系统发送等待中的【开始打磨工件】发送成功";
                        log.info(logService.formatMap(logMsg,StringUtils.isEmpty(logStationNew) ? logStationNo.get() : logStationNew , JSON.toJSONString(contentMap), keyMap));
                        redisService.del(Global.redis_polishPolishMessage + stationNo);
                        return true;
                    }else {
                        logMsg = "向视觉子系统发送等待中的【开始打磨工件】发送失败";
                        log.error(logService.formatMap(logMsg,StringUtils.isEmpty(logStationNew) ? logStationNo.get() : logStationNew , JSON.toJSONString(contentMap), keyMap));
                        return false;
                    }
                }
            }
        }else {
//            logMsg = "向视觉子系统发送等待中的【开始打磨工件数据】未获取到缓存的工件数据";
//            log.error(logService.formatMap(logMsg, logStationNo.get(), null, keyFieldsMap));
//            return false;
        }
        return true;
    }
}
