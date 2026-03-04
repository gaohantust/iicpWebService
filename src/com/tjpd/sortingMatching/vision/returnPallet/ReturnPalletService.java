package com.tjpd.sortingMatching.vision.returnPallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.sun.org.apache.bcel.internal.generic.IF_ACMPEQ;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerPlan;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy4;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategySub;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnPalletVisionSenderService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ReturnPalletService {

    private final static Logger log = LoggerFactory.getLogger(ReturnPalletService.class);

    private LogService logService = new LogService();

    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private StationService stationService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private PalletizerPlan palletizerPlan;
    @Autowired
    private RedisService redisService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private CasingService casingService;

    /*
     * 发送工件托盘位置
     *
     * @param    requestId 请求id、
     *           stationNo 工位编号（二级码盘工位、三级码盘工位）、
     *           partModel 工件型号、
     *           taskNumber 请求工件唯一号
     *           part_order 工件顺序，如果不是联抓工件默认值0，如果是联抓工件第一个是1第二个是2
     * */
    public Map<String, Object> sendPartPalletLocationRequest(String requestId, String stationNo, String partModel, String taskNumber, String fileName,
                                                             String requestDataStr, AtomicReference<String> atomicReference, String graph_code_content,
                                                             String plain_code_content, Long request_file_time, String request_log_id, int part_order, LinkedHashMap<String, Object> keyFieldsMap) throws Exception {
        Map<String, Object> returnMap = new HashMap<>();
        Date date = new Date();
        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        logMap.put("请求id", requestId);
        logMap.put("工位编号（二级码盘工位、三级码盘工位）", stationNo);
        logMap.put("工件型号", partModel);
        logMap.put("请求工件唯一号", taskNumber);
        logMap.put("请求报文", requestDataStr);
        logMap.put("文件名称", fileName);

        String logMsg = "";
        //getPallet监控中心日志----start
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String logStationNo = "XTJK";


        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if (!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type", "共享文件夹");
        } else {
            keyFieldsMap.put("vision_interface_type", "HTTP");
        }

        keyFieldsMap.put("REQUEST_ID", request_log_id);
        // keyFieldsMap.put("REQUEST_LOG_ID",requestLogId);
        keyFieldsMap.put("PART_MODEL", partModel);
        keyFieldsMap.put("STATION_NO2", "");
        keyFieldsMap.put("STATION_NO3", "");
        keyFieldsMap.put("SORT_NUMBER", "");
        keyFieldsMap.put("GRAPH_CODE_CONTENT", graph_code_content);
        keyFieldsMap.put("FILE", fileName);
        SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        keyFieldsMap.put("RECEIVE_FILE_TIME", sdfTemp.format(request_file_time));


        Station paramStation = null;
        Station secondLayerStation = null;
        String stationNo3List = "";
        List<Station> thirdLayerStationList = new ArrayList<>();
        if (StringUtils.isNotEmpty(stationNo)) {
            paramStation = stationService.getStationByNo(stationNo);
            if (paramStation != null) {
                logStationNo = paramStation.getStationNoL1();

                if (2 == paramStation.getStationLevel()) {
                    secondLayerStation = paramStation;
                    String stationNo2ForKeyMap = paramStation.getStationNo() + ", " + paramStation.getStationShortName();
                    keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
                    thirdLayerStationList = stationService.getStation3sByParentId(paramStation.getStationNo());
                    String stationNo3ForKeyMap = "";
                    for (Station thirdLayerStation : thirdLayerStationList) {
                        stationNo3ForKeyMap += thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName() + " ";
                        stationNo3List += thirdLayerStation.getStationNo() + ", ";
                    }
                    if (stationNo3List.length() > 0) {
                        stationNo3List = stationNo3List.substring(0, stationNo3List.length() - 1);
                    }
                    keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                } else if (3 == paramStation.getStationLevel()) {
                    thirdLayerStationList.add(paramStation);
                    String stationNo3ForKeyMap = paramStation.getStationNo() + ", " + paramStation.getStationShortName();
                    keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                    secondLayerStation = stationService.getStationByNo(paramStation.getParentId());
                    String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
                    keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
                }
                if (paramStation.getSortingStrategy() >= 10) {
                    PalletPostStackPart palletPostStackPart = palletizerStrategySub.stackByNeeds(requestId, thirdLayerStationList, partModel, null, null);
                    if (palletPostStackPart != null) {
                        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("pallet_pre_stack_part_id", palletPostStackPart);
                        if (palletPreAllocatePartRealtimes != null) {
                            keyFieldsMap.put("SORT_NUMBER", palletPreAllocatePartRealtimes.getSort_number());
                            keyFieldsMap.put("PART_MODEL", palletPreAllocatePartRealtimes.getPart_model());
                        }
                    }
                }
            }
        }

        //getPallet监控中心日志----end
        atomicReference.set(logStationNo);
        log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】开始处理", logStationNo, null, keyFieldsMap));
        log.info(logService.formatMap("从视觉子系统接收【请求工件信息】接收成功，正在组装ReturnPallet报文返回视觉", atomicReference.get(), requestDataStr, keyFieldsMap));
        //开始数据校验
        if (StringUtils.isEmpty(stationNo)) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】机器人工位编号（station）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (StringUtils.isEmpty(partModel)) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工件型号（part_model）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        Station station = stationService.getStationByNo(stationNo);
        if (station == null) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）不存在";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (station.getStationTypeL1() != Global.stationType_1401 && station.getStationTypeL1() != Global.stationType_1502) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）不是码盘工位";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        String exceptionKey = "";
        Map<String, Object> keyFieldsMapForReturnPallet = new LinkedHashMap<String, Object>();
        try {

            int status = station.getStatus();
            if (1 != status) {
                logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）已禁用";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }

            int stationLevel = station.getStationLevel();
            if (!(2 == stationLevel || 3 == stationLevel)) {
                logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）应为二级或三级码盘工位";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //数据校验结束

            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--请求开始业务处理", atomicReference.get(), JSON.toJSONString(logMap, SerializerFeature.WriteMapNullValue), null));
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--获取当前停靠位信息", atomicReference.get(), JSON.toJSONString(station, SerializerFeature.WriteMapNullValue), null));

            //开始处理业务逻辑
            //returnPallet监控中心日志----start
            Date d = new Date();
            SimpleDateFormat sdfForFileName = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String timePrefix = sdfForFileName.format(d);
            // 信息描述文件名称 {yyyyMMddHHmmssSSS}_finishSorting.json
            String returnFileName = timePrefix + "_returnPallet.json";
            keyFieldsMapForReturnPallet.put("REQUEST_ID", request_log_id);
            keyFieldsMapForReturnPallet.put("MODULE", "");//分拣码盘记录（仅“信息”级别显示模块，始终显示）
            keyFieldsMapForReturnPallet.put("MODULE", "");//托盘记录（仅“信息”级别显示模块，有托盘信息时才需要记录）
            keyFieldsMapForReturnPallet.put("STATION_NO2", keyFieldsMap.get("STATION_NO2"));
            keyFieldsMapForReturnPallet.put("STATION_NO3", keyFieldsMap.get("STATION_NO3"));
            keyFieldsMapForReturnPallet.put("TASK_NO", "");
            keyFieldsMapForReturnPallet.put("CASING_MODEL", "");
            keyFieldsMapForReturnPallet.put("SORT_NUMBER", keyFieldsMap.get("SORT_NUMBER"));
            StandardParts standardPart = standardPartsService.findByID(partModel);
            if (standardPart == null) {
                logMsg = "从视觉子系统接收【请求工件托盘位置信息】工件型号（part_model）不存在";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //returnPallet监控中心日志----end
            keyFieldsMapForReturnPallet.put("PART_MODEL", standardPart.getPart_model());
            keyFieldsMapForReturnPallet.put("GRAPH_CODE_CONTENT", graph_code_content);
            keyFieldsMapForReturnPallet.put("SIZE_TYPE_NO", "");
//            keyFieldsMapForReturnPallet.put("PART_FLOW", standardPart.getPart_flow());
            keyFieldsMapForReturnPallet.put("PALLET_POSITION_NO", "");
            keyFieldsMapForReturnPallet.put("PALLET_NO", "");
            keyFieldsMapForReturnPallet.put("PART_POSITION_NO", "");
            keyFieldsMapForReturnPallet.put("FILE", returnFileName);
            keyFieldsMapForReturnPallet.put("DETAIL", "");
            keyFieldsMapForReturnPallet.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");
            keyFieldsMapForReturnPallet.put("PALLET_DETAIL", "");
            keyFieldsMapForReturnPallet.put("ACTION_VIEW_CASING_PART", "");
            keyFieldsMapForReturnPallet.put("ACTION_VIEW_STD_PART", standardPart.getPart_model());
            keyFieldsMapForReturnPallet.put("ACTION_VIEW_PALLET_PART", "");
            List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardPart.getSize_type_no());
            if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
                for (PartSizeType partSizeType : partSizeTypeList) {
                    if (1 == partSizeType.getStatus()) {
                        keyFieldsMapForReturnPallet.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                        break;
                    }
                }
            }
//            logMsg = "从视觉子系统接收【请求工件托盘位置信息】接收成功";
//            log.info(logService.formatMap(logMsg, logStationNo, requestDataStr, keyFieldsMap));


            //TODO：因为同时请求多个getPallet导致会查询到相同的实时表数据导致锁表，所以这里找到了工件数据先存redis中放置取到相同实时表数据
            String key = Global.redis_palletPreAllocatePartRealtimesId;
            Set<String> byPrefix = redisService.getByPrefix(key);
            StringBuilder stringBuilder = new StringBuilder();
            stringBuilder.append("(");
            if (!byPrefix.isEmpty()) {
                for (String prefix : byPrefix) {
                    String prePalletId = StringUtils.getStringValue(redisService.get(prefix));
                    stringBuilder.append("'" + prePalletId + "',");
                }
                stringBuilder = stringBuilder.deleteCharAt(stringBuilder.length() - 1).append(")");
            } else {
                stringBuilder = stringBuilder.deleteCharAt(stringBuilder.length() - 1);
            }

            /*20240218 设计调整*/
            // (1)获取“工件信息”。
            Integer sortNo = null;
            String taskNo = null;
            String casingModel = null;
            int sortingStrategy = station.getSortingStrategyOfSortingType(); //分拣策略
            String palletPreId = "";

            //①　如果入参的打码内容不为空，则按以下逻辑处理：
            //(3)获取工件型号并给入参工件型号赋值。如果入参的打码内容不为空，从上一步获取工件信息中获取工件型号赋值给入参工件型号。
            if (StringUtils.isNotEmpty(graph_code_content)) {
                int allocationStatus = 0;
                String hql = "";
                if (sortingStrategy >= 50) {
                    allocationStatus = 1;
                    //按需分拣应该只按照码盘顺序号排序，分拣也是按照这个顺序号分拣的
                    hql = "from PalletPreAllocatePartRealtimes where status =1  and stack_status = 0 and allocated = " + allocationStatus + " and graph_code_content = '" + graph_code_content + "'";
                    if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                        hql += " and id not in " + stringBuilder + "  ";
                    }
                    hql += "order by stack_status desc,stack_order_num asc";
                } else {
                    hql = "from PalletPreAllocatePartRealtimes where status =1  and stack_status in (0,2) and allocated = " + allocationStatus + " and graph_code_content = '" + graph_code_content + "' ";
                    if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                        hql += " and id not in " + stringBuilder + "  ";
                    }
                    hql += "order by stack_status desc,stack_order_num asc";
                }

                List<PalletPreAllocatePartRealtimes> all = palletPreAllocatePartRealtimesService.findAll(hql, null);

                //a.获取“工件信息”。根据打码内容，通过“图形码内容”字段从“托盘预分配工件实时表”获取工件信息。
                // PalletPreAllocatePartRealtimes graphCodeContent = palletPreAllocatePartRealtimesService.findByField("graph_code_content", graph_code_content);
                if (!all.isEmpty()) {
                    PalletPreAllocatePartRealtimes graphCodeContent = all.get(0);
                    palletPreId = graphCodeContent.getId();
                    taskNo = graphCodeContent.getTask_no();
                    partModel = graphCodeContent.getPart_model();
                    sortNo = graphCodeContent.getSort_number();
                    casingModel = graphCodeContent.getCasing_model();
                    standardPart = standardPartsService.findByField("part_model", partModel);
                } else {
                    //b.如果“工件信息”为空，则根据打码内容从“托盘预分配工件历史表”获取工件信息。
                    String hql1 = "";
                    if (sortingStrategy >= 50) {
                        //按需分拣应该只按照码盘顺序号排序，分拣也是按照这个顺序号分拣的
                        hql1 = "from PalletPreAllocatePartHistories where status =1  and stack_status = 0  and allocated = " + allocationStatus + " and graph_code_content = '" + graph_code_content + "' ";
                        if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                            hql1 += " and id not in " + stringBuilder + "  ";
                        }
                        hql1 += "order by stack_status desc,stack_order_num asc";
                    } else {
                        hql1 = "from PalletPreAllocatePartHistories where status =1  and stack_status in (0,2) and allocated = " + allocationStatus + " and graph_code_content = '" + graph_code_content + "' ";
                        if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                            hql1 += " and id not in " + stringBuilder + "  ";
                        }
                        hql1 += "order by stack_status desc,sort_order_num asc,stack_order_num asc";
                    }
                    List<PalletPreAllocatePartHistories> all1 = palletPreAllocatePartHistoriesService.findAll(hql1, null);

                    // PalletPreAllocatePartHistories graphCodeContentHistory = palletPreAllocatePartHistoriesService.findByField("graph_code_content", graph_code_content);
                    if (!all1.isEmpty()) {
                        PalletPreAllocatePartHistories graphCodeContentHistory = all1.get(0);
                        palletPreId = graphCodeContentHistory.getId();
                        taskNo = graphCodeContentHistory.getTask_no();
                        partModel = graphCodeContentHistory.getPart_model();
                        sortNo = graphCodeContentHistory.getSort_number();
                        casingModel = graphCodeContentHistory.getCasing_model();
                        standardPart = standardPartsService.findByField("part_model", partModel);
                    }
                    // else {
                    //     logMsg = "从视觉子系统接收【请求工件托盘位置信息】-发送工件托盘位置-获取托盘预分配实时数据信息-未获取到当前工件信息";
                    //     log.error(logService.formatMap(logMsg, logStationNo, requestDataStr, keyFieldsMap));
                    //     logMsg = "接收getPallet-根据打码内容从托盘预分配实时表和托盘预分配实时历史表中都查询不到工件信息";
                    //     log.debug(logService.formatMap(logMsg, logStationNo, requestDataStr, keyFieldsMap));
                    //     return false;
                    // }
                }
                keyFieldsMapForReturnPallet.put("PART_MODEL", partModel);
                keyFieldsMapForReturnPallet.put("ACTION_VIEW_STD_PART", partModel);
//                keyFieldsMapForReturnPallet.put("PART_FLOW", standardPart.getPart_flow());
                //keyFieldsMapForReturnPallet.put("GRAPH_CODE_CONTENT",graph_code_content);
            } else { //②　如果入参的打码内容为空，则按以下逻辑处理：
                //a.获取“工件信息”。根据工件型号，从“托盘预分配工件实时表”获取“分拣状态”为“1（分拣成功）”，“码盘工位码盘状态”为“0（未码盘）
                // 或者2（码盘失败）”，“分配状态”为“0（未分配）”，排序：创建时间倒序，根据分拣顺序号和码盘顺序号正序排序的第一个工件信息。
                int allocationStatus = 0;
                String hql = "";
                if (sortingStrategy >= 50) {
                    allocationStatus = 1;
                    //按需分拣应该只按照码盘顺序号排序，分拣也是按照这个顺序号分拣的
                    hql = "select a.* from PALLET_PRE_ALLOCATE_PART_REALTIMES a inner join task_parts b on a.task_no = b.task_id and a.sort_number = b.sort_number " +
                            "where a.status =1 and a.part_model = '" + partModel + "' and a.stack_status = 0 and a.allocated = " + allocationStatus + " and a.stack_station = '" + stationNo + "' ";
                    if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                        hql += " and a.id not in " + stringBuilder + "  ";
                    }
                    hql += "order by a.entity_createdate desc, a.stack_status desc,a.stack_order_num asc";
                } else {
                    hql = "select a.* from PALLET_PRE_ALLOCATE_PART_REALTIMES a inner join task_parts b on a.task_no = b.task_id and a.sort_number = b.sort_number  " +
                            "where a.status =1 and a.part_model = '" + partModel + "' and a.stack_status in (0,2) and a.allocated = " + allocationStatus + " ";
                    if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                        hql += " and a.id not in " + stringBuilder + "  ";
                    }
                    hql += "order by a.entity_createdate desc, a.stack_status desc,a.sort_order_num asc,a.stack_order_num asc";
                }

                List<PalletPreAllocatePartRealtimes> all = palletPreAllocatePartRealtimesService.findBeanListBySql(PalletPreAllocatePartRealtimes.class, hql);
                if (all != null && all.size() > 0) {
                    for (PalletPreAllocatePartRealtimes ppapr : all) {
                        String pallet_pre_allocate_part_realtimes = ppapr.getId();
                        //并发场景去重
                        if (iicpLock.tryLock(Global.pallet_pre_allocate_part_realtimes_out + pallet_pre_allocate_part_realtimes)) { //之前没有使用过
                            palletPreId = ppapr.getId();
                            taskNo = ppapr.getTask_no();
                            sortNo = ppapr.getSort_number();
                            casingModel = ppapr.getCasing_model();
                            break;
                        }
                    }

                } else {
                    //b.如果“工件信息”为空，则根据工件型号，从“托盘预分配工件历史表”获取分拣状态”为“1（分拣成功）”，“码盘工位码盘状态”为“0（未码盘）或者2（码盘失败）”，“分配状态”为“0（未分配），根据分拣顺序号和码盘顺序号正序排序的第一个工件信息。
                    String hql1 = "";
                    if (sortingStrategy >= 50) {
                        //按需分拣应该只按照码盘顺序号排序，分拣也是按照这个顺序号分拣的
                        hql1 = "select a.* from pallet_pre_allocate_part_histories a inner join task_parts b on a.task_no = b.task_id and a.sort_number = b.sort_number " +
                                "where a.status =1 and a.part_model = '" + partModel + "' and a.stack_status = 0 and a.allocated = " + allocationStatus + " and a.stack_station = '" + stationNo + "' ";
                        if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                            hql1 += " and a.id not in " + stringBuilder + "  ";
                        }
                        hql1 += "order by a.entity_createdate desc,a.stack_status desc,a.stack_order_num asc";
                    } else {
                        hql1 = "select a.* from pallet_pre_allocate_part_histories a inner join task_parts b on a.task_no = b.task_id and a.sort_number = b.sort_number  " +
                                "where a.status =1 and a.part_model = '" + partModel + "' and a.stack_status in (0,2) and a.allocated = " + allocationStatus + " ";
                        if (StringUtils.isNotEmpty(stringBuilder.toString())) {
                            hql1 += " and a.id not in " + stringBuilder + "  ";
                        }
                        hql1 += "order by a.entity_createdate desc,a.stack_status desc,a.sort_order_num asc,a.stack_order_num asc";
                    }
                    List<PalletPreAllocatePartHistories> all1 = palletPreAllocatePartHistoriesService.findBeanListBySql(PalletPreAllocatePartHistories.class, hql1);
                    if (all1 != null && all1.size() > 0) {
                        for (PalletPreAllocatePartHistories ppaph : all1) {
                            String pallet_pre_allocate_part_realtimes = ppaph.getId();
                            //并发场景去重
                            if (iicpLock.tryLock(Global.pallet_pre_allocate_part_realtimes_out + pallet_pre_allocate_part_realtimes)) { //之前没有使用过
                                palletPreId = ppaph.getId();
                                taskNo = ppaph.getTask_no();
                                sortNo = ppaph.getSort_number();
                                casingModel = ppaph.getCasing_model();
                                break;
                            }
                        }
                    }
                }
            }

            //(4)如果“工件信息”为空，说明托盘预分配工件实时表中没有可关联套料图工件，则调用“处理内部虚拟任务工件信息”方法，获取“工件信息”数据。
            if (null == sortNo && StringUtils.isEmpty(taskNo) && station.getSortingStrategyOfSortingType() < 50) {
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = processSimulationTaskPartInfo(stationNo, partModel);
                if (null != palletPreAllocatePartRealtimes) {
                    palletPreId = palletPreAllocatePartRealtimes.getId();
                    taskNo = palletPreAllocatePartRealtimes.getTask_no();
                    sortNo = palletPreAllocatePartRealtimes.getSort_number();
                    casingModel = palletPreAllocatePartRealtimes.getCasing_model();
                    graph_code_content = palletPreAllocatePartRealtimes.getGraph_code_content();
                    plain_code_content = palletPreAllocatePartRealtimes.getPlain_code_content();
                }
            } else {
                // (2)否则调用“还原工件数据到托盘预分配工件实时表公共方法”。入参为：打码内容、工件型号，分配状态为0（未分配）。
                palletPreAllocatePartRealtimesService.restorePartDataToPalletPreAllocate(secondLayerStation, taskNo, partModel, StringUtils.getStringValue(sortNo), graph_code_content, null, "0");
            }


            redisService.set(Global.redis_palletPreAllocatePartRealtimesId + palletPreId, palletPreId, 6);


            //(4)	获取“工件打码结果”。根据“工件信息”中的任务编号和工件序号从“生产任务子表”中工件打码状态。
            int codingResult = 1; // -1未打码，0打码失败，1打码成功，2异常报警、3.配置打码失败、4无需打码，98自动强制结束、99手动强制结束
            if (sortNo != null && taskNo != null) {
                TaskParts byTaskIdAndSortNum = receiveTaskPartsService.findByTaskIdAndSortNum(taskNo, sortNo);
                if (byTaskIdAndSortNum != null)
                    codingResult = byTaskIdAndSortNum.getCoding_result();
            }
            //(5)如果入参请求ID为空，将入参请求工件唯一号+“_”+UUID赋值给请求ID。
            if (StringUtils.isEmpty(requestId)) {
                if (StringUtils.isEmpty(taskNumber)) {
                    // requestId = "" + new Date().getTime();
                    requestId = UUIDGenerator.getUUID();
                } else {
                    requestId = taskNumber + "_" + new Date().getTime();

                }
            }
            // (6)获取“打码失败分拣码盘要求”。根据入参工件型号，一级工位编号从“工件尺寸类型与端拾器关系表”中获取“打码失败分拣码盘要求”。
            int size_type_no = standardPart.getSize_type_no();
            List<PartSizeSucker> partSizeSuckerList = partSizeSuckerService.findListByField("size_type_no", size_type_no);
            if (partSizeSuckerList.isEmpty()) {
                logMsg = "从视觉子系统接收【请求工件托盘位置信息】未配置工件尺寸类型（" + size_type_no + "）与端拾器的关系";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            PartSizeSucker partSizeSucker = partSizeSuckerList.get(0);
            Station station3 = stationService.getStationByNo(stationNo);
            String stationNo1 = station3.getStationNoL1();
            for (PartSizeSucker pss : partSizeSuckerList) {
                if (stationNo1.equals(pss.getStation_no())) {
                    partSizeSucker = pss;
                    break;
                }
            }
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--获取当前停靠位当前工件匹配的端拾器配置信息", atomicReference.get(), JSON.toJSONString(partSizeSucker, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            //打码失败分拣码盘要求
            Integer coding_failed_demand = partSizeSucker.getCoding_failed_demand(); //0：不分拣，1：分拣不码盘（流件盘），2：分拣码放正常盘，3：分拣码放混码盘（暂不实现）

            //(7)获取打码位置配置状态。根据入参工件型号从“标准工件表”中获取打码位置配置状态。
            int coding_status = standardPart.getCoding_status(); //-1 无需配置，0：配置中，1：配置失败，2：配置成功，3：部分配置成功

            // 如果工位级别是2，调用“调取缓存数据通用方法”中getStation3sByParentId方法获取停靠位下的所有三级码盘工位实体列表。
            // 如果工位级别是3，将工位实体放到列表中。
            List<Station> stationLevel3List = new ArrayList<>();
            if (2 == station.getStationLevel()) {
                stationLevel3List = stationService.getStation3sByParentId(stationNo);
            } else if (3 == station.getStationLevel()) {
                stationLevel3List.add(station);
            }

            Map<String, Object> returnPalletMap = new HashMap<>();
            //(8)如果“打码失败分拣码盘要求”为“1（分拣不码盘）”且（“打码位置配置状态”为“配置失败”或“工件打码结果”不为“1（打码成功）”），记录info日志“由于打码位置配置状态失败，无需码盘”，
            // 直接返回returnPallet文件，其中status（报文状态）为5，data（请求数据）中入参没有的数据都为空。
            if (1 == coding_failed_demand && (coding_status == 1 || codingResult != 1)) {
                logMsg = "由于打码位置配置状态失败，无需码盘";
                log.info(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));

                Map<String, Object> palletMap = new HashMap<>();
                palletMap.put("pallet_id", null);
                palletMap.put("is_first_used", null);
                palletMap.put("pallet", null);
                palletMap.put("pallet_sn", null);
                palletMap.put("pallet_area_no", null);
                palletMap.put("put_rotation_angle", null);
                palletMap.put("put_x_mm_old", null);
                palletMap.put("put_y_mm_old", null);
                palletMap.put("put_x_mm", null);
                palletMap.put("put_y_mm", null);
                palletMap.put("put_height_mm", null);

                Map<String, Object> dataMap = new HashMap<>();
                dataMap.put("station", stationNo);
                dataMap.put("station_sn", null);
                dataMap.put("part_model", partModel);
                dataMap.put("sucker_no", null);
                dataMap.put("slide_no", null);
                dataMap.put("pallet", palletMap);
                dataMap.put("task_number", taskNumber);

                returnPalletMap.put("id", requestId);
                returnPalletMap.put("status", 5);
                returnPalletMap.put("message", "由于打码位置配置状态失败，无需码盘");
                returnPalletMap.put("data", dataMap);
                String responseDataStr = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue);

                //从二级工位实体中获取出“视觉报文发送器bean名称”。
                // 如果“视觉报文发送器bean名称”为空，
                // 使用Bean名称为“TZRobotPalletVisionSenderService”的调用“太重机器人码盘returnPallet视觉报文发送器实现类”，
                // 否则执行一下逻辑（原先旧逻辑）：
