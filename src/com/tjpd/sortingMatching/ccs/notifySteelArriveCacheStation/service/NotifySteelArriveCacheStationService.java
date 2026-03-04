package com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.dao.StandardPartsDao;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.steelRealtimes.domain.SteelRealTimes;
import com.tjpd.sortingMatching.ccs.steelRealtimes.service.SteelRealTimesService;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.service.UnSortPartsTempService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
@Transactional
public class NotifySteelArriveCacheStationService {
    protected final static Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationService.class);

    private LogService logService = new LogService();

    @Autowired
    private ReceiveTaskService receiveTaskService;//任务表对应service
    @Autowired
    private CasingService casingService;//套料图表对应service
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService; //托盘预分配工件实时表
    @Autowired
    private SteelRealTimesService steelRealTimesService;//钢板信息实时表
    @Autowired
    private StationService stationService;//工位表
    @Autowired
    private PalletPositionService palletPositionService; //托盘位置配置
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private UnSortPartsTempService unSortPartsTempService;
    @Autowired
    private StandardPartsDao standardPartsDao;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    /**
     * @param jsonObject   主方法RequestBody转换后的对象
     * @param logStationNo 一级工位
     * @param keyFieldsMap 关键字
     * @return
     */
    public IicpResponseBody validate(JSONObject jsonObject, AtomicReference<String> logStationNo, LinkedHashMap<String, Object> keyFieldsMap) {
        //响应数据组装
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getDate());
        iicpResponseBody.setResponse_result(1);
        String logMsg = "";
        //请求体数据
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        //任务号(唯一)
        String task_no = request_data.getString("task_no");
        //套料图型号
        String casing_model = request_data.getString("casing_model");

        keyFieldsMap.put("REQUEST_ID", jsonObject.getString("request_code"));
        keyFieldsMap.put("TASK_NO", task_no);
        keyFieldsMap.put("CASING_MODEL", casing_model);
        keyFieldsMap.put("MODULE", "分拣记录");

        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        //（1）验证“任务编号”是否为空。如果为空，则提示“从中控子系统【接收钢板到达缓存工位】任务编号（task_no）不能为空”。
        if (StringUtils.isEmpty(task_no)) {
            logMsg = "从中控子系统接收【通知钢板到达缓存工位】任务编号（task_no）不能为空";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //（2）验证“套料图型号”是否为空。如果为空，则提示“从中控子系统【接收钢板到达缓存工位】套料图型号（casing_model）不能为空”。
        if (StringUtils.isEmpty(casing_model)) {
            logMsg = "从中控子系统接收【通知钢板到达缓存工位】套料图型号（casing_model）不能为空";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //（3）验证“任务编号”是否存在。根据“任务编号”从“生产任务表”中查询任务，
        // 如果任务不存在，则提示“从中控子系统【接收钢板到达缓存工位】任务编号（task_no）不存在”。
        Tasks tasks = receiveTaskService.findByField("task_no", task_no);
        if (tasks == null) {
            logMsg = "从中控子系统接收【通知钢板到达缓存工位】任务编号（task_no）不存在";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //（4）验证“套料图型号”是否存在。
        // 根据套料图型号从“套料图表”中查找，
        // 如果不存在，则提示“从中控子系统【接收钢板到达缓存工位】套料图型号（casing_model）不存在”。
        // 如果接口返回的（解析状态）不为2（解析成功）或3（部分工件解析成功），
        // 则提示“从中控子系统【接收钢板到达缓存工位】套料图型号（casing_model）正在解析或解析失败，不能下发任务”。
        Casings casings = casingService.findByField("casing_model", casing_model);
        if (casings == null) {
            logMsg = "从中控子系统接收【通知钢板到达缓存工位】套料图型号（casing_model）不存在";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        } else {
            int status = casings.getStatus();
            // if (!(2==status || 3==status)){
            //     logMsg = "从中控子系统接收【通知钢板到达缓存工位】套料图型号（casing_model）正在解析中或解析失败，不能下发任务";
            //     iicpResponseBody.setResponse_data(logMsg);
            //     iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            //     log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            //     return iicpResponseBody;
            // }
            if (status == 0 || status == -1) {
                logMsg = "从中控子系统接收【通知钢板到达缓存工位】套料图型号（casing_model）正在解析，不能下发任务";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);// 0成功  1 失败
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
        }
        //（5）验证套料图型号和任务号是否匹配。
        // 根据任务编号从“生产任务表”查询套料图型号，
        // 根据入参的套料图型号和查询出的套料图型号比较，
        // 如果不一样，则提示“从中控子系统【接收钢板到达缓存工位】套料图型号（casing_model）和任务编号不一致”。
        if (!tasks.getCasing_model().equals(casing_model)) {
            logMsg = "从中控子系统接收【通知钢板到达缓存工位】套料图型号与任务编号不一致";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //bug6226修改----start
        // String taskStationNo = tasks.getStation_no();
        // if (StringUtils.isNotEmpty(taskStationNo) && !"GBYCL".equals(taskStationNo)) {
        //     logMsg = "从中控子系统接收【通知钢板到达缓存工位】当前任务已离开缓存工位，不能再次处理";
        //     iicpResponseBody.setResponse_data(logMsg);
        //     iicpResponseBody.setResponse_result(1);// 0成功  1 失败
        //     log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        //     return iicpResponseBody;
        // }
//        //（6）验证任务编号对应状态是否在生产中和分拣完成。
//        // 根据任务编号从“生产任务表”中查询任务状态，
//        // 如果任务状态为执行中和执行完成，则提示“从中控子系统【接收钢板到达缓存工位】任务编号（task_no）已在执行中，不能再次下发”。
//        int task_status = tasks.getTask_status();
//        if (task_status==1|| task_status==2 ){
//            logMsg = "从中控子系统接收【通知钢板到达缓存工位】任务编号（task_no）已在执行中，不能再次下发";
//            iicpResponseBody.setResponse_data(logMsg);
//            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
//            log.error(logService.formatMap(logMsg, logStationNo, requestStr+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
//            return iicpResponseBody;
//        }
        //bug6226修改----end
        //（7）验证”托盘预分配工件实时表“中是否当前任务编号存在。
        // 根据任务编号从“托盘预分配工件实时表”中查询，
        // 如果有记录，则提示“从中控子系统【接收钢板到达缓存工位】任务编号（task_no）已下发，不能重复下发”。
        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findListByField("task_no", task_no);
        if (!palletPreAllocatePartRealtimesList.isEmpty()) {
            logMsg = "从中控子系统接收【通知钢板到达缓存工位】任务编号（task_no）已下发，不能重复下发";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        iicpResponseBody.setResponse_result(0);
        return iicpResponseBody;

    }

    /**
     * @param jsonObject 主方法RequestBody转换后的对象
     * @return
     */
    public IicpResponseBody process(JSONObject jsonObject) {
        //获取规整工位的工位号
        Station station = stationService.findByField("stationType", Global.stationType_1701);
        String stationNo = station.getStationNo();//规整工位号
        //响应数据组装
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getDate());
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("从中控子系统【接收钢板到达缓存工位】信号成功");
        Date begin_time = new Date();//系统当前时间
        String logMsg = "";
        //请求体数据
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        //任务号(唯一)
        String task_no = request_data.getString("task_no");
        //套料图型号
        String casing_model = request_data.getString("casing_model");

        //“插入托盘预分配工件实时表的公共方法”中已经进行了“钢板信息实时表”的更新操作，这里不需要了----start
//        //（1）更新“钢板信息实时表”。
//        //从“钢板信息实时表”中清理指定钢板数量的数据。
//        // 查询“钢板信息实时表”中数据，根据“开始时间”正序排序，
//        // 如果数量大于等于缓存中的“钢板缓存数量（steel_caching_number）”时，需要删除时间最早的记录。
//        //组织数据插入“钢板信息实时表”。其中开始时间为当前系统时间，状态为0（未分拣）。
//        int steel_caching_number = StringUtils.getIntegerValue(stationService.getParam("steel_caching_number"));
//        List<SteelRealTimes> steelRealTimesList = steelRealTimesService.getAll();
//        if (steelRealTimesList.size()>=steel_caching_number){
//            SteelRealTimes steelRealTimes = steelRealTimesList.get(0);
//            steelRealTimesService.delete(steelRealTimes.getId());
//        }
//        SteelRealTimes steelRealTimes = new SteelRealTimes();
//        steelRealTimes.setId(UUIDGenerator.getUUID());
//        steelRealTimes.setTask_no(task_no);
//        steelRealTimes.setStatus(0);
//        steelRealTimes.setBegin_time(begin_time);
//        steelRealTimesService.save(steelRealTimes);
        //“插入托盘预分配工件实时表的公共方法”中已经进行了“钢板信息实时表”的更新操作，这里不需要了----end
        //（2）调用“插入托盘预分配工件实时表的公共方法”，插入“插入托盘预分配工件实时表的公共方法”。
        Tasks tasks = receiveTaskService.findByField("", task_no);

        int stationLevel = station.getStationLevel();
        if (stationLevel == 1) {
            // insertPalletPreAllocatePartRealtimes(task_no, casing_model, null, station.getStationNo());
            insertPalletPreAllocatePartRealtimes(tasks, casing_model, station.getStationNo());
        } else {
            // insertPalletPreAllocatePartRealtimes(task_no, casing_model, null, station.getStationNoL1());
            insertPalletPreAllocatePartRealtimes(tasks, casing_model, station.getStationNo());
        }
        Station station3 = stationService.findStation3(station);

        // （3）判断码盘机器人/桁架下托盘，是否需要提前更换托盘。 TODO 需要调整设计
        ArrayList<String> needUpdatePallet = new ArrayList<>();
        //key pallet_no value 托盘表id
        Map<String, String> needInitPallet = new LinkedHashMap<>();

        Set<String> palletList = new HashSet<>();//需要初始化托盘列表

        //  ①　“托盘位置配置表”、“托盘基础信息表”和“托盘已码放工件信息表”联表查询，
        //  获取状态为“已就绪”、托盘码盘策略为4(按工件流向码盘)的托盘下所有工件流向列表。
        List<Map<String, Object>> workpieceFlowInfoList = palletPositionService.workpieceFlowInfo();
        //  获取“托盘预分配工件实时表”中未分配托盘位置的工件流向列表。
        List<Map<String, Object>> unassignedPalletWorkpieceList = palletPreAllocatePartRealtimesService.unassignedPalletWorkpiece(task_no);

        //  托盘工件流向列表和未分配托盘位置工件流向列表都为一项并且为空字符串，退出该子功能。
        if (
                workpieceFlowInfoList.size() == 1
                        &&
                        unassignedPalletWorkpieceList.size() == 1
                        &&
                        StringUtils.isEmpty(StringUtils.getStringValue(workpieceFlowInfoList.get(0).get("part_flow")))
                        &&
                        StringUtils.isEmpty(StringUtils.getStringValue(unassignedPalletWorkpieceList.get(0).get("part_flow")))
        ) {
        } else {
            //托盘工件流向在未分配托盘位置工件流向列表中不存在的，则将该托盘的状态设置为5（需更换）
            workpieceFlowInfoList.forEach(map -> {
                AtomicBoolean isExist = new AtomicBoolean(false);
                String part_flow = StringUtils.getStringValue(map.get("part_flow"));
                double pre_qty = StringUtils.getDoubleValue(map.get("pre_qty"));
                //如果托盘的工件流向为空，并且是空托盘，不需要更换
                if (StringUtils.isEmpty(part_flow) && Double.compare(pre_qty, 0.0) == 0) {
                    isExist.set(true);
                } else {
                    unassignedPalletWorkpieceList.forEach(map1 -> {
                        String partFlow = StringUtils.getStringValue(map1.get("part_flow"));
                        if (StringUtils.isEmpty(part_flow) && StringUtils.isEmpty(partFlow)) {
                            isExist.set(true);
                        } else {
                            if (part_flow.equals(partFlow)) {
                                isExist.set(true);
                            }
                        }
                    });
                }


                if (!isExist.get()) {
                    String palletPositionsId = StringUtils.getStringValue(map.get("pallet_positions_id"));
                    palletList.add(palletPositionsId);
//                   String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));
//                   needInitPallet.put(pallet_no,palletPositionsId);
//                   String pallet_basic_id = StringUtils.getStringValue(map.get("pallet_basic_id"));
//                   if (!needUpdatePallet.contains(pallet_basic_id)){
//                       needUpdatePallet.add(pallet_basic_id);
//                   }
                }
            });
        }


//  ②　“托盘位置配置表”、“托盘基础信息表”和“托盘已码放工件信息表”联表查询，
        //  获取状态为“已就绪”、托盘码盘策略为托盘码盘策略为1（按型号码垛）、托盘码盘策略为2（单型号平铺码盘），3（单型号堆垛码盘）的托盘下托盘下所有型号列表。
        workpieceFlowInfoList = palletPositionService.workpieceInfo();
        //整理workpieceFlowInfoList为Map<pallet_positions_id，Set<part_model>>
        Map<String, Set<String>> workpieceFlowInfoMap = new HashMap<>();
        if (workpieceFlowInfoList != null && workpieceFlowInfoList.size() > 0) {
            workpieceFlowInfoList.forEach(map -> {
                String palletPositionsId = StringUtils.getStringValue(map.get("pallet_positions_id"));
                String part_model = StringUtils.getStringValue(map.get("part_model"));
                if (StringUtils.isNotEmpty(part_model)) {
                    if (workpieceFlowInfoMap.get(palletPositionsId) == null) {
                        workpieceFlowInfoMap.put(palletPositionsId, new HashSet<>());
                    }
                    workpieceFlowInfoMap.get(palletPositionsId).add(part_model);
                }
            });
        }


        //  获取“托盘预分配工件实时表”中未分配托盘位置工件型号列表。
        //  托盘工件型号在未分配托盘位置工件型号列表中不存在的，则将该托盘的状态设置为5（需更换）。
        if (workpieceFlowInfoMap != null && workpieceFlowInfoMap.size() > 0) {
            for (Map.Entry<String, Set<String>> entry : workpieceFlowInfoMap.entrySet()) {
                AtomicBoolean isExist = new AtomicBoolean(false);
                String palletPositionsId = entry.getKey();
                Set<String> partModelSet = entry.getValue();
                if (partModelSet != null && partModelSet.size() > 0) {
                    unassignedPalletWorkpieceList.forEach(map1 -> {
                        String partModel = StringUtils.getStringValue(map1.get("part_model"));
                        if (partModelSet.contains(partModel)) {
                            isExist.set(true);
                        }
                    });
                } else {
                    isExist.set(true);
                }
                if (!isExist.get()) {
                    // 则将该托盘的托盘位置编号存入变量palletList中
                    palletList.add(palletPositionsId);
                }
            }
        }

        //TODO:太重现场不需要提前更换托盘的功能，先注掉
        //3)遍历变量palletList，根据托盘位置编号从“托盘基础信息表”中获取托盘基础信息数据。如果已码放数量等于预码放数量，
        // 则调用“插入待更换托盘”公共方法。如果已码放数量不等于预码放数量，则将托盘基础信息表的就绪状态改为5（需更换）。
        //获取参数“规整工位是否触发更换托盘”如果为否不执行更换托盘逻辑
        String isTriggerChangePallet = stationService.getParam("is_trigger_change_pallet");
        if ("1".equals(isTriggerChangePallet)) {
            for (String pallet : palletList) {
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
                int palletized_qty = palletBasic.getPalletized_qty();
                Integer pre_qty = palletBasic.getPre_qty();
                if (palletized_qty == pre_qty) {
                    changePalletService.changePallet(pallet, "", stationNo, station3, true);
                } else {
                    palletBasic.setStatus(5);
                    palletBasicService.save(palletBasic);
                }

            }
        }

        //  ③　遍历托盘基础信息表，获取状态为5（需更换）的托盘id，
//       List<PalletBasic> allPalletBasic = palletBasicService.findAll();
//       for (PalletBasic palletBasic:allPalletBasic) {
//           // int status = palletBasic.getStatus();
//           // if (5==status){
//           //     needInitPallet.put(palletBasic.getPallet_no(),palletBasic.getPallet_position_id());
//           // }
//           //更新 ②③ 步骤中未更新的托盘
//           needUpdatePallet.forEach(pallet_basic_id ->{
//               if (palletBasic.getId().equals(pallet_basic_id)){
//                   palletBasic.setStatus(5);
//                   palletBasicService.save(palletBasic);
//               }
//           });
//
//       }
        //  根据托盘id从“托盘预分配工件实时表” 中查询，没有相应工件记录，则调用“插入待更换托盘”公共方法。
        // needInitPallet.forEach((pallet_no,pallet_position_id)->{
        //     List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findListByField("pallet_no", pallet_no);
        //     if (palletPreAllocatePartRealtimes.isEmpty()){
        //         //TODO 插入待更换托盘”公共方法
        //         changePalletService.changePallet(pallet_position_id, "");
        //
        //     }
        // });


        //（4）根据“任务编号”修改任务的工位号为“缓存工位停靠位”，修改任务状态为“已完成”。
        Tasks task = receiveTaskService.findByField("task_no", task_no);
        task.setStation_no(stationNo);
        task.setTask_status(2);
        receiveTaskService.save(task);

        return iicpResponseBody;
    }

    /**
     * 插入托盘预分配工件实时表的公共方法
     *
     * @param task_no
     * @param casing_model
     * @param stationL2 二级停靠位
     * @param stationL1  一级工位/日志记录工位
     * @return
     */
    /*public List<PalletPreAllocatePartRealtimes> insertPalletPreAllocatePartRealtimes(String task_no, String casing_model, String stationL2, String stationL1) {

        List<PalletPreAllocatePartRealtimes> returnList = new ArrayList<>();
        // （1）更新“钢板信息实时表”。
        Station stationByNo = casingService.getStationByNo(stationL1);

        String steelCachingNumber = stationService.getParam("steel_caching_number");//钢板缓存数量
        String needDeleteTaskNo = "";

        //组织数据插入“钢板信息实时表”。其中开始时间为当前系统时间，状态为0（未分拣）。
        SteelRealTimes steelRealTimes = steelRealTimesService.findByField("task_no", task_no);
        if (steelRealTimes == null) {
            steelRealTimes = new SteelRealTimes();
        }
//        SteelRealTimes steelRealTimes = new SteelRealTimes();
        steelRealTimes.setBegin_time(new Date());
        steelRealTimes.setStatus(0);
        steelRealTimes.setTask_no(task_no);
        steelRealTimesService.save(steelRealTimes);
        *//*从“钢板信息实时表”中清理指定钢板数量的数据。查询“钢板信息实时表”中数据，根据“开始时间”正序排序，
        如果数量大于等于缓存中的“钢板缓存数量（steel_caching_number）”时，需要删除时间最早的记录。*//*
        List<Map<String, Object>> steelRealTimeList = steelRealTimesService.findData();
        if (steelRealTimeList.size() > Integer.parseInt(steelCachingNumber)) {
            String id = StringUtils.getStringValue(steelRealTimeList.get(0).get("id"));
            String taskNo = StringUtils.getStringValue(steelRealTimeList.get(0).get("task_no"));
            //首先根据任务编号修改“生产任务表”中“任务状态”位“3（已完成任务）”
            //徐工项目存在最早的钢板未分拣完成，后续有多张钢板就行的情况，注释掉修改任务状态的内容
//            receiveTaskService.updateStatusByTaskNo(taskNo, 3);

            steelRealTimesService.delete(id);
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除时间最早的钢板记录-钢板缓存数" + steelCachingNumber, stationL1,
                    JSON.toJSONString(steelRealTimeList), null));
        }

        //（2）获取需分拣的套料图工件列表。
        //①　获取端拾器配置成功的工件列表。
        // 根据套料图型号，通过“套料图表（casings）”、
        // “套料图工件表（casing_parts）”和“工件尺寸类型与端拾器关系表”、“工位表”
        // 联表查询，
        // 获取套料图状态为2或3、
        // 是否自动分拣钢板为1，
        // 套料图工件状态为2，是否自动分拣工件为1，工件尺寸类型与端拾器关系表状态为1、工位表状态为1钢板工件列表。
        List<Map<String, Object>> casingPartInfo = casingService.casingNeedPrePartInfo(casing_model, task_no, stationL1);
        int stationType_1701 = Global.stationType_1701;
        //②　遍历第步获取的工件列表，获取需分拣的套料图工件列表，逻辑如下：
        if(!"0".equals(stationService.getParam("coding_mode"))){
            for (int i = 0; i < casingPartInfo.size(); i++) {
                Map<String, Object> map = casingPartInfo.get(i);
                //如果列表中工件对应的“打码失败分拣码盘要求”为0（不分拣），
                // 则从标准工件列表中删除“打码位置配置状态”不为2的工件，得到的列表为需分拣的工件列表。
                String coding_failed_demand = StringUtils.getStringValue(map.get("coding_failed_demand"));
                if (stationByNo.getStationType() != stationType_1701) {
                    if ("0".equals(coding_failed_demand)) {
                        String coding_status = StringUtils.getStringValue(map.get("standard_parts_coding_status"));
                        String steel_part_coding_status = StringUtils.getStringValue(map.get("coding_status"));
                        *//*钢板工件和标准工件都成功或者都无需配置的下发*//*
                        if ("1".equals(coding_status) || "1".equals(steel_part_coding_status)) {
                            casingPartInfo.remove(i);
                            i--;
                        }
                    }
                }
                //如果列表中工件对应的“打码失败分拣码盘要求”不为0时，
                // 则第获取的工件列表为需分拣工件列表。
            }
        }

        //根据第（2）步获取的需分拣的套料图工件列表，插入“托盘预分配工件实时表”记录
        //从“托盘预分配工件实时表”中清理指定钢板数量的数据。
        // 查询“托盘预分配工件实时表”中数据，按“创建时间”正序排序，
        // 如果查询的任务数量大于等于缓存中的“钢板缓存数量（steel_caching_number）”时，
        // 需要删除时间最早任务,“码盘工位码盘状态”不为“1（码盘成功）”对应的工件信息。
        //第一步时查询到当前需要删除的任务

        *//**
     * 2023 12 16 一次设计调整修改
     * 2023 12 18 二次设计调整修改
     * 2023 12 19 三次设计调整修改
     * 设计修改后的逻辑
     * （4）根据第（2）步获取的需分拣的套料图工件列表，插入“托盘预分配工件实时表”记录。
     * 	从“托盘预分配工件实时表”中清理指定钢板数量的数据。查询“托盘预分配工件实时表”中数据，按“创建时间”正序排序，
     * 如果查询的任务数量大于等于缓存中的“钢板缓存数量（steel_caching_number）”时，
     * 首先需要将最早任务数据从“托盘预分配工件实时表”拷贝到“托盘预分配工件历史表”中(实时表只存“钢板缓存数量”对于的钢板，包含当前钢板)，
     * 最后需要删除时间最早任务,“码盘工位码盘状态”不为“1（码盘成功）”对应的工件信息。
     * 注意：
     * 如果通过任务重置，“托盘预分配工件历史表”有的任务数据，“托盘预分配工件实时表”也存在同任务的的数据，需要从“托盘预分配工件历史表”删除同任务同工件序号的数据。
     * 从“托盘预分配工件实时表”迁移到“托盘预分配工件历史表”只迁移“码盘工位码盘状态”不为“1（码盘成功）”对应的工件信息
     /*------------------------------以下为修改过的代码--------------------------------*//*
        //log.debug(logService.formatMap("验证task_no = "+task_no,"XTJK",null,null));
        if (StringUtils.isNotEmpty(task_no)) {
            //log.debug(logService.formatMap("task_no不为空","XTJK",null,null));
            List<PalletPreAllocatePartRealtimes> preAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findByTaskNo(task_no);
            List<String> taskNoList = palletPreAllocatePartRealtimesService.findTaskNoByTime(Integer.parseInt(steelCachingNumber));//任务编号列表，分组，按时间倒序，包含除本次钢板外的另外时间最新的钢板
            taskNoList.add(task_no);
            List<PalletPreAllocatePartRealtimes> preAllocatePartRealtimesListAll = palletPreAllocatePartRealtimesService.findDataByTime(task_no);//预分配实时表所有数据,(不包括当前钢板)，按时间倒序排序
            //log.debug(logService.formatMap("排除前","XTJK",null,null));
            List<PalletPreAllocatePartHistories> palletPreAllocatePartHistoriesList = palletPreAllocatePartHistoriesService.findListByField("task_no", task_no);
            if (palletPreAllocatePartHistoriesList.size() > 0){//如果历史表中存在当前钢板，则删除历史表中该钢板的全部数据
                palletPreAllocatePartHistoriesService.deleteTaskNo(task_no);
            }
            for (int i = 0;i<preAllocatePartRealtimesListAll.size();i++){
                //log.debug(logService.formatMap("排除中111","XTJK",null,null));
                String taskNo = preAllocatePartRealtimesListAll.get(i).getTask_no();
                int sort_number = preAllocatePartRealtimesListAll.get(i).getSort_number();
                PalletPreAllocatePartHistories preAllocatePartHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(taskNo, sort_number);
                //PalletPreAllocatePartHistories preAllocatePartHistories = palletPreAllocatePartHistoriesService.findByField("task_no", taskNo);
                if (preAllocatePartHistories != null){
                    //log.debug(logService.formatMap("排除","XTJK",null,null));
                    palletPreAllocatePartHistoriesService.deleteByTaskNo(taskNo,sort_number);
                }
            }
            for (int i = 0;i<preAllocatePartRealtimesList.size();i++){
                //log.debug(logService.formatMap("排除中222","XTJK",null,null));
                String taskNo = preAllocatePartRealtimesList.get(i).getTask_no();
                int sort_number = preAllocatePartRealtimesList.get(i).getSort_number();
                PalletPreAllocatePartHistories preAllocatePartHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(taskNo, sort_number);
                //PalletPreAllocatePartHistories preAllocatePartHistories = palletPreAllocatePartHistoriesService.findByField("task_no", taskNo);
                if (preAllocatePartHistories != null){
                    //log.debug(logService.formatMap("排除","XTJK",null,null));
                    palletPreAllocatePartHistoriesService.deleteByTaskNo(taskNo,sort_number);
                }
            }
            *//*for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : preAllocatePartRealtimesList) {
                String taskNo = palletPreAllocatePartRealtimes.getTask_no();
                int sort_number = palletPreAllocatePartRealtimes.getSort_number();
                PalletPreAllocatePartHistories preAllocatePartHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(taskNo, sort_number);
                if (preAllocatePartHistories != null){
                    palletPreAllocatePartHistoriesService.delete(preAllocatePartHistories.getId());
                }
            }*//*
            //if (preAllocatePartRealtimesList.size()!=0){
            //log.debug(logService.formatMap("排除成功","XTJK",null,null));
            if (preAllocatePartRealtimesListAll.size()!=0){
                //log.debug(logService.formatMap("进入了迁移逻辑","XTJK",null,null));
                for (int i = 0;i<preAllocatePartRealtimesListAll.size();i++){
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = preAllocatePartRealtimesListAll.get(i);
                    String taskNo = palletPreAllocatePartRealtimes.getTask_no();
                    if (!taskNoList.contains(taskNo)){//不在taskNoList当中意味着数据为要被迁移的数据
                        PalletPreAllocatePartHistories palletPreAllocatePartHistories = new PalletPreAllocatePartHistories();
                        try {
                            Integer stack_status = preAllocatePartRealtimesListAll.get(i).getStack_status();
                            if (stack_status != 1){//码盘成功的不会被迁移
                                //log.debug(logService.formatMap("进入了迁移逻辑2222","XTJK",null,null));
                                BeanUtils.copyProperties(palletPreAllocatePartRealtimes,palletPreAllocatePartHistories);
                                palletPreAllocatePartHistoriesService.save(palletPreAllocatePartHistories);
                            }
                        }catch (Exception e){
                            HashMap<String, Object> map = new HashMap<>();
                            map.put("ERROR",e.getStackTrace());
                            String message = e.getMessage();
                            //log.debug(logService.formatMap("排除","XTJK",message,map));
                            e.printStackTrace();
                        }
                    }
                }
            }else {
                log.debug(logService.formatMap("需分拣的套料图工件列表为空",stationL1,null,new HashMap<>()));
            }
            //log.debug(logService.formatMap("经过了保存逻辑","XTJK",null,null));
            ArrayList<Object> arrayList = new ArrayList<>();
            //int count = 0;
            for (PalletPreAllocatePartRealtimes partRealtimes : preAllocatePartRealtimesListAll) {
                //log.debug(logService.formatMap("进入了删除逻辑","XTJK",null,null));
                Integer stack_status = partRealtimes.getStack_status();
                String taskNo = partRealtimes.getTask_no();
                if (!taskNoList.contains(taskNo)){
                    if (stack_status != 1) {
                        //log.debug(logService.formatMap("进入了删除逻辑2222","XTJK",null,null));
                        palletPreAllocatePartRealtimesService.delete(partRealtimes.getId());
                        arrayList.add(partRealtimes);
                    }
                }
            }
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除时间最早任务,“码盘工位码盘状态”不为“1（码盘成功）”对应的工件信息" + steelCachingNumber, stationL1,
                    JSON.toJSONString(arrayList), null));
        }


        List<PalletPreAllocatePartRealtimes> partRealtimesList = palletPreAllocatePartRealtimesService.findByTaskNo(task_no);
        for (Map<String, Object> map : casingPartInfo) {
            String partModel = StringUtils.getStringValue(map.get("part_model"));
            int grab_type = StringUtils.getIntegerValue(map.get("grab_type"));
            int sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
            String part_sn = StringUtils.getStringValue(map.get("part_sn"));
            String plain_code_content = StringUtils.getStringValue(map.get("plain_code_content1"));
            String graph_code_content = StringUtils.getStringValue(map.get("graph_code_content1"));
            Integer size_type_no = StringUtils.getIntegerValue(map.get("size_type_no"));
            String casing_part_id = StringUtils.getStringValue(map.get("id"));
            String part_no = StringUtils.getStringValue(map.get("part_sn"));
            String part_flow = StringUtils.getStringValue(map.get("part_flow"));
            //组织数据插入“托盘预分配工件实时表”。根据任务编号，套料图型号和工件序号从“托盘预分配工件实时表”查询该工件信息是否存在，如果不存在，
//            PalletPreAllocatePartRealtimes partRealtimes = palletPreAllocatePartRealtimesService.findByTaskNoAndCasingModelAndSortNo(task_no, casing_model, sort_number,0);
            boolean isNeedInsert = true;
            PalletPreAllocatePartRealtimes partRealtimesTemp = null;
            for (PalletPreAllocatePartRealtimes partRealtimes : partRealtimesList) {
                int status = partRealtimes.getStatus();
                int sortNumber = partRealtimes.getSort_number();
                if (sortNumber == sort_number) {
                    isNeedInsert = false;
                    if (status == 0 || status == 6) {
                        partRealtimesTemp = partRealtimes;
                    }
                    break;
                }
            }
            int autoSorting = StringUtils.getIntegerValue(map.get("autosorting"));
            if (autoSorting != 1) {
                isNeedInsert = false;
            }
            if (isNeedInsert) {
                // 则组织数据插入到“托盘预分配工件实时表”其中缓存工位插入的列为：
                // 任务编号、图纸型号、工件型号、工件序号、工件SN、打码内容,工件尺寸类型编号、套料图工件ID。
                //返回值。执行过程没有出现异常返回true,否则返回false。
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
                palletPreAllocatePartRealtimes.setTask_no(task_no);
                palletPreAllocatePartRealtimes.setCasing_model(casing_model);
                palletPreAllocatePartRealtimes.setPart_model(partModel);
                palletPreAllocatePartRealtimes.setPart_no(part_sn);
                palletPreAllocatePartRealtimes.setSort_number(sort_number);
                palletPreAllocatePartRealtimes.setPlain_code_content(plain_code_content);
                palletPreAllocatePartRealtimes.setGraph_code_content(graph_code_content);
                palletPreAllocatePartRealtimes.setSize_type_no(size_type_no);
                palletPreAllocatePartRealtimes.setCasing_part_id(casing_part_id);
                palletPreAllocatePartRealtimes.setGrab_type(grab_type);
                palletPreAllocatePartRealtimes.setPart_flow(part_flow);
                palletPreAllocatePartRealtimes.setPart_no(part_no);
//                palletPreAllocatePartRealtimes.setStation_no(stationL2);
                palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                returnList.add(palletPreAllocatePartRealtimes);
            } else {
                if (partRealtimesTemp != null) {
                    returnList.add(partRealtimesTemp);
                }

            }

        }

        // 根据 field 字段去重
        returnList = new ArrayList<>(returnList.stream()
                .collect(Collectors.toMap(PalletPreAllocatePartRealtimes::getId, bean -> bean, (existingValue, newValue) -> existingValue))
                .values());
        return returnList;
//        //TODO 等待完善
//        try{
//           return returnList;
//        }catch (Exception e){
//            return returnList;
//        }

    }*/


    /**
     * 插入托盘预分配工件实时表的公共方法(新)
     *
     * @param task_no      任务编号
     * @param casing_model 套料图型号
     * @param stationNo    停靠位/钢板预处理
     * @return
     */
    public void insertPalletPreAllocatePartRealtimes(Tasks task, String casing_model, String stationNo) {
        String task_no = task.getTask_no();
        String task_group_no = task.getTask_group_no();
        Station stationByNo = stationService.getStationByNo(stationNo);
        String stationNoL1 = StringUtils.isEmpty(stationByNo.getStationNoL1()) ? stationNo : stationByNo.getStationNoL1();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("casing_model", casing_model);
        keyFieldsMap.put("station_no2", stationNo);
        LinkedHashMap<String, Object> requestMap = new LinkedHashMap<>(keyFieldsMap);

        List<TaskParts> taskPartsList = receiveTaskPartsService.findListByField("task_id", task.getId());

        log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--方法开始", stationNoL1, JSON.toJSONString(requestMap), keyFieldsMap));
        try {
            //（1）声明“任务工件列表”变量。 根据套料图型号从“套料图表（casings）”、“套料图工件表（casing_parts）”、“标准工件表（standard_parts）”联表查询，
            // 获取“任务工件列表”。联表条件：“套料图工件表（casing_parts）”的“工件型号”为“标准工件表（standard_parts）”的“工件型号”。
            List<Map<String, Object>> casingPartList = casingPartService.getCasingPartInfo2(casing_model, task_no);
            if (casingPartList.isEmpty()) {
                log.debug(logService.formatMap("【中控子系统【接收分拣任务开始信号】插入预分配实时基础数据 方法结束,根据套料图型号从“套料图表（casings）”、“套料图工件表（casing_parts）”联表查询，获取“任务工件列表”为空", stationNoL1, JSON.toJSONString(requestMap), keyFieldsMap));
                return;
            }
            //增加标准工件的长和宽
            List<StandardParts> standardPartsList = standardPartsDao.getByCasingId(casing_model);
            Map<String, StandardParts> standardPartsMap = new HashMap<>();
            for (StandardParts standardParts : standardPartsList) {
                String upperCase = standardParts.getPart_model().toUpperCase();
                standardPartsMap.put(upperCase, standardParts);
            }

            //（2）判断“托盘预分配工件实时表”表中是否存在当前任务工件信息。
            //①　获取“已存在工件列表”。根据入参的任务编号，从“托盘预分配工件实时表”中查询“任务工件列表”。
            List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findByTaskNo(task_no);
            Casings casings = casingService.findByID(casing_model);
            int autoSorting = casings.getAuto_sorting();

            //（3）修改“钢板就位列表”中当前任务编号数据的“开始时间”为当前时间。
            steelRealTimesService.updateBeginTime(task_no);

            if (!palletPreAllocatePartRealtimesList.isEmpty()) {
                //②　获取“已经分拣成功的工件列表”。根据任务编号，通过“分拣结果基础表”，
                // “分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，获取分拣状态为“5（分拣码盘成功）”的工件列表。
                //判断工位是否是人工分拣工位
                boolean isManualSortingType = stationByNo.getIsManualSortingType();
                List<Map<String, Object>> partList = new ArrayList<>();
                if (isManualSortingType) {
                    //如果是人工分拣工位就查询分拣状态为5
                    partList = sortingResultsService.findPartList(task_no);
                } else {
                    //否则查询分拣状态不是 98 ，99 的工件
                    partList = sortingResultsService.findPartListNot9899(task_no);
                }

                //③　如果“任务工件列表”存在数据，判断工件数据是否都在“托盘预分配工件实时表”中，如果都在，结束处理，如果缺少工件，
                // 将缺少的工件并不在“已经分拣成功的工件列表”的工件补到“托盘预分配工件实时表”，在结束处理。
                Map<String, Object> palletPreAllocatePartRealtimesMap = new HashMap<String, Object>();
                for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : palletPreAllocatePartRealtimesList) {
                    String casingModel = palletPreAllocatePartRealtimes.getCasing_model();
                    int sort_number = palletPreAllocatePartRealtimes.getSort_number();
                    palletPreAllocatePartRealtimesMap.put(casingModel + "@@" + sort_number, palletPreAllocatePartRealtimes);
                }
                Map<String, Object> partListMap = new HashMap<String, Object>();
                for (Map<String, Object> part : partList) {
                    String casingModel = StringUtils.getStringValue(part.get("casing_model"));
                    String sort_number = StringUtils.getStringValue(part.get("sort_number"));
                    partListMap.put(casingModel + "@@" + sort_number, part);
                }
                for (int i = 0; i < casingPartList.size(); i++) {
                    Map<String, Object> casingPart = casingPartList.get(i);
                    int sortNumber = StringUtils.getIntegerValue(casingPart.get("sort_number"));
                    String partModel = StringUtils.getStringValue(casingPart.get("part_model"));
                    Double coreXBasePart = StringUtils.getDoubleValue(casingPart.get("cxbp"));//基于工件左上角重心X坐标
                    Double coreYBasePart = StringUtils.getDoubleValue(casingPart.get("cybp"));//基于工件左上角重心Y坐标

                    String joint_grab_no = "";
                    double partWeight = 0.0;
                    double partThickness = 0.0;
                    for (TaskParts taskParts : taskPartsList) {
                        int partSortNumber = taskParts.getSort_number();
                        String jointGrabNo = taskParts.getJoint_grab_no();
                        if (sortNumber == partSortNumber) {
                            joint_grab_no = jointGrabNo;
                            partWeight = taskParts.getPart_weight();
                            partThickness = taskParts.getPart_thickness();
                            break;
                        }
                    }

                    boolean isExist = palletPreAllocatePartRealtimesMap.get(casing_model + "@@" + sortNumber) != null;
                    if (!isExist) {
                        isExist = partListMap.get(casing_model + "@@" + sortNumber) != null;
                    }
                    if (!isExist) {
                        savePalletPreAllocatePartRealtimes(task, casingPart, casings, stationByNo, standardPartsMap, joint_grab_no, coreXBasePart, coreYBasePart, partWeight, partThickness);
                    }
                }
                return;
            }


            //（3）获取“钢板就位列表”。查询“钢板信息实时表”中的数据，根据“开始时间”正序排序的记录数据
            List<Map<String, Object>> steelRealTimeList = steelRealTimesService.findData();
            //（4）更新“钢板信息实时表”。
            //	从“钢板信息实时表”中清理指定钢板数量的数据。
            //a.如果“钢板就位列表”数量大于等于缓存中的“钢板缓存数量（steel_caching_number）”时，
            // 获取最早记录（第一条数据）的任务编号。首先根据任务编号更新“生产任务表”中“任务状态”位“3（已完成任务）”，
            // 然后根据任务编号从“钢板信息实时表”删除对应数据。
            String steelCachingNumber = stationService.getParam("steel_caching_number");//钢板缓存数量

            //首先对“钢板就位列表”进行初步处理，将没有“生产任务编号”、通过“生产任务编号”获取不到任务、获取到生产任务的二级工位为空的数据删除掉
            //将“钢板就位列表”按照生产任务的二级工位编号放到Map的不同key下，确定不同产线有多少就绪的钢板（不同产线，工位编号的开头字母不相同）
            LinkedHashMap<String, Object> deleteSteelRealTimekeyFieldsMap = new LinkedHashMap<>();
            Map<String, List<Map<String, Object>>> productionLineSteelRealTimeMap = new HashMap<>();
            for (Map<String, Object> map : steelRealTimeList) {
                deleteSteelRealTimekeyFieldsMap = new LinkedHashMap<>();
                String srtTaskNo = StringUtils.getStringValue(map.get("task_no"));
                if (StringUtils.isEmpty(srtTaskNo)) {
                    String srtId = StringUtils.getStringValue(map.get("id"));
                    steelRealTimesService.delete(srtId);
                    log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除任务编号为空的钢板记录", stationNoL1,
                            deleteSteelRealTimekeyFieldsMap));
                    continue;
                }
                Tasks srtTasks = receiveTaskService.findByField("task_no", srtTaskNo);
                if (srtTasks == null) {
                    deleteSteelRealTimekeyFieldsMap.put("removeTaskNo", srtTaskNo);
                    String srtId = StringUtils.getStringValue(map.get("id"));
                    steelRealTimesService.delete(srtId);
                    unSortPartsTempService.deleteByTaskNo(srtTaskNo);
                    log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除获取的生产任务为空的钢板记录", stationNoL1,
                            deleteSteelRealTimekeyFieldsMap));
                    continue;
                }
                String srtStationNo = srtTasks.getStation_no();
                if (StringUtils.isEmpty(srtStationNo)) {
                    deleteSteelRealTimekeyFieldsMap.put("removeTaskNo", srtTaskNo);
                    String srtId = StringUtils.getStringValue(map.get("id"));
                    steelRealTimesService.delete(srtId);
                    unSortPartsTempService.deleteByTaskNo(srtTaskNo);
                    log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除获取的生产任务的二级工位编号为空的钢板记录", stationNoL1,
                            deleteSteelRealTimekeyFieldsMap));
                    continue;
                }
                List<Map<String, Object>> subSteelRealTimeList = null;
                //获取srtStationNo的第一个字母
                String firstLetter = srtStationNo.substring(0, 1);
                if (productionLineSteelRealTimeMap.containsKey(firstLetter)) {
                    subSteelRealTimeList = productionLineSteelRealTimeMap.get(firstLetter);
                } else {
                    subSteelRealTimeList = new ArrayList<>();
                }
                subSteelRealTimeList.add(map);
                productionLineSteelRealTimeMap.put(firstLetter, subSteelRealTimeList);
            }
            //遍历“产线钢板就位列表计划”（productionLineSteelRealTimeMap）
            for (Map.Entry<String, List<Map<String, Object>>> entry : productionLineSteelRealTimeMap.entrySet()) {
                deleteSteelRealTimekeyFieldsMap = new LinkedHashMap<>();
                List<Map<String, Object>> subSteelRealTimeList = entry.getValue();
                if (subSteelRealTimeList.size() >= Integer.parseInt(steelCachingNumber)) {
                    //获取“产线钢板就位列表计划”中的第一个元素（Map）
                    Map<String, Object> firstMap = subSteelRealTimeList.get(0);
                    String firstTaskNo = StringUtils.getStringValue(firstMap.get("task_no"));
                    Tasks firstTasks = receiveTaskService.findByField("task_no", firstTaskNo);
                    if (2 == firstTasks.getTask_status() || 3 == firstTasks.getTask_status() || 98 == firstTasks.getTask_status() || 99 == firstTasks.getTask_status()) {
                        deleteSteelRealTimekeyFieldsMap.put("removeTaskNo", firstTaskNo);
                        deleteSteelRealTimekeyFieldsMap.put("taskStationNo2", firstTasks.getStation_no());
                        deleteSteelRealTimekeyFieldsMap.put("taskStatus", firstTasks.getTask_status());
                        String firstId = StringUtils.getStringValue(firstMap.get("id"));
                        steelRealTimesService.delete(firstId);
                        unSortPartsTempService.deleteByTaskNo(firstTaskNo);
                        log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除时间最早的钢板记录-钢板缓存数为：" + steelCachingNumber, stationNoL1,
                                JSON.toJSONString(subSteelRealTimeList), deleteSteelRealTimekeyFieldsMap));
                    }

                }
            }
            steelRealTimesService.flush();
            //	组织数据插入“钢板信息实时表”。根据入参任务编号从“钢板信息实时表”查询数据是否存在，如果不存在则插入“钢板信息实时表”，其中开始时间为当前系统时间，状态为0（未分拣）。
            SteelRealTimes steelRealTimes = steelRealTimesService.findByField("task_no", task_no);
            Date date = new Date();
            if (steelRealTimes == null || steelRealTimes.getId() == null) {
                steelRealTimes = new SteelRealTimes();
                steelRealTimes.setBegin_time(date);
                steelRealTimes.setStatus(0);
                steelRealTimes.setTask_no(task_no);
                steelRealTimes.setId(UUIDGenerator.getUUID());
            } else {
                steelRealTimes.setBegin_time(date);
                steelRealTimes.setStatus(0);
                steelRealTimes.setTask_no(task_no);
            }
            steelRealTimesService.save(steelRealTimes);
            //（5）获取“人工已分拣工件列表”。
            //获取请求URL。
            // 传入“1124”，调用“调取缓存数据通用方法”获取URL,
            // 如果没有接口URL地址无需请求，则“已人工分拣工件列表”为空，
            // 如果有接口URL，则通过URL调用“获取其它系统已人工分拣列表”接口，
            // 将获取到的列表赋值给“人工已分拣工件列表”。如果请求异常，记录错误日志，“已人工分拣工件列表”设置为空。
            String url = stationService.getInterfaceUrl("1124");
            JSONArray manual_sorted_part_list = null;
            if (StringUtils.isNotEmpty(url)) {
                IicpRequestBody requestBody = new IicpRequestBody();
                requestBody.setRequest_code(UUIDGenerator.getUUID());
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("task_no", task_no);
                requestBody.setRequest_data(linkedHashMap);
                requestBody.setRequest_name("获取已人工分拣的工件列表");
                requestBody.setRequest_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
                LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
                logMap.put("url", url);
                IicpResponseBody iicpResponseBody = casingService.sendMESReportPost(url, requestBody, "1124");
                log.debug(logService.formatMap("向中控子系统成功发送【获取人工分拣列表信号】获取中控返回信息", stationNoL1,
                        JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), logMap));

                String logMsg = "";
                if (iicpResponseBody.getResponse_result().equals("0")) {
                    Object response_data = iicpResponseBody.getResponse_data();
                    JSONObject jsonObject = JSONObject.parseObject(response_data.toString());
                    manual_sorted_part_list = jsonObject.getJSONArray("part_list");//TODO 待确定

                    if (manual_sorted_part_list != null && manual_sorted_part_list.size() > 0) {

                        log.info(logService.formatMap("向中控子系统成功发送【获取人工分拣列表信号】", stationNoL1,
                                JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), logMap));

                    } else {

                        log.info(logService.formatMap("向中控子系统成功发送【获取人工分拣列表信号】列表为空", stationNoL1,
                                JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), logMap));
                    }

                } else {
                    logMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody, url));
                    log.error(logService.formatMap("向中控子系统发送【获取人工分拣列表信号】通信失败", stationNoL1,
                            JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + ("404".equals(iicpResponseBody.getResponse_result()) ? (String) iicpResponseBody.getResponse_data() : JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), logMap));
                }
            } else {
                log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--获取接口URL失败，已人工分拣工件列表为空", stationNoL1, JSON.toJSONString(requestMap), keyFieldsMap));
            }
            //（6）处理“任务工件列表”工件。
            //如果“已人工分拣工件列表”不为空，则从“任务工件列表”中排除“外部工件型号”为“人工已分拣工件列表”中对应的工件型号的数据。
            if (manual_sorted_part_list != null && !manual_sorted_part_list.isEmpty()) {
                Map<String, Integer> partRemovalMap = new HashMap<>();
                for (int i = 0; i < manual_sorted_part_list.size(); i++) {
                    JSONObject jsonObject = manual_sorted_part_list.getJSONObject(i);
                    String partModel = jsonObject.getString("part_model");
                    int part_num = jsonObject.getIntValue("part_num");
                    partRemovalMap.merge(partModel, part_num, Integer::sum);
                }

                Iterator<Map<String, Object>> iterator = casingPartList.iterator();
                while (iterator.hasNext()) {
                    Map<String, Object> casingPart = iterator.next();
                    String part_model = StringUtils.getStringValue(casingPart.get("part_model"));
                    if (partRemovalMap.containsKey(part_model) && partRemovalMap.get(part_model) > 0) {
                        partRemovalMap.put(part_model, partRemovalMap.get(part_model) - 1);
                        iterator.remove();
                    }
                }
            }
            //（7）处理“托盘预分配工件实时表”数据。
            steelRealTimeList = steelRealTimesService.findData();
            //①　从“托盘预分配工件实时表”中清理指定钢板数量的数据。
            //	将“托盘预分配工件实时表”中任务编号不在“钢板就位列表”，并且“码盘工位码盘状态”不为“1（码盘成功）”的工件数据拷贝到“托盘预分配工件历史表”。注：用一个insert select SQL语句迁移。
            StringBuilder realtime_task_nos = new StringBuilder();
            for (Map<String, Object> map : steelRealTimeList) {
                String value = StringUtils.getStringValue(map.get("task_no"));
                realtime_task_nos.append("'").append(value).append("'");

                if (!map.equals(steelRealTimeList.get(steelRealTimeList.size() - 1))) {
                    realtime_task_nos.append(",");
                }
            }

            String INSERT_SQL = "INSERT INTO pallet_pre_allocate_part_histories " +
                    "(id,entity_createdate,entity_createuser,entity_modifydate,entity_modifyuser,version,allocated,casing_model,casing_part_id,code_status,grab_type,grab_x_steel,grab_y_steel,graph_code_content,insert_time,pallet_no,pallet_position_no,pallet_pre_stack_part_id,part_flow,part_group_name,part_model,part_no,plain_code_content,pvc_box_no,request_id,size_type_no,sort_number,sort_order_num,sort_station,sorted_ever,stack_order_num,stack_station,stack_status,start_position,station_no,status,task_no,part_thickness,part_weight,core_x_base_part,core_y_base_part,task_group_no) " +
                    "SELECT " +
                    " id,entity_createdate,entity_createuser,entity_modifydate,entity_modifyuser,version,allocated,casing_model,casing_part_id,code_status,grab_type,grab_x_steel,grab_y_steel,graph_code_content,insert_time,pallet_no,pallet_position_no,pallet_pre_stack_part_id,part_flow,part_group_name,part_model,part_no,plain_code_content,pvc_box_no,request_id,size_type_no,sort_number,sort_order_num,sort_station,sorted_ever,stack_order_num,stack_station,stack_status,start_position,station_no,status,task_no,part_thickness,part_weight,core_x_base_part,core_y_base_part,task_group_no " +
                    "FROM pallet_pre_allocate_part_realtimes WHERE task_no not in (" + realtime_task_nos.toString() + ") and stack_status<>1";
            palletPreAllocatePartRealtimesService.execteSql(INSERT_SQL, null);
            requestMap.put("INSERT_SQL", INSERT_SQL);
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--复制数据到历史表", stationNoL1, JSON.toJSONString(requestMap), keyFieldsMap));

            //	将“托盘预分配工件实时表”中任务编号不在“钢板就位列表”，并且“码盘工位码盘状态”不为“1（码盘成功）”的工件数据从“托盘预分配工件实时表”删除。注：用一个delete SQL语句删除。
            String DELETE_SQL = "DELETE FROM pallet_pre_allocate_part_realtimes WHERE task_no not in (" + realtime_task_nos.toString() + ") and stack_status<>1 ";
            palletPreAllocatePartRealtimesService.execteSql(DELETE_SQL, null);
            requestMap.put("DELETE_SQL", DELETE_SQL);
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--删除数据", stationNoL1, JSON.toJSONString(requestMap), keyFieldsMap));
            //②　遍历“任务工件列表”，将每个工件都执行以下逻辑：
            for (Map<String, Object> casingPart : casingPartList) {

                int sortNumber = StringUtils.getIntegerValue(casingPart.get("sort_number"));
                Double coreXBasePart = StringUtils.getDoubleValue(casingPart.get("cxbp"));//基于工件左上角重心X坐标
                Double coreYBasePart = StringUtils.getDoubleValue(casingPart.get("cybp"));//基于工件左上角重心Y坐标

                String joint_grab_no = "";
                double partWeight = 0.0;
                double partThickness = 0.0;
                for (TaskParts taskParts : taskPartsList) {
                    int partSortNumber = taskParts.getSort_number();
                    String jointGrabNo = taskParts.getJoint_grab_no();
                    if (sortNumber == partSortNumber) {
                        joint_grab_no = jointGrabNo;
                        partWeight = taskParts.getPart_weight();
                        partThickness = taskParts.getPart_thickness();
                        break;
                    }
                }
                savePalletPreAllocatePartRealtimes(task, casingPart, casings, stationByNo, standardPartsMap, joint_grab_no,coreXBasePart,coreYBasePart,partWeight,partThickness);
            }
            //（8）获取二级工位信息。根据停靠位调用“BaseService”类中的“getStationByNo”方法。
            //（9）将配磁失败和无需分拣的工件插入到“分拣结果基础表”、
            // “分拣结果工位记录表”和“分拣/码盘结果工件记录表”。
            // 如果二级工位信息中的“是否存在已启用的人工分拣工位”属性为“false”，执行以下逻辑：
            //TODO 这个字段还未更新
            boolean existManualSorting = stationByNo.getExistManualSorting();
            //①　插入“分拣结果基础表”。其中任务编号为入参任务编号，套料图型号为入参套料图型号。
            if (!existManualSorting) {

                SortingResults sortingResults = sortingResultsService.findByField("task_no", task_no);
                if (sortingResults == null) {
                    sortingResults = new SortingResults();
                }
                sortingResults.setTask_no(task_no);

                sortingResults.setCasing_model(casing_model);
                sortingResults.setTask_group_no(task_no);
                sortingResultsService.save(sortingResults);
                String sortingResultsId = sortingResults.getId();
                //②　插入“分拣结果工位记录表”。其中分拣结果基础ID为上一步的id，分拣工位编号为“A61000”，停靠位为“A61A00”，开始时间为当前系统时间，结束时间为当前系统时间。
                SortingResultStations sortingResultStations = sortingResultStationsService.findByStationAndSortingId("A61A00", sortingResultsId);
                if (sortingResultStations == null) {
                    sortingResultStations = new SortingResultStations();
                }
                sortingResultStations.setSorting_results_id(sortingResultsId);
                sortingResultStations.setStation_no("A61000");
                sortingResultStations.setStation_no2("A61A00");
                sortingResultStations.setStart_time(date);
                sortingResultStations.setEnd_time(date);
                sortingResultStationsService.save(sortingResultStations);
                String sortingResultStationsId = sortingResultStations.getId();
                //③　插入“分拣/码盘结果工件记录表”。遍历“任务工件列表”，对每个“端拾器配置状态”不为“2（配置成功）”的工件都执行以下逻辑：
                //插入“分拣/码盘结果工件记录表”。其中分拣工位编号设置为“A61000”，停靠位设置为“A61A00”，
                // 开始时间设置为当前系统时间，结束时间设置为当前系统时间，分拣状态（端拾器状态为“1配置失败”，则设置分拣状态为“10配置端拾器失败”，否则设置为“11无需分拣”）。
                for (Map<String, Object> casingPart : casingPartList) {
                    SortingResultParts sortingResultParts = new SortingResultParts();
                    String part_model = StringUtils.getStringValue(casingPart.get("part_model"));
                    String size_type_id = StringUtils.getStringValue(casingPart.get("size_type_id"));
                    Integer sort_number = StringUtils.getIntegerValue(casingPart.get("sort_number"));
                    Integer size_type_no = StringUtils.getIntegerValue(casingPart.get("size_type_no"));
                    int sucker_status = StringUtils.getIntegerValue(casingPart.get("sucker_status"));
                    if (sucker_status != 2) {
                        sortingResultParts.setStation_no("A61000");
                        sortingResultParts.setStation_no2("A61A00");
                        sortingResultParts.setTask_no(task_no);
                        sortingResultParts.setStart_time(date);
                        sortingResultParts.setEnd_time(date);
                        sortingResultParts.setPart_model(part_model);
                        sortingResultParts.setSort_number(sort_number);
                        sortingResultParts.setSize_type_id(size_type_id);
                        sortingResultParts.setSize_type_no(size_type_no);
                        sortingResultParts.setSorting_result_station_id(sortingResultStationsId);
                        if (sucker_status == 1) {
                            sortingResultParts.setSorted_state(10);
                        } else {
                            sortingResultParts.setSorted_state(11);
                        }
                        sortingResultPartsService.save(sortingResultParts);
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            LinkedHashMap<String, Object> errorMap = new LinkedHashMap<String, Object>();
            errorMap.put("error", e.getStackTrace());
            log.error(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--处理异常", stationNoL1, JSON.toJSONString(requestMap) + JSON.toJSONString(errorMap), keyFieldsMap));

            casingService.writeLogInfo("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--处理异常", stationNoL1, JSON.toJSONString(requestMap), JSON.toJSONString(errorMap), keyFieldsMap, 2, 0l, e);

        }
        //（9）返回值。如果整个执行过程没有出现异常，从“任务工件列表”中取出当前停靠位的记录数据并返回。如果出现异常，记录错误日志，返回空列表。
        log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】插入预分配实时基础数据--方法结束", stationNoL1, JSON.toJSONString(requestMap), keyFieldsMap));
    }

    void savePalletPreAllocatePartRealtimes(Tasks task, Map<String, Object> casingPart, Casings casings, Station stationByNo, Map<String, StandardParts> standardPartsMap, String joint_grab_no
            , double coreXBasePart, double coreYBasePart, double partWeight, double partThickness) {
        String task_group_no = task.getTask_group_no();
        String task_no = task.getTask_no();

        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
        palletPreAllocatePartRealtimes.setTask_no(task_no);
        String part_model = StringUtils.getStringValue(casingPart.get("part_model"));
        String part_sn = StringUtils.getStringValue(casingPart.get("part_sn"));
        String id = StringUtils.getStringValue(casingPart.get("id"));
        String graph_code_content = StringUtils.getStringValue(casingPart.get("gr_code"));
        String plain_code_content = StringUtils.getStringValue(casingPart.get("pl_code"));
        String part_flow = StringUtils.getStringValue(casingPart.get("part_flow"));
        Integer sort_number = StringUtils.getIntegerValue(casingPart.get("sort_number"));
        BigDecimal decimal = new BigDecimal(StringUtils.getDoubleValue(casingPart.get("size_type_no")));
        Integer size_type_no = decimal.intValue();
        Integer grab_type = StringUtils.getIntegerValue(casingPart.get("grab_type"));
        Integer auto_sorting = StringUtils.getIntegerValue(casingPart.get("auto_sorting"));
        int sucker_status = StringUtils.getIntegerValue(casingPart.get("sucker_status"));
        int coding_status = StringUtils.getIntegerValue(casingPart.get("coding_status_task_sub"));
        int status = StringUtils.getIntegerValue(casingPart.get("status"));
        //获取标准工件的长和宽
        StandardParts standardParts = standardPartsMap.get(part_model.toUpperCase());
        double partLength = standardParts.getPart_length();
        double partWidth = standardParts.getPart_width();
        palletPreAllocatePartRealtimes.setPart_model(part_model);
        palletPreAllocatePartRealtimes.setTask_group_no(task_group_no);
        palletPreAllocatePartRealtimes.setPart_no(part_sn);
        palletPreAllocatePartRealtimes.setSort_number(sort_number);
        palletPreAllocatePartRealtimes.setCasing_model(casings.getCasing_model());
        palletPreAllocatePartRealtimes.setSize_type_no(size_type_no);
        palletPreAllocatePartRealtimes.setCasing_part_id(id);
        palletPreAllocatePartRealtimes.setAllocated(0);
        palletPreAllocatePartRealtimes.setGrab_type(grab_type);
        palletPreAllocatePartRealtimes.setGraph_code_content(graph_code_content);
        palletPreAllocatePartRealtimes.setPlain_code_content(plain_code_content);
        palletPreAllocatePartRealtimes.setPart_flow(part_flow);
        palletPreAllocatePartRealtimes.setCore_x_base_part(coreXBasePart);
        palletPreAllocatePartRealtimes.setCore_y_base_part(coreYBasePart);
        palletPreAllocatePartRealtimes.setPart_weight(partWeight);
        palletPreAllocatePartRealtimes.setPart_thickness(partThickness);
        //增加标准工件的长和宽
        palletPreAllocatePartRealtimes.setPart_length(partLength);
        palletPreAllocatePartRealtimes.setPart_width(partWidth);
        if (stationByNo != null && stationByNo.getIsCodingType()) {
            palletPreAllocatePartRealtimes.setStation_no(stationByNo.getStationNo());
            List<Station> allStation3sByParentId = casingService.getAllStation3sByParentId(stationByNo.getStationNo());
            if (!allStation3sByParentId.isEmpty()) {
                palletPreAllocatePartRealtimes.setSort_station(allStation3sByParentId.get(0).getStationNo());
            }
            palletPreAllocatePartRealtimes.setStatus(0);
            if (coding_status == 2) //-1 无需配置，0：配置中，1：配置失败，2：配置成功
                palletPreAllocatePartRealtimes.setCode_status(0);
        } else {
            //	如果套料图“是否自动分拣钢板”为“0（不自动分拣）”
            // 或套料图工件“是否自动分拣工件”为“0（不自动分拣）”或者套料图工件“端拾器配置状态”为“-1无需配置“，则分拣状态为“11（无需分拣）”。
            int autoSorting = casings.getAuto_sorting();
            if (autoSorting == 0 || auto_sorting == 0 || sucker_status == -1 || status != 2) {
                palletPreAllocatePartRealtimes.setStatus(11);
            } else if (sucker_status == 1) {
                //	如果套料图工件“端拾器配置状态”为“1配置失败”，则分拣状态为10（配磁失败）。
                palletPreAllocatePartRealtimes.setStatus(10);
            } else {
                //	其他，则分拣状态为“0（未分拣）”。
                palletPreAllocatePartRealtimes.setStatus(0);
            }
        }
        /**
         * 如果“停靠位实体”的“分拣策略”为“12联抓多工件多次抓取多次码放”，则“联抓编号”为空字符串。
         */
        if (stationByNo != null && stationByNo.getSortingStrategy() == 12) {
            palletPreAllocatePartRealtimes.setJoint_grab_no("");
        } else {
            palletPreAllocatePartRealtimes.setJoint_grab_no(joint_grab_no);
        }
        palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
    }

}
