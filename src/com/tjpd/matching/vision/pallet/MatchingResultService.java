package com.tjpd.matching.vision.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.ReportSourcePalletUsageService;
import com.tjpd.matching.ccs.schedue.SourcePalletSortCompletedService;
import com.tjpd.matching.ccs.schedue.StationCompleteService;
import com.tjpd.matching.ccs.schedue.TargetPalletFulledService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartTemp;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartTempService;
import com.tjpd.matching.matchingresults.domain.MatchingResults;
import com.tjpd.matching.matchingresults.service.MatchingResultsService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.finishmatching.ForceFinishMatchingService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import lombok.val;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class MatchingResultService {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(MatchingResultService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private MatchingResultsService matchingResultsService;
    @Autowired
    private MatchingPartTempService matchingPartTempService;
    @Autowired
    private ForceFinishMatchingService forceFinishMatchingService;
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private SourcePalletSortCompletedService sourcePalletSortCompletedService;
    @Autowired
    private StationCompleteService stationCompleteService;
    @Autowired
    private TargetPalletFulledService targetPalletFulledService;
    @Autowired
    private IdentifyPalletService identifyPalletService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private StructurePartsService structurePartsService;
    @Autowired
    private ReportSourcePalletUsageService reportSourcePalletUsageService;



    /**
     * 5.6.1	保存工件配盘/合盘结果
     *
     * @param data     视觉文件内容
     * @param fileName 文件名称
     */
    public void saveMatchingResult(JSONObject data, String fileName) {
        try {
            String logStationNo;
            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            keyFieldsMap.put("MODULE","托盘记录");
            String logMsg = "从视觉子系统接收【工件配盘/合盘结果】";
            if(fileName.endsWith(".json")){
                keyFieldsMap.put("FILE", fileName);
            }else{
                logMsg = fileName;
            }
            String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
            //（1）通过入参“视觉文件内容”获取数据
            String task_no = null;//生产任务编号
            String station_no3 = data.getString("station_no3");//三级工位编号
            Station station3 = stationService.getStationByNo(station_no3);//调用“调取缓存数据通用方法”中的getStationByNo方法获取三级工位实体station3。
            if (station3 != null) {
                if (!StringUtils.isEmpty(station3.getStationNoL1())) {
                    logStationNo = station3.getStationNoL1();
                } else {
                    logStationNo = "XTJK";
                }
            } else {
                logStationNo = "XTJK";
            }
            String detection_time = data.getString("detection_time");//配盘时间
            String part_model = data.getString("part_model");//工件型号
            String sort_number = data.getString("sort_number");//工件序号
            String code_content = data.getString("code_content");//打码内容
            String pallet_position_no = data.getString("pallet_position_no");//目标托盘位置编号
            String pallet_post_stack_part_id = data.getString("pallet_post_stack_part_id");//托盘已码放工件记录
            String pallet_no = data.getString("pallet_no");//托盘编号
            String sorted_status = data.getString("sorted_status");//配盘状态
            String is_sorted_finished = data.getString("is_sorted_finished");//是否来料托盘中最后一个工件
            //--------------------------------------------------关键字补充----------------------------------------------------------------------
            Integer task_type = 9999;
            TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no", pallet_no == null ? "" : pallet_no);
            TaskTargetPallets taskTargetPallets1 = taskTargetPalletsService.findByField("target_pallet_position_no", pallet_position_no == null ? "" : pallet_position_no);

            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no == null ? "" : pallet_position_no);
            if (null != palletPosition) {
                keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no + "," + palletPosition.getPallet_short_name());
            } else {
                keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
            }
            if (station3 != null && palletPosition != null) {//如果此if没有进去，则会根据station_no3和sort_number在后面有一个if中进行查询，若还无法查到，则无法提供相关关键字。
                TaskSourcePallets taskSourcePallets = taskSourcePalletsService.queryByStationAndStatus(station_no3, 1);
                if (taskSourcePallets != null) {
                    PalletPosition position = palletPositionService.findByField("pallet_position_no", taskSourcePallets.getSource_pallet_position_no());
                    keyFieldsMap.put("SOURCE_PALLET_NO", taskSourcePallets.getSource_pallet_no());
                    keyFieldsMap.put("SOURCE_CCS_PALLET_NO", taskSourcePallets.getSource_ccs_pallet_no());
                    keyFieldsMap.put("SOURCE_PALLET_POSITION_NO", taskSourcePallets.getSource_pallet_position_no() + "," + position.getPallet_short_name());

                }
            }

            keyFieldsMap.put("PALLET_NO", pallet_no);//如果入参托盘编号错误，则给错误编号，不会进入下方if语句
            if (null != taskTargetPallets) {
                String taskNo = taskTargetPallets.getTask_no();
                String taskType = "";
                if (StringUtils.isNotEmpty(taskNo)) {
                    keyFieldsMap.put("TASK_NO", taskNo);
                    Tasks tasks = receiveTaskService.findByID(taskNo);
                    if (null != tasks) {
                        task_type = tasks.getTask_type();
                        if (null != task_type) {
                            if (task_type == 0) {
                                taskType = "分拣任务";
                            } else {
                                taskType = task_type == 1 ? "配盘任务" : "合盘任务";
                            }
                            keyFieldsMap.put("TASK_TYPE", taskType);
                        }
                    }
                }
                keyFieldsMap.put("CCS_PALLET_NO", taskTargetPallets.getTarget_ccs_pallet_no());
            }else {
                String taskType = "";
                if (StringUtils.isNotEmpty(station_no3) && StringUtils.isNotEmpty(sort_number)){
                    MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.queryMatchingPartRealTime(station3.getStationNo(), sort_number);
                    if (matchingPartRealtimes != null){
                        String taskNum = matchingPartRealtimes.getTask_no();
                        Tasks tasks = receiveTaskService.findByID(taskNum);
                        if (null != tasks) {
                            task_type = tasks.getTask_type();
                            if (null != task_type) {
                                if (task_type == 0) {
                                    taskType = "分拣任务";
                                } else {
                                    taskType = task_type == 1 ? "配盘任务" : "合盘任务";
                                }
                                keyFieldsMap.put("TASK_TYPE", taskType);
                            }
                        }
                    }
                }
            }
            if (station3 != null && StringUtils.isNotEmpty(sort_number)){
                MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.queryMatchingPartRealTime(station3.getStationNo(), sort_number);
                if (matchingPartRealtimes != null){
                    Integer layer_number = matchingPartRealtimes.getLayer_number();
                    String structure_model = matchingPartRealtimes.getStructure_model();
                    StructureParts structureParts = structurePartsService.findByField("structure_model", structure_model);
                    if (structureParts != null) {
                        int casing_form = structureParts.getCasing_form();
                        if (casing_form == 1){
                            keyFieldsMap.put("CASING_MODEL", structure_model + "$$00");
                        }
                        if (casing_form == 2){
                            keyFieldsMap.put("CASING_MODEL", structure_model + "$$" + layer_number);
                        }
                    }
                }
            }
            MatchingPartRealtimes matchingPartRealtimes = null;
            if (StringUtils.isNotEmpty(part_model)) {
                StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                if (standardParts != null) {
                    int size_type_no = standardParts.getSize_type_no();
                    PartSizeType sizeType = partSizeTypeService.findByID(StringUtils.getStringValue(size_type_no));
                    if (null != sizeType) {
                        keyFieldsMap.put("SIZE_TYPE_NO", sizeType.getSizeTypeName());
                    }
                }
            }
            if (null != station3 && StringUtils.isNotEmpty(sort_number)) {
                matchingPartRealtimes = matchingPartRealtimesService.queryMatchingPartRealTime(station3.getStationNo(), sort_number);
                if (null != matchingPartRealtimes) {
                    String source_pallet_no = matchingPartRealtimes.getSource_pallet_no();
                    String source_pallet_position_no = matchingPartRealtimes.getSource_pallet_position_no();
                    if (StringUtils.isNotEmpty(source_pallet_no)) {
                        keyFieldsMap.put("SOURCE_PALLET_NO", source_pallet_no);
                    }
                    if (StringUtils.isNotEmpty(source_pallet_position_no)) {
                        PalletPosition position = palletPositionService.findByField("pallet_position_no", source_pallet_position_no);
                        if (null != position) {
                            keyFieldsMap.put("SOURCE_PALLET_POSITION_NO", source_pallet_position_no + "," + position.getPallet_short_name());
                        }
                    }
                }
            }
            String station_no2 = null;
            if (station3 != null) {
                station_no2 = station3.getParentId();
            }
            Station stationByNo2 = receiveTaskService.getStationByNo(station_no2);
            if (null != stationByNo2) {
                keyFieldsMap.put("STATION_NO2", station_no2 + "," + stationByNo2.getStationShortName());
            }
            Station stationByNo3 = receiveTaskService.getStationByNo(station_no3);
            if (null != stationByNo3) {
                keyFieldsMap.put("STATION_NO3", station_no3 + "," + stationByNo3.getStationShortName());
            }
            keyFieldsMap.put("PART_MODEL", part_model);
            keyFieldsMap.put("SORTED_STATE", dictionaryService.replace("sorted_state", sorted_status));
            keyFieldsMap.put("SORT_NUMBER", sort_number);
            String detail = palletPositionService.getPalletDetailPre(pallet_position_no);
            String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no,keyFieldsMap,detail);
            keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
            if(matchingPartRealtimes != null){
                String palletPostStackPartId = matchingPartRealtimes.getPallet_post_stack_part_id();
                if(StringUtils.isNotEmpty(palletPostStackPartId)){
                    PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(palletPostStackPartId);
                    if(palletPostStackPart != null){
                        String palletPartStr = palletPositionService.getPalletPart(pallet_position_no,palletPostStackPart.getPart_position_no()+"","",0);
                        keyFieldsMap.put("PALLET_PART", palletPartStr);
                    }
                }
            }
            if(task_type == 1){
                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
            }
            //--------------------------------------------------关键字补充----------------------------------------------------------------------

            //（3）验证三级工位编号station_no3是否为空。
            if (StringUtils.isEmpty(station_no3)) {
                String msg = logMsg + "三级工位编号（station_no3）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }

            //（4）验证配盘时间detection_time是否为空。
            if (StringUtils.isEmpty(detection_time)) {
                String msg =  logMsg + "配盘时间（detection_time）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（5）验证目标托盘位置编号pallet_position_no是否为空。
            if (StringUtils.isEmpty(pallet_position_no)) {
                String msg = logMsg + "托盘位置编号（pallet_position_no）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（6）验证托盘编号pallet_no是否为空。
            if (StringUtils.isEmpty(pallet_no)) {
                String msg = logMsg + "托盘编号（pallet_no）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            if (taskTargetPallets==null&&taskTargetPallets1!=null){
                String msg = logMsg + "托盘编号（pallet_no）与托盘位置（pallet_position_no）不匹配";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            if (taskTargetPallets == null) {
                String msg = logMsg + "托盘编号（pallet_no）不存在正在执行的任务";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            task_no = taskTargetPallets.getTask_no();

            //（2）验证生产任务编号task_no是否为空。
            if (StringUtils.isEmpty(task_no)) {
                String msg = logMsg + "生产任务编号（task_no）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（7）验证工件型号part_model是否为空。
            if (StringUtils.isEmpty(part_model)) {
                String msg = logMsg + "工件型号（part_model）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（8）验证工件序号sort_number是否为空。
            if (StringUtils.isEmpty(sort_number)) {
                String msg = logMsg + "工件序号（sort_number）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（9）验证托盘已码放工件记录pallet_post_stack_part_id是否为空。
            if (StringUtils.isEmpty(pallet_post_stack_part_id)) {
                String msg = logMsg + "托盘已码放工件记录（pallet_post_stack_part_id）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（10）验证配盘状态sorted_status是否为空。
            if (StringUtils.isEmpty(sorted_status)) {
                String msg = logMsg + "配盘状态（sorted_status）不能为空";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（11）验证三级工位。
            if (station3 == null) {
                String msg = logMsg + "三级工位编号（station_no3）不存在";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（12）验证目标托盘位置编号pallet_position_no是否存在。
            if (palletPosition == null) {
                String msg = logMsg + "托盘位置编号（pallet_position_no）不存在";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（14）验证目标托盘编号pallet_no是否就绪。
            PalletBasic targetPalletBasic = palletBasicService.findByField("pallet_no", pallet_no == null ? "" : pallet_no);
            if (targetPalletBasic == null) {
                String msg = logMsg + "托盘编号（pallet_no）未就绪";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            } else {
                if (targetPalletBasic.getStatus() != 1) {
                    String msg = logMsg + "托盘编号（pallet_no）未就绪";
                    log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                    return;
                }
            }
            //（15）验证托盘位置编号。
            String pallet_position_id = targetPalletBasic.getPallet_position_id();
            if (!pallet_position_id.equals(pallet_position_no)) {
                String msg = logMsg + "托盘编号（pallet_no）与托盘位置（pallet_position_no）不匹配";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（16）获取配盘合盘工件实时表实体matchingPartRealTimes。
            //MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.queryMatchingPartRealTime(station3.getStationNo(), sort_number);
            if (matchingPartRealtimes == null) {
                String msg = logMsg + "不是分拣中的工件";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            } else {
                //（17）对配盘合盘工件实时表实体进行以下逻辑：
                //①　如果目标托盘位置编号不等于入参获取的托盘位置编号，打印日志“从视觉子系统接收【工件配盘/合盘结果】托盘位置编号（pallet_position_no）与工位编号不匹配”，结束处理。
                if (!matchingPartRealtimes.getTarget_pallet_position_no().equals(pallet_position_no)) {
                    String msg = logMsg + "托盘位置编号（pallet_position_no）与工位编号不匹配";
                    log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                    return;
                }
                //②　如果工件型号不等于入参获取的工件型号，打印错误日志“从视觉子系统接收【工件配盘/合盘结果】工件型号（part_model）不是分拣中的工件”，结束处理。
                if(!matchingPartRealtimes.getPart_model().startsWith(part_model+"$$") && !matchingPartRealtimes.getPart_model().equals(part_model)){
                    String msg = logMsg + "工件型号（part_model）不是分拣中的工件";
                    log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                    return;
                }
                //③　如果工件序号不等于入参获取的工件序号，打印错误日志“从视觉子系统接收【工件配盘/合盘结果】工件序号（sort_number）不是分拣中的工件”，结束处理。
                if (!matchingPartRealtimes.getSort_number().toString().equals(sort_number)) {
                    String msg = logMsg + "工件序号（sort_number）不是分拣中的工件";
                    log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                    return;
                }
                //④　如果任务编号不等于入参任务编号，打印错误日志“从视觉子系统接收【工件配盘/合盘结果】任务编号（task_no）不是当前工位的执行中任务”，结束处理。
                if (!matchingPartRealtimes.getTask_no().equals(task_no)) {
                    String msg = logMsg + "任务编号（task_no）不是当前工位的执行中任务";
                    log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                    return;
                }
            }

            //（18）获取生产任务。
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
            if (tasks == null) {
                String msg = logMsg + "任务编号（task_no）不存在";
                log.error(logService.formatMap(msg, logStationNo, requestData, keyFieldsMap));
                return;
            }
            //（19）获取目标托盘已码放工件信息palletPostStackPart和目标托盘预码放工件信息palletPreStackPart。
            PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByField("id", pallet_post_stack_part_id);
            PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByField("id", pallet_post_stack_part_id);
            //（20）保存工件配盘合盘结果信息。
            if (sorted_status.equals("5")) {
                if(fileName.endsWith(".json")){
                    logMsg += "分拣或码盘成功";
                }
                log.info(logService.formatMap(logMsg, logStationNo, requestData, keyFieldsMap));
                matchingPartRealtimes.setGraph_code_content(code_content);
                saveMatchingResult(targetPalletBasic, palletPostStackPart, matchingPartRealtimes, tasks);
            } else {
                if(fileName.endsWith(".json")){
                    logMsg += "分拣或码盘失败";
                }
                log.info(logService.formatMap(logMsg, logStationNo, requestData, keyFieldsMap));
                singlePartRollbackForMatching(targetPalletBasic, palletPreStackPart, palletPostStackPart, matchingPartRealtimes, sorted_status,tasks);
            }
            //（21）发送强制结束配盘合盘信号。
            if (tasks.getForce_finish_status() == 1) {
                //调用“发送强制结束配盘合盘信号”接口，让机器人就位，结束处理。
                finishTask(tasks);
                return;
            }
            //（22）定义变量：“需更新的任务状态”taskStatus = 1。
            int taskStatus = 1;
            //（23）定义变量：“是否需要更新来料托盘状态”isNeedUpdateSourcePalletStatus = false。
            boolean isNeedUpdateSourcePalletStatus = false;
            //（24）定义变量：“是否需要清空来料托盘对应的目标托盘”isNeedClearSourcePalletData = false。
            boolean isNeedClearSourcePalletData = false;
            //（25）定义变量：“是否配盘目标托盘已满”isMatchTargetPalletFull = false。
            boolean isMatchTargetPalletFull = false;
            //（26）定义变量：“是否需要拉走或转运目标托盘”isTakeAwayTargetPallet = false。
            boolean isTakeAwayTargetPallet = false;
            //（27）定义变量：“是否需要更新目标托盘”isNeedUpdateTargetPallet = false。
            boolean isNeedUpdateTargetPallet = false;
      /*  //（28）定义变量：“是否需要调度任务”isSchedulingTask=false。
        boolean isSchedulingTask = false;*/
            //定义变量：“是否任务在工位完成
            boolean isStationTaskCompleted = false;
            //（29）当前来料托盘没有可以向目标托盘放置的工件。  条件：实时表中状态不为-1未分拣，0分拣中
            //①　设置变量“是否需要更新来料托盘状态”isNeedUpdateSourcePalletStatus = true。
            //②　设置变量“是否需要清空来料托盘对应的目标托盘”isNeedClearSourcePalletData = true。
            //③　设置变量“是否需要调度任务”isSchedulingTask=true。
            String sourcePalletNo = matchingPartRealtimes.getSource_pallet_no();//就是获取实时表的来料托盘编号，设计当时写错了
            List<Map<String, Object>> matchingPartRealtimesList = matchingPartRealtimesService.queryPartModel(sourcePalletNo, tasks.getTask_no());
            if (matchingPartRealtimesList.isEmpty()) {
                isNeedUpdateSourcePalletStatus = true;
                isNeedClearSourcePalletData = true;
            }
            //（30）配盘任务判断目标托盘是否已满。
            //①　设置变量“是否需要更新目标托盘”isNeedUpdateTargetPallet = true。
            //②　是否配盘目标托盘已满isMatchTargetPalletFull = true。
            //③　设置变量“是否需要清空来料托盘对应的目标托盘”isNeedClearSourcePalletData = true。
            //④　设置变量“是否需要调度任务”isSchedulingTask=true。
            int is_full = targetPalletBasic.getIs_full();//0 未满  1满
            if (is_full == 1 && Integer.parseInt(sorted_status) == 5) {
                isNeedUpdateTargetPallet = true;
                isMatchTargetPalletFull = true;
                isNeedClearSourcePalletData = true;
                /* isSchedulingTask = true;*/
            }
            //（31）判断当前三级工位任务是否配盘/合盘完成。
            //①　设置变量“需更新的任务状态”taskStatus = 2已完成工位。
            //②　设置变量“是否需要更新来料托盘状态”isNeedUpdateSourcePalletStatus = true。
            //③　设置变量“是否需要清空来料托盘对应的目标托盘”isNeedClearSourcePalletData = true。
            //④　设置变量“是否需要拉走或转运目标托盘”isTakeAwayTargetPallet = true。
            //⑤　设置变量“是否需要更新目标托盘”isNeedUpdateTargetPallet = true。
            //⑥　设置变量“是否需要调度任务”isSchedulingTask=true。
            //⑦　判断生产任务是否已完成。获取当前三级工位的配盘合盘工件实时表集合。
            if (sorted_status.equals("5")) {
                List<Map<String, Object>> stationMapList = matchingPartRealtimesService.queryListByStatus(tasks.getTask_no(), station3.getStationNo());
                if (stationMapList.isEmpty()) {
                    taskStatus = 2;
                    isNeedUpdateSourcePalletStatus = true;
                    isNeedClearSourcePalletData = true;
                    isTakeAwayTargetPallet = true;
                    isNeedUpdateTargetPallet = true;
                    /*isSchedulingTask = true;*/
                    isStationTaskCompleted = true;
                    List<Map<String, Object>> taskMapList = matchingPartRealtimesService.queryListByStatus(tasks.getTask_no());
                    if (taskMapList.size() == 0) {
                        taskStatus = 3;
                    }
                }
            }
            //（32）如果“需更新的任务状态”taskStatus不等于0。更新数据：
            //①　将生产任务表的任务状态更新成taskStatus。
            if (taskStatus != 1) {
                tasks.setTask_status(taskStatus);
                //①　三级工位和二级工位更新为空。  //勇哥说不更新工位了
                taskService.save(tasks);
                //taskService.updateStatus(tasks);
//                //更新更新生产任务来料托盘表状态为0未执行
//                taskSourcePalletsService.updateStatus(sourcePalletNo, tasks.getTask_no(), station3.getStationNo());
            }
            //（33）如果“是否需要更新来料托盘状态”isNeedUpdateSourcePalletStatus = true:
            TaskSourcePallets taskSourcePallets = taskSourcePalletsService.findSourcePalletByPalletNo(pallet_no, 1);
            if (isNeedUpdateSourcePalletStatus) {
           /* //①　更新生产任务来料托盘表状态为0未执行，更新条件：来料托盘编号（source_pallet_no）等于前面步骤获取的“来料托盘基础信息实体”的托盘编号。
            taskSourcePalletsService.updByPalletNo(sourcePalletNo);
            //②　更新“配盘合盘工件实时表”中来料托盘编号、来料托盘位置编号、来料托盘中控编号都为空，码盘状态为-1未分拣，更新条件：来料托盘编号等于当前来料托盘编号，码盘状态不等于5。
            matchingPartRealtimesService.updByPalletNo(sourcePalletNo, "来料托盘");*/

                //④　如果“需更新的任务状态”taskStatus等于1， 异步调用“来料托盘分拣完成后处理”接口。
                //输入参数：已分拣完成的生产任务来料托盘实体（必须）：TaskSourcePallets completedSourcePallet
                //sourcePalletSortCompletedService.processAfterSourcePalletSortCompleted
                if (taskStatus == 1) {
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                log.debug(logService.formatMap("保存工件配盘/合盘结果方法中调用来料托盘分拣完成后处理方法", station3.getStationNoL1(), null, null));
                                Thread.sleep(1000);
                                sourcePalletSortCompletedService.processAfterSourcePalletSortCompleted(taskSourcePallets);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }).start();
                }
            }
            //（34）如果“是否需要清空来料托盘对应的目标托盘”isNeedClearSourcePalletData = true：
            //①　更新“生产任务来料托盘表”的目标托盘编号为空，更新条件：来料托盘编号（source_pallet_no）等于前面步骤获取的“来料托盘基础信息实体”的托盘编号。
            if (isNeedClearSourcePalletData && !isNeedUpdateSourcePalletStatus) {
                taskSourcePalletsService.updTargetByPalletNo(sourcePalletNo);
            }
            //（35）如果“是否需要更新目标托盘”isNeedUpdateTargetPallet = true：
            if (isNeedUpdateTargetPallet) {
                String targetPalletNo = matchingPartRealtimes.getTarget_pallet_no();
                //①　更新“生产任务目标托盘表”的状态为2已完成，更新条件：目标托盘编号（target_pallet_no）等于前面步骤获取的“目标托盘基础信息实体”的托盘编号。
                taskTargetPalletsService.updByPalletNo(targetPalletNo);
                //②　更新“配盘合盘工件实时表”的目标托盘编号、目标托盘位置编号、目标托盘中控编号都为空，码盘状态为-1未分拣，更新条件：目标托盘编号等于当前目标托盘编号，码盘状态不等于5。
                matchingPartRealtimesService.updByPalletNo(targetPalletNo, "目标托盘");
            }
            //（36）如果“是否配盘目标托盘已满”isMatchTargetPalletFull = true。
            if (isMatchTargetPalletFull && taskStatus == 1) {
                //（36） （36）异步调用“配盘合盘任务未完成目标托盘已满后处理??”接口。
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(1000);
                            targetPalletFulledService.processAfterTargetPalletFulled(taskTargetPallets);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }).start();
            }

            //（38）如果是否需要调度任务isSchedulingTask=true。调用“调度任务方法”。
            if (isStationTaskCompleted) {
                //（38）异步调用“配盘合盘工位完成后处理”，异步调用“来料托盘分拣完成后处理”接口。   生产任务目标托盘实体（必须）
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(1000);
                            log.debug(logService.formatMap("保存工件配盘/合盘结果方法中调用配盘合盘工位完成后处理方法", station3.getStationNoL1(), null, null));
                            stationCompleteService.processAfterStationComplete(taskTargetPallets);
                            //（37）调用“结束配盘合盘任务”方法。
                            finishTask(tasks);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }).start();
//                new Thread(new Runnable() {
//                    @Override
//                    public void run() {
//                        try {
//                            Thread.sleep(1000);
//                            sourcePalletSortCompletedService.processAfterSourcePalletSortCompleted(taskSourcePallets);
//                        } catch (Exception e) {
//                            e.printStackTrace();
//                        }
//                    }
//                }).start();
//                TaskTargetPallets targetPallets = taskTargetPalletsService.findByField("task_no", tasks.getTask_no());//todo 未确认
//                stationCompleteService.processAfterStationComplete(targetPallets);
            } else if (!isStationTaskCompleted && !isNeedUpdateSourcePalletStatus && !isNeedUpdateTargetPallet) {
                //（39）如果“是否任务在工位完成”isStationTaskCompleted=false并且“是否需要更新来料托盘状态”isNeedUpdateSourcePalletStatus = false
                // 并且“是否需要更新目标托盘”isNeedUpdateTargetPallet = false。调用“发送识别托盘码放位置信息”接口。
                identifyPalletService.identifyPallet(sourcePalletNo, 1, station3);
                //（37）调用“结束配盘合盘任务”方法。
                finishTask(tasks);
            }else {
                //（37）调用“结束配盘合盘任务”方法。
                finishTask(tasks);
            }

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            receiveTaskService.logException("XTJK", e, "保存工件配盘/合盘结果时出现异常", keyFieldsMap, null);
            throw new RuntimeException(e);
        }
    }

    /**
     * 5.6.1.1.	保存工件配盘/合盘结果方法
     *
     * @param targetPalletBasic     目标托盘基础信息实体
     * @param palletPostStackPart   托盘已码放工件信息实体
     * @param matchingPartRealtimes 配盘合盘工件实时表实体
     */
    public void saveMatchingResult(PalletBasic targetPalletBasic, PalletPostStackPart palletPostStackPart, MatchingPartRealtimes matchingPartRealtimes, Tasks tasks) {
        //（1）获取托盘类型实体palletType。
        PalletType palletType = palletTypeService.findByField("id", targetPalletBasic.getPallet_type_id());
        //（2）更新目标托盘基础信息实体。
        Integer taskType = tasks.getTask_type();
        //①　如果是配盘任务。
        double palletizedWeight = 0.0;
        if (taskType == 1) {
            palletizedWeight = targetPalletBasic.getPalletized_weight() + palletPostStackPart.getWeight();
            //	已码放重量=已码放重量+“托盘已码放工件信息实体”的单个工件重量；
            //	如果“已码放重量”大于等于“托盘类型实体”的“最大码放重量”或者入参“目标托盘基础信息实体”的“未占用网格占比”小于等于“托盘类型实体”的“满盘空网格最大占比”，
            if (palletizedWeight >= palletType.getMax_weight()
                    || targetPalletBasic.getEmpty_grid_rate()<= palletType.getEmpty_grid_rate()) {
                // 将入参“目标托盘基础信息实体”的“是否已满”赋值为1是。
                targetPalletBasic.setIs_full(1);
            }
        }
        //②　如果是合盘任务。
        //	获取标准工件实体，根据入参“配盘合盘工件实时表实体”的“工件型号”从“标准工件表”获取。
        //	已码放重量=已码放重量+“标准工件实体”的工件重量。
        if (taskType == 2) {
            String partModel = matchingPartRealtimes.getPart_model();
            StandardParts parts = standardPartsService.findByField("part_model", partModel);
            if (parts != null) {
                palletizedWeight = targetPalletBasic.getPalletized_weight() +parts.getPart_weight();
            }
        }
        //③　已码放工件数量=已码放工件数量+1。
        //④　码垛结束时间等于当前时间。
        //⑤　将更新后的目标托盘基础信息实体保存到数据库。
        targetPalletBasic.setPalletized_weight(palletizedWeight);
        targetPalletBasic.setPalletized_qty(targetPalletBasic.getPalletized_qty() + 1);
        if (targetPalletBasic.getStart_time() == null) {
            targetPalletBasic.setEnd_time(new Date());
            targetPalletBasic.setStart_time(new Date());
        } else {
            targetPalletBasic.setEnd_time(new Date());
        }
        targetPalletBasic.setIs_first_use(0);
        palletBasicService.save(targetPalletBasic);
        //（3）如果是配盘任务。更新托盘已码放工件信息实体字段。
        if (taskType == 1) {
            double compare1 = palletPostStackPart.getPalletized_height() + (2 * palletPostStackPart.getThickness());
            double compare2 = palletType.getMax_height();
            //如果已码放工件高度+2*单个工件厚度>“托盘类型实体”的最大码放高度，则是否已码满等于1是；
            if (compare1 > compare2) {
                palletPostStackPart.setIs_full(1);
                palletPostStackPart.setIs_pre_full(1);
            }

            //已码放工件数量=已码放工件数量+1；已码放工件高度=已码放工件高度+单个工件厚度；已码放结束时间=当前时间；码放状态=1码放成功。
            palletPostStackPart.setPalletized_qty(palletPostStackPart.getPalletized_qty() + 1);
            palletPostStackPart.setPalletized_height(palletPostStackPart.getPalletized_height() + palletPostStackPart.getThickness());
            if (palletPostStackPart.getPalletized_start_time() == null) {
                palletPostStackPart.setPalletized_start_time(new Date());
                palletPostStackPart.setPalletized_end_time(new Date());
            } else {
                palletPostStackPart.setPalletized_end_time(new Date());
            }
            palletPostStackPart.setStatus(1);
            palletPostStackPartService.save(palletPostStackPart);
        }
        //（4）更新配盘合盘工件实时表实体。
        matchingPartRealtimes.setMatching_time(new Date());
        matchingPartRealtimes.setStatus(5);
        matchingPartRealtimes.setPreplan_sortable(1);
        matchingPartRealtimesService.save(matchingPartRealtimes);
        //（5）处理“来料托盘工件型号详情表”中的图形码内容和明码内容。
        //①　通过入参“配盘合盘工件实时表实体”获取码放成功工件的托盘编号、工件型号、图形码内容和明码内容。
        String source_pallet_no = matchingPartRealtimes.getSource_pallet_no();
        String part_model = matchingPartRealtimes.getPart_model();
        String savePlainCodeContent = matchingPartRealtimes.getPlain_code_content();
        String saveGraphCodeContent = matchingPartRealtimes.getGraph_code_content();
        //②　获取来料托盘工件型号详情实体sourcePalletPartModelDetail。通过“来料托盘工件型号详情表”查询，
        // 查询条件：托盘编号为码放成功工件的托盘编号，工件型号为码放成功工件的工件型号。
        String partModel = part_model;
        if (partModel.contains("$$")){
            partModel = partModel.split("\\$\\$")[0];
        }
        SourcePalletPartModelDetail sourcePalletPartModelDetail = sourcePalletPartModelDetailService.queryByPalletNoAndPartModel(source_pallet_no, partModel);
        String plainCodeContent = sourcePalletPartModelDetail.getPlain_code_content();
        String graphCodeContent = sourcePalletPartModelDetail.getGraph_code_content();

        //清理掉与保存结果相同的一个打码内容----start
        List<String> plainCodeContentList = new ArrayList<>();
        List<String> graphCodeContentList = new ArrayList<>();
        if (StringUtils.isNotEmpty(plainCodeContent)) {
            String[] plainCodeContentArray = plainCodeContent.split(",");
            plainCodeContentList = new ArrayList<>(Arrays.asList(plainCodeContentArray));

        }
        if (StringUtils.isNotEmpty(graphCodeContent)) {
            String[] graphCodeContentArray = graphCodeContent.split(",");
            graphCodeContentList = new ArrayList<>(Arrays.asList(graphCodeContentArray));
        }

        if (plainCodeContentList != null && plainCodeContentList.size() > 0) {
            for (int i = 0; i < plainCodeContentList.size(); i++) {
                String s = plainCodeContentList.get(i);
                if (s.equals(savePlainCodeContent)) {
                    plainCodeContentList.remove(i);
                    break;
                }
            }
        }
        if (graphCodeContentList != null && graphCodeContentList.size() > 0) {
            for (int i = 0; i < graphCodeContentList.size(); i++) {
                String s = graphCodeContentList.get(i);
                if (s.equals(saveGraphCodeContent)) {
                    graphCodeContentList.remove(i);
                    break;
                }
            }
        }

        String newPlainCodeContent = "";
        for (String s : plainCodeContentList) {
            newPlainCodeContent += s + ",";
        }
        if (newPlainCodeContent.endsWith(",")) {
            newPlainCodeContent = newPlainCodeContent.substring(0, newPlainCodeContent.length() - 1);
        }
        String newGraphCodeContent = "";
        for (String s : graphCodeContentList) {
            newGraphCodeContent += s + ",";
        }
        if (newGraphCodeContent.endsWith(",")) {
            newGraphCodeContent = newGraphCodeContent.substring(0, newGraphCodeContent.length() - 1);
        }
        sourcePalletPartModelDetail.setPlain_code_content(newPlainCodeContent);
        sourcePalletPartModelDetail.setGraph_code_content(newGraphCodeContent);
        sourcePalletPartModelDetailService.save(sourcePalletPartModelDetail);
        //清理掉与保存结果相同的一个打码内容----end
    }

    /**
     * 5.6.1.2.	配盘/合盘单个工件回退方法
     *
     * @param targetPalletBasic     目标托盘基础信息实体
     * @param palletPreStackPart    托盘预码放工件信息实体
     * @param palletPostStackPart   托盘已码放工件信息实体
     * @param matchingPartRealtimes 配盘合盘工件实时表实体
     * @param status                码盘状态
     */
    public void singlePartRollbackForMatching(PalletBasic targetPalletBasic, PalletPreStackPart palletPreStackPart, PalletPostStackPart palletPostStackPart, MatchingPartRealtimes matchingPartRealtimes, String status, Tasks tasks) {
        //（1）如果托盘已码放工件信息实体的预码放工件数量等于1，
        // 删除托盘已码放工件信息实体和托盘预码放工件信息实体，调用“在托盘中取消工件占用网格”方法。
        // 否则，更新托盘已码放工件信息实体和托盘预码放工件信息实体。
        Integer taskType = tasks.getTask_type();
        if (taskType == 1) {
            JSONObject jsonObject = new JSONObject();
            Integer putPartType = targetPalletBasic.getPut_part_type();//放置工件方式
            Integer pre_palletized_qty = palletPostStackPart.getPre_palletized_qty();
            String pallet_position_id = targetPalletBasic.getPallet_position_id();
            StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_id);
            String stationId = stationPalletRelation.getStationId();//3级工位
            String stationNoL1 = stationService.getStationByNo(stationId).getStationNoL1();
            if (pre_palletized_qty == 1) {
                //JSONObject palletGridData = stationService.getPalletGridData(targetPalletBasic.getPallet_no(), stationNoL1);
                jsonObject = stationService.cancelPartGridDataInPallet(targetPalletBasic.getPallet_no(), palletPreStackPart.getPart_position_no(), stationNoL1);
                palletPreStackPartService.delete(palletPreStackPart.getId());
                palletPostStackPartService.delete(palletPostStackPart.getId());
            } else {
                //①　更新托盘已码放工件信息实体字段。预码放工件数量=预码放工件数量-1；预码放工件高度=预码放工件高度-单个工件厚度；预码放结束时间=当前时间；是否预码满=0否；
                palletPostStackPart.setPre_palletized_qty(palletPostStackPart.getPre_palletized_qty() - 1);
                palletPostStackPart.setPre_palletized_height(palletPostStackPart.getPre_palletized_height() - palletPostStackPart.getThickness());
                palletPostStackPart.setPre_end_time(new Date());
                palletPostStackPart.setIs_pre_full(0);
                //②　更新托盘预码放工件信息实体字段。从入参“目标托盘基础信息实体”（targetPalletBasic）获取放置工件方式，
                // 如果放置工件方式等于“3按当前垛高度放置工件”，工件放置高度=工件放置高度-“托盘已码放工件信息实体”的单个工件厚度。
                if (putPartType == 3) {
                    palletPreStackPart.setPut_height(palletPreStackPart.getPut_height() - palletPostStackPart.getThickness());
                }
                palletPostStackPartService.save(palletPostStackPart);
                palletPreStackPartService.save(palletPreStackPart);
            }
            // （2）更新“目标托盘基础信息表”。更新目标托盘基础信息实体：预码放重量=当前预码放重量-“托盘已码放工件信息实体”的单个工件重量，预码放数量=当前预码放数量-1，
            // 未占用网格占比为“获取未占用网格占用比”。如果预码放数量等于0，工件流向等于托盘位置配置表中的工件流向，是否已预码放为否。将更新后的目标托盘基础信息实体保存到数据库。
            targetPalletBasic.setPre_weight(targetPalletBasic.getPre_weight() - palletPostStackPart.getWeight());
            targetPalletBasic.setPre_qty(targetPalletBasic.getPre_qty() - 1);
            if (!jsonObject.isEmpty()) {
                if ("0".equals(jsonObject.getString("code"))) {
                    targetPalletBasic.setEmpty_grid_rate(jsonObject.getDouble("emptyGridRate"));
                } else {
                    targetPalletBasic.setEmpty_grid_rate(1);
                }
            }
            if (targetPalletBasic.getPre_qty() == 0) {
                PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", targetPalletBasic.getPallet_position_id());
                if (palletPosition != null) {
                    targetPalletBasic.setPart_flow(palletPosition.getPart_flow());
                }
                targetPalletBasic.setIs_pre_palletized(0);
            }
            palletBasicService.save(targetPalletBasic);
        }
        //（3）更新配盘合盘工件实时表。工件放置时间等于当前时间；码盘状态等于入参“码盘状态”（status）、预规划可分拣等于“0否”。
        matchingPartRealtimes.setMatching_time(new Date());
        matchingPartRealtimes.setStatus(Integer.parseInt(status));
        matchingPartRealtimes.setPreplan_sortable(0);
        matchingPartRealtimesService.save(matchingPartRealtimes);
    }

    /**
     * 5.5.1.3.	结束配盘合盘任务
     *
     * @param tasksParam 生产任务实体
     * @return
     */
    public boolean finishTask(Tasks tasksParam) {
        Tasks tasksDb = receiveTaskService.findByID(tasksParam.getId());
        String logStationNo = "XTJK";

        String stationNo3 = tasksParam.getStation_no3();
        Station station3 = receiveTaskService.getStationByNo(stationNo3);
        logStationNo = station3.getStationNoL1();
        int taskType = tasksParam.getTask_type();
        String taskTypeStr = taskType == 1 ? "配盘":"合盘";
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO3",station3.getStationNo() + "，" + station3.getStationShortName());
        keyFieldsMap.put("TASK_NO",tasksParam.getTask_no());
        keyFieldsMap.put("TASK_TYPE", taskTypeStr);
        String logMsg = "人工点击" + taskTypeStr + "任务的【强制结束】按钮";
        //(1)	定义变量“是否手动强制结束”isManualForceFinish = false
        boolean isManualForceFinish = false;
        int taskStatus = tasksParam.getTask_status();
        //(2)	如果“生产任务强制结束状态”（forceFinishStatus）等于2已结束。返回true。
        if (tasksParam.getForce_finish_status() == 2) {
            return true;
        }else if (tasksParam.getForce_finish_status() == 1) {
            //(3)	如果“生产任务强制结束状态”（forceFinishStatus）等于1需结束。
            //①　获取分拣中的数据
            List<Map<String, Object>> mapList1 = matchingPartRealtimesService.querySortingData(tasksParam.getTask_no(), 0);
            //②　如果任务分拣中的数据为空，
            if (mapList1.size() == 0) {
                tasksDb.setForce_finish_status(2);
                isManualForceFinish = true;
            } else {
                return false;
            }
        }else if (taskStatus == 99 || taskStatus == 98) {
            //(4)	如果入参“生产任务状态”taskStatus等于99手动强制结束。
            //①　获取分拣中的数据
            List<Map<String, Object>> mapList2 = matchingPartRealtimesService.querySortingData(tasksParam.getTask_no(), 0);
            //②　如果任务分拣中的数据为空
            if (mapList2.size() == 0) {
                tasksDb.setForce_finish_status(2);
                isManualForceFinish = true;
            } else {
                tasksDb.setForce_finish_status(1);
                keyFieldsMap.put("DETAIL","请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“主页”页面中人工确认工件码盘结果，以排除问题。");
                logMsg +="，托盘已码放数量≠预码放数量，无法强制结束任务";
                log.info(logService.formatMap(logMsg, logStationNo, null, keyFieldsMap));
            }
        } else {
            //(5)	否则，配盘合盘任务自动结束处理。
            //①　获取任务未分拣成功的数据。
            List<Map<String, Object>> mapList3 = matchingPartRealtimesService.querySortingData(tasksParam.getTask_no(), -5);
            //②　如果任务未分拣成功的数据为空
            if (mapList3.size() == 0) {
                tasksDb.setForce_finish_status(2);
                tasksDb.setTask_status(3);
            } else {
                return false;
            }
            //③　设置变量“是否手动强制结束”isManualForceFinish = false。
            isManualForceFinish = false;
        }
        if(tasksDb.getForce_finish_status() == 2 && isManualForceFinish){
            tasksDb.setTask_status(99);
        }
        //(6)	将更新后的“生产任务实体”（task）保存到数据库中。
        receiveTaskService.update(tasksDb);
        //(7)	如果“生产任务强制结束状态”（forceFinishStatus）等于2已结束。
        if (tasksDb.getForce_finish_status() == 2) {
            //①　如果变量“是否手动强制结束”isManualForceFinish等于true
            if (isManualForceFinish) {
                log.info(logService.formatMap(logMsg, logStationNo, null, keyFieldsMap));
                forceFinishMatchingService.sendForceFinishMatching(tasksDb);
            } else {
                updateForFinishTask(tasksDb);
            }
            //②　返回true。
            return true;
        } else {
            //(8)	如果“生产任务强制结束状态”（forceFinishStatus）不等于2已结束。返回false。
            return false;
        }
    }

    /**
     * 5.5.1.4.	任务完成更新数据
     *
     * @param tasks 生产任务实体
     */
    public void updateForFinishTask(Tasks tasks) {
        /**
         * 0 获取正在执行的来料托盘
         */

        /**
         * (1)更新“生产任务来料托盘表”（taskSourcePallet）状态为0未执行，目标托盘编号为空。
         * 更新条件：生产任务编号等于入参“生产任务实体”（task）的任务编号；来料托盘执行状态等于1执行中。
         */
//        taskSourcePalletsService.updSourcePallets(tasks.getTask_no(),"1");

        //(2)	更新“生产任务目标托盘表”的状态为2已完成，
        /**
         * (2)更新“生产任务目标托盘表”的状态为2已完成，
         * 更新条件：生产任务编号等于入参“生产任务实体”（task）的任务编号；目标托盘执行状态等于1执行中。
         */
        taskTargetPalletsService.updTasks(tasks.getTask_no(), "1");
        //(3)	调用“获取来料托盘工件型号剩余数量”
        TaskSourcePallets sourcePallets = null;
        List<TaskSourcePallets> taskSourcePalletsList = taskSourcePalletsService.findListByField("task_no", tasks.getTask_no());
        /**
         *
         */
        for (TaskSourcePallets taskSourcePallets : taskSourcePalletsList) {
            if (taskSourcePallets.getSource_pallet_status() == 1) {
                sourcePallets = taskSourcePallets;
            }
        }
        if (sourcePallets != null && sourcePallets.getSource_pallet_status() == 1) {
            Map<String, Integer[]> currentSourcePalletData = sourcePalletPartModelDetailService.getSourcePalletRemainingPartQty(sourcePallets.getSource_pallet_no());
            List<SourcePalletPartModelDetail> sourcePalletPartModelDetailList = sourcePalletPartModelDetailService.findListByField("pallet_no", sourcePallets.getSource_pallet_no());
            for (SourcePalletPartModelDetail sppmd : sourcePalletPartModelDetailList) {
                String partModel = sppmd.getPart_model();
                if (currentSourcePalletData.containsKey(partModel)) {
                    int hasPartModelQty = currentSourcePalletData.get(partModel)[3];
                    if (hasPartModelQty > 0) {
                        sppmd.setLast_palletized_qty(hasPartModelQty);
                        sourcePalletPartModelDetailService.save(sppmd);
                        continue;
                    }
                }
                sourcePalletPartModelDetailService.delete(sppmd.getId());
            }

        }
        //(1)	更新“生产任务来料托盘表”（taskSourcePallet）状态为0未执行
        taskSourcePalletsService.updSourcePallets(tasks.getTask_no(), "1");
        //(4)	更新配盘合盘工件实时表。
        matchingPartRealtimesService.updByTaskNoAndStatus(tasks.getTask_no(), -1);

        //（5）迁移“配盘合盘工件实时表”数据到“配盘合盘结果表”
        //(6)迁移任务的“配盘合盘工件实时表”数据到“配盘合盘工件临时表”。
        List<MatchingPartRealtimes> matchingPartRealtimesList = matchingPartRealtimesService.findListByField("task_no", tasks.getTask_no());

        for (MatchingPartRealtimes matchingPartRealtimes : matchingPartRealtimesList) {
            MatchingResults matchingResults = new MatchingResults();
            BeanUtils.copyProperties(matchingPartRealtimes, matchingResults);
            matchingResultsService.create(matchingResults);

            MatchingPartTemp matchingPartTemp = new MatchingPartTemp();
            BeanUtils.copyProperties(matchingPartRealtimes, matchingPartTemp);
            matchingPartTempService.create(matchingPartTemp);
        }
        //(7)删除任务的“配盘合盘工件实时表”数据。
        matchingPartRealtimesService.deleteByTaskNo(tasks.getTask_no());
    }
}