//            String visionSenderName = secondLayerStation.getVisionSenderBeanName();
//            if(StringUtils.isNotEmpty(visionSenderName)){
//                VisionSender visionSender = BeanUtil.getBeanByName(visionSenderName);
//                visionSender.send(stationLevel3List.get(0),JSON.parseObject(responseDataStr),returnFileName,"");
//            }else{
//
//            }
//                boolean isSuccess = writeFile(returnFileName, returnPalletMap, stationLevel3List.get(0), keyFieldsMapForReturnPallet);
//                long endTime = System.currentTimeMillis();
//                long costTime = endTime - request_file_time;
//                keyFieldsMapForReturnPallet.put("SPENT", costTime + "ms");
//                if (isSuccess) {
//                    logMsg = "向视觉共享文件夹写入returnPallet文件成功";
//                    log.info(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return true;
//                } else {
//                    logMsg = "向视觉共享文件夹写入returnPallet文件失败";
//                    log.error(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return false;
//                }

                Station thirdLayerStation = stationLevel3List.get(0);
                String visionShareFolder = thirdLayerStation.getVisionShareFolder();
                String sendPath = visionShareFolder + thirdLayerStation.getStationName();
                String returnPalletMapStr = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames);
                JSONObject returnPalletJsonObject = JSON.parseObject(returnPalletMapStr);
                DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdLayerStation.getReturnPalletBeanName(), ReturnPalletVisionSenderService.class)
                        .send(thirdLayerStation, sendPath, returnFileName, returnPalletJsonObject, taskNo, keyFieldsMap);
                if (!"1".equals(visionInterfaceType)) {
                    String[] rootSplit = sendPath.split("\\\\");
                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                }
