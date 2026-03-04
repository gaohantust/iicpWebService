package com.tjpd.matching.vision.finishmatching;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.ReportSourcePalletUsageService;
import com.tjpd.matching.ccs.schedue.SourcePalletSortCompletedService;
import com.tjpd.matching.ccs.schedue.StationCompleteService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.pallet.MatchingResultService;
import com.tjpd.matching.vision.pallet.TargetPalletService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.SimpleFormatter;

/**
 * @author hanyubao
 */
@Service
public class ForceFinishMatchingService {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ForceFinishMatchingService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private MatchingResultService matchingResultService;
    @Autowired
    private StationCompleteService stationCompleteService;
    @Autowired
    private ReportSourcePalletUsageService reportSourcePalletUsageService;
    @Autowired
    private SourcePalletSortCompletedService sourcePalletSortCompletedService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private StructurePartsService structurePartsService;
    @Autowired
    private DictionaryService dictionaryService;
    /**
     * 5.8.	发送强制结束配盘合盘信号
     *
     * @param task 任务实体
     * @return
     */
    public boolean sendForceFinishMatching(Tasks task) {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String logStationNo = "XTJK";
        if (task != null){
            String stationNo3 = task.getStation_no3();
            if (!("".equals(stationNo3) && stationNo3 != null)){
                Station station = stationService.getStationByNo(stationNo3);
                if (station != null){
                    logStationNo = station.getStationNoL1();
                    Station station2 = stationService.getStationByNo(station.getParentId());
                    keyFieldsMap.put("STATION_NO2",station2.getStationNo()+","+station2.getStationShortName());
                    keyFieldsMap.put("STATION_NO3",stationNo3+","+station.getStationShortName());
                }
            }
        }
        int task_type = task.getTask_type();
        keyFieldsMap.put("TASK_TYPE", task_type==1?"配盘":"合盘");
        keyFieldsMap.put("TASK_NO", task.getTask_no());
//        keyFieldsMap.put("VIRTUAL_STEEL_NO", task.getTask_no());
        keyFieldsMap.put("STRUCTURE_MODEL", task.getStructure_model());
        int casingForm = 0;
        if (task_type==2){
            StructureParts structureParts = structurePartsService.findByField("structure_model", task.getStructure_model());
            casingForm = structureParts.getCasing_form();
        }
        Map<String, Object> matchingPartRealtimeMap = matchingPartRealtimesService.findByTimeDesc(task.getTask_no());
        if (matchingPartRealtimeMap != null){
            Object requestPalletPositionTime = matchingPartRealtimeMap.get("request_pallet_position_time");
            String layer_number = StringUtils.getStringValue(matchingPartRealtimeMap.get("layer_number"));
            if (requestPalletPositionTime == null){
                layer_number = "1";
            }
            if (StringUtils.getIntegerValue(layer_number) < 10){
                layer_number = "0" + layer_number;
            }
            String casing_model = "";
            if (casingForm == 1){
                casing_model = task.getStructure_model() + "$$"+layer_number;
            }else {
                casing_model = task.getStructure_model() + "$$00";
            }
            keyFieldsMap.put("CASING_MODEL", casing_model);
        }
        String jsonString = "";
        try {
            //（1）验证入参生产任务。如果生产任务task为空，打印日志“向视觉子系统发送【强制结束配盘合盘信号】生产任务（task）不能为空”，返回false。
            if (task == null) {
                String msg = "向视觉子系统发送【强制结束配盘合盘信号】生产任务（task）不能为空";
                log.error(logService.formatMap(msg,logStationNo,jsonString,keyFieldsMap));
                return false;
            }
            //（2）获取生产任务目标托盘实体taskTargetPallet。
            //从“生产任务目标托盘表”TASK_TARGET_PALLETS查询，
            // 查询条件：任务编号task_no等于入参生产任务实体的生产任务编号，目标托盘执行状态（target_pallet_status）等于1执行中。如果查询结果为空，
            // 打印日志“向视觉子系统发送【强制结束配盘合盘信号】未找到相应的生产任务目标托盘记录”，返回false。
            String task_no = task.getTask_no();
            TaskTargetPallets taskTargetPallet = taskTargetPalletsService.queryByTaskNo(task_no);
            if (taskTargetPallet == null) {
                String msg = "向视觉子系统发送【强制结束配盘合盘信号】未找到相应的生产任务目标托盘记录";
                log.error(logService.formatMap(msg,logStationNo,jsonString,keyFieldsMap));
                return false;
            }
            //（3）根据前面步骤获取的生产任务目标托盘实体taskTargetPallet的三级工位编号组装该接口的JSON报文。
            String station_no3 = taskTargetPallet.getStation_no3();
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("station_no3",station_no3);
            jsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
            Station station3 = stationService.getStationByNo(station_no3);
            //String visionShareFolder = station3.getVisionShareFolder();
            //String station_short_name  = station3.getStationShortName();
            //（4）调用“JSON报文写文件公共方法”。
            // 入参为前面步骤组装的JSON报文、文件名称“{yyyyMMddHHmmssSSS}_finishPallet.json”。该公共方法将JSON报文文件放置到视觉共享文件夹下的机器人或桁架目录下。
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String fileName = simpleDateFormat.format(new Date()) + "_finishPallet.json";
            //（5）如果JSON报文文件写入成功，记录日志“向视觉子系统成功【发送强制结束配盘合盘信号】”，返回true；
            try {
                if (station3.getIsDoubleTruss()){
                    String[] doubleTrussStationNos = station3.getSingleTrussStationNos().split(",");
                    for (String stationNo : doubleTrussStationNos) {
                        Station station = stationService.getStationByNo(stationNo);
                        String visionShareFolder = station.getVisionShareFolder();
                        visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station.getStationShortName());
                        String path =visionShareFolder+"\\"+fileName;
                        File file = new File(path);
                        keyFieldsMap.put("FILE", path);
                        FileUtils.writeStringToFile(file, JSONObject.toJSONString(jsonObject));
                    }
                }else {
                    String visionShareFolder = station3.getVisionShareFolder();
                    visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
                    String path =visionShareFolder+"\\"  +fileName;
                    File file = new File(path);
                    keyFieldsMap.put("FILE", path);
                    FileUtils.writeStringToFile(file, JSONObject.toJSONString(jsonObject));
                }
                String msg = "向视觉子系统成功【发送强制结束配盘合盘信号】";
                log.info(logService.formatMap(msg,logStationNo,jsonString,keyFieldsMap));
                return true;
            } catch (Exception e) {
                //（6）如果JSON报文文件写入失败，记录日志“向视觉子系统【发送强制结束配盘合盘信号】失败”，返回false。
                String msg = "向视觉子系统【发送强制结束配盘合盘信号】失败";
                log.error(logService.formatMap(msg,logStationNo,jsonString,keyFieldsMap));
                return false;
            }
        } catch (Exception e) {
            log.error(logService.formatMap("发送强制结束配盘合盘信号时出现异常",logStationNo,jsonString,keyFieldsMap));
            throw new RuntimeException(e);
        }
    }

    /**
     * @param data：视觉文件内容
     * @param fileName：文件名称
     * @return 是否处理完成boolean true/false
     * @author maohaiyang
     * @desc 接收安全标志
     * @date 2023/10/27
     */
    public void receiveDeviceSecurity(JSONObject data, String fileName) {
        Map<String,Object> returnMap = new HashMap<>();
        JSONObject object = data.getJSONObject("data");
        String station_no3 = object.getString("station_no3");
        //---------------------------------打印日志相关
        String logStationNo = "XTJK";
        //用于打印日志jsonString
        String jsonString = JSON.toJSONString(data);
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("FILE",fileName);
        //-------------------------------------------
        CommonMethod commonMethod = new CommonMethod();
        if (StringUtils.isEmpty(station_no3)) {
            // 如果为空，打印日志“从视觉子系统【接收安全标志】三级工位编号（station_no3）不能为空”，结束处理。
            String msg = "从视觉子系统【接收安全标志】三级工位编号（station_no3）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",msg);
            log.error(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
            return;
        }
        //通过“调取缓存数据通用方法”中的getStationByNo方法获取三级工位实体station3
        Station station3 = commonMethod.getStationByNo(station_no3);
        if (station3==null){
            // 如果为空，打印日志“从视觉子系统【接收安全标志】三级工位编号（station_no3）不能为空”，结束处理。
            String msg = "从视觉子系统【接收安全标志】三级工位编号（station_no3）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",msg);
            log.error(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
            return;
        }
        keyFieldsMap.put("STATION_NO3",station_no3+","+station3.getStationShortName());
        Station station2 = stationService.getStationByNo(station3.getParentId());
        keyFieldsMap.put("STATION_NO2",station2.getStationNo()+","+station2.getStationShortName());
        if (null == station3) {
            //（2）如果三级工位实体station3为空，记录日志“从视觉子系统【接收安全标志】三级工位编号（station_no3）不存在”，结束处理。
            String msg = "从视觉子系统【接收安全标志】三级工位编号（station_no3）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",msg);
            log.error(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
            return;
        }
        if (StringUtils.isNotEmpty(station3.getStationNameL1())) {
            logStationNo = station3.getStationNoL1();
        }
        //获取 生产任务目标托盘实体taskTargetPallet
        TaskTargetPallets taskTargetPallet = taskTargetPalletsService.getByStationNo3AndTarPalletStatus(station_no3, 1);
        if (taskTargetPallet==null){
            String msg = "从视觉子系统接收【接收安全标志】不存在执行中的任务";
            returnMap.put("response_result","3");
            returnMap.put("response_data",msg);
            log.error(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
            return;
        }
        String task_no = taskTargetPallet.getTask_no();
        TaskSourcePallets taskSourcePallets = taskSourcePalletsService.getBySourceStatusAndTaskNo(task_no, 1);
//        if (taskSourcePallets == null) {
//            log.error(logService.formatMap("从视觉子系统【接收安全标志】未查询到生产任务来料托盘", logStationNo, jsonString, keyFieldsMap));
//            return;
//        }
        //获取生产任务实体
        Tasks task = receiveTaskService.findByField("task_no", task_no);
        if (task==null){
            String msg = "从视觉子系统【接收安全标志】未查询到生产任务";
            returnMap.put("response_result","3");
            returnMap.put("response_data",msg);
            log.error(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
            return;
        }
        MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.queryStationNo3AndTaskNo(task_no, station_no3);
        if (matchingPartRealtimes != null){
            String structureModel = matchingPartRealtimes.getStructure_model();
            StructureParts structureParts = structurePartsService.findByField("structure_model", structureModel);
            if (structureParts != null){
                keyFieldsMap.put("STRUCTURE_MODEL",structureParts.getStructure_model());
            }
        }
        keyFieldsMap.put("TASK_NO",task.getTask_no());
        keyFieldsMap.put("TASK_TYPE",dictionaryService.replace("task_type",StringUtils.getStringValue(task.getTask_type())));
        int taskStatus = task.getTask_status();
        if(taskStatus != 99 && taskStatus != 98){
            String msg = "从视觉子系统【接收安全标志】三级工位对应的任务状态非强制结束，不可执行安全标志信号";
            returnMap.put("response_result","3");
            returnMap.put("response_data",msg);
            log.error(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
            return;
        }

        // （6）异步调用“配盘合盘工位完成后处理”接口，异步调用“来料托盘分拣完成后处理”接口。 输入参数 TaskTargetPallets taskTargetPallets
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    log.debug(logService.formatMap("接收安全标志方法中调用配盘合盘工位完成后处理方法",station3.getStationNoL1(),null,null));
                    stationCompleteService.processAfterStationComplete(taskTargetPallet);
                    // 调用“任务完成更新数据”方法。
                    matchingResultService.updateForFinishTask(task);
                }catch (Exception e){
                    log.error(logService.formatMap("从视觉子系统【接收安全标志】任务完成更新数据异常",station3.getStationNoL1(),jsonString,keyFieldsMap));
                }
            }
        }).start();
        String msg = "从视觉子系统【接收安全标志】成功";
        returnMap.put("response_result","0");
        returnMap.put("response_data",msg);
        log.info(logService.formatMap(msg,logStationNo,jsonString+JSONObject.toJSONString(returnMap),keyFieldsMap));
    }
}