//                if(isSend.getCode()==0){
//                    logMsg = "向视觉共享文件夹写入returnPallet文件成功";
//                    log.info(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return true;
//                }else{
//                    logMsg = "向视觉共享文件夹写入returnPallet文件失败";
//                    log.error(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return false;
//                }
            }


            //(9)获取分拣策略。根据入参工位编号调用“调取缓存数据通用方法”中getStationByNo方法获取工位实体。

            PalletPostStackPart palletPostStackPart = null;

            //如果分拣策略是按需分拣。调用“按需码盘”方法。其中任务编号和工件序号为空。入参的qr_code为图形码内容。
            if (sortingStrategy >= 50) {
                LinkedHashMap<String, Object> stackByNeedsLogMap = new LinkedHashMap<>();
                stackByNeedsLogMap.put("requestId", requestId);
                stackByNeedsLogMap.put("stationLevel3List", stationLevel3List);
                stackByNeedsLogMap.put("partModel", partModel);
                stackByNeedsLogMap.put("taskNo", taskNo);
                stackByNeedsLogMap.put("sortNumber", null);
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--执行按需分拣策略-按需码盘开始", atomicReference.get(), JSON.toJSONString(stackByNeedsLogMap, SerializerFeature.WriteMapNullValue), null));
                palletPostStackPart = palletizerPlan.stackAsRequired(requestId, stationLevel3List, partModel, null, sortNo, graph_code_content, plain_code_content, taskNo);
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--执行按需分拣策略-按需码盘结束", atomicReference.get(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));

                if (palletPostStackPart != null && palletPostStackPart.getIs_disabled_pallet()) {
                    logMsg = "从视觉子系统接收【请求工件托盘位置信息】当前托盘已禁用，不能返回托盘位置";
                    returnMap.put("response_result", "3");
                    returnMap.put("response_data", logMsg);
                    log.info(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMapForReturnPallet));
                    log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】完成处理", logStationNo, null, keyFieldsMap));

                    return returnMap;
                }
                if (palletPostStackPart == null) {
                    logMsg = "从视觉子系统接收【请求工件托盘位置信息】工件型号（part_model）没有预分配记录";
                    returnMap.put("response_result", "3");
                    returnMap.put("response_data", logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMapForReturnPallet));
                    log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】完成处理", logStationNo, null, keyFieldsMap));

                    return returnMap;
                }
                //returnPallet监控中心日志----start
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("pallet_pre_stack_part_id", palletPostStackPart.getId());
                if (palletPreAllocatePartRealtimes != null) {
                    keyFieldsMapForReturnPallet.put("TASK_NO", palletPreAllocatePartRealtimes.getTask_no());
                    keyFieldsMapForReturnPallet.put("CASING_MODEL", palletPreAllocatePartRealtimes.getCasing_model());
                    //[套料图型号],[工件顺序号]
                    String actionViewCasingPart = palletPreAllocatePartRealtimes.getCasing_model() + "," + palletPreAllocatePartRealtimes.getSort_number();
                    keyFieldsMapForReturnPallet.put("ACTION_VIEW_CASING_PART", actionViewCasingPart);
                }
                //returnPallet监控中心日志----end
            } else {
                //如果分拣策略不是按需分拣。执行以下逻辑：
                //①　获取标准工件实体。根据入参工件型号从“标准工件表”中获取标准工件实体。(上边拿了)
                //②　调用“随动码盘”方法。其中钢板工件实体为空，任务编号为空，虚拟托盘编号为空。入参的qr_code为图形码内容。
                LinkedHashMap<String, Object> stackAtOnceLogMap = new LinkedHashMap<>();
                stackAtOnceLogMap.put("requestId", requestId);
                stackAtOnceLogMap.put("standardPart", standardPart);
                stackAtOnceLogMap.put("stationNo", stationNo);
                stackAtOnceLogMap.put("casingPart", null);
                stackAtOnceLogMap.put("taskNo", taskNo);
                stackAtOnceLogMap.put("virtualPalletNo", null);
                // AtomicReference<Map<String, Object>> mapAtomicReference = new AtomicReference<>();
                Map<String, Object> mapAtomicReference = new HashMap<>();
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--执行随动码盘开始", atomicReference.get(), JSON.toJSONString(stackAtOnceLogMap, SerializerFeature.WriteMapNullValue), null));
                palletPostStackPart = palletizerPlan.stackAtOnce(sortNo + "", requestId, standardPart, stationNo, null, taskNo, null, graph_code_content, plain_code_content, request_log_id, mapAtomicReference, part_order, keyFieldsMap);
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】--执行随动码盘结束", atomicReference.get(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                if (palletPostStackPart != null) {
                    //打印托盘查找工件情况，无论是否获取到托盘位置，都将查找过的托盘查找工件情况打印出来
                    Map<String, Object> keyFieldsMapForPalletDetail = new LinkedHashMap<String, Object>();
                    keyFieldsMapForPalletDetail.putAll(keyFieldsMap);
                    try {
                        String[] palletDetailStr = palletPositionService.getPalletDetail(null, stationNo, palletPostStackPart.getFindResultMap());
                        keyFieldsMapForPalletDetail.put("PALLET_DETAIL", palletDetailStr);
                        log.debug(logService.formatMap("【调试支持】ReturnPallet工件信息查找托盘信息", logStationNo,
                                JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), keyFieldsMapForPalletDetail));
                    } catch (Exception e) {
                        keyFieldsMapForPalletDetail.put("Error", StringUtils.getExceptionInfo(e));
                        log.debug(logService.formatMap("【调试支持】ReturnPallet工件信息查找托盘信息异常", logStationNo,
                                JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), keyFieldsMapForPalletDetail));
                    }
                }


                /*----------------------为了添加关键字-------------------------*/
                /*String jpql = "from PalletPreAllocatePartRealtimes where part_model=:part_model and status = 1 and allocated = 1 order by stack_order_num asc";
                Map<String, Object> param = new HashMap<String, Object>();
                param.put("part_model", partModel);
                List<PalletPreAllocatePartRealtimes> allocatePartRealtimesServiceAll = palletPreAllocatePartRealtimesService.findAll(jpql, param);
                if (allocatePartRealtimesServiceAll.size()>0){
                    int size = allocatePartRealtimesServiceAll.size();
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = allocatePartRealtimesServiceAll.get(size-1);
                    if (palletPreAllocatePartRealtimes != null) {
                        keyFieldsMapForReturnPallet.put("TASK_NO", palletPreAllocatePartRealtimes.getTask_no());
                        keyFieldsMapForReturnPallet.put("CASING_MODEL", palletPreAllocatePartRealtimes.getCasing_model());
                        keyFieldsMapForReturnPallet.put("SORT_NUMBER", palletPreAllocatePartRealtimes.getSort_number());
                    }
                }*/
                if (!mapAtomicReference.isEmpty()) {
                    keyFieldsMapForReturnPallet.put("TASK_NO", StringUtils.getStringValue(mapAtomicReference.get("task_no")));
                    keyFieldsMapForReturnPallet.put("CASING_MODEL", StringUtils.getStringValue(mapAtomicReference.get("casing_model")));
                    keyFieldsMapForReturnPallet.put("SORT_NUMBER", StringUtils.getIntegerValue(mapAtomicReference.get("sort_number")));
                }
                // Integer is_sort = palletPostStackPart == null?null:palletPostStackPart.getIs_sort();
                boolean isReplacedMixPallet = palletPostStackPart == null ? false : palletPostStackPart.getIsReplacedMixPallet();

                /*-------------------------------------------------------------------*/
                if (palletPostStackPart == null || (palletPostStackPart != null && palletPostStackPart.getId() == null)) {
//                    String[] palletDetailStr = palletPositionService.getPalletDetail(null, stationNo);
//                    keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                    List<String> palletDetailList = new ArrayList<>();
                    if (thirdLayerStationList != null && thirdLayerStationList.size() > 0) {
                        for (Station s : thirdLayerStationList) {
                            String[] palletDetailStr = palletPositionService.getPalletDetail(null, s.getStationNo(), palletPostStackPart.getFindResultMap());
                            if (palletDetailStr != null && palletDetailStr.length > 0) {
                                for (String str : palletDetailStr) {
                                    palletDetailList.add(str);
                                }
                            }
                        }
                    }
                    keyFieldsMapForReturnPallet.put("PALLET_DETAIL", palletDetailList.toArray(new String[palletDetailList.size()]));
                    Object palletDetail = keyFieldsMapForReturnPallet.get("PALLET_DETAIL");
                    keyFieldsMapForReturnPallet.put("PALLET_DETAIL", palletDetail);
                    boolean flag = palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart);
                    Integer is_sort = palletPostStackPart.getIs_sort();
                    if (is_sort == null || !flag) {
                        boolean is_pulling = palletPostStackPart == null ? false : palletPostStackPart.getIs_pulling();
                        logMsg = "向视觉子系统发送【工件托盘信息】无可用托盘。" + (is_pulling ? "等待拉走托盘" : "不拉走托盘");

                    }

//                    logMsg = "从视觉子系统接收【请求工件托盘位置信息】无可用托盘不返回returnPallet";
                    keyFieldsMapForReturnPallet.remove("MODULE");
                    keyFieldsMapForReturnPallet.remove("PALLET_NO");
                    //  keyFieldsMapForReturnPallet.remove("PALLET_DETAIL");
                    keyFieldsMapForReturnPallet.remove("ACTION_VIEW_PALLET_PART");
                    keyFieldsMapForReturnPallet.remove("PALLET_PART");
                    keyFieldsMapForReturnPallet.remove("GRAPH_CODE_CONTENT");
                    if (StringUtils.isNotEmpty(logMsg)) {
                        returnMap.put("response_result", "3");
                        returnMap.put("response_data", logMsg);
                        log.info(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMapForReturnPallet));
                    }
                    log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】完成处理", logStationNo, null, keyFieldsMap));
                    return returnMap;
                }
            }


            //(10)组装数据返回报文。
            //ID为入参请求ID。工位顺序号为上一步返回三级工位的工位简称。端拾器编号、吸盘片编号为空。
            //托盘相关数据从上面返回值中获取。
            //文件名为{yyyyMMddHHmmssSSS}_returnPallet.json
            //生成JSON报文文件并保存到视觉目录。按照报文格式组织并生成JSON报文，JSON报文的文件名与图片一致。
            // 然后保存到三级工位的视觉报文共享文件夹根目录+“/”+工位简称的目录下，并记录日志。

//        String station_sn = "";
            Station stationByNo1 = palletBasicService.getStationByNo(stationNo);

            Integer station_sn = stationByNo1.getSortNumber();
            if (palletPostStackPart != null && palletPostStackPart.getId() != null) {
                //托盘预码放信息
                PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
                // if (palletPreStackPart == null && redisService.hasKey(Global.redis_partPreStackPart + requestId)) {
                if (palletPreStackPart == null) {
                    // palletPreStackPart = JSONObject.parseObject(StringUtils.getStringValue(redisService.get(Global.redis_partPreStackPart + requestId)), PalletPreStackPart.class);
                    palletPreStackPart = redisService.getPalletPreDataFromRedis(requestId);
                }

                //托盘基础信息表信息
                String pallet_basic_id = palletPostStackPart.getPallet_basic_id();
                exceptionKey = pallet_basic_id;
                PalletBasic palletBasic = palletBasicService.findByID(pallet_basic_id);

                //托盘位置配置表
                PalletPosition palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());

                //根据托盘位置编号从 工位托盘关系表，托盘基础信息表  查询工位信息
                List<Map<String, Object>> stationInfo = palletBasicService.findStationId(palletBasic.getPallet_position_id());

                String station_id = StringUtils.getStringValue(stationInfo.get(0).get("station_id"));
                Station stationByNo = stationService.getStationByNo(station_id);
                station_sn = stationByNo.getSortNumber();

                //returnPallet监控中心日志----start
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", palletPosition.getId());
                String thirdLayerStationNo = stationPalletRelation.getStationId();
                Station thirdLayerStation = stationService.getStationByNo(thirdLayerStationNo);
                String secondLayerStationNo = thirdLayerStation.getParentId();
                Station secondLayerStation2 = stationService.getStationByNo(secondLayerStationNo);

                String palletPositionNoStr = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                //预码放高度[20]mm，预码放数量[2]个，已码放高度[10]mm，已码放数量[1]个
             /*   String detailStr = "预码放高度[" + palletPostStackPart.getPre_palletized_height() + "]mm, 预码放数量[" +
                        palletPostStackPart.getPre_palletized_qty() + "]个, 已码放高度[" + palletPostStackPart.getPalletized_height() +
                        "]mm, 已码放数量[" + palletPostStackPart.getPalletized_qty() + "]个";*/
                String palletDetailStr = palletPositionService.getPalletDetail2(palletPosition.getPallet_position_no(), keyFieldsMapForReturnPallet, "");//palletPositionService.getPalletDetail(palletPosition.getPallet_position_no(), null);
                //[托盘编号],[工件位置号],[当前时间yyyy-MM-dd HH:mm:ss]
                String nowStr = sdf.format(new Date());
                String actionViewPalletPartStr = palletBasic.getPallet_no() + "," + palletPostStackPart.getPart_position_no() +
                        "," + nowStr;
                keyFieldsMapForReturnPallet.put("PALLET_POSITION_NO", palletPositionNoStr);
                keyFieldsMapForReturnPallet.put("PALLET_NO", palletBasic.getPallet_no());
                //   keyFieldsMapForReturnPallet.put("PART_POSITION_NO", palletPostStackPart.getPart_position_no());
                keyFieldsMapForReturnPallet.put("PALLET_DETAIL", palletDetailStr);
                String palletPart = palletPositionService.getPalletPart(palletPosition.getPallet_position_no(), palletPostStackPart.getPart_position_no() + "", StringUtils.isEmpty(taskNumber) ? request_log_id : taskNumber, 0);
                keyFieldsMapForReturnPallet.put("PALLET_PART", palletPart);
                keyFieldsMapForReturnPallet.put("ACTION_VIEW_PALLET_PART", actionViewPalletPartStr);
                //returnPallet监控中心日志----end


                /*(5)向“已请求托盘位置未返回码盘结果表”插入数据。*/
                //判断当前工位等级。从上面获取的工位实体中获取工位等级。

                //判断“已请求托盘位置未返回码盘结果表”中是否已存在当前工件数据。
                // 根据入参请求工件唯一号和工位编号（如果当前工位是二级工位，表中“二级工位编号”为当前工位编号，
                // 如果当前工位是三级工位，表中“三级工位编号”为当前工位编号）查询“已请求托盘位置未返回码盘结果表”数据，
                // GotPositionNotReturnResult gotPositionNotReturnResult = null;
                // if (stationLevel == 2) {
                //     gotPositionNotReturnResult = gotPositionNotReturnResultService.findByTaskNumberAndStation2Or3(taskNumber, stationNo, null);
                // } else if (stationLevel == 3) {
                //     gotPositionNotReturnResult = gotPositionNotReturnResultService.findByTaskNumberAndStation2Or3(taskNumber, stationNo, null);
                // }

                GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByField("id", requestId);
                HashMap<String, Object> map = new HashMap<>();
                map.put("requestId", requestId);
                log.debug(logService.formatMap("getPallet保存新表ID", logStationNo, map));
                // 如果存在数据直接执行第6步，如果不存在执行以下逻辑：
                if (gotPositionNotReturnResult == null) {
            /*如果上一步返回值不是空，或者返回值的ID不是空，那么向“已请求托盘位置未返回码盘结果表”插入数据。(该条件判断在上面)
            。*/
                    // HashMap<String, Object> map = new HashMap<>();
                    map.put("requestId", requestId);
                    log.debug(logService.formatMap("getPallet保存新表ID", logStationNo, map));
                    gotPositionNotReturnResult = new GotPositionNotReturnResult();
                    gotPositionNotReturnResult.setId(requestId);
                    gotPositionNotReturnResult.setPart_model(partModel);
                    gotPositionNotReturnResult.setStation_no1(logStationNo);
                    gotPositionNotReturnResult.setStation_no2(secondLayerStation2.getStationNo());
                    gotPositionNotReturnResult.setStation_no3(stationByNo.getStationNo());
                    gotPositionNotReturnResult.setPallet_position_no(palletPosition.getPallet_position_no());
                    gotPositionNotReturnResult.setPallet_no(palletBasic.getId());
                    gotPositionNotReturnResult.setPart_position_no(palletPostStackPart.getPart_position_no());
                    gotPositionNotReturnResult.setRequest_time(new Date());
                    gotPositionNotReturnResult.setPallet_pre_stack_part_id(palletPostStackPart.getId());
                    gotPositionNotReturnResult.setSort_number(sortNo);
                    gotPositionNotReturnResult.setTask_no(taskNo);
                    gotPositionNotReturnResult.setCasing_model(casingModel);
                    keyFieldsMapForReturnPallet.put("TASK_NO", taskNo);
                    keyFieldsMapForReturnPallet.put("CASING_MODEL", casingModel);
                    keyFieldsMapForReturnPallet.put("SORT_NUMBER", sortNo);
                    //如果入参三级工位实体中“是否（自动）分拣工位”为true
                    //且工位类型为1201（桁架分拣到静止链板线），其中分配托盘编号传入任务编号（虚拟托盘编号）
                    if (stationByNo.getIsSortingType() && secondLayerStation2.getStationType() == 1201) {
                        gotPositionNotReturnResult.setPallet_position_no(taskNumber);
                    }
                    gotPositionNotReturnResultService.save(gotPositionNotReturnResult);
                }

                //(11)组装数据返回报文。
                Map<String, Object> palletMap = new HashMap<>();
                palletMap.put("pallet_id", palletBasic.getId());
                palletMap.put("is_first_used", palletPostStackPart.getIs_first_use());
                palletMap.put("pallet", palletBasic.getPallet_position_id());
                palletMap.put("pallet_sn", StringUtils.getIntegerValue(palletPosition.getPallet_short_name()));
                palletMap.put("pallet_area_no", palletPostStackPart.getId());
                palletMap.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle());
                palletMap.put("put_x_mm_old", null);
                palletMap.put("put_y_mm_old", null);
                palletMap.put("put_x_mm", palletPreStackPart.getPut_x());
                palletMap.put("put_y_mm", palletPreStackPart.getPut_y());
                palletMap.put("put_height_mm", palletPreStackPart.getPut_height());//这个地方就是 预码放标的放置高度 不要修改，如果错了请在其他地方判断是不是这个值不对

                Map<String, Object> dataMap = new HashMap<>();
                dataMap.put("station", stationByNo.getStationNo());
                dataMap.put("station_sn", station_sn);
                dataMap.put("part_model", partModel);
                dataMap.put("sucker_no", null);
                dataMap.put("slide_no", null);
                dataMap.put("pallet", palletMap);
                dataMap.put("task_number", taskNumber);

                returnPalletMap.put("id", requestId);
                returnPalletMap.put("status", 0);
                returnPalletMap.put("message", "请求成功");
                returnPalletMap.put("data", dataMap);

                String responseDataStr = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue);

                //从二级工位实体中获取出“视觉报文发送器bean名称”。
                // 如果“视觉报文发送器bean名称”为空，
                // 使用Bean名称为“TZRobotPalletVisionSenderService”的调用“太重机器人码盘returnPallet视觉报文发送器实现类”，
                // 否则执行一下逻辑（原先旧逻辑）：
//            String visionSenderName = secondLayerStation.getVisionSenderBeanName();
//            if(StringUtils.isNotEmpty(visionSenderName)){
////                VisionSender visionSender = BeanUtil.getBeanByName(visionSenderName);
////                visionSender.send(stationByNo,JSON.parseObject(responseDataStr),returnFileName,"");
////                return true;
//            }else{
//
//            }
//                boolean isSuccess = writeFile(returnFileName, returnPalletMap, stationByNo, keyFieldsMapForReturnPallet);
//
//                long endTime = System.currentTimeMillis();
//                long costTime = (endTime - (request_file_time == null ? date.getTime() : request_file_time));
//                keyFieldsMapForReturnPallet.put("SPENT", costTime + "ms");
//                if (isSuccess) {
//                    String[] strings = new String[2];
//                    strings[0] = "分拣码盘记录";
//                    strings[1] = "托盘记录";
//                    keyFieldsMapForReturnPallet.put("MODULE", strings);
//                    logMsg = "向视觉子系统发送【工件托盘信息】发送成功，等待视觉返回结果（saveDetectionResult）";
//                    log.info(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return true;
//                } else {
//                    logMsg = "向视觉共享文件夹写入returnPallet文件失败";
//                    log.error(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return false;
//                }
                long endTime = System.currentTimeMillis();
                long costTime = (endTime - (request_file_time == null ? date.getTime() : request_file_time));
                keyFieldsMapForReturnPallet.put("SPENT", costTime + "ms");
                String[] strings = new String[2];
                strings[0] = "分拣码盘记录";
                strings[1] = "托盘记录";
                keyFieldsMapForReturnPallet.put("MODULE", strings);

                String returnPalletMapStr = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames);
                JSONObject returnPalletJsonObject = JSON.parseObject(returnPalletMapStr);
                String visionShareFolder = stationByNo.getVisionShareFolder();
                DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(stationByNo.getReturnPalletBeanName(), ReturnPalletVisionSenderService.class)
                        .send(stationByNo, visionShareFolder, returnFileName, returnPalletJsonObject, taskNo, keyFieldsMapForReturnPallet);

                if (!"1".equals(visionInterfaceType)) {
                    String[] rootSplit = visionShareFolder.split("\\\\");
                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                }

                //                long endTime = System.currentTimeMillis();
//                long costTime = (endTime - (request_file_time == null ? date.getTime() : request_file_time));
//                keyFieldsMapForReturnPallet.put("SPENT", costTime + "ms");
//                if(isSend.getCode()==0){
//                    String[] strings = new String[2];
//                    strings[0] = "分拣码盘记录";
//                    strings[1] = "托盘记录";
//                    keyFieldsMapForReturnPallet.put("MODULE", strings);
//                    logMsg = "向视觉子系统发送【工件托盘信息】发送成功，等待视觉返回结果（saveDetectionResult）";
//                    log.info(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return true;
//                }else{
//                    logMsg = "向视觉共享文件夹写入returnPallet文件失败";
//                    log.error(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return false;
//                }
                log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】完成处理", logStationNo, null, keyFieldsMap));
                if (isSend.getCode() == 0) {
                    returnMap.put("response_result", "0");
                    returnMap.put("response_data", "向视觉子系统发送【发送工件托盘位置】完成处理");
                } else {
                    returnMap.put("response_result", "3");
                    returnMap.put("response_data", "向视觉子系统发送【发送工件托盘位置】处理失败");
                }
                return returnMap;

            } else {
                List<String> palletDetailList = new ArrayList<>();
                if (thirdLayerStationList != null && thirdLayerStationList.size() > 0) {
                    for (Station s : thirdLayerStationList) {
                        String[] palletDetailStr = palletPositionService.getPalletDetail(null, s.getStationNo(), palletPostStackPart.getFindResultMap());
                        if (palletDetailStr != null && palletDetailStr.length > 0) {
                            for (String str : palletDetailStr) {
                                palletDetailList.add(str);
                            }
                        }
                    }
                }
                keyFieldsMapForReturnPallet.put("PALLET_DETAIL", palletDetailList.toArray(new String[palletDetailList.size()]));
                LinkedHashMap<String, Object> map = new LinkedHashMap<>(keyFieldsMapForReturnPallet);
                map.remove("MODULE");
                map.remove("PALLET_NO");
                map.remove("PALLET_DETAIL");
                map.remove("ACTION_VIEW_PALLET_PART");
                map.remove("PALLET_PART");
                Object palletDetail = keyFieldsMapForReturnPallet.get("PALLET_DETAIL");
                map.put("PALLET_DETAIL", palletDetail);
                Integer is_sort = palletPostStackPart == null ? null : palletPostStackPart.getIs_sort();
                if (is_sort == null) {
                    boolean is_pulling = palletPostStackPart == null ? false : palletPostStackPart.getIs_pulling();
                    logMsg = "向视觉子系统发送【工件托盘信息】无可用托盘。" + (is_pulling ? "等待拉走托盘" : "不拉走托盘");
                } else {
                    String detail = "";
                    logMsg = "向视觉子系统发送【工件托盘信息】无法码放工件";
                    if (is_sort == 0) {
                        detail = "通知视觉不码放该工件，返回报文";
                    } else if (is_sort == 2) {
                        detail = "工件尺寸超过托盘，不返回报文";
                    } else if (is_sort == 3) {
                        detail = "无此工件流向的混码托盘，不返回报文";
                    } else if (is_sort == 4) {
                        detail = "请求工件非已分拣工件，不返回报文";
                    }
                    map.put("DETAIL", detail);
                }

                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), map));
                //(6)组装数据返回报文。
                Map<String, Object> dataMap = new HashMap<>();


                dataMap.put("station", stationNo);
                dataMap.put("station_sn", station_sn);
                dataMap.put("part_model", partModel);
                dataMap.put("sucker_no", null);
                dataMap.put("slide_no", null);
                dataMap.put("pallet", "无可用托盘");
                dataMap.put("task_number", taskNumber);

                returnPalletMap.put("id", requestId);
                returnPalletMap.put("status", 2);
                returnPalletMap.put("message", "请求成功");
                returnPalletMap.put("data", dataMap);

                String responseDataStr = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue);
//                boolean isSuccess = writeFile(returnFileName, returnPalletMap, paramStation, keyFieldsMapForReturnPallet);
//
//                long endTime = System.currentTimeMillis();
//                long costTime = (endTime - (request_file_time == null ? date.getTime() : request_file_time));
//
//                keyFieldsMapForReturnPallet.put("SPENT", costTime + "ms");
//                if (isSuccess) {
//                    String[] strings = new String[2];
//                    strings[0] = "分拣码盘记录";
//                    strings[1] = "托盘记录";
//                    keyFieldsMapForReturnPallet.put("MODULE", strings);
//                    logMsg = "向视觉子系统发送【工件托盘信息】发送成功，等待视觉返回结果（saveDetectionResult）";
//                    log.info(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return true;
//                } else {
//                    logMsg = "向视觉共享文件夹写入returnPallet文件失败";
//                    log.error(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return false;
//                }
                long endTime = System.currentTimeMillis();
                long costTime = (endTime - (request_file_time == null ? date.getTime() : request_file_time));
                keyFieldsMapForReturnPallet.put("SPENT", costTime + "ms");
                String[] strings = new String[2];
                strings[0] = "分拣码盘记录";
                strings[1] = "托盘记录";
                keyFieldsMapForReturnPallet.put("MODULE", strings);
//                if(isSend.getCode()==0){
//                    String[] strings = new String[2];
//                    strings[0] = "分拣码盘记录";
//                    strings[1] = "托盘记录";
//                    keyFieldsMapForReturnPallet.put("MODULE", strings);
//                    logMsg = "向视觉子系统发送【工件托盘信息】发送成功，等待视觉返回结果（saveDetectionResult）";
//                    log.info(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return true;
//                }else{
//                    logMsg = "向视觉共享文件夹写入returnPallet文件失败";
//                    log.error(logService.formatMap(logMsg, logStationNo, responseDataStr, keyFieldsMapForReturnPallet));
//                    return false;
//                }

                String returnPalletMapStr = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames);
                JSONObject returnPalletJsonObject = JSON.parseObject(returnPalletMapStr);
                String visionShareFolder = paramStation.getVisionShareFolder();
                DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(paramStation.getReturnPalletBeanName(), ReturnPalletVisionSenderService.class)
                        .send(paramStation, visionShareFolder, returnFileName, returnPalletJsonObject, taskNo, keyFieldsMap);
                if (!"1".equals(visionInterfaceType)) {
                    String[] rootSplit = visionShareFolder.split("\\\\");
                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                }
                log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】完成处理", logStationNo, null, keyFieldsMap));
                if (isSend.getCode() == 0) {
                    returnMap.put("response_result", "0");
                    returnMap.put("response_data", "向视觉子系统发送【发送工件托盘位置】完成处理");
                } else {
                    returnMap.put("response_result", "3");
                    returnMap.put("response_data", "向视觉子系统发送【发送工件托盘位置】处理失败");
                }

                return returnMap;
            }
        } catch (Exception e) {
            keyFieldsMapForReturnPallet.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】 异常信息", logStationNo, "", keyFieldsMapForReturnPallet));
            keyFieldsMapForReturnPallet.put("ERROR", StringUtils.getExceptionInfo(e));
            Map<String, Object> map = new HashMap<>();
            map.put("error", e.getStackTrace());
            log.debug(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】 异常信息", logStationNo, JSON.toJSONString(map), keyFieldsMapForReturnPallet));
            log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】完成处理", logStationNo, null, keyFieldsMap));
            returnMap.put("response_result", "3");
            returnMap.put("response_data", "从视觉子系统接收【请求工件托盘位置信息】 异常信息");
            return returnMap;
        } finally {
            if (!StringUtils.isEmpty(exceptionKey)) {
                String redisLocksPalletGetSingleDataPre = Global.redis_locks_palletGetSingleData_pre + exceptionKey;
                iicpLock.unPalletLock(redisLocksPalletGetSingleDataPre);
            }
        }
    }

    /*
     * 给共享位置写入returnPallet文件
     *
     * @param returnPalletMap  json报文内容
     *        stationByNo      三级码盘工位
     *
     * */
    private boolean writeFile(String fileName, Map<String, Object> returnPalletMap, Station station, Map<String, Object> keyFieldsMapForReturnPallet) {
        Date d = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String timePrefix = sdf.format(d);
        // 信息描述文件名称 {yyyyMMddHHmmssSSS}_finishSorting.json
        String infoDescribe = timePrefix + "_returnPallet";

        //视觉报文共享文件夹根目录
        String visionShareFolder = station.getVisionShareFolder();
        //替换{STATION_SHORT_NAME3}
        visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station.getStationShortName());

        try {
            File filePath = new File(visionShareFolder);
            if (!filePath.exists()) {// 判断共享路径是否存在，如果不存在创建文件路径
                filePath.mkdirs();
            }
            if (!visionShareFolder.endsWith(File.separator)) {
                visionShareFolder = visionShareFolder + File.separator;
            }
            File file = new File(visionShareFolder + fileName);
            String str = JSON.toJSONString(returnPalletMap, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames);
            FileUtils.writeStringToFile(file, str, "UTF-8");
            String logMsg = "向视觉共享文件夹写入returnPallet文件";
            keyFieldsMapForReturnPallet.remove("FILE");
            keyFieldsMapForReturnPallet.put("FILE", visionShareFolder + fileName);
            SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
            log.debug(logService.formatMap(logMsg, station.getStationNoL1(), str, keyFieldsMapForReturnPallet));
            return file.exists();
        } catch (IOException e) {
            String logMsg = "向视觉共享文件夹写入returnPallet文件异常";
            keyFieldsMapForReturnPallet.put("error", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(logMsg, station.getStationNoL1(), "", keyFieldsMapForReturnPallet));
            return false;
        }
    }

    /**
     * 接收工件托盘位置请求
     *
     * @param jsonObject
     * @param atomicReference
     */
    public Map<String, Object> receivePartPalletLocationRequest(JSONObject jsonObject, String fileName, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap) throws Exception {
        Map<String, Object> returnMap = new HashMap<>();
        String id = jsonObject.getString("id");//UUID,每个请求唯一。
        String request_log_id = jsonObject.getString("request_log_id");//UUID,每个请求唯一。
        String station = jsonObject.getString("station");//机器人（或桁架）工位号。
        String part_model = jsonObject.getString("part_model");//工件型号。
        String task_number = jsonObject.getString("task_number");//请求工件唯一号。
        String graph_code_content = jsonObject.getString("graph_code_content");//图形码内容
        String plain_code_content = jsonObject.getString("plain_code_content");//明码内容
        long request_file_time = jsonObject.getLong("request_file_time");//接收到视觉文件的时间
        if (StringUtils.isEmpty(graph_code_content) && StringUtils.isEmpty(plain_code_content)) {
            graph_code_content = jsonObject.getString("qr_code");//明码内容
        }
        String requestDataStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        //(1)对请求一个工件型号托盘位置的处理。判断入参工件型号为一个还是多个工件型号，如果工件型号中不包含“,”，则调用“发送工件托盘位置”接口，结束处理。
        if (!part_model.contains(",")) {

            returnMap = verification(id, station, part_model, task_number, fileName, requestDataStr, atomicReference, graph_code_content,
                    plain_code_content, request_file_time, request_log_id, 0, keyFieldsMap);

            if (StringUtils.getStringValue(returnMap.get("response_result")).equals("0")) {
                String newGraphCodeContent = graph_code_content;
                String newFileName = fileName;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            sendPartPalletLocationRequest(id, station, part_model, task_number, fileName, requestDataStr, atomicReference, newGraphCodeContent,
                                    plain_code_content, request_file_time, request_log_id, 0, keyFieldsMap);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }).start();
            }
            return returnMap;
        }

        //(2)对请求多个工件型号托盘位置的处理：
        //①　获取“二级或三级工位实体”。根据入参的“机器人（或桁架）工位编号”调用“调取缓存数据通用方法”的“获取工位数据”。
        Station stationPallet = stationService.getStationByNo(station);
        String[] partModelArray = part_model.split(",");
        String sizeTypeNo = "";
        if (partModelArray != null && partModelArray.length > 0) {
            StandardParts standardParts = standardPartsService.findByID(partModelArray[0]);
            if (standardParts != null) {
                sizeTypeNo = "," + standardParts.getSize_type_no() + ",";
            }
        }

        //②　获取“码盘工位对应二级分拣工位实体”。
        //获取“码盘工位对应二级分拣工位实体”。根据“二级或三级工位实体”的“分拣工位停靠位编号 sortingStationNoL2s”，“调取缓存数据通用方法”的“获取工位数据”
        String[] sortingStationNoL2s = stationPallet.getSortingStationNoL2s().split(",");
        for (String sortingStationNoL2 : sortingStationNoL2s) {
            if (StringUtils.isNotEmpty(sortingStationNoL2)) {
                Station stationSorting = stationService.getStationByNo(sortingStationNoL2);
                if (stationSorting != null) {
                    String partSizeTypeNos = stationSorting.getPartSizeTypeNos();
                    if (StringUtils.isNotEmpty(partSizeTypeNos)) {
                        String sizeTypeNoWithCommas = "," + partSizeTypeNos + ",";
                        if (!sizeTypeNoWithCommas.contains(sizeTypeNo)) {
                            continue;
                        }
                    }
                    //如果“码盘工位对应二级分拣工位实体”的“抓取码放类型”包含“,1,”,则将入参“工件型号”存储到redis中。key为“iicpWeb:{二级码盘工位编号}:jointGrab:1:{入参工位编号}”,值为入参“工件型号”值，过期时间设置为2分钟
                    String grabPutTypes = stationSorting.getGrabPutTypes();
                    if (grabPutTypes.contains(",1,")) {
                        String redisKey = "iicpWeb:" + stationPallet.getParentId() + ":jointGrab:1:" + station;
                        redisService.set(redisKey, part_model);
                        break;
                    }
                }
            }
        }
//        Station stationSorting = stationService.getStationByNo(stationPallet.getSortingStationNoL2s());
//        //如果“码盘工位对应二级分拣工位实体”的“抓取码放类型”包含“,1,”,则将入参“工件型号”存储到redis中。key为“iicpWeb:{二级码盘工位编号}:jointGrab:1:{入参工位编号}”,值为入参“工件型号”值，过期时间设置为2分钟
//        String grabPutTypes = stationSorting.getGrabPutTypes();
//        if(grabPutTypes.contains(",1,")){
//            String redisKey = "iicpWeb:" + stationPallet.getParentId() + ":jointGrab:1:" + station;
//            redisService.set(redisKey, part_model);
//        }
        //①　获取“工件型号列表”。将入参工件型号属性按照“,”拆分成工件型号列表，再对工件型号列表去重。
        String[] partModels = part_model.split(",");
        Set<String> set = new HashSet<>(Arrays.asList(partModels));
        String[] newPartModels = set.toArray(new String[set.size()]);

        List<String> partList = new ArrayList<>();
        for (String newPartModel : newPartModels) {
            partList.add(newPartModel);
        }

        //②　调用“按可码放情况对工件型号列表排序”方法。并将返回值赋值给“工件型号列表”。
        List<String> list = sortByStackablePart(partList, station);
        partList = list;

        //③　遍历“工件型号列表”，如果大于2个工件型号，则只遍历前两个。对于每一个工件型号，调用“发送工件托盘位置”接口，如果返回值为“true”，则结束处理。
        for (int i = 0; i < partList.size(); i++) {
            if (i >= 2) {
                break;
            }
            String partModel = StringUtils.getStringValue(partList.get(i));
            if (partList.size() == 2) {
                returnMap = sendPartPalletLocationRequest(id, station, partModel, task_number, fileName, requestDataStr,
                        atomicReference, graph_code_content, plain_code_content, request_file_time, request_log_id, i + 1, new LinkedHashMap<>());
                if (StringUtils.getStringValue(returnMap.get("response_result")).equals("0")) {
                    break;
                }
            } else {
                returnMap = sendPartPalletLocationRequest(id, station, partModel, task_number, fileName, requestDataStr,
                        atomicReference, graph_code_content, plain_code_content, request_file_time, request_log_id, 0, new LinkedHashMap<>());
                if (StringUtils.getStringValue(returnMap.get("response_result")).equals("0")) {
                    break;
                }
            }

        }
        return returnMap;
    }

    private Map<String, Object> verification(String requestId, String stationNo, String partModel, String taskNumber, String fileName,
                                             String requestDataStr, AtomicReference<String> atomicReference, String graph_code_content,
                                             String plain_code_content, Long request_file_time, String request_log_id, int part_order, LinkedHashMap<String, Object> keyFieldsMap) {
        Map<String, Object> returnMap = new HashMap<>();
        Date date = new Date();
        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        logMap.put("请求id", requestId);
        logMap.put("工位编号（二级码盘工位、三级码盘工位）", stationNo);
        logMap.put("工件型号", partModel);
        logMap.put("请求工件唯一号", taskNumber);
        logMap.put("请求报文", requestDataStr);
        logMap.put("文件名称", fileName);

        String logMsg = "";
        //getPallet监控中心日志----start
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String logStationNo = "XTJK";


        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if (!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type", "共享文件夹");
        } else {
            keyFieldsMap.put("vision_interface_type", "HTTP");
        }

        keyFieldsMap.put("REQUEST_ID", request_log_id);
        // keyFieldsMap.put("REQUEST_LOG_ID",requestLogId);
        keyFieldsMap.put("PART_MODEL", partModel);
        keyFieldsMap.put("STATION_NO2", "");
        keyFieldsMap.put("STATION_NO3", "");
        keyFieldsMap.put("SORT_NUMBER", "");
        keyFieldsMap.put("GRAPH_CODE_CONTENT", graph_code_content);
        keyFieldsMap.put("FILE", fileName);
        SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        keyFieldsMap.put("RECEIVE_FILE_TIME", sdfTemp.format(request_file_time));


        Station paramStation = null;
        Station secondLayerStation = null;
        String stationNo3List = "";
        List<Station> thirdLayerStationList = new ArrayList<>();
        if (StringUtils.isNotEmpty(stationNo)) {
            paramStation = stationService.getStationByNo(stationNo);
            if (paramStation != null) {
                logStationNo = paramStation.getStationNoL1();

                if (2 == paramStation.getStationLevel()) {
                    secondLayerStation = paramStation;
                    String stationNo2ForKeyMap = paramStation.getStationNo() + ", " + paramStation.getStationShortName();
                    keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
                    thirdLayerStationList = stationService.getStation3sByParentId(paramStation.getStationNo());
                    String stationNo3ForKeyMap = "";
                    for (Station thirdLayerStation : thirdLayerStationList) {
                        stationNo3ForKeyMap += thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName() + " ";
                        stationNo3List += thirdLayerStation.getStationNo() + ", ";
                    }
                    if (stationNo3List.length() > 0) {
                        stationNo3List = stationNo3List.substring(0, stationNo3List.length() - 1);
                    }
                    keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                } else if (3 == paramStation.getStationLevel()) {
                    thirdLayerStationList.add(paramStation);
                    String stationNo3ForKeyMap = paramStation.getStationNo() + ", " + paramStation.getStationShortName();
                    keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                    secondLayerStation = stationService.getStationByNo(paramStation.getParentId());
                    String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
                    keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
                }
                if (paramStation.getSortingStrategy() >= 10) {
                    PalletPostStackPart palletPostStackPart = palletizerStrategySub.stackByNeeds(requestId, thirdLayerStationList, partModel, null, null);
                    if (palletPostStackPart != null) {
                        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("pallet_pre_stack_part_id", palletPostStackPart);
                        if (palletPreAllocatePartRealtimes != null) {
                            keyFieldsMap.put("SORT_NUMBER", palletPreAllocatePartRealtimes.getSort_number());
                            keyFieldsMap.put("PART_MODEL", palletPreAllocatePartRealtimes.getPart_model());
                        }
                    }
                }
            }
        }

        //getPallet监控中心日志----end
        atomicReference.set(logStationNo);
        log.debug(logService.formatMap("向视觉子系统发送【发送工件托盘位置】开始处理", logStationNo, null, keyFieldsMap));
        log.info(logService.formatMap("从视觉子系统接收【请求工件信息】接收成功，正在组装ReturnPallet报文返回视觉", atomicReference.get(), requestDataStr, keyFieldsMap));
        //开始数据校验
        if (StringUtils.isEmpty(stationNo)) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】机器人工位编号（station）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (StringUtils.isEmpty(partModel)) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工件型号（part_model）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        Station station = stationService.getStationByNo(stationNo);
        if (station == null) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）不存在";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (station.getStationTypeL1() != Global.stationType_1401 && station.getStationTypeL1() != Global.stationType_1502) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）不是码盘工位";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        String exceptionKey = "";
        Map<String, Object> keyFieldsMapForReturnPallet = new LinkedHashMap<String, Object>();


        int status = station.getStatus();
        if (1 != status) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）已禁用";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        int stationLevel = station.getStationLevel();
        if (!(2 == stationLevel || 3 == stationLevel)) {
            logMsg = "从视觉子系统接收【请求工件托盘位置信息】工位编号（station）应为二级或三级码盘工位";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestDataStr + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //数据校验结束

        returnMap.put("response_result", "0");
        returnMap.put("response_data", "从视觉子系统成功接收【请求工件托盘位置信息】");
        return returnMap;
    }


    /**
     * 按可码放情况对工件型号列表排序
     *
     * @param partModelList 工件型号列表
     * @param stationNo3    三级工位编号
     * @return 待返回工件型号列表
     */
    public List<String> sortByStackablePart(List<String> partModelList, String stationNo3) {
        //(1)声明“待返回工件型号列表”。List<String> partModelListSort = new ArrayList<String>()。
        List<String> partModelListSort = new ArrayList<String>();

        //(2)获取“当前三级工位下已启用的托盘位置编号列表”。调用“返回工位下的托盘位置信息”接口。接口入参为三级工位编号。
        JSONArray palletPositionNos = stationService.getPalletPositionNos(stationNo3, null, null, null, null, null, true);

        //(3)获取“托盘已有工件型号列表”。
        //从“托盘基础信息表”和“托盘已码放工件信息表”联表查询工件型号。
        // 查询条件：托盘位置编号在“当前三级工位下已启用的托盘位置编号列表”中，放置工件型号在入参“工件型号列表”中，是否预码满为“否”，（就绪）状态为“已就绪”。
        // 排序：按“预码放工件高度”+“单个工件厚度”后的值正序排序、工件型号正序。
        StringBuilder partModels = new StringBuilder();
        partModels.append("(");
        for (String partModel : partModelList) {
            partModels.append("'" + partModel + "',");
        }
        partModels = partModels.deleteCharAt(partModels.length() - 1).append(")");

        StringBuilder pallets = new StringBuilder();
        pallets.append("(");
        if (!palletPositionNos.isEmpty()) {
            for (int i = 0; i < palletPositionNos.size(); i++) {
                JSONObject jsonObject = palletPositionNos.getJSONObject(i);
                String palletPositionNo = jsonObject.getString("palletPositionNo");
                pallets.append("'" + palletPositionNo + "',");
            }
            pallets = pallets.deleteCharAt(pallets.length() - 1).append(")");
        } else {
            pallets = pallets.deleteCharAt(pallets.length() - 1);
        }

        List<Map<String, Object>> partModelLists = palletPostStackPartService.findPartModels(partModels.toString(), pallets.toString());

        //(4)将托盘已有工件型号添加到“待返回工件型号列表”。遍历“托盘已有工件型号列表”，对于每一个托盘已有工件型号，
        // 如果当前工件型号不在“待返回工件型号列表”中，则将当前工件型号添加到“待返回工件型号列表”，并将当前工件型号从入参的“工件型号列表”中移除。
        for (int i = 0; i < partModelLists.size(); i++) {
            boolean is_exist = false;//当前工件型号是否在“待返回工件型号列表”中
            Map<String, Object> part = partModelLists.get(i);
            String part_model = StringUtils.getStringValue(part.get("part_model"));

            for (String partModel : partModelListSort) {
                if (partModel.equals(part_model)) {
                    is_exist = true;
                    break;
                }
            }
            if (!is_exist) {
                partModelListSort.add(part_model);
                for (int j = 0; j < partModelList.size(); j++) {
                    String stringValue = StringUtils.getStringValue(partModelList.get(j));
                    if (stringValue.equals(part_model)) {
                        partModelList.remove(j);
                        j--;
                    }
                }
            }
        }

        //(5)如果入参“工件型号列表”还有数据，则需要对托盘中不存在的工件型号进行处理。
        if (!partModelList.isEmpty()) {
            partModels = new StringBuilder();
            partModels.append("(");
            for (String partModel : partModelList) {
                partModels.append("'" + partModel + "',");
            }
            partModels = partModels.deleteCharAt(partModels.length() - 1).append(")");


            //1)将与托盘同流向的工件型号添加到“待返回工件型号列表”
            //①　获取“当前工位下已就绪托盘的流向列表”。
            //从“托盘基础信息表”查询工件流向。查询条件：托盘位置编号在“当前三级工位下已启用的托盘位置编号列表”中，（就绪）状态为“已就绪”，码盘策略在（4、11、12、14）中。
            List<Map<String, Object>> partFlows = palletBasicService.findPartFlow(pallets.toString());

            //②　获取“工件型号和流向列表”。从“托盘预分配工件实时表”获取去重后的工件流向列表。查询条件：工件型号在入参“工件型号列表”中。
            List<Map<String, Object>> partFlowList = palletPreAllocatePartRealtimesService.findPartFlow(partModels.toString());

            //③　如果“当前工位下已就绪托盘的流向列表”不为空，则遍历“工件型号和流向列表”，执行以下逻辑：
            if (!partFlows.isEmpty()) {
                for (Map<String, Object> partFlow : partFlowList) {
                    String newPartFlow = StringUtils.getStringValue(partFlow.get("part_flow"));
                    String part_model = StringUtils.getStringValue(partFlow.get("part_model"));
                    //如果当前工件的工件流向在“当前工位下已就绪托盘的流向列表”中，则首先将工件型号添加到“待返回工件型号列表”中，其次将该工件型号从“工件型号列表”移除。
                    for (Map<String, Object> map : partFlows) {
                        String part_flow = StringUtils.getStringValue(map.get("part_flow"));
                        if (newPartFlow.equals(part_flow)) {
                            partModelListSort.add(part_model);
                            for (int j = 0; j < partModelList.size(); j++) {
                                String stringValue = StringUtils.getStringValue(partModelList.get(j));
                                if (stringValue.equals(part_model)) {
                                    partModelList.remove(j);
                                    j--;
                                }
                            }
                        }
                    }

                }
            }

            //2)如果“工件型号列表”还有数据，则将剩余工件型号添加到“待返回工件型号列表”。
            if (!partModelList.isEmpty()) {
                for (String partModel : partModelList) {
                    partModelListSort.add(partModel);
                }
            }

        }

        //(6)返回“待返回工件型号列表”。
        return partModelListSort;
    }


    /**
     * 处理内部虚拟任务工件信息
     *
     * @param stationNo 工位编号（二级码盘工位、三级码盘工位）
     * @param partModel 工件型号
     * @return 托盘预分配工件实时表实体
     */
    public synchronized PalletPreAllocatePartRealtimes processSimulationTaskPartInfo(String stationNo, String partModel) {
        Map<String, Object> map = new HashMap<>();
        map.put("part_model", partModel);
        Station station = stationService.getStationByNo(stationNo);
        int stationLevel = station.getStationLevel();

        log.debug(logService.formatMap("处理内部虚拟任务工件信息方法开始", station.getStationNoL1(), null, map));
        //(1)声明“托盘预分配工件实时表实体”。PalletPreAllocatePartRealtimes ppapr = new PalletPreAllocatePartRealtimes()。
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();

        //(2)获取“内部虚拟任务工件列表”。根据生产任务ID为“DUMMY”的任务，从“生产任务子表”，获取虚拟任务工件列表，按工件序号正序排序。
        List<TaskParts> taskParts = receiveTaskPartsService.findByTaskId("DUMMY");

        //(3)声明“新工件序号”变量，默认值为1。将“内部虚拟任务工件列表”的行数+1赋值为该变量。
        int newSortNo = null == taskParts ? 1 : taskParts.size() + 1;

        //(4)声明“新工件型号数量”变量，默认值为1。从“内部虚拟任务工件列表”中取出工件型号为入参“工件型号”的记录中“工件型号数量”+1赋值为该变量。
        int part_model_qty = 0;
        for (TaskParts taskPart : taskParts) {
            String part_model = taskPart.getPart_model();
            if (partModel.equals(part_model)) {
                part_model_qty = taskPart.getPart_model_qty();
            }
        }
        int newPartModelNum = part_model_qty + 1;

        //(5)获取“内部虚拟托盘预分配工件实时列表”。根据任务编号（“DUMMY”）和工件型号，从“托盘预分配工件实时表”，获取任务托盘预分配工件实时列表，按工件序号正序排序。
        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findByTaskNoAndPartModel(partModel, "DUMMY");

        //(6)如果“内部虚拟任务工件列表”和“内部虚拟托盘预分配工件实时列表”都不为空，从“内部虚拟任务工件列表”中剔除所有工件序号在“内部虚拟托盘预分配工件实时列表”的记录。
        if (!taskParts.isEmpty() && !palletPreAllocatePartRealtimesList.isEmpty()) {
            for (int i = 0; i < taskParts.size(); i++) {
                boolean is_equal = false;//工件序号是否相等
                TaskParts taskParts1 = taskParts.get(i);
                int sort_number = taskParts1.getSort_number();
                for (PalletPreAllocatePartRealtimes preAllocatePartRealtimes : palletPreAllocatePartRealtimesList) {
                    int sort_number1 = preAllocatePartRealtimes.getSort_number();
                    if (sort_number == sort_number1) {
                        taskParts.remove(i);
                        is_equal = true;
                        break;
                    }
                }
                if (is_equal) {
                    i--;
                }
            }
        }
        log.debug(logService.formatMap("处理内部虚拟任务工件信息方法--剔除工件列表数据", station.getStationNoL1(), null, map));

        StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
        int grab_type = standardParts.getGrab_type();
        int size_type_no = standardParts.getSize_type_no();

        //声明变量“内部虚拟任务工件列表是否包含入参工件型号”
        boolean is_contain_part_model = false;
        for (TaskParts taskPart : taskParts) {
            String part_model = taskPart.getPart_model();
            if (part_model.equals(partModel)) {
                is_contain_part_model = true;
                break;
            }
        }

        //(7)如果“内部虚拟任务工件列表”为空或者（“内部虚拟任务工件列表”不为空并且“内部虚拟任务工件列表”种不包含入参的工件型号），则调用“新增虚拟工件相关数据”，并将调用后的返回值重新赋值给“托盘预分配工件实时表实体”并返回，
        // 入参为：入参工位编号、入参工件型号，新的工件序号为“新工件序号”变量，新的工件型号数量为“新工件型号数量”变量。
        if (taskParts.isEmpty() || !is_contain_part_model) {
            log.debug(logService.formatMap("处理内部虚拟任务工件信息方法--调用新增虚拟工件相关数据方法", station.getStationNoL1(), null, map));
            palletPreAllocatePartRealtimes = addSimulationPartInfo(stationNo, partModel, newSortNo, newPartModelNum);
        } else {
            //(8)如果“内部虚拟任务工件列表”不为空，则执行以下逻辑：m
            //1)从“内部虚拟任务工件列表”获取与入参“工件型号”相同的第一条工件数据，拷贝到“托盘预分配工件实时表”中，具体参数如下：
            for (TaskParts taskPart : taskParts) {
                String part_model = taskPart.getPart_model();
                int sort_number = taskPart.getSort_number();
                String part_no = taskPart.getPart_no();
                String part_group_name = taskPart.getPart_group_name();
                String part_flow = taskPart.getPart_flow();
                String graph_code_content = taskPart.getGraph_code_content();
                String plain_code_content = taskPart.getPlain_code_content();
                Integer coding_status = taskPart.getCoding_status();
                if (part_model.equals(partModel)) {
                    palletPreAllocatePartRealtimes.setId(UUIDGenerator.getUUID());
                    palletPreAllocatePartRealtimes.setTask_no("DUMMY");
                    palletPreAllocatePartRealtimes.setCasing_model("DUMMY");
                    palletPreAllocatePartRealtimes.setPart_model(partModel);
                    palletPreAllocatePartRealtimes.setCasing_part_id("DUMMY_" + StringUtils.getStringValue(sort_number));
                    palletPreAllocatePartRealtimes.setSort_number(sort_number);
                    palletPreAllocatePartRealtimes.setPart_no(part_no);
                    palletPreAllocatePartRealtimes.setPart_group_name(part_group_name);
                    palletPreAllocatePartRealtimes.setPart_flow(part_flow);
                    palletPreAllocatePartRealtimes.setGraph_code_content(graph_code_content);
                    palletPreAllocatePartRealtimes.setPlain_code_content(plain_code_content);
                    palletPreAllocatePartRealtimes.setStation_no(stationLevel == 2 ? stationNo : station.getParentId());
                    palletPreAllocatePartRealtimes.setStatus(1);
                    palletPreAllocatePartRealtimes.setGrab_type(grab_type);
                    palletPreAllocatePartRealtimes.setCode_status(coding_status);
                    palletPreAllocatePartRealtimes.setStack_status(0);
                    palletPreAllocatePartRealtimes.setSize_type_no(size_type_no);
                    palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                    log.debug(logService.formatMap("处理内部虚拟任务工件信息方法--存入实时表", station.getStationNoL1(), null, map));
                    break;

                }
            }
        }

        //2)给“托盘预分配工件实时表实体”赋值并返回。
        return palletPreAllocatePartRealtimes;
    }


    /**
     * 新增虚拟工件相关数据
     *
     * @param stationNo          工位编号（二级码盘工位、三级码盘工位）
     * @param partModel          工件型号
     * @param new_sort_number    新工件序号
     * @param new_part_model_qty 新工件型号数量
     * @return 托盘预分配工件实时表实体
     */
    public PalletPreAllocatePartRealtimes addSimulationPartInfo(String stationNo, String partModel, int new_sort_number, int new_part_model_qty) {
        Map<String, Object> map = new HashMap<>();
        map.put("part_model", partModel);
        map.put("new_sort_number", new_sort_number);
        map.put("new_part_model_qty", new_part_model_qty);
        //(1)声明“托盘预分配工件实时表实体”。PalletPreAllocatePartRealtimes ppapr = new PalletPreAllocatePartRealtimes()。
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();

        //(2)获取“工位信息”。根据入参的工位编号，调用“BaseService”的“getStationByNo”方法。
        Station station = stationService.getStationByNo(stationNo);
        int stationLevel = station.getStationLevel();

        //(3)获取“最新套料图工件实体”。通过“套料图表”和“套料图工件表”联表查询获取按下发时间倒序的第一条工件实体记录，
        // 查询条件：套料图型号不为“DUMMY”，工件型号为入参的工件型号，工件状态为“2 解析配置成功”。
        String sql = "select a.* from casing_parts a left join casings b on a.casing_id = b.id " +
                "where b.casing_model != 'DUMMY' and a.part_model = '" + partModel + "'  and a.status =2 order by b.issue_time DESC";
        List<CasingPart> casingPartList = casingPartService.findBeanListBySql(CasingPart.class, sql);
        log.debug(logService.formatMap("新增虚拟工件相关数据方法开始", station.getStationNoL1(), null, map));
        if (!casingPartList.isEmpty()) {
            try {
                CasingPart casingPart = casingPartList.get(0);

                //(4)获取“拷贝前套料图型号”和“拷贝前工件序号”。“拷贝前套料图型号”为“最新套料图工件实体”的“套料图ID”属性值，“拷贝前工件序号”为“最新套料图工件实体”的“工件序号”属性值。
                String copyBeforeCasing = casingPart.getCasing_id();
                int copyBeforeSortNo = casingPart.getSort_number();

                //(5)获取“最新生产任务工件实体”。根据工件型号为入参工件型号，套料图型号为“拷贝前套料图型号”，工件序号为“拷贝前工件序号”、从“生产任务子表”中获取第一个任务工件实体。
                List<TaskParts> taskPartList = receiveTaskPartsService.findByTaskIdAndSortNumAndPartModel(copyBeforeCasing, partModel, copyBeforeSortNo);
                if (taskPartList.isEmpty()) {
                    copyBeforeSortNo = casingPartList.get(1) != null ? casingPartList.get(1).getSort_number() : 0;
                    taskPartList = receiveTaskPartsService.findByTaskIdAndSortNumAndPartModel(copyBeforeCasing, partModel, copyBeforeSortNo);
                }
                if (!taskPartList.isEmpty()) {
                    TaskParts taskParts = taskPartList.get(0);
                    int sort_number = taskParts.getSort_number();
                    String part_no = taskParts.getPart_no();
                    String part_group_name = taskParts.getPart_group_name();
                    String part_flow = taskParts.getPart_flow();
                    String graph_code_content = taskParts.getGraph_code_content();
                    String plain_code_content = taskParts.getPlain_code_content();
                    Integer coding_status = taskParts.getCoding_status();

                    //(6)处理业务相关数据表，则执行以下逻辑：
                    //1)给“最新套料图工件实体”重新赋值后保存到“套料图工件表”。重新赋值的具体参数如下：
                    CasingPart casingPart1 = new CasingPart();
                    BeanUtils.copyProperties(casingPart, casingPart1);
                    casingPart1.setId("DUMMY_" + StringUtils.getStringValue(new_sort_number));
                    casingPart1.setCasing_id("DUMMY");
                    casingPart1.setSort_number(new_sort_number);
                    casingPart1.setCcs_line_no(StringUtils.getStringValue(new_sort_number));
                    casingPart1.setPart_model_qty(new_part_model_qty);
                    casingPart1.setParse_status(2);
                    casingPartService.save(casingPart1);

                    log.debug(logService.formatMap("新增虚拟工件相关数据方法开始--存入套料图工件表", station.getStationNoL1(), null, map));

                    //2)修改“套料图表”。根据套料图ID为“DUMMY”，修改“套料图表”中的“工件总数量”，如果“新的工件序号”为1，则值为“新的工件序号”，否则值为“新的工件序号”+1。
                    casingService.updateQty("DUMMY", new_sort_number);

                    log.debug(logService.formatMap("新增虚拟工件相关数据方法开始--修改套料图表", station.getStationNoL1(), null, map));

                    //3)给“最新生产任务工件实体”重新赋值后保存到“生产任务子表”。重新赋值的具体参数如下：
                    TaskParts taskParts1 = new TaskParts();
                    BeanUtils.copyProperties(taskParts, taskParts1);
                    taskParts1.setId(UUIDGenerator.getUUID());
                    taskParts1.setTask_id("DUMMY");
                    taskParts1.setSort_number(new_sort_number);
                    taskParts1.setCcs_line_no(StringUtils.getStringValue(new_sort_number));
                    taskParts1.setPart_model_qty(new_part_model_qty);
                    taskParts1.setAuto_sorting(1);
                    taskParts1.setManual_sorted(0);
                    taskParts1.setSent_content(1);
                    taskParts1.setCoding_result(1);
                    receiveTaskPartsService.save(taskParts1);
                    log.debug(logService.formatMap("新增虚拟工件相关数据方法开始--存入任务子表", station.getStationNoL1(), null, map));
                    StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
                    int grab_type = standardParts.getGrab_type();
                    int size_type_no = standardParts.getSize_type_no();

                    //4)新增“托盘预分配工件实时表”数据。将工件信息保存到“托盘预分配工件实时表”中，具体参数如下：
                    palletPreAllocatePartRealtimes.setId(UUIDGenerator.getUUID());
                    palletPreAllocatePartRealtimes.setTask_no("DUMMY");
                    palletPreAllocatePartRealtimes.setCasing_model("DUMMY");
                    palletPreAllocatePartRealtimes.setPart_model(partModel);
                    palletPreAllocatePartRealtimes.setCasing_part_id("DUMMY_" + StringUtils.getStringValue(new_sort_number));
                    palletPreAllocatePartRealtimes.setSort_number(new_sort_number);
                    palletPreAllocatePartRealtimes.setPart_no(part_no);
                    palletPreAllocatePartRealtimes.setPart_group_name(part_group_name);
                    palletPreAllocatePartRealtimes.setPart_flow(part_flow);
                    palletPreAllocatePartRealtimes.setGraph_code_content(graph_code_content);
                    palletPreAllocatePartRealtimes.setPlain_code_content(plain_code_content);
                    palletPreAllocatePartRealtimes.setStation_no(stationLevel == 2 ? stationNo : station.getParentId());
                    palletPreAllocatePartRealtimes.setStatus(1);
                    palletPreAllocatePartRealtimes.setGrab_type(grab_type);
                    palletPreAllocatePartRealtimes.setCode_status(coding_status);
                    palletPreAllocatePartRealtimes.setStack_status(0);
                    palletPreAllocatePartRealtimes.setSize_type_no(size_type_no);
                    palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                    log.debug(logService.formatMap("新增虚拟工件相关数据方法开始--存入实时表", station.getStationNoL1(), null, map));
                    //5)给“托盘预分配工件实时表实体”赋值并返回。
                    return palletPreAllocatePartRealtimes;
                } else {
                    log.error(logService.formatMap("新增虚拟工件相关数据---套料图工件对应的生产任务子表数据为空", station.getStationNoL1(), null, map));
                }
            } catch (Exception e) {
                map.put("ERROR", StringUtils.getExceptionInfo(e));
                log.error(logService.formatMap("新增虚拟工件相关数据方法错误", station.getStationNoL1(), null, map));
            }
            return null;
        } else {
            return null;
        }


    }

}
