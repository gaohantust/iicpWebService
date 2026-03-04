package com.tjpd.sortingMatching.ccs.startSortTask.servive;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy1;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy8;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.extension.tzfj.SortingSystemDataInterfaceTransitionController;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.*;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.pallet.PalletCommonService;
import com.tjpd.sortingMatching.ccs.plc.steelThickness.SteelThicknessService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.ccs.steelRealtimes.domain.SteelRealTimes;
import com.tjpd.sortingMatching.ccs.steelRealtimes.service.SteelRealTimesService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.SteelReadyVisionSenderService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import com.tjpd.sortingMatching.vision.finishSorting.FinishSortingService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import com.tjpd.sortingMatching.vision.startSorting.TaskAndParts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
@Transactional
public class StartSortTaskService {
    protected final static Logger log = LoggerFactory.getLogger(StartSortTaskService.class);
    private LogService logService = new LogService();
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StationService stationService;//工位表
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService; //托盘预分配工件实时表
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private NotifySteelArriveCacheStationService notifySteelArriveCacheStationService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private FinishSortingService finishSortingService;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;
    @Autowired
    private SteelThicknessService steelThicknessService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private StartSortingService startSortingService;
    @Autowired
    private SortingStrategy sortingStrategyService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private SteelRealTimesService steelRealTimesService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private SortingSystemDataInterfaceTransitionController sortingSystemDataInterfaceTransitionController;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private SortingStrategy12 sortingStrategy12;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private RecognizeSteelPositionService recognizeSteelPositionService;
    @Autowired
    private PalletCommonService palletCommonService;
    @Autowired
    private SortingStrategy8 sortingStrategy8;

    /**
     * 方法名称：commonPreProcess
     * 输入参数：
     * 生产任务列表List<Task> tasks
     * 主方法RequestBody转换后的对象 JSONObject jsonObject
     * 一级工位 stationNo
     * 关键字keyFieldsMap
     * 返回值：
     * RequestBody
     */
    public IicpResponseBody commonPreProcess(List<Tasks> tasks, JSONObject jsonObject, String stationNo, LinkedHashMap<String, Object> keyFieldsMap) {
        //(1)通过入参“RequestBody”创建ResponseBody。
        String logMsg = "";
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getDate());
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data(logMsg);
        //(2)更新“任务组编号”。如果入参“生产任务列表”不为空，并且第一条数据的“任务组编号”为空，执行以下逻辑：
        if (tasks != null && !tasks.isEmpty()) {
            String taskGroupNo = tasks.get(0).getTask_group_no();
            if (StringUtils.isEmpty(taskGroupNo)) {
                //①　遍历“生产任务列表”，设置“生产任务实体”的“任务顺序号”为当前循环索引+1。
                for (int i = 0; i < tasks.size(); i++) {
                    tasks.get(i).setTask_sort_number(i + 1);

                }
                //②　按照“生产任务编号”对入参“生产任务列表”排序。
                tasks.sort(Comparator.comparing(Tasks::getTask_no));
                //③　定义变量“任务组编号”，设置为“生产任务列表”第一条数据的“生产任务编号”+“_”+“生产任务列表”的长度。
                String task_group_no = tasks.get(0).getTask_no() + "_" + tasks.size();
                //④　遍历“生产任务列表”，更新“生产任务实体”的“任务组编号”为“任务组编号”变量，将“生产任务实体”保存到数据库中。
                for (Tasks task : tasks) {

                    task.setTask_group_no(task_group_no);
                    receiveTaskService.save(task);
                }
            }
        }

        //(3)返回ResponseBody。
        return iicpResponseBody;

    }
    /**
     * 多任务自动分拣工位钢板就位
     * 方法名称：multiTaskProcess
     * 输入参数：
     * 生产任务列表List<Task> tasks
     * 接口任务信息列表 List<Map<String,Object>>
     * 一级工位 stationNo
     * 关键字keyFieldsMap
     * 二级工位实体Station station2
     * ResponseBody
     * 返回值： 无
     */
    public void multiTaskProcess(List<Tasks> tasksList, List<Map<String, Object>> interfaceTaskInfos, AtomicReference<String> stationNo,
                                 LinkedHashMap<String, Object> keyFieldsMap, Station station2, IicpResponseBody iicpResponseBody) throws Exception {
        //方法实现逻辑：
        //(1)定义变量“任务完成集合”Map<String,Object>，“发送开始分拣集合”Map<String,钢板就位任务工件Bean>。
        Map<String, Object> taskCompleteMap = new HashMap<>();
        Map<String, TaskAndParts> sendStartSortingMap = new HashMap<>();
        //(2)遍历“接口任务信息列表”，对于每条接口任务信息执行以下逻辑：
            //①　调用“单个任务自动分拣工位钢板就位”方法。如果RequestBody的“response_result”不为“0”，结束处理。
        for (Map<String, Object> interfaceTaskInfo : interfaceTaskInfos) {
            AtomicReference<String> atomicReference = new AtomicReference<>();

            singleTaskProcess(interfaceTaskInfo, stationNo, keyFieldsMap, station2, iicpResponseBody,taskCompleteMap,sendStartSortingMap);
            if (!"0".equals(iicpResponseBody.getResponse_result())){
                return;
            }
        }
        //(3)如果“任务完成集合”的长度为“接口任务信息列表”的长度，则新启动线程，在线程中调用“反馈工位分拣/打码完成”接口。方法入参：
            //任务组编号：入参“生产任务列表”第一条数据的“任务组编号”
            //停靠工位编号：入参“二级工位实体”的“工位编号”
            //结束方式：1正常结束
        if (taskCompleteMap.size() == interfaceTaskInfos.size()){
            Tasks tasks = tasksList.get(0);
            String task_no = tasks.getTask_no();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }

                    Map map = (Map) taskCompleteMap.get(task_no);
                    String task_group_no = (String) map.get("tasks");
                    String station_no = (String) map.get("station_no");
                    String casing_model = (String) map.get("casing_model");
                    int end_type = (int) map.get("end_type");
                    sortingCompletedStationService.stationCompletionReport(task_group_no, station_no, casing_model, end_type);
                }
            }).start();
        }
        //(4)如果“发送开始分拣集合”的长度大于0，说明有需要发送startSorting的任务，执行以下逻辑：
        if (sendStartSortingMap.size() > 0) {
        //①　定义变量“发送用于抓取钢板就位延迟时间”，默认值为0。
            int sendUsedGrabDelayTime;
        //②　如果入参“二级工位实体”的“识别钢板方式”为“1先识别钢板位置再识别工件位置后多工件同时抓取”，执行以下逻辑：
            if (station2.getIdentifySteelPlateType() == 1) {
            //1)获取“识别工件位置二级工位实体”。通过入参“一级工位号”，获取当前一级工位下“工位类型”为“2302识别工件位置工位”的工位实体。
                List<Station> stationList = stationService.cloudStations(1, stationNo.get(), null, 2, 2302);
                Station station = null ;
                if (stationList != null && !stationList.isEmpty()) {
                    station = stationList.get(0);
                }

                Integer stationTypeL2 = null;
                if (station.getStationType() == 2302){
                    stationTypeL2=2302;
                }
            //4)获取“识别工件位置三级工位实体”。通过“识别工件位置二级工位实体”获取子工位实体列表，设置“识别工件位置三级工位实体”为子工位实体列表中的第一条数据。
                List<Station> stationList1 = stationService.cloudStations(1, station.getId(), null, 3, stationTypeL2);
                Station station1;
                if (stationList1 != null && !stationList1.isEmpty()) {
                    station1 = stationList1.get(0);
                } else {
                    station1 = null;
                }
            //2)获取“识别钢板工件报文列表”，调用“组织识别钢板工件报文列表”方法。入参说明： TODO
                //生产任务列表：通过入参“生产任务列表”筛选，筛选条件为“生产任务编号”在“发送开始分拣集合”的Key中。
                //二级工位实体：“识别工件位置二级工位实体”。

                List<JSONObject> jsonObjects = new ArrayList<>();
                jsonObjects = recognizeSteelPositionService.recognizeSteelPartPosition(tasksList,station2,station,station1,iicpResponseBody);
            //3)设置“发送用于抓取钢板就位延迟时间”为“识别钢板工件报文列表”第一条数据的“钢板工件信息数组”长度*200。
                sendUsedGrabDelayTime = jsonObjects.size() * 200;

                //5)获取“识别工件位置钢板就位报文发送路径”。设置为“识别工件位置三级工位实体”的“视觉报文共享文件夹根目录”+“识别工件位置三级工位实体”的“工位简称”。
                String sendUsedGrabPath = station1.getVisionShareFolder();
                if (sendUsedGrabPath.contains("{STATION_SHORT_NAME3}")){
                    sendUsedGrabPath = sendUsedGrabPath.replace("{STATION_SHORT_NAME3}",station1.getStationShortName());
                }
                if (!sendUsedGrabPath.endsWith("\\")) {
                    sendUsedGrabPath = sendUsedGrabPath + "\\";
                }
            //6)定义变量“钢板就位报文文件名前缀”。{yyyyMMddHHmmssSSS}
                SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
                String fileNamePrefix = sdfsss.format(new Date());
            //7)创建新线程，在线程中遍历“识别钢板工件报文列表”，调用视觉“发送钢板就位”。方法入参说明：
                //三级工位实体：“识别工件位置三级工位实体”
                //目标目录：“识别工件位置钢板就位报文发送路径”
                //json文件名称：“钢板就位报文文件名前缀”+“_”+当前遍历索引（固定4位，不足4位前方补0）+“_startSorting.json”


                //json文件内容：“识别钢板工件报文”
                //原始图片路径：空
                //可变长度参数：[“发送成功，等待视觉系统识别钢板工件位置”，“发送视觉识别钢板工件位置报文失败”]
                List<JSONObject> finalJsonObjects = jsonObjects;
                String finalSendUsedGrabPath = sendUsedGrabPath;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        for (int i = 0; i < finalJsonObjects.size(); i++) {
                            JSONObject json = finalJsonObjects.get(i);
                            JSONObject data = json.getJSONObject("data");
                            JSONArray steelInfo = data.getJSONArray("steel_info");
                            String fileName = fileNamePrefix + "_" + String.format("%04d", i) + "_startSorting.json";
                            keyFieldsMap.put("file",fileName);
                            keyFieldsMap.put("STATION_NO3",data.getString("robot_station"));
                            String detail = "当前工位可分拣[" +data.getJSONArray("parts").size() + "]个工件";
                            keyFieldsMap.put("DETAIL", detail);
                            keyFieldsMap.put("CASING_MODEL", steelInfo.getJSONObject(0).getString("model"));
                            keyFieldsMap.put("TASK_NO", steelInfo.getJSONObject(0).getString("steel_no"));

                            log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】开始处理", station2.getStationNoL1(), null,keyFieldsMap));
                            DefaultVisionSenderService.OperationResult send = DefaultVisionSenderService.getSender(station2.getSteelReadyBeanName(), SteelReadyVisionSenderService.class)
                                    .send(station1, finalSendUsedGrabPath, fileName, json,null,keyFieldsMap);
                            log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】完成处理", station2.getStationNoL1(), null,keyFieldsMap));

                        }
                    }
                }).start();
            } else {
                sendUsedGrabDelayTime = 0;
            }
            //③　创建新线程，在线程中执行以下逻辑：
            //1)如果入参“二级工位实体”的“分拣策略”为“8钢板就位时：考虑托盘偏载的分拣码盘”，则结束处理。
            /**
             * 1)如果入参“二级工位实体”的“分拣策略”为“8钢板就位时：考虑托盘偏载的分拣码盘”，
             * 则遍历“发送开始分拣集合”的value值（为钢板就位任务工件Bean），
             * 再遍历当前“钢板就位任务工件Bean”的“工件实体列表”，对于每个“三级分拣工位”启动单独子线程异步调用“钢板就位时：
             * 考虑托盘偏载的分拣码盘”，入参说明：当前记录的三级工位实体，托盘编号为空字符串，生产任务编号。在遍历完成后结束处理。
             */
            if (station2.getSortingStrategy() == 8) {
                for (Map.Entry<String, TaskAndParts> entry : sendStartSortingMap.entrySet()) {
                    TaskAndParts value = entry.getValue();
                    String taskNo = value.getTaskNo();
                    for (PartsOfStation3 partsOfStation3 : value.getPartsOfStation3List()) {
                        String sortingStationNo3 = partsOfStation3.getSortingStationNo3();
                        //获取三级工位实体
                        Station station = stationService.getStationByNo(sortingStationNo3);

//                        log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】开始处理", station2.getStationNoL1(), null,keyFieldsMap));
                        new Thread(() ->{
                            try {
                                Thread.sleep(1000);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                            sortingStrategy8.planPartIntoNewPallet(null, station, taskNo, iicpResponseBody);
                        }).start();
                    }
                }
                return;
            }
            //3)调用与视觉系统接口“发送钢板就位信号”方法。
            new Thread(new Runnable() {
                @Override
                public void run() {
                    //2)如果“发送用于抓取钢板就位延迟时间”大于0，则延迟“发送用于抓取钢板就位延迟时间”。
                    if (sendUsedGrabDelayTime > 0) {
                        try {
                            Thread.sleep(sendUsedGrabDelayTime);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }
                    List<TaskAndParts> collect = sendStartSortingMap.values().stream().collect(Collectors.toList());

                    startSortingService.startSorting(station2.getStationNo(), collect,"");

                }
            }).start();

        }
    }


    /**
     * @param logStationNo 一级工位
     * @param keyFieldsMap 关键字
     * @return
     */
    public Station singleTaskValidate(Map<String, Object> request_data, AtomicReference<String> logStationNo, LinkedHashMap<String, Object> keyFieldsMap, IicpResponseBody iicpResponseBody) {
//        Object[] obj = new Object[2];
        //响应数据组装
        String logMsg = "";
        //请求体数据
        String requestStr = JSON.toJSONString(request_data, SerializerFeature.WriteMapNullValue);
        //需要验证数据
        //任务号(唯一)
        String task_no = StringUtils.getStringValue(request_data.get("task_no"));
        //套料图型号
        String casing_model = StringUtils.getStringValue(request_data.get("casing_model"));
        //分拣工位号(停靠位)
        String station_no = StringUtils.getStringValue(request_data.get("station_no"));

        keyFieldsMap.put("REQUEST_ID", StringUtils.getStringValue(request_data.get("request_code")));
        keyFieldsMap.put("TASK_NO", task_no);
        keyFieldsMap.put("CASING_MODEL", casing_model);

        if (StringUtils.isNotEmpty(station_no)) {
            Station secondLayerStation = stationService.getStationByNo(station_no);
            if (secondLayerStation != null) {
                logStationNo.set(secondLayerStation.getStationNoL1());
                keyFieldsMap.put("STATION_NO2", secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName());
            }
        }



        //（2）验证“分拣工位号”是否为空。如果为空，则提示“从中控子系统【接收分拣任务开始信号】分拣工位号（station_no）不能为空”。
        if (StringUtils.isEmpty(station_no)) {
            logMsg = "从中控子系统接收【接收钢板就位】分拣工位编号（station_no）不能为空";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(9);// 0成功  1 失败// 9：二级分拣工位编号为空：(森峰)
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));

            return null;
        }
        //（5）验证“分拣工位号”是否存在。
        // 根据“分拣工位号”，
        // 调用“调取缓存数据通用方法”接口中的getIIcpCloudStation方法，
        // 从缓存中获取停靠位对应的工位，如果工位不存在，则提示“从中控子系统【接收分拣任务开始信号】分拣工位号（station_no）不存在”。
        Station station = casingService.getStationByNo(station_no);
        if (station == null) {//TODO   调用“调取缓存数据通用方法”接口中的getIIcpCloudStation方法，
            logMsg = "从中控子系统接收【接收钢板就位】分拣工位编号（station_no）不存在";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(2);// 0成功  1 失败// 2 二级分拣工位编号不正确；
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return null;

        }
        //(4)验证工位类型。如果“二级工位实体”的“工位类型”为“2302识别工件位置工位”，则提示“从中控子系统接收【接收钢板就位】分拣工位工位类型不正确”，设置“response_result”为“2”，结束处理。
        if (Global.stationType_2302 == station.getStationType()) {
            logMsg = "从中控子系统接收【接收钢板就位】分拣工位工位类型不正确";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(2);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return station;
        }
        //（6）验证分拣工位类型是否为停靠位，
        // 如果不是停靠位提示则提示“从中控子系统【接收分拣任务开始信号】分拣工位号（station_no）工位类型不是停靠位”。
//        Station station = stationService.findByField("station_no", station_no);
        int stationType = station.getStationType();
        boolean isManualSortingType = station.getIsManualSortingType();
        if (!(Global.stationType_2101 == stationType || Global.stationType_2301 == stationType ) && !isManualSortingType) {
            logMsg = "从中控子系统接收【接收钢板就位】分拣工位编号（station_no）工位类型不是抓取工件停靠位或识别钢板位置工位";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(99);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return station;
        }

        //（7）验证“分拣工位号”是否禁用。
        // 从第（5）步中获取当前工位的状态，如果是禁用，则提示“从中控子系统【接收分拣任务开始信号】分拣工位号（station_no）已禁用”。
        int station_status = station.getStatus();
        if (0 == station_status) {
            logMsg = "从中控子系统接收【接收钢板就位】分拣工位编号（station_no）已禁用";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(99);// 0成功  1 失败
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return station;
        }


        //（10）验证当前工位是否有正在执行的任务。
        // 根据工位号从“生产任务表”中查找当前任务状态，如果当前任务状态为机器人分拣中/桁架分拣中，
        // 则提示“从中控子系统【接收分拣任务开始信号】当前工位已经有任务正在执行”。
        // Tasks stationTask = receiveTaskService.findByField("station_no", station_no);
        List<Tasks> stationTasks = receiveTaskService.findListByField("station_no", station_no);
        if (!stationTasks.isEmpty()) {
            for (Tasks stationTask : stationTasks) {
                int station_task_status = stationTask.getTask_status();
                if (station_task_status == 1) {
                    logMsg = "从中控子系统接收【接收钢板就位】当前工位已经有任务正在执行";
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(59);// 0成功  1 失败
                    // 59已存在正在进行的任务(打码中或分拣中)(森峰)
                    keyFieldsMap.put("ERROR", "正在执行的任务编号为【" + stationTask.getTask_no() + "】");
                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return station;
                }
            }
        }


        List<Station> thirdStationsByParentId = casingService.cloudStations(-3, station.getId(),null, null);
        for(Station station3 :thirdStationsByParentId){
            double centerReachLeftNew = station3.getCenterReachLeft();//三级工位配置
            double centerReachRightNew = station3.getCenterReachRight();//三级工位配置
            //基于排版图原点的抓取点最左侧x坐标 和 基于排版图原点的抓取点最右侧x坐标
//            double center_reach_left = request_data.getDouble("center_reach_left") == null ? StringUtils.getDoubleValue(tasks.getCenter_reach_left()):request_data.getDouble("center_reach_left");
//            double center_reach_right = request_data.getDouble("center_reach_right") == null ? StringUtils.getDoubleValue(tasks.getCenter_reach_right()):request_data.getDouble("center_reach_right");
            double center_reach_left = StringUtils.getDoubleValue(request_data.get("center_reach_left"));
            double center_reach_right = StringUtils.getDoubleValue(request_data.get("center_reach_right"));
            if(center_reach_left>0 || center_reach_right>0){
                if(thirdStationsByParentId.size() == 1){//只有一个三级工位时才需要考虑入参基于排版图原点的抓取点最左侧x坐标和基于排版图原点的抓取点最右侧x坐标是否在配置的抓取范围内
                    if(Arrays.asList(0,1,4,5).contains(station.getOriginPosition())){
                        if(!StringUtils.isRangeWithinRange(center_reach_left,center_reach_right,centerReachLeftNew,centerReachRightNew)){
//                        log.error(logService.formatMap("从中控子系统接收【接收钢板就位】当前三级工位【" + station.getStationNo() + "】配置的基于排版图原点的抓取点最左侧x坐标大于入参的基于排版图原点的抓取点最左侧x坐标或基于排版图原点的抓取点最右侧x坐标小于入参的基于排版图原点的抓取点最右侧x坐标", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                            log.error(logService.formatMap("从中控子系统接收【接收钢板就位】请求报文中提供的左右侧抓取区域与三级工位配置的端拾器中心点可达范围不存在交集", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                            iicpResponseBody.setResponse_data(logMsg);
                            iicpResponseBody.setResponse_result(99);// 0成功  1 失败

                            return station;
                        }
                    }else {
                        if(!StringUtils.isRangeWithinRange(center_reach_right,center_reach_left,centerReachRightNew,center_reach_right)){
                            log.error(logService.formatMap("从中控子系统接收【接收钢板就位】请求报文中提供的左右侧抓取区域与三级工位配置的端拾器中心点可达范围不存在交集", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                            iicpResponseBody.setResponse_data(logMsg);
                            iicpResponseBody.setResponse_result(99);// 0成功  1 失败
                            return station;
                        }
                    }
                }
            }
        }
        return station;
    }

    /**
     * 方法名称：multiTaskValidate
     * 输入参数：
     * 生产任务列表List<Task> tasks
     * RequestBody requestBody
     * 接口任务信息列表 List<Map<String,Object>>
     * 一级工位 stationNo
     * 关键字keyFieldsMap
     * 返回值：
     * Object[] { Station 二级工位实体, ResponseBody }
     */
    public Object[] multiTaskValidate(List<Tasks> tasksList, JSONObject requestBody, List<Map<String, Object>> interfaceTaskList, AtomicReference<String> logStationNo , LinkedHashMap<String, Object> keyFieldsMap) {
        //(1)通过入参“RequestBody”创建ResponseBody。
        Object[] obj = new Object[2];
        //响应数据组装
        String logMsg = "";
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(requestBody.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getDate());
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data(logMsg);
        String requestStr = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);
        //(2)为入参“接口任务信息列表”赋值。
        //从入参“RequestBody”获取“request_data”的属性值，
        // 如果为Map类型，将获取的属性值添加到“接口任务信息列表”变量中。否则，将获取的属性值全部添加到“接口任务信息列表”中。
        //(2)为入参"接口任务信息列表"赋值。
        //从入参"RequestBody"获取"request_data"的属性值，
        // 如果为Map类型，将获取的属性值添加到"接口任务信息列表"变量中。否则，将获取的属性值全部添加到"接口任务信息列表"中。
        Object requestData = requestBody.get("request_data");
        if (requestData != null) {
            if (requestData instanceof Map) {
                try {
                    interfaceTaskList.add((Map<String, Object>) requestData);
                } catch (ClassCastException e) {
                    // 处理类型转换异常
                    throw new IllegalArgumentException("requestData Map类型转换失败", e);
                }
            } else if (requestData instanceof Collection) {
                try {
                    JSONArray jsonArray = (JSONArray) requestData;
                    for (Object object : jsonArray) {
                        if (object instanceof Map) {
                            interfaceTaskList.add((Map<String, Object>) object);
                        }else if (object instanceof JSONArray){
                            for (Object object1 : ((JSONArray) object)) {
                                if (object1 instanceof Map) {
                                    interfaceTaskList.add((Map<String, Object>) object1);
                                }
                            }
                        }
                    }
                } catch (ClassCastException e) {
                    // 处理类型转换异常
                    throw new IllegalArgumentException("requestData Collection类型转换失败", e);
                }
            } else {
                throw new IllegalArgumentException("requestData类型不支持: " + requestData.getClass().getName());
            }
        }

        //(3)定义变量“生产任务编号集合”。
        Set<String> taskNoSet = new HashSet<>();
        //(4)定义变量“二级工位实体”。
        Station station = null;
        //(5)定义变量“任务组编号”。
        String taskGroupNo = null;
        //(6)遍历“接口任务信息列表”，对于每条接口任务信息执行以下逻辑：
        int i = 0;
        for (Map<String, Object> interfaceTaskInfo : interfaceTaskList) {
            //①　如果“生产任务编号集合”中包含当前接口任务信息的“生产任务编号”，
            // 则提示“从中控子系统接收【接收钢板就位】生产任务编号（task_no）不能重复”，设置“response_result”为“1”，结束处理。
//            if (taskNoSet.contains(interfaceTaskInfo.get("task_no"))) {
//                log.error(logService.formatMap("从中控子系统接收【接收钢板就位】生产任务编号（task_no）不能重复", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
//                iicpResponseBody.setResponse_data(logMsg);
//                iicpResponseBody.setResponse_result(1);
//                obj[0]=station;
//                obj[1]=iicpResponseBody;
//                return obj;
//            }
//            //②　将当前接口任务信息的“生产任务编号”添加到“生产任务编号集合”中。
            String task_no = interfaceTaskInfo.get("task_no").toString();
//            taskNoSet.add(task_no);
            //③　验证单个任务，调用“单个任务数据验证”方法。
            Station station2 = this.singleTaskValidate(interfaceTaskInfo, logStationNo, keyFieldsMap,iicpResponseBody);
            //如果RequestBody的“response_result”不为“0”，结束处理。
            if (!"0".equals(iicpResponseBody.getResponse_result())) {
                obj[0]=station2;
                obj[1]=iicpResponseBody;
                return obj;
            }

            //如果“二级工位实体”变量不为空，
            // 并且“二级工位实体”的“工位编号”不为“返回的二级工位实体”的“工位编号”，
            // 则提示“从中控子系统接收【接收钢板就位】任务所属二级工位编号（station_no）应为同一工位”，设置“response_result”为“1”，结束处理。
            if (station != null && !station.getStationNo().equals(station2.getStationNo())) {
                log.error(logService.formatMap("从中控子系统接收【接收钢板就位】任务所属二级工位编号（station_no）应为同一工位", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                obj[0]=station;
                obj[1]=iicpResponseBody;
                return obj;
            }
            //设置“二级工位实体”变量为“返回的二级工位实体”。
            station = station2;
            /**
             * ④　如果当前接口任务信息的“生产任务编号”不为空，并且“生产任务编号集合”中包含当前接口任务信息的“生产任务编号”，
             * 则提示“从中控子系统接收【接收钢板就位】生产任务编号（task_no）不能重复”，设置“response_result”为“1”，结束处理。
             */
            if (StringUtils.isNotEmpty(task_no)){
                if (taskNoSet.contains(interfaceTaskInfo.get("task_no"))) {
                    logMsg = "从中控子系统接收【接收钢板就位】生产任务编号（task_no）不能重复";
                    log.error(logService.formatMap("从中控子系统接收【接收钢板就位】生产任务编号（task_no）不能重复", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(1);
                    obj[0] = station;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
            }
            /**
             * 获取“生产任务实体”，
             * 调用“获取当前工位停靠钢板的任务实体”方法获取。
             * 如果RequestBody的“response_result”不为“0”，结束处理。否则，将“生产任务实体”添加到入参“生产任务列表”中。
             */
            Tasks task = new Tasks();
            JSONObject jsonString = JSONObject.parseObject(interfaceTaskInfo.toString());
            try {
                Object[] stoppedSteelTask = getStoppedSteelTask(jsonString,iicpResponseBody,logStationNo,station2,keyFieldsMap,requestBody);
                if (!"0".equals(iicpResponseBody.getResponse_result())) {
                    obj[0] = station;
                    obj[1] = iicpResponseBody;
                    return obj;
                }else{
                    task = (Tasks)stoppedSteelTask[0];
                    if(task.getFeedback_successful() != 1){
                        logMsg = "从中控子系统接收【接收钢板就位】中控系统还未确认已成功收到分拣系统反馈的图纸解析结果，不能启动分拣";
                        log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        iicpResponseBody.setResponse_data(logMsg);
                        iicpResponseBody.setResponse_result(1);
                        obj[0] = station;
                        obj[1] = iicpResponseBody;
                        return obj;
                    }
                    tasksList.add(task);
                    String taskNo = task.getTask_no();
                    /**
                     * ⑥　将“生产任务实体”的“生产任务编号”添加到“生产任务编号集合”中。
                     */
                    Map<String, Object> stringObjectMap = interfaceTaskList.get(i);
                    stringObjectMap.put("task_no", taskNo);
                    stringObjectMap.put("casing_model", task.getCasing_model());
                    interfaceTaskList.set(i, stringObjectMap);
                    taskNoSet.add(taskNo);
                    i++;
//                    interfaceTaskList
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            //④　获取“生产任务实体”，根据当前接口任务信息的“生产任务编号”通过生产任务Service的findById方法获取。将“生产任务实体”添加到入参“生产任务列表”中。
//            Tasks task = receiveTaskService.findByID(task_no);
//            if (task!=null){
//                tasksList.add(task);
//            }

            //⑤　验证任务组编号。
            //如果“二级工位实体”的“工位类型”为“2301识别钢板位置工位”，跳过当前接口任务信息，继续遍历下一条数据。
            if (Global.stationType_2301==station.getStationType()){
                continue;
            }
            //如果“二级工位实体”的“识别钢板方式”为“1先识别钢板位置再识别工件位置后多工件同时抓取”，
            // 并且“生产任务实体”的“任务组编号”为空，
            // 则提示“从中控子系统接收【接收钢板就位】生产任务信息应先进行钢板位置识别和工件位置识别”，设置“response_result”为“1”，结束处理。
            if (station2.getIdentifySteelPlateType()==1&&task.getTask_group_no()==null) {
                log.error(logService.formatMap("从中控子系统接收【接收钢板就位】生产任务信息应先进行钢板位置识别和工件位置识别", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                obj[0]=station;
                obj[1]=iicpResponseBody;
                return obj;

            }
            //如果“任务组编号”不为空，
            // 并且不为“生产任务实体”的“任务组编号”，
            // 则提示“从中控子系统接收【接收钢板就位】生产任务应在同一个任务组内”，设置“response_result”为“1”，结束处理。
            if (taskGroupNo != null && !taskGroupNo.equals(task.getTask_group_no())) {
                log.error(logService.formatMap("从中控子系统接收【接收钢板就位】生产任务应在同一个任务组内", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                obj[0]=station;
                obj[1]=iicpResponseBody;
                return obj;
            }

            //设置“任务组编号”为“生产任务实体”的“任务组编号”。
            taskGroupNo = task.getTask_group_no();
        }

        //(7)如果“任务组编号”不为空，验证接口任务信息列表数量。
        if (StringUtils.isNotEmpty(taskGroupNo)) {
            //获取“生产任务编号列表”，
            // 通过“生产任务表”查询“生产任务编号”，
            // 查询条件：“任务组编号”为“任务组编号”变量。
            // 如果“生产任务编号列表”的长度不为“接口任务信息列表”的长度，
            // 则提示“从中控子系统接收【接收钢板就位】生产任务列表应提供同一个任务组内的所有生产任务”，
            String sql = "SELECT * FROM tasks WHERE task_group_no = " + "'" + taskGroupNo + "'";
            List<Tasks> taskGroupList = receiveTaskService.findBeanListBySql(Tasks.class,sql);
//            List<Tasks> taskGroupList = receiveTaskService.findListByField("task_group_no", taskGroupNo);
            if (taskGroupList.size() != interfaceTaskList.size()){
                // 在详情字段内容为，“系统中组内的生产任务编号为[任务编号1，任务编号2，...]”。设置“response_result”为“1”，结束处理。
                keyFieldsMap.put("DETAIL",taskGroupList.stream().map(Tasks::getTask_no).collect(Collectors.toList()));
                log.error(logService.formatMap("从中控子系统接收【接收钢板就位】生产任务列表应提供同一个任务组内的所有生产任务", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                obj[0]=station;
                obj[1]=iicpResponseBody;
                return obj;
            }

        }
        obj[0]=station;
        obj[1]=iicpResponseBody;
        return obj;
    }


    /**
     * 自动分拣工位钢板就位
     *
     * @param atomicReference
     * @param keyFieldsMap
     * 任务完成集合Map<String,Object>
     * 发送开始分拣集合Map<String,钢板就位任务工件Bean>
     * @return
     */
    public void singleTaskProcess(Map<String,Object> request_data, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap,
                                  Station station2,IicpResponseBody iicpResponseBody, Map<String,Object> completeTaskMap, Map<String,TaskAndParts> taskPartsMap) throws Exception {
        //在外层有try catch，此方法中没有使用try catch包围
        //响应数据组装
        iicpResponseBody.setResponse_time(DateUtils.getDate());
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】完成处理");
        Date begin_time = new Date();//系统当前时间
        //声明变量
        // boolean isInsert = false;
        String logMsg = "";
        //请求体数据

        String requestStr = JSON.toJSONString(request_data, SerializerFeature.WriteMapNullValue);
        //任务号(唯一)
        String task_no_r = StringUtils.getStringValue(request_data.get("task_no"));
        //套料图型号
        String casing_model_r = StringUtils.getStringValue(request_data.get("casing_model"));
        Double offsetX;
        Double offsetY;
        Double offsetAngle;
        String systemCode = stationService.getParam("sys_code");
        if (systemCode.equals("xilafj")) {//2026年2月9日13:57:49 需要把X轴和Y轴的坐标值进行交换,角度取反
            offsetY = StringUtils.getDoubleValue(request_data.get("offset_x"));
            offsetX = StringUtils.getDoubleValue(request_data.get("offset_y"));
            offsetAngle = -StringUtils.getDoubleValue(request_data.get("offset_angle"));
        }else{
            offsetX = StringUtils.getDoubleValue(request_data.get("offset_x"));
            offsetY = StringUtils.getDoubleValue(request_data.get("offset_y"));
            offsetAngle = StringUtils.getDoubleValue(request_data.get("offset_angle"));
        }
        //钢板工件定位方式。1巡边盲抓、2单工件定位抓取。
        //注：如果不需要，不提供该属性。
        Integer positionType = StringUtils.getIntegerValue(request_data.get("position_type"));

        //分拣工位号(停靠位)
        String station_no = StringUtils.getStringValue(request_data.get("station_no"));
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("request_data",request_data);
        String task_no = task_no_r;
        String casing_model = casing_model_r;
        Casings casings = casingService.findByField("casing_model", casing_model);

//        Casings casings = casingService.findByID(casing_model);
        //获取“格栅托盘是否固定位停靠”。从参数表获取key为“10010180”的值。如果未获取到默认为“1”。
        final String grid_tray_fixed_position = "".equals(StringUtils.getStringValue(stationService.getParam("grid_tray_fixed_position")))?"1":StringUtils.getStringValue(stationService.getParam("grid_tray_fixed_position"));
        //（13）修改“工位运行状态表”数据。根据停靠位修改“工位运行状态表”中“已接收安全标志”字段为0（清除）。
        stationRunStatusService.updateSafetyMarkByParentId(station_no, 0);


        //判断“托盘预分配工件实时表”表中是否存在当前任务工件信息。
        //根据入参的任务编号，从“托盘预分配工件实时表”表中查询是否存在数据
//        AtomicReference<List<PalletPreAllocatePartRealtimes>> palletPreAllocatePartRealtimesList = new AtomicReference<>(palletPreAllocatePartRealtimesService.findByTaskNoAndStationL2(task_no, station_no));
//         AtomicReference<List<PalletPreAllocatePartRealtimes>> palletPreAllocatePartRealtimesList = new AtomicReference<>();
        Station station = casingPartSuckerService.getStationByNo(station_no);
        String stationL1 = station.getStationNoL1();
        //基于排版图原点的抓取点最左侧x坐标和基于排版图原点的抓取点最右侧x坐标有一个大于0，则表示牛仔裤同一个停靠位停靠多次，需要清理预分配实时表中的工位编号
        Double centerReachLeft1 = StringUtils.getDoubleValue2(request_data.get("center_reach_left"));
        Double centerReachRight1 = StringUtils.getDoubleValue2(request_data.get("center_reach_right"));
        if((centerReachLeft1!=null&&centerReachLeft1 > 0) || (centerReachRight1!=null&&centerReachRight1 > 0)){
            String sql = "update PALLET_PRE_ALLOCATE_PART_REALTIMES set station_no='' where task_no='"+task_no+"' and station_no='"+station_no+"'";
            palletPreAllocatePartRealtimesService.execteSql(sql,null);
        }
        /**
         * （6）如果“停靠位实体”的“分拣策略”为“12联抓多工件多次抓取多次码放”，则需要清理redis缓存。
         * 调用“获取是否同时抓取同时码放方法”方法，如果返回值为“true”,则从redis中删除key为“iicpWeb:{二级工位编号}:jointGrab:*”。
         */
        if (station.getSortingStrategy()==12 || station.getSortingStrategy()==13){
            redisService.delPrefix("iicpWeb:"+station.getId()+":jointGrab:*");
        }
        //（7）从redis缓存清理已请求工件的缓存。从redis中删除key为“iicpWeb:{入参的“二级工位编号”}:returnPartInfo:*”
        redisService.delPrefix("iicpWeb:"+station.getId()+":returnPartInfo:*");
        Tasks tasks = receiveTaskService.findByField("task_no", task_no);
//        if (palletPreAllocatePartRealtimesList.get().isEmpty()) {
        notifySteelArriveCacheStationService.insertPalletPreAllocatePartRealtimes(tasks, casing_model, station_no);

        log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】插入预分配实时基础数据", atomicReference.get(), null, keyFieldsMap));

        //20230810设计修改提前
        //（5）修改“生产任务表”数据。
        /**
         * 20250513设计修改
         *如果入参的“position_type”、“offset_x”、“offset_y”和“offset_angle”的值为空，
         * 则通过入参的“任务编号”从“生产任务表”获取“钢板X方向偏移量”、“钢板Y方向偏移量”、“钢板Y方向偏移量”赋值到对应值，
         * 如果未获取到对应值，则将相应的值设置为0。
         */
        // 修改停靠位为当前工位，开始时间（当前时间），任务状态为1（执行中）
        // ，“强制结束任务状态”为0，“强制报工状态”为0，结束任务后处理0。

        boolean offset_x = StringUtils.isEmpty(StringUtils.getStringValue(offsetX));
        boolean offset_y = StringUtils.isEmpty(StringUtils.getStringValue(offsetY));
        boolean position_type = StringUtils.isEmpty(StringUtils.getStringValue(positionType));
        boolean offset_angle = StringUtils.isEmpty(StringUtils.getStringValue(offsetAngle));
        if (offset_x){
            if (tasks.getSteel_x_offset()==null){
                tasks.setSteel_x_offset(0.00);
            }

        }else {
            tasks.setSteel_x_offset(offsetX);
        }
        if (offset_y){
            if (tasks.getSteel_y_offset()==null){
                tasks.setSteel_y_offset(0.00);
            }
        }else {
            tasks.setSteel_y_offset(offsetY);
        }
        if (offset_angle){
            if (tasks.getSteel_angle_offset()==null){
                tasks.setSteel_angle_offset(0.00);
            }
        }else {
            tasks.setSteel_angle_offset(offsetAngle);
        }

        if (position_type){
            if (tasks.getPosition_type()==null){
                tasks.setPosition_type(0);
            }
        }else {
            tasks.setPosition_type(positionType);
        }


//        Tasks tasks =  new Tasks();
        tasks.setStation_no(station_no);
        tasks.setTask_status(1);
        tasks.setStart_time(new Date());
        tasks.setFinish_status(0);
        tasks.setReport_status(0);
        tasks.setAction_after_finished(0);
        tasks.setForce_finish_status(0);
        tasks.setPause_status(0);
        if(!station.getHasRealPallets() && !station.getHasVirtualPallets()){
            /**
             * 2026-01-13徐工机器人分拣到传送带，
             * 第一天晚上给视觉发模板的时候视觉机器关机，导致没调起startsorting的方法，
             * 第二天早上页面点击强制结束任务和强制报工时，由于任务表的“钢板就位报文文件名”为空，则提示报错，导致现场卡住，赵总提出改任务状态为执行中时，存储“19700101000000000_startSorting.json”
             * 这样点击页面验证通过，不给视觉发finish，可以页面点击强制结束，强制报工。
             */
            tasks.setStart_soring_filename("19700101000000000_startSorting.json");
        }
        //如果没有需要分拣的工件，发送【反馈工位分拣完成】时需要修改任务状态，save移动到最后再执行
        receiveTaskService.save(tasks);
        log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】修改任务状态", atomicReference.get(),
                JSON.toJSONString(tasks), keyFieldsMap));
        int stationTypeL1 = station.getStationTypeL1();
        String nextStationNoL2 = station.getNextStationNoL2();

        //根据当前停靠位，调用“调取缓存数据通用方法”中的“getStationByNo”获取“previousStationNoL2”字段
        Station secondLayerStation = stationService.getStationByNo(station_no);
        String previousStationNoL2 = secondLayerStation.getPreviousStationNoL2();



        //每个机器人工位/桁架工位，对应分拣策略排序后的工件列表
        List<PartsOfStation3> partList = new ArrayList<PartsOfStation3>();

        //（4）更新“托盘预分配工件实时表”中停靠位和三级工位号。
        //   获取停靠位下三级工位信息列表。
        //   根据停靠位，
        //   调用“BaseService”中的“getStation3sByParentId”方法，
        //   获取该“三级分拣工位”的“一级工位编号”、“端拾器中心点可达左侧x坐标”、
        //   “端拾器中心点可达右侧x坐标”、“端拾器中心点可达上方y坐标”、“端拾器中心点可达下方y坐标”。
        // Station station = stationService.getStationByNo(station_no);
        Integer virtualPalletStopMode = station.getVirtualPalletStopMode();
        List<Station> thirdStationsByParentId = casingService.cloudStations(-3, station.getId(),null, null);
        //判断停靠位下的三级工位是否都为禁用，如果都为禁用需要调用“返回工位分拣完成”
        List<Station> stations = sortingResultsService.cloudStations(null, station_no,null, null);
        if (stations.isEmpty()) { //
            keyFieldsMap.put("DETAIL", "三级工位都为【禁用】状态，调用分拣完成报工接口");
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】三级工位都为【禁用】状态，调用分拣完成报工接口", atomicReference.get(),
                    requestStr, keyFieldsMap));
            Map<String, Object> map = new HashMap<>();
            map.put("tasks", tasks.getTask_group_no());
            map.put("station_no", station_no);
            map.put("casing_model", casing_model);
            map.put("end_type", 1);
            completeTaskMap.put(tasks.getTask_no(), map);
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    try {
//                        Thread.sleep(500);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
//                    sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
//                }
//            }).start();

        }
        // }

        //遍历分拣停靠位下“获取停靠位下三级工位信息列表”，对于每个“三级分拣工位”：
        //获取当前套料图的所有工件的磁吸配置信息
//        casingPartSuckerService.flush();
        List<Map<String, Object>> casingPartSuckerList = casingPartSuckerService.findByCasingModel(casing_model);
        List<CasingPart> casingPartList = casingPartService.findListByField("casing_id", casing_model);
        log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】获取当前套料图的所有工件的磁吸配置信息", atomicReference.get(),
                JSON.toJSONString(casingPartSuckerList), keyFieldsMap));

        List<PalletPreAllocatePartRealtimes> preAllocatePartRealtimes = new ArrayList<>();

        //TODO 过滤工件尺寸大于托盘尺寸的工件
        List<PalletPreAllocatePartRealtimes> newPPAPRList = new ArrayList<>();
        //是否带实物托盘的（自动）分拣工位
        if(station.getIsSortingWithPalletsType()){
            List<Map<String, Object>> partPrelist = palletPreAllocatePartRealtimesService.getAvailablePartList(task_no);
            if(partPrelist.size()>0) newPPAPRList = getAvailablePartList(partPrelist,stations,stationL1,keyFieldsMap);
        }else{
            newPPAPRList = palletPreAllocatePartRealtimesService.findListByField("task_no", task_no);
        }
        List<PalletPreAllocatePartRealtimes> finalPalletPreAllocatePartRealtimesList =newPPAPRList;
//        List<PalletPreAllocatePartRealtimes> finalPalletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findListByField("task_no", task_no);

        if(finalPalletPreAllocatePartRealtimesList.isEmpty()){
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】为获取到任务编号为"+task_no+"的实时表数据", atomicReference.get(),
                    requestStr, keyFieldsMap));
        }else{
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】更新预分配实时表中的三级工位信息-开始,共有" + thirdStationsByParentId.size() + "个三级工位、" + finalPalletPreAllocatePartRealtimesList.size() + "个工件需要验证。", atomicReference.get(),
                    requestStr, keyFieldsMap));
            List<PalletPreAllocatePartRealtimes> finalPreAllocatePartRealtimes = preAllocatePartRealtimes;
//            int station3Count = thirdStationsByParentId.size();
            thirdStationsByParentId.forEach(item -> {
                //  ①　获取当前三级工位编号、“一级工位编号”、“端拾器中心点可达左侧x坐标”、
                //  “端拾器中心点可达右侧x坐标”、“端拾器中心点可达上方y坐标”、“端拾器中心点可达下方y坐标”。
                String stationNoL1 = item.getStationNoL1();
                String stationNo = item.getStationNo();
                int sortingStrategy = item.getSortingStrategy();
                int stationType = item.getStationType();
                boolean isDoubleTruss = item.getIsDoubleTruss();
                double centerReachLeftNew = item.getCenterReachLeft();
                double centerReachRightNew = item.getCenterReachRight();
                double centerReachTop = item.getCenterReachTop();
                double centerReachBottom = item.getCenterReachBottom();
                int originPosition = item.getOriginPosition();//工位坐标原点位置
                //基于排版图原点的抓取点最左侧x坐标 和 基于排版图原点的抓取点最右侧x坐标

                double center_reach_left = centerReachLeft1 == null ? StringUtils.getDoubleValue(tasks.getCenter_reach_left()):centerReachLeft1;
                double center_reach_right = centerReachRight1 == null ? StringUtils.getDoubleValue(tasks.getCenter_reach_right()):centerReachRight1;
//                if(center_reach_left>0 || center_reach_right>0){
//                    if(station3Count == 1){//只有一个三级工位时才需要考虑入参基于排版图原点的抓取点最左侧x坐标和基于排版图原点的抓取点最右侧x坐标是否在配置的抓取范围内
//                        if((Arrays.asList(0,1,4,5).contains(station.getOriginPosition()) && (center_reach_left < centerReachLeftNew || center_reach_right > centerReachRightNew)) ||
//                                (center_reach_left > centerReachLeftNew || center_reach_right < centerReachRightNew)){
//                            log.warn(logService.formatMap("从中控子系统接收【接收钢板就位】当前三级工位【" + stationNo + "】配置的基于排版图原点的抓取点最左侧x坐标大于入参的基于排版图原点的抓取点最左侧x坐标或基于排版图原点的抓取点最右侧x坐标小于入参的基于排版图原点的抓取点最右侧x坐标", `atomicReference`.get(), JSON.toJSONString(finalPalletPreAllocatePartRealtimesList), keyFieldsMap));
//                        }
//                    }
//                }
                //如果入参的基于排版图原点的抓取点最左侧x坐标和基于排版图原点的抓取点最右侧x坐标有一个不为0，需要使用接口参数，不使用工位配置参数
                if(center_reach_left > 0 || center_reach_right > 0){
                    centerReachLeftNew = center_reach_left;
                    centerReachRightNew = center_reach_right;
                }
                //②　遍历“当前任务的工件列表”，对于每个分拣工件。
                //A.取得工件的配置端拾器数据列表。根据套料图工件id、该“三级分拣工位”的“一级工位编号”属性值
                // ，从“套料图工件配置端拾器表”联表查询工件配置端拾器数据列表。如果没有数据继续处理下一个分拣工件；
                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】轮询确认当前三级工位【" + stationNo + "】是否可抓取工件（ 开始）", atomicReference.get(),
                        JSON.toJSONString(finalPalletPreAllocatePartRealtimesList), keyFieldsMap));
                final double centerReachLeft = centerReachLeftNew;
                final double centerReachRight = centerReachRightNew;
//                final String grid_tray_fixed_positionNew = grid_tray_fixed_position;

                 finalPalletPreAllocatePartRealtimesList.forEach(pojo -> {
                    /**
                     * TODO 这里为了避免有version冲突 我拿到的实体重新从数据库查一下
                     */
                    pojo = palletPreAllocatePartRealtimesService.findByID(pojo.getId());
                    int status = pojo.getStatus();
                    if (status == 0  || status == 3 || status == 5 || status == 6) {//未分拣。行程受限，无法放置
                        //分拣状态不是未分拣的不在分拣更新信息
                        int sortNumber = pojo.getSort_number();
                        String partModel = pojo.getPart_model();
                        String pojoCasing_part_id = pojo.getCasing_part_id();
                        LinkedList<Map<String, Object>> arrayList = new LinkedList<>();
                        if(12 == sortingStrategy){
                            int currentPartSuckerStatus = 0;
                            int currentPartParseStatus = 0;
                            for(CasingPart casingPart : casingPartList){
                                if(casingPart.getId().equals(pojoCasing_part_id)){
                                    currentPartSuckerStatus = casingPart.getSucker_status();
                                    currentPartParseStatus = casingPart.getParse_status();
                                    break;
                                }
                            }
                            if(currentPartSuckerStatus == 2 && currentPartParseStatus == 2){
                                pojo.setSort_station(stationNo);
                                pojo.setStation_no(station_no);
                                //如果三级工位状态为“禁用”则分拣状态为3（无法分拣）
                                if (0 == item.getStatus()) {
                                    pojo.setStatus(3);
                                }
                                //如果三级工位状态为“启用”则分拣状态为0（未分拣）
                                if (1 == item.getStatus()){
                                    pojo.setStatus(0);
                                }

                                palletPreAllocatePartRealtimesService.save(pojo);
                                finalPreAllocatePartRealtimes.add(pojo);
                                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】可抓取工件", atomicReference.get(),
                                        JSON.toJSONString(pojo), keyFieldsMap));
                            }

                        }else{
                            casingPartSuckerList.forEach(map -> {
                                String casing_part_id = StringUtils.getStringValue(map.get("casing_part_id"));
                                String sucker_station_no = StringUtils.getStringValue(map.get("station_no"));
                                JSONObject jsonObject1 = new JSONObject();
                                jsonObject1.put("casing_part_id",casing_part_id);
                                jsonObject1.put("pojoCasing_part_id",pojoCasing_part_id);
                                jsonObject1.put("stationNoL1",stationNoL1);
                                jsonObject1.put("sucker_station_no",sucker_station_no);
                                if (casing_part_id.equals(pojoCasing_part_id) && stationNoL1.equals(sucker_station_no)) {
                                    arrayList.add(map);
                                }
                            });
                        }

                        if (!arrayList.isEmpty()) {
                            keyFieldsMap.put("DETAIL","【工件型号：" + partModel + "、工件序号：" + sortNumber + "】:工件配置端拾器数据有" + arrayList.size() + "条记录");
                            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】轮询确认当前三级工位【" + stationNo + "】是否可抓取工件", atomicReference.get(),JSON.toJSONString(pojo), keyFieldsMap));
                            keyFieldsMap.remove("DETAIL");
                            //B.如果工件配置端拾器数据只有1条记录，并且三级分拣工位类型不是双桁架
                            // （表示该三级分拣工位为机器人或单桁架、该工件为单抓工件）。

                            if (arrayList.size() == 1 && (!isDoubleTruss || stationType == 3101)) {
                                //a.从该条“工件配置端拾器数据”记录中得到“基于钢板左上角的抓取点位置x坐标”、“基于钢板左上角的抓取点位置y坐标”；
                                double grab_x_steel = StringUtils.getDoubleValue(arrayList.get(0).get("grab_x_steel"));
                                double grab_y_steel = StringUtils.getDoubleValue(arrayList.get(0).get("grab_y_steel"));
                                //b.获得坐标系转换后的“抓取点位置x坐标、y坐标”。
                                // 根据上面取得的
                                // “分拣工位坐标原点位置”、
                                // “基于钢板左上角的抓取点位置x坐标”、
                                // “基于钢板左上角的抓取点位置y坐标”、
                                // 套料图数据中的“钢板长度和钢板宽度”，
                                // 调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”公共方法。
                                double[] coordConvert = returnPartService.coordConvert(grab_x_steel, grab_y_steel, casings.getSteel_length(), casings.getSteel_width(), originPosition, 0.0, virtualPalletStopMode);
                                //c.如果“抓取点位置x坐标”在[端拾器中心点可达左侧x坐标，端拾器中心点可达右侧x坐标）范围内
                                // 并且“抓取点位置y坐标”在[端拾器中心点可达上方y坐标，端拾器中心点可达下方y坐标）范围内：
                                double x = coordConvert[0];
                                double y = coordConvert[1];
                                //如果“格栅托盘是否固定位停靠”为“1”

                                if("1".equals(grid_tray_fixed_position)){
                                    x= offset_x?x:offsetX+x;
                                    y= offset_y?y:offsetY+y;
                                }
                                double x_min = Math.min(centerReachLeft, centerReachRight);
                                double x_max = Math.max(centerReachLeft, centerReachRight);
                                double y_min = Math.min(centerReachTop, centerReachBottom);
                                double y_max = Math.max(centerReachTop, centerReachBottom);
                                if ((x_min <= x && x < x_max && y_min <= y && y < y_max)) {
                                    //获取当前工件的三级分拣工位。根据工件中“托盘预分配工件实时表id”从“托盘预分配工件实时表”获取三级分拣工位。
                                    String sortStationNo3 = pojo.getSort_station();

                                    //根据工件中“托盘预分配工件实时表id”
//                                // 更新“托盘预分配工件实时表”的
//                                // “机器人/桁架分拣工位号”为该“三级分拣工位”的工位编号”，停靠位为入参停靠位。
                                    pojo.setSort_station(stationNo);
                                    pojo.setStation_no(station_no);
                                    pojo.setGrab_x_steel(grab_x_steel);
                                    pojo.setGrab_y_steel(grab_y_steel);
                                    if (3 == sortingStrategy || 7 == sortingStrategy) {
                                        if (StringUtils.isNotEmpty(sortStationNo3)) {
                                            pojo.setSort_station(sortStationNo3 + "," + stationNo);
                                        }
                                    }
                                    //如果三级工位状态为“禁用”则分拣状态为3（无法分拣）
                                    if (0 == item.getStatus()) {
                                        pojo.setStatus(3);
                                    }
                                    //如果三级工位状态为“启用”则分拣状态为0（未分拣）
                                    if (1 == item.getStatus()){
                                        pojo.setStatus(0);
                                    }

                                    palletPreAllocatePartRealtimesService.save(pojo);
                                    finalPreAllocatePartRealtimes.add(pojo);
                                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】可抓取工件", atomicReference.get(),
                                            JSON.toJSONString(pojo), keyFieldsMap));
                                } else {
                                    keyFieldsMap.put("DETAIL","【工件型号：" + partModel + "、工件序号：" + sortNumber + "】:" +
                                            "获得坐标系转换后的“抓取点位置x坐标:[" + x + "]”不在【" + x_min + "," + x_max + "）或者“抓取点位置y坐标:[" + y + "]不在【" + y_min + "," + y_max + "）范围内。");
                                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】不可抓取工件", atomicReference.get(),
                                            JSON.toJSONString(pojo), keyFieldsMap));
                                    keyFieldsMap.remove("DETAIL");
                                }
                            }
                            //C.如果工件配置端拾器数据有2条记录，并且三级分拣工位类型是双桁架（表示该三级分拣工位为双桁架、该工件为双抓工件）。
//                            int z = 1;
                            if (arrayList.size() == 2 && (isDoubleTruss)) {
                                boolean mark = false;
                                double x0 = 0.0;
                                double y0 = 0.0;
                                for (Map<String, Object> map : arrayList) {
                                    double grab_x_steel = StringUtils.getDoubleValue(map.get("grab_x_steel"));
                                    double grab_y_steel = StringUtils.getDoubleValue(map.get("grab_y_steel"));
                                    //b.获得坐标系转换后的“抓取点位置x坐标、y坐标”。
                                    // 根据上面取得的
                                    // “分拣工位坐标原点位置”、
                                    // “基于钢板左上角的抓取点位置x坐标”、
                                    // “基于钢板左上角的抓取点位置y坐标”、
                                    // 套料图数据中的“钢板长度和钢板宽度”，
                                    // 调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”公共方法。
                                    double[] coordConvert = returnPartService.coordConvert(grab_x_steel, grab_y_steel, casings.getSteel_length(), casings.getSteel_width(), originPosition, 0.0, virtualPalletStopMode);
                                    //c.如果“抓取点位置x坐标”在[端拾器中心点可达左侧x坐标，端拾器中心点可达右侧x坐标）范围内
                                    // 并且“抓取点位置y坐标”在[端拾器中心点可达上方y坐标，端拾器中心点可达下方y坐标）范围内：
                                    double x = coordConvert[0];
                                    x0 = x0+x;
                                    double y = coordConvert[1];
                                    y0 = y0+y;

                                }
                                x0 = x0/2;
                                y0 = y0/2;
                                double x_min = Math.min(centerReachLeft, centerReachRight);
                                double x_max = Math.max(centerReachLeft, centerReachRight);
                                double y_min = Math.min(centerReachTop, centerReachBottom);
                                double y_max = Math.max(centerReachTop, centerReachBottom);
                                if ((x_min <= x0 && x0 < x_max && y_min <= y0 && y0 < y_max)) {
                                    mark = true;
                                } else {
                                    keyFieldsMap.put("DETAIL","【工件型号：" + partModel + "、工件序号：" + sortNumber + "】:" +
                                            "双抓工件获得坐标系转换后的“抓取点位置x坐标(两片磁吸的中心点):[" + x0 + "]”不在【" + x_min + "," + x_max + "）或者“抓取点位置y坐标:[" + y0 + "]不在【" + y_min + "," + y_max + "）范围内。");
                                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】不可抓取工件", atomicReference.get(),
                                            JSON.toJSONString(pojo), keyFieldsMap));
                                    keyFieldsMap.remove("DETAIL");
                                }

                                if (mark) {
                                    //根据工件中“托盘预分配工件实时表id”
                                    // 更新“托盘预分配工件实时表”的
                                    // “机器人/桁架分拣工位号”为该“三级分拣工位”的工位编号”，停靠位为入参停靠位。
                                    pojo.setSort_station(stationNo);
                                    pojo.setStation_no(station_no);
                                    //如果三级工位状态为“禁用”则分拣状态为3（无法分拣）
                                    if (0 == item.getStatus()) {
                                        pojo.setStatus(3);
                                    }
                                    palletPreAllocatePartRealtimesService.save(pojo);
                                    finalPreAllocatePartRealtimes.add(pojo);
                                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】可抓取工件", atomicReference.get(),
                                            JSON.toJSONString(pojo), keyFieldsMap));
                                }
                            }
                        }
                    }


                });
                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】轮询确认当前三级工位【" + stationNo + "】是否可抓取工件（结束）。", atomicReference.get(),
                        JSON.toJSONString(finalPalletPreAllocatePartRealtimesList), keyFieldsMap));

            });
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】更新预分配实时表中的三级工位信息-结束", atomicReference.get(),
                    JSON.toJSONString(finalPalletPreAllocatePartRealtimesList), keyFieldsMap));

            //根据id去重
            preAllocatePartRealtimes = preAllocatePartRealtimes.stream()
                    .collect(Collectors.collectingAndThen(
                            Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(PalletPreAllocatePartRealtimes::getId))),
                            ArrayList::new
                    ));
        }
        if (StringUtils.isEmpty(previousStationNoL2)) {
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】未获取到 previousStationNoL2 信息", atomicReference.get(),
                    requestStr, keyFieldsMap));

        } else {
            //如果不为空，修改“托盘预分配工件实时表”数据。根据“工位号”为“previousStationNoL2”字段值、任务编号为入参任务编号和“分拣状态”为“托盘无法放置该工件（5）”或“行程受限无法抓（6）”的工件
            // 修改“托盘预分配工件实时表”中“分拣顺序号”为null,“工位号”为null,“三级工位编号”为null，分拣状态为“未分拣（0）”,“是否曾经分拣”为1（在上一个停靠位分拣过此工件）
            for (int i = 0; i < preAllocatePartRealtimes.size(); i++) {
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = preAllocatePartRealtimes.get(i);
                if ((palletPreAllocatePartRealtimes.getStatus() == 5 || palletPreAllocatePartRealtimes.getStatus() == 6)) {
                    palletPreAllocatePartRealtimes.setStatus(0);
                    palletPreAllocatePartRealtimes.setSort_order_num(null);
                    palletPreAllocatePartRealtimes.setSorted_ever(1);
                    palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                    preAllocatePartRealtimes.add(palletPreAllocatePartRealtimes);

                }

            }
            List<Map<String, Object>> byTaskNoAndStationNo2 = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo2(task_no, previousStationNoL2, null);
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】更新 " + previousStationNoL2 + "工位的" + task_no + "任务的预分配工件实时表中分拣失败状态（4）的数据为未分拣（0） ", atomicReference.get(),
                    JSON.toJSONString(byTaskNoAndStationNo2, SerializerFeature.WriteMapNullValue), keyFieldsMap));


            //    ②　删除“分拣结果工位记录表”中未分拣的工件。
            //    获取分拣结果工位记录ID。根据任务编号和工位号”为“previousStationNoL2”字段值从“分拣结果工位记录表”获取id。
            List<Map<String, Object>> resultIds = sortingResultsService.findIdByTaskAndStation(task_no, previousStationNoL2);
            for (Map<String, Object> map : resultIds) {
                String resultId = map.get("id").toString();



                //从“分拣/码盘结果工件记录表”删除不为成功的工件。根据“分拣结果工位记录ID”从“分拣/码盘结果工件记录表”删除“分拣状态”是7（行程受限无法抓取）的工件。
                sortingResultPartsService.deleteByResultId(resultId,"(7,-1,99,98)");

            }
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】删除分拣结果工位未分拣的工件信息", atomicReference.get(),
                    requestStr, keyFieldsMap));
        }
        /**
         * 4)如果“工位实体”中的抓取码放类型包含“,1,”时，更新“生产任务子表”中的“联抓编号”字段。更新示例SQL如下：
         */
        if (secondLayerStation.supportMultiOnceGrabPut()){
            receiveTaskPartsService.updateJointGrabNo(stationL1,task_no,station_no);
        }
        /**
         * （10）如果“停靠位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，
         * 更新“托盘预分配工件实时表”的“联抓编号”为新的联抓编号、“分拣状态”为“0 未分拣”，“分配状态”为“0 未分配”。更新条件：“二级工位编号”为入参“
         * 二级工位实体”的“工位编号”、“生产任务编号”为入参“生产任务编号”、“分拣状态”不为“1已分拣（分拣成功）”。
         * “新的联抓编号”规则为：如果“原联抓编号”没有“OLD_”前缀，则增加“OLD_”前缀。否则“新的联抓编号”为“原联抓编号”。使用MYSQL的函数处理此功能。
         */
        if (station.getSortingStrategy()==13){
            palletPreAllocatePartRealtimesService.updateJointGrabNo(station2.getStationNo(),task_no);
        }
        //（8）获取“当前停靠位需分拣工件列表”。
        // 根据入参停靠位和任务编号查询“托盘预分配工件实时表”查询“当前停靠位需分拣工件列表”。
//         List<PalletPreAllocatePartRealtimes> preAllocatePartRealtimesTemp = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL2(task_no, station_no);
        // 如果“当前停靠位需分拣工件列表”为空，则调用“反馈工位分拣/打码完成”接口，结束处理。

        if (preAllocatePartRealtimes.isEmpty()) {
            keyFieldsMap.put("DETAIL", "当前工位无可分拣的工件。如果认为存在问题，排查步骤为：1.钢板上没有需要在当前工位分拣的工件。2.钢板曾经在当前工位已分拣工件，无需再次分拣。3.钢板上需要在当前工位分拣的工件已在其它分拣工位分拣完成，无需再次分拣。");
            //直接报工
            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】调用分拣完成报工接口", atomicReference.get(),
                    requestStr, keyFieldsMap));
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    try {
//                        Thread.sleep(500);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
//                    sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
//                }
//            }).start();
            iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】调用分拣完成报工接口");
            /**
             * 在任务完成集合中添加数据，key为当前任务编号，
             * value为调用“反馈工位分拣/打码完成”接口所需参数的json字符串{tasks:xxxxx,station_no:xxxxxx,casing_model:xxxxx,end_type:1}
             *
             */
            Map<String, Object> map = new HashMap<>();
            map.put("tasks", tasks.getTask_group_no());
            map.put("station_no", station_no);
            map.put("casing_model", casing_model);
            map.put("end_type", 1);
            completeTaskMap.put(tasks.getTask_no(), map);

        }


        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String format = dateFormat.format(new Date());
        Date time = dateFormat.parse(format);
        // （10）获取“分拣结果基础表”id，根据任务编号从“分拣结果基础表”获取。
        SortingResults results = sortingResultsService.findByField("task_no", task_no);
        //如果数据为空，则插入“分拣结果基础表”,其中任务编号为入参任务编号，套料图型号为入参套料图型号。
        if (results == null) {
            results = new SortingResults();
            results.setTask_no(task_no);
            results.setTask_group_no(task_no);
            results.setCasing_model(casing_model);
            sortingResultsService.save(results);
        }

        //（11）获取“分拣结果工位记录表”id，“分拣结果基础表”和“分拣结果工位记录表”联表查询，查询条件任务编号为入参任务编号，停靠位为“A61A00”的数据。
        SortingResultStations resultStations = sortingResultStationsService.findByStationAndSortingId("A61A00", results.getId());
        // 如果数据为空，则插入“分拣结果工位记录表”,其中分拣结果基础ID为上一步的id，分拣工位编号为“A61000”，停靠位为“A61A00”，开始时间为当前系统时间，结束时间为当前系统时间。
        if (resultStations == null) {
            resultStations = new SortingResultStations();
            resultStations.setSorting_results_id(results.getId());
            resultStations.setStation_no("A61000");
            resultStations.setStation_no2("A61A00");
            resultStations.setStart_time(time);
            resultStations.setEnd_time(time);
            sortingResultStationsService.save(resultStations);
        }

        //（10）清除打码失败无需分拣的工件。如果工位实体中是否自动分拣工位是true，执行以下逻辑：
        if (station.getIsSortingType()) {
            //①　获取当前一级工位对应的“工件尺寸类型与端拾器关系表”数据。根据获取的工位实体中一级工位编号从“工件尺寸类型与端拾器关系表”中获取“工件尺寸类型与端拾器关系表实体列表”数据。
            List<PartSizeSucker> partSizeSuckerList = partSizeSuckerService.findListByField("station_no", station.getStationNoL1());
            //②　获取“生产任务子表”数据。根据任务编号从“生产任务子表”中获取“生产任务工件数据列表”。
            List<TaskParts> taskPartsList = receiveTaskPartsService.findListByField("task_id", task_no);
            //③　声明“打码失败无需分拣数量”变量，初始值为0。
            int codingFailNoSortNum = 0;
            //④　更新上面获取的“当前停靠位需分拣工件列表”中无需分拣的工件数据。
            // 遍历“当前停靠位需分拣工件列表”，
            //
            // 如果（当前工件对应的“生产任务工件数据列表”中的“打码位置配置状态”不是“2配置成功”或“打码结果”不是“1打码成功”）
            // 并且对应工件尺寸类型的“工件尺寸类型与端拾器关系表实体列表”中的“打码失败分拣码盘要求”是0（不分拣），
            // 则更新“托盘预分配工件实时表”中id为当前工件记录id的“分拣状态”为“11无需分拣”，“打码失败无需分拣数量”变量加1。

            for (PalletPreAllocatePartRealtimes preAllocatePartRealtime : preAllocatePartRealtimes) {
                Integer coding_status = -10;
                Integer coding_result = -10;
                Integer coding_failed_demand = -10;
                int palletPre_sort_number1 = preAllocatePartRealtime.getSort_number();
                Integer size_type_no = preAllocatePartRealtime.getSize_type_no();
                String part_model = preAllocatePartRealtime.getPart_model();
                String part_no = preAllocatePartRealtime.getPart_no();
                for (TaskParts taskParts : taskPartsList) {
                    int task_sort_number = taskParts.getSort_number();
                    if (palletPre_sort_number1 == task_sort_number) {
                        coding_status = taskParts.getCoding_status();
                        coding_result = taskParts.getCoding_result();
                        break;
                    }
                }
                for (PartSizeSucker partSizeSucker : partSizeSuckerList) {
                    int partSize_size_type_no = partSizeSucker.getSize_type_no();
                    if (size_type_no == StringUtils.getIntegerValue(partSize_size_type_no)) {
                        coding_failed_demand = partSizeSucker.getCoding_failed_demand();
                        break;
                    }
                }
                //a.如果“停靠位实体”中“是否存在分拣前钢板打码工位”为“true”，则执行以下逻辑：
                if (station.getExistPlateCoding()) {
                    if ((coding_status != 2 || coding_result != 1) && coding_failed_demand == 0) {
                        preAllocatePartRealtime.setStatus(11);
                        palletPreAllocatePartRealtimesService.save(preAllocatePartRealtime);
                        codingFailNoSortNum++;
                    }
                    //如果当前工件对应的“生产任务工件数据列表”中的“打码位置配置状态”是“2配置成功”并且“打码结果”不是“1打码成功”并且
                    // “工件尺寸类型与端拾器关系表实体列表”中对应工件尺寸类型的“打码失败分拣码盘要求”是0（不分拣）并且
                    // 二级工位信息中的“是否存在已启用的人工分拣工位”属性为“false”：
                    /**
                     * 2024/1/30   修改后的逻辑
                     * 如果([当前工件对应的“生产任务工件数据列表”中的“打码位置配置状态”是“1配置失败”]
                     * 或[当前工件对应的“生产任务工件数据列表”中的“打码结果”不是“1打码成功”])
                     * 并且“工件尺寸类型与端拾器关系表实体列表”中对应工件尺寸类型的“打码失败分拣码盘要求”是0（不分拣）
                     * 并且二级工位信息中的“是否存在已启用的人工分拣工位”属性为“false”：
                     */
                    if ((coding_status == 1 || coding_result != 1) && coding_failed_demand == 0 && !station.getExistManualSorting()) {
                        //    如果结果工件表中已经存在当前工件的记录就不再存了
                        SortingResultParts resultParts = sortingResultPartsService.findByResultStationIdAndSortNumber(resultStations.getId(), palletPre_sort_number1);
                        //List<Map<String, Object>> mapList = sortingResultPartsService.queryByTaskNoAndSortNumber(task_no, palletPre_sort_number1);
                        //if (mapList == null || mapList.size() == 0) {
                        if (resultParts == null) {
                            //    插入“分拣/码盘结果工件记录表”中,其中分拣工位编号设置为“A61000”，停靠位设置为“A61A00”，
                            // 开始时间设置为当前系统时间，结束时间设置为当前系统时间，分拣状态为“11无需分拣”。
                            SortingResultParts sortingResultParts = new SortingResultParts();
                            sortingResultParts.setSorting_result_station_id(resultStations.getId());
                            sortingResultParts.setData_type(1);
                            sortingResultParts.setStation_no("A61000");
                            sortingResultParts.setStation_no2("A61A00");
                            sortingResultParts.setTask_no(task_no);
                            sortingResultParts.setStart_time(time);
                            sortingResultParts.setEnd_time(time);
                            sortingResultParts.setSort_number(palletPre_sort_number1);
                            sortingResultParts.setPart_model(part_model);
                            sortingResultParts.setPart_no(part_no);
                            sortingResultParts.setSorted_state(11);
                            sortingResultParts.setSize_type_no(size_type_no);
                            sortingResultParts.setSize_type_id(size_type_no + "");
                            sortingResultPartsService.save(sortingResultParts);
                        }
                    }
                }
                //b.如果“停靠位实体”中“是否存在分拣前钢板打码工位”不为“true”，则执行以下逻辑：
                //    如果（当前工件对应的“生产任务工件数据列表”中的“打码位置配置状态”不是“2配置成功”）
                // 并且对应工件尺寸类型的“工件尺寸类型与端拾器关系表实体列表”中的“打码失败分拣码盘要求”是0（不分拣），
                // 则更新“托盘预分配工件实时表”中id为当前工件记录id的“分拣状态”为“11无需分拣”，“打码失败无需分拣数量”变量加1。
                /**
                 * 2024/1/30   修改后的逻辑
                 * b.如果“停靠位实体”中“是否存在分拣后工件打码工位”为“true”，则执行以下逻辑：
                 * 获取“标准工件”信息。根据工件型号，从“标准工件表”获取数据。
                 * 如果“标准工件”的“打码位置配置状态”不为“2（配置成功）”
                 * 并且对应工件尺寸类型的“工件尺寸类型与端拾器关系表实体列表”中的“打码失败分拣码盘要求”是0（不分拣），
                 * 则更新“托盘预分配工件实时表”中id为当前工件记录id的“分拣状态”为“11无需分拣”，“打码失败无需分拣数量”变量加1。
                 */
                if (station.getExistPartCoding()){
                    StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                    int codingStatus = standardParts.getCoding_status();
                    if (codingStatus != 2 && coding_failed_demand == 0) {
                        preAllocatePartRealtime.setStatus(11);
                        palletPreAllocatePartRealtimesService.save(preAllocatePartRealtime);
                        codingFailNoSortNum++;
                    }
                    //如果([当前工件对应的“生产任务工件数据列表”中的“打码位置配置状态”是“1配置失败”]或[当前工件对应的“生产任务工件数据列表”中的“打码位置配置状态”是“2配置成功”])
                    // 并且“工件尺寸类型与端拾器关系表实体列表”中对应工件尺寸类型的“打码失败分拣码盘要求”是0（不分拣）并且二级工位信息中的“是否存在已启用的人工分拣工位”属性为“false”：
                    // 插入“分拣/码盘结果工件记录表”中,其中分拣工位编号设置为“A61000”，停靠位设置为“A61A00”，开始时间设置为当前系统时间，结束时间设置为当前系统时间，分拣状态为“11无需分拣”。
                    /**
                     * 2023/1/30  修改后的逻辑
                     * 如果“标准工件”的“打码位置配置状态”不为“2（配置成功）”
                     * 并且“工件尺寸类型与端拾器关系表实体列表”中对应工件尺寸类型的“打码失败分拣码盘要求”是0（不分拣）
                     * 并且二级工位信息中的“是否存在已启用的人工分拣工位”属性为“false”：
                     * 插入“分拣/码盘结果工件记录表”中,其中分拣工位编号设置为“A61000”，停靠位设置为“A61A00”，
                     * 开始时间设置为当前系统时间，结束时间设置为当前系统时间，分拣状态为“11无需分拣”。
                     */
                    if (codingStatus != 2 && coding_failed_demand == 0 && !station.getExistManualSorting()) {
                        //    如果结果工件表中已经存在当前工件的记录就不再存了
                        SortingResultParts resultParts = sortingResultPartsService.findByResultStationIdAndSortNumber(resultStations.getId(), palletPre_sort_number1);
                        if (resultParts == null) {
                            //    插入“分拣/码盘结果工件记录表”中,其中分拣工位编号设置为“A61000”，停靠位设置为“A61A00”，
                            // 开始时间设置为当前系统时间，结束时间设置为当前系统时间，分拣状态为“11无需分拣”。
                            SortingResultParts sortingResultParts = new SortingResultParts();
                            sortingResultParts.setSorting_result_station_id(resultStations.getId());
                            sortingResultParts.setData_type(1);
                            sortingResultParts.setStation_no("A61000");
                            sortingResultParts.setStation_no2("A61A00");
                            sortingResultParts.setStart_time(time);
                            sortingResultParts.setEnd_time(time);
                            sortingResultParts.setSort_number(palletPre_sort_number1);
                            sortingResultParts.setPart_model(part_model);
                            sortingResultParts.setPart_no(part_no);
                            sortingResultParts.setSorted_state(11);
                            sortingResultParts.setSize_type_no(size_type_no);
                            sortingResultParts.setSize_type_id(size_type_no + "");
                            sortingResultPartsService.save(sortingResultParts);
                        }
                    }

                }
            }

            //⑤　如果“打码失败无需分拣数量”等于“当前停靠位需分拣工件列表”长度，则调用“反馈工位分拣/打码完成”接口。
            if (codingFailNoSortNum == preAllocatePartRealtimes.size()) {
                /**
                 * 任务完成集合中添加数据，key为当前任务编号，value为调用“反馈工位分拣/打码完成”接口所需参数的json字符串{tasks:xxxxx,station_no:xxxxxx,casing_model:xxxxx,end_type:1}
                 */

                Map<String, Object> map = new HashMap<>();
                map.put("tasks", tasks.getTask_group_no());
                map.put("station_no", station_no);
                map.put("casing_model", casing_model);
                map.put("end_type", 1);
                completeTaskMap.put(tasks.getTask_no(), map);
                keyFieldsMap.put("DETAIL", "不存在打码工位，打码失败分拣码盘要求配置为_不分拣，请修改工位属性分拣码盘要求配置为分拣码放正常盘");
                boolean existPartCoding = station.getExistPartCoding();//是否存在分拣后工件打码工位 可在任一工位获得该属性
                if (existPartCoding){
                    keyFieldsMap.put("DETAIL", "存在分拣后打码工位，打码失败分拣码盘要求配置_不分拣，请检查生产任务中的工件打码位置配置状态与标准工件管理中任务工件的打码配置状态");
                }
                boolean existPlateCoding = station.getExistPlateCoding();//是否存在分拣前钢板打码工位 可在任一工位获得该属性
                if (existPlateCoding){
                    keyFieldsMap.put("DETAIL", "打码失败分拣码盘要求配置_不分拣，请检查生产任务中的工件打码位置配置状态与套料图工件管理中任务工件的打码配置状态");
                }

                //如果没有分拣前钢板打码工位也没有分拣后工件打码工位，且“当前停靠位需分拣工件列表”长度为0,
                if (!existPartCoding && !existPlateCoding && preAllocatePartRealtimes.size()==0){
                    keyFieldsMap.put("DETAIL", "当前工位没有需要分拣的工件");
                }

                //直接报工
                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】调用分拣完成报工接口", atomicReference.get(),
                        requestStr, keyFieldsMap));
//                keyFieldsMap.remove("DETAIL");
//                new Thread(new Runnable() {
//                    @Override
//                    public void run() {
//                        try {
//                            Thread.sleep(500);
//                        } catch (InterruptedException e) {
//                            throw new RuntimeException(e);
//                        }
//                        sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
//                    }
//                }).start();
                iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】调用分拣完成报工接口");
                /**
                 * 结束处理，设计有代码没有，添加上
                 */
                return;
            }
        }
        /**
         * （16）调用分拣策略。
         * ①　如果“二级工位实体”的“分拣策略”为“8考虑托盘偏载的分拣码盘”，则执行以下逻辑：
         */
//        if (station2.getSortingStrategy() == 8) {
//            /**
//             * 遍历分拣停靠位下“获取停靠位下三级工位信息列表”，对于每个“三级分拣工位”启动单独子线程异步调用“钢板就位时：
//             * 考虑托盘偏载的分拣码盘”，入参说明：当前记录的三级工位实体，托盘编号为空字符串，生产任务编号。
//             */
//            for (Station station3 : thirdStationsByParentId) {
//                new Thread(() ->{
//                    try {
//                        Thread.sleep(1000);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
//
//
//                        sortingStrategy8.planPartIntoNewPallet(null, station3, task_no, iicpResponseBody);
//
//
//                }).start();
//            }
//        }else{
            //②　否则，执行以下逻辑：
            //（2）获取每个机器人工位/桁架工位，对应分拣策略排序后的工件列表。
            // 调用“钢板就位时规划分拣”的公共方法,得到机器人/桁架工位的按分拣策略排序后的工件列表。”。
            //key stationNo, value  List<CasingPart>
            //TODO 这个方法等待完善后调用
            //注：调用分拣策略公共方法，输入参数为停靠位工位编号(station_no)，
            //套料图型号（casing_model），任务编号（task_no）。
        log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】根据分拣策略排序分拣任务的工件列表-开始", atomicReference.get(),
                JSON.toJSONString(finalPalletPreAllocatePartRealtimesList), keyFieldsMap));
        partList = sortingStrategyService.execute(iicpResponseBody.getRequest_code(), station_no, casing_model, task_no, "");
        log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】根据分拣策略排序分拣任务的工件列表-结束", atomicReference.get(),
                JSON.toJSONString(partList), keyFieldsMap));
//        }
        //（7）根据任务编号，当前停靠位从“托盘预分配工件实时表”查询“分拣状态”为“未分拣（0）”数据列表。如果数据列表为空则调用“反馈工位分拣完成”。
        List<Map<String, Object>> partRealtimes = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo2(task_no, station_no);
        if (partRealtimes.isEmpty()) {
            Map<String, Object> map = new HashMap<>();
            map.put("tasks", tasks.getTask_group_no());
            map.put("station_no", station_no);
            map.put("casing_model", casing_model);
            map.put("end_type", 1);
            completeTaskMap.put(tasks.getTask_no(), map);
            keyFieldsMap.put("DETAIL", "当前工位无可分拣的工件。如果认为存在问题，排查步骤为：1.钢板上没有需要在当前工位分拣的工件。2.钢板曾经在当前工位已分拣工件，无需再次分拣。3.钢板上需要在当前工位分拣的工件已在其它分拣工位分拣完成，无需再次分拣。");
//            //TODO 调用分拣完成反馈
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    try {
//                        Thread.sleep(500);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
//                    sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
//                }
//            }).start();
           iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】调用分拣完成报工接口");
            /**
             * 没有结束处理，添加上
             */
            return;
        }

        //如果返回列表为空，则调用“分拣完成反馈“
        if (partList.isEmpty()) {
            keyFieldsMap.put("DETAIL", "当前工位无可分拣的工件。如果认为存在问题，排查步骤为：1.钢板上没有需要在当前工位分拣的工件。2.钢板曾经在当前工位已分拣工件，无需再次分拣。3.钢板上需要在当前工位分拣的工件已在其它分拣工位分拣完成，无需再次分拣。");
//            //TODO 调用分拣完成反馈
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    try {
//                        Thread.sleep(500);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
//                    sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
//                }
//            }).start();
            Map<String, Object> map = new HashMap<>();
            map.put("tasks", tasks.getTask_group_no());
            map.put("station_no", station_no);
            map.put("casing_model", casing_model);
            map.put("end_type", 1);
            completeTaskMap.put(tasks.getTask_no(), map);
            iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】调用分拣完成报工接口");


        } else {

            //把第六步提上去防止两个事务都对任务表修改 下面开的线程有对任务表修改数据
//            （3）调用视觉“发送钢板就位”。
//             通过线程调起该接口（接口里面会调用模板，任务清单和第一个工件的相关信息（returnPart））。
//            List<PartsOfStation3> finalPartList = partList;
            /**
             * 如果“二级工位实体”的“分拣策略”不为“8考虑托盘偏载的分拣码盘”，
             */
            List<PartsOfStation3> finalPartList = new ArrayList<>();
//            if (station2.getSortingStrategy() != 8) {
            /**
             * 则在发送开始分拣集合中添加数据，key为当前任务编号，value为“钢板就位任务工件Bean”（根据原调用视觉“发送钢板就位”方法的参数组装）。
             */
            ObjectMapper objectMapper = new ObjectMapper();
            String json = objectMapper.writeValueAsString(partList);
            finalPartList = objectMapper.readValue(json, new TypeReference<List<PartsOfStation3>>() {});

            log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】启动线程下发分拣任务清单", atomicReference.get(), keyFieldsMap));
//            }

            //（9）调用小中控“12.2.1发送钢板厚度信息”接口。
            // 如果一级工位类型为1101（机器人分拣到运动传送带）、1201（桁架分拣到静止链板线）、1202（桁架分拣到运动链板线）时，调用此接口。
            if (stationTypeL1 == 1101 || stationTypeL1 == 1201 || stationTypeL1 == 1202) {
                String interfaceUrl = sortingResultPartsService.getInterfaceUrl("3109");
                IicpRequestBody sanyRequestBody = new IicpRequestBody();
                sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
                sanyRequestBody.setRequest_name("发送钢板厚度信息");
                sanyRequestBody.setRequest_time(dateFormat.format(new Date()));
                JSONObject requestDetailsJson = new JSONObject();
                requestDetailsJson.put("station_no", station_no);
                requestDetailsJson.put("thickness", casings.getSteel_thickness());
                requestDetailsJson.put("steel_material", casings.getSteel_material());
                sanyRequestBody.setRequest_data(requestDetailsJson);
                if (StringUtils.isNotEmpty(interfaceUrl)) {
                    IicpResponseBody responseBody = sortingResultPartsService.sendMESReportPost(interfaceUrl, sanyRequestBody, "3109");
                }

            }

            String sorting_result_stations_id = "";
            String sorting_result_id = "";
            //根据任务编号和二级工位号从“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”中获取分拣状态是-1（未分拣）的工件信息。
            // 如果存在，直接执行第（13）步。
            // 如果不存在，删除“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”三张表中当前任务编号当前二级停靠位的所有数据，执行以下逻辑。
            //插入“分拣结果基础表”说明：根据任务编号从任务表中获取任务组，任务号和停靠位中控传入。
            //插入“分拣结果工位记录表”说明：插入一级工位、停靠位、开始分拣时间（当前时间），根据第（2）步获取需抓取数量和工件总数，无需抓取数量等于工件总数-需抓取数量。
            //插入“分拣/码盘结果工件记录表”说明：遍历第（2）获取的数据，插入到此表。
            //13)修改“钢板信息实时表”数据。根据工位号修改“钢板信息实时表”中的状态为已分拣
            boolean is_delete = true;//是否需要删除“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”三张表中当前任务编号当前二级停靠位的所有数据
            boolean is_insert = false;//如果未查询导数据说明分拣结果记录还没有当前停靠位的分拣数据不需要删除 只需要新插入数据
            //根据任务编号和二级工位号从“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”中获取分拣状态是-1（未分拣）的工件信息。
            List<Map<String, Object>> sortingResultPartList = sortingResultPartsService.findStatusByTaskAndStation(task_no, station_no);
            if (sortingResultPartList != null && sortingResultPartList.size() > 0) {
                for (Map<String, Object> sortingResultPart : sortingResultPartList) {
                    sorting_result_stations_id = StringUtils.getStringValue(sortingResultPart.get("srsid"));
                    Integer sorted_state = StringUtils.getIntegerValue(sortingResultPart.get("sorted_state"));
                    if (sorted_state == -1) {
                        is_delete = false;
                        break;
                    }
                }
            } else {
                is_delete = false;
                is_insert = true;
            }
            // 如果不存在，删除“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”三张表中当前任务编号当前二级停靠位的所有数据，
            // 执行以下逻辑。
            //插入“分拣结果基础表”说明：根据任务编号从任务表中获取任务组，任务号和停靠位中控传入。
            //插入“分拣结果工位记录表”说明：插入一级工位、停靠位、开始分拣时间（当前时间），根据第（2）步获取需抓取数量和工件总数，无需抓取数量等于工件总数-需抓取数量。
            //插入“分拣/码盘结果工件记录表”说明：遍历第（2）获取的数据，插入到此表。
            if (is_delete) {
                if(StringUtils.getDoubleValue(request_data.get("center_reach_left")) > 0 || StringUtils.getDoubleValue(request_data.get("center_reach_right")) > 0){
                    sortingResultPartsService.deleteSameStationMultipleStopResultData(task_no,station_no,sorting_result_stations_id);
                }else{
                    sortingResultPartsService.deleteSortingResultStationId(sorting_result_stations_id);
                    sortingResultStationsService.delete(sorting_result_stations_id);
                }
//                sortingResultsService.delete(sorting_result_id); 分拣结果基础表不应该删除 一个任务对应一条分拣结果基础数据
                //删除完当前停靠位的分拣记录之后需要重新插入
                is_insert = true;
            } else {
                //（13）修改“钢板信息实时表”数据。根据任务编号修改“钢板信息实时表”中的状态为已分拣。
                SteelRealTimes steelRealTimes = steelRealTimesService.findByField("task_no", task_no);
                if (steelRealTimes != null) {
                    steelRealTimes.setStatus(1);
                    steelRealTimesService.save(steelRealTimes);
                }
            }
            if (is_insert) {
                //（10）插入“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”数据。
                //插入“分拣结果基础表”说明：根据任务编号从任务表中获取任务组，任务号和停靠位中控传入。
                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】插入分拣结果基础数据", atomicReference.get(),
                        JSON.toJSONString(results), keyFieldsMap));
                //插入“分拣结果工位记录表”
                // 说明：插入一级工位、停靠位、开始分拣时间（当前时间），根据第（1）步获取需抓取数量和工件总数，无需抓取数量等于工件总数-需抓取数量。
                AtomicReference<Integer> part_qty = new AtomicReference<>(0);
                /**
                 * 判断分拣策略是不是联抓
                 */
                int sortingStrategy = station.getSortingStrategy();
                if (sortingStrategy == 11) {
                    // 从任务子表查询当前任务当前停靠位的工件信息添加到partList
                    List<TaskParts> taskPartsList = receiveTaskPartsService.findByTaskId(task_no);
                    if (!(taskPartsList == null || taskPartsList.isEmpty())) {
                        for (TaskParts taskParts : taskPartsList) {
                            String jointGrabNo1 = taskParts.getJoint_grab_no();

                            if (StringUtils.isEmpty(jointGrabNo1)) {
                                continue;
                            }

                            for (PartsOfStation3 partsOfStation3 : partList) {
                                List<Part> parts = partsOfStation3.getParts();

                                if (parts == null || parts.isEmpty()) {
                                    continue;
                                }
                                List<Part> list = new ArrayList<>();
                                for (Part part : parts) {
                                    String jointGrabNo = part.getJoint_grab_no();
                                    Integer sortNumber = part.getSortNumber();
                                    if (taskParts.getSort_number() == sortNumber){
                                        continue;
                                    }
                                    if (!StringUtils.isEmpty(jointGrabNo) && jointGrabNo.equals(jointGrabNo1)) {
                                        Part partTemp = new Part();
                                        BeanUtils.copyProperties(part, partTemp);
                                        partTemp.setSortNumber(taskParts.getSort_number());
                                        partTemp.setPartModel(taskParts.getPart_model());
                                        list.add(partTemp);
                                        break;
                                    }
                                }
                                parts.addAll(list);
                                partsOfStation3.setParts(parts);
                            }
                        }
                    }
                }

                partList.forEach((value) -> {
                    //key:三级工位（机器人或桁架） value List<CasingPart>；
                    List<Part> parts = value.getParts();
                    part_qty.set(part_qty.get() + parts.size());
                });
                String detail = "当前工位可分拣[" + part_qty.get() + "]个工件";
                keyFieldsMap.put("DETAIL", detail);

                //“停靠位实体”的“trussSorting1StationNoL2”属性不为空，则删除“分拣/码盘结果工件记录表”数据，
                // 查询条件为：停靠位为“停靠位实体”的“trussSorting1StationNoL2”属性值，分拣状态不为“5分拣（码盘）成功、10配置端拾器失败、11无需分拣”，
                // 分拣结果工位记录ID为（“分拣结果基础表和分拣结果工位记录表联表查询，查询条件为：任务编号为入参任务编号，停靠位为停靠位的“trussSorting1StationNoL2”属性值”）。
                if (StringUtils.isNotEmpty(station.getTrussSorting1StationNoL2())){
                    sortingResultsService.deleteBySortingResultsIdAndStatus(task_no,station.getTrussSorting1StationNoL2());
                }
                SortingResultStations sortingResultStations = new SortingResultStations();
                String sorting_result_station_id = UUIDGenerator.getUUID();
                sortingResultStations.setId(sorting_result_station_id);
                sortingResultStations.setSorting_results_id(results.getId());
                String parentId = station.getParentId();
                Station OneLevelStation = stationService.getStationByNo(parentId);
                String levelStationStationNo = OneLevelStation.getStationNo();
                sortingResultStations.setStation_no(levelStationStationNo);//一级工位
                sortingResultStations.setStart_time(begin_time);
                sortingResultStations.setStation_no2(station_no);//停靠位
                sortingResultStationsService.save(sortingResultStations);
                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】插入分拣结果工位记录数据", atomicReference.get(),
                        JSON.toJSONString(sortingResultStations), keyFieldsMap));
                //根据任务编号从“生产任务子表”中获取数据
                List<TaskParts> taskParts = receiveTaskPartsService.findListByField("task_id", task_no);
                //获取所有启用的工件尺寸类型数据
                List<PartSizeType> partSizeTypes = partSizeTypeService.findListByField("status", 1);


                StringBuilder sortNos = new StringBuilder();
                sortNos.append(",");
                //插入“分拣/码盘结果工件记录表”说明：遍历第（1）获取的数据，插入到此表。
                partList.forEach((value) -> {
                    String sortingStationNo3 = value.getSortingStationNo3();
                    Station stationByNo = casingService.getStationByNo(sortingStationNo3);
                    boolean isDoubleTruss = stationByNo.getIsDoubleTruss();
                    //如果三级工位状态为“禁用”则该三级工位对应的工件不插入此表。
                    int status = stationByNo.getStatus();
                    if (status == 1) {
                        value.getParts().forEach(casingPart -> {
                            Integer sortNumber = casingPart.getSortNumber();
                            String station3 = "";
                            //TODO:因为双桁架按托盘均衡分拣策略不会有双抓列表，所以这里判断双抓件的话存结果表保证存的三级工位是双抓工位
                            int grabType = casingPart.getGrabType();
                            if (isDoubleTruss||grabType ==1){
                                station3 = sortingStationNo3;
                            }else {
                                station3 = stationByNo.getDoubleTrussStationNos();
                            }
                            if (!sortNos.toString().contains("," + sortNumber + ",")) {
                                sortNos.append(sortNumber + ",");


                                SortingResultParts sortingResultParts = new SortingResultParts();
                                sortingResultParts.setSorting_result_station_id(sorting_result_station_id);
                                sortingResultParts.setStation_no(levelStationStationNo);//一级工位
                                sortingResultParts.setStation_no2(station_no);//停靠位
                                sortingResultParts.setStation_no3(station3);//机器人/桁架分拣工位
                                sortingResultParts.setStart_time(new Date());
                                sortingResultParts.setSort_number(casingPart.getSortNumber());
                                sortingResultParts.setPart_model(casingPart.getPartModel());
                                for (TaskParts taskPart : taskParts) {
                                    String partModel = casingPart.getPartModel();
                                    if (partModel.contains("$$")) {
                                        String[] strs = partModel.split("\\$\\$");
                                        partModel = strs[0];
                                    }
                                    if (taskPart.getPart_model().equals(partModel) && taskPart.getSort_number() == casingPart.getSortNumber()) {
                                        sortingResultParts.setPart_no(taskPart.getPart_no());
                                    }
                                }
                                sortingResultParts.setSorted_state(-1);//未分拣
                                int sizeTypeNo = casingPart.getSizeTypeNo();
                                sortingResultParts.setSize_type_no(sizeTypeNo);
                                sortingResultParts.setTask_no(task_no);
                                for (PartSizeType partSizeType : partSizeTypes) {
                                    if (partSizeType.getSizeTypeNo() == sizeTypeNo) {
                                        sortingResultParts.setSize_type_id(partSizeType.getId());
                                        break;
                                    }
                                }
                                sortingResultPartsService.save(sortingResultParts);
                            }
                        });
                    }

                });
                List<SortingResultParts> sortingResultParts = sortingResultPartsService.findListByField("sorting_result_station_id", sortingResultStations.getId());
                log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】插入分拣/码盘结果工件记录数据", atomicReference.get(),
                        JSON.toJSONString(sortingResultParts), keyFieldsMap));
            }

            //20231010 新增

            //（13）插入“打码结果基础表”和“打码结果工件表”
            //如果工位类型为“1101（机器人分拣到运动传送带）”和“1202（桁架分拣到运动链板线)”时执行一下逻辑：
            //插入“打码结果基础表”说明：开始时间为当前时间，
            // 任务编号为入参任务编号，
            // 工位编号为第（6）步工位实体中的“smallCodingStationNoL1”，
            // 打码方式为1自动，套料图型号为入参的套料图型号，工件总数量和需打码数量都为第（8）不获取的需抓数量。
            //插入“打码结果工件表”说明：遍历第（8）获取的数据，
            // 插入到此表。其中工位编号为为第（6）步工位实体中的“smallCodingStationNoL1”，
            // 机器人/桁架为“”，开始时间为当前时间，
            // 结束打码时间为空，工件序号，工件SN和工件型号为遍历中工件信息，打码结果为-1（未打码）。
            String smallCodingStationNoL1 = station.getSmallCodingStationNoL1();

            if (!station.getExistPlateCoding() && !StringUtils.isEmpty(smallCodingStationNoL1)) {
                CodingResults codingResults = new CodingResults();
                codingResults.setTask_no(task_no);
                codingResults.setStation_no(smallCodingStationNoL1);
                Date start_time = new Date();
                codingResults.setStart_time(start_time);
                codingResults.setCode_way(1);
                codingResults.setCasing_model(casing_model);
                codingResults.setQty(finalPalletPreAllocatePartRealtimesList.size());
                codingResults.setNeed_code_qty(finalPalletPreAllocatePartRealtimesList.size());
                codingResultsService.save(codingResults);
                List<PalletPreAllocatePartRealtimes> preAllocatePartRealtimesList = finalPalletPreAllocatePartRealtimesList;
                for (int i = 0; i < preAllocatePartRealtimesList.size(); i++) {
                    PalletPreAllocatePartRealtimes realtimes = preAllocatePartRealtimesList.get(i);
                    int sort_number = realtimes.getSort_number();
                    String part_no = realtimes.getPart_no();//sn
                    String part_model = realtimes.getPart_model();
                    CodingResultParts codingResultParts = new CodingResultParts();
                    codingResultParts.setCoding_result(-1);
                    codingResultParts.setCoding_result_id(codingResults.getId());
                    codingResultParts.setSort_number(sort_number);
                    codingResultParts.setStart_time(start_time);
                    codingResultParts.setPart_no(part_no);
                    codingResultParts.setPart_model(part_model);
                    codingResultParts.setStation_no(smallCodingStationNoL1);
                    codingResultParts.setPlain_code_content(realtimes.getPlain_code_content());
                    codingResultParts.setGraph_code_content(realtimes.getGraph_code_content());
                    codingResultPartsService.save(codingResultParts);
                }
            }


            //（14）修改“工位运行状态表”中“工位运行状态”为“1（处理中）”。
            //根据停靠位通过工位编号从“工位运行状态表”查询数据是否存在。
            // 如果存在根据工位编号修改“工位运行状态表”中“工位运行状态”为“1（处理中）”，
            // 否则插入“工位运行状态表”，其中主键和工位编号都为当前停靠位，上级工位编号为一级工位，
            // 安全标志默认为0，工位运行状态为1（处理中）。
            StationRunStatus stationRunStatus = stationRunStatusService.findByField("station_no", station_no);
            if (stationRunStatus != null) {
                stationRunStatus.setRunning_status(1);
            } else {
                stationRunStatus = new StationRunStatus();
                stationRunStatus.setId(station_no);
                stationRunStatus.setStation_no(station_no);
                stationRunStatus.setParent_id(stationL1);
                stationRunStatus.setSafety_mark_status(0);
                stationRunStatus.setRunning_status(1);
            }
            stationRunStatusService.save(stationRunStatus);
            //（15）设置redis缓存中“iicpWeb:trussSortingStation1:hasNewTask”为false。
            //如果停靠位的“是否桁架分拣1工位”属性为true，赋值为false。
            if (station.getIsTrussSorting1Type()) {
                redisService.set(Global.redis_hasNewTask, false);
            }

//            //TODO:由于出现发送模版时查询实时表查不到数据是因为开线程时有时会比存实时表提交事务快，所以将这个线程放到后面
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    try {
//                        Thread.sleep(500);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
//                    startSortingService.startSorting(station_no, task_no, casing_model, finalPartList);
//                }
//            }).start();
            //（18）在发送开始分拣集合中添加数据，key为当前任务编号，value为“钢板就位任务工件Bean”（根据原调用视觉“发送钢板就位”方法的参数组装）。
            TaskAndParts taskAndParts = new TaskAndParts();
            taskAndParts.setTaskNo(task_no);
            taskAndParts.setCasingModel(casing_model);
            taskAndParts.setPartsOfStation3List(finalPartList);
            taskPartsMap.put(task_no, taskAndParts);

        }
        //（22）处理“已请求工件信息（托盘位置）未返回码盘结果表”数据。根据二级工位号从“已请求工件信息（托盘位置）未返回码盘结果表”删除对应数据。
        gotPositionNotReturnResultService.deleteByStationNo2(station_no);
        /**
         * （25）如果“停靠位实体”的“分拣策略”为“12联抓多工件多次抓取多次码放”，则遍历“得到机器人/桁架工位的按分拣策略排序后的工件列表”，执行以下逻辑：
         */
        if (station.getSortingStrategy() == 12) {
            for (PartsOfStation3 partsOfStation3 : partList) {
                //如果当前机器人对应的“套料图工件列表”不为空，则异步调用“预分配多工件抓取多次码放联抓信息”。入参为：上面获取的“生产任务编号”，当前三级工位编号，null，null，null。
                if (!partsOfStation3.getParts().isEmpty()) {
                    Station currentStation = stationService.getStationByNo(partsOfStation3.getSortingStationNo3());
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Thread.sleep(1000);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                            //todo 方法待补充
                            sortingStrategy12.preAssignParts(task_no, currentStation, null, null, null);
                        }
                    }).start();
                }
            }
        }
        log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】删除二级工位下的已请求工件信息未返回结果数据", atomicReference.get(), keyFieldsMap));

    }

    /**
     * 获取当前工位停靠钢板的任务实体
     * @param jsonObject
     * @return
     */
    public Object[] getStoppedSteelTask(JSONObject jsonObject,IicpResponseBody iicpResponseBody,
                                        AtomicReference<String> logStationNo,Station station2,LinkedHashMap<String, Object> keyFieldsMap,JSONObject requestBody) throws Exception {
        Object[] obj = new Object[3];
        Tasks tasks = new Tasks();
        Casings casings = new Casings();
        JSONObject jsonObjectRData = jsonObject;
//        JSONObject jsonObjectRData = jsonObject.getJSONObject("request_data");
        String task_no_r = StringUtils.getStringValue(jsonObjectRData.getString("task_no"));
        String casing_model_r = StringUtils.getStringValue(jsonObjectRData.getString("casing_model"));
        double offset_x = StringUtils.getDoubleValue(jsonObjectRData.getString("offset_x"));
        double offset_y = StringUtils.getDoubleValue(jsonObjectRData.getString("offset_y"));
        double center_reach_left = StringUtils.getDoubleValue(jsonObjectRData.getString("offset_angle"));
        double offset_angle = StringUtils.getDoubleValue(jsonObjectRData.getString("center_reach_left"));
        double center_reach_right = StringUtils.getDoubleValue(jsonObjectRData.getString("center_reach_right"));
        String logMsg="";
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        String task_no="";
        String casing_model="";
        //如果入参“任务编号”为空，并且入参“套料图型号”也为空，则执行以下逻辑
        if(StringUtils.isEmpty(task_no_r) && StringUtils.isEmpty(casing_model_r)){
            tasks = getEarliestNotProducedTask();
            if(tasks == null){
                logMsg = "从中控子系统接收【接收钢板就位】生产任务编号（task_no）不存在";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(10);// 0成功  1 失败
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                obj[0]=tasks;
                obj[1]=casings;
                obj[2]=iicpResponseBody;
                return obj;
            }
//            tasks=StringUtils.mapToEntity(taskList.get(0),Tasks.class);
            task_no = tasks.getTask_no();
            casing_model = tasks.getCasing_model();
            logMsg = "从中控子系统接收【接收钢板就位】请求报文中未提供生产任务编号与套料图型号，系统将自动为您分配一个最早创建的未生产任务并进行生产";
            log.debug(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        //如果入参“生产任务编号”不为空，则执行以下逻辑
        if(StringUtils.isNotEmpty(task_no_r)){

            tasks = receiveTaskService.findByField("task_no", task_no_r);
            // 如果任务不存在，则提示“从中控子系统【接收分拣任务开始信号】任务编号（task_no）不存在”。
            if (tasks == null) {
                logMsg = "从中控子系统接收【接收钢板就位】任务编号（task_no）不存在";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(10);// 0成功  1 失败 //10：生产任务不存在；(森峰)
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                obj[0]=tasks;
                obj[1]=casings;
                obj[2]=iicpResponseBody;
                return obj;
            }
            casing_model = tasks.getCasing_model();
            task_no=task_no_r;
            int casingStatus = tasks.getStatus();
            if (-1 == casingStatus || 0 == casingStatus) {
                logMsg = "从中控子系统接收【接收钢板就位】套料图型号（casing_model）正在解析中，不能下发任务";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(-1);// 0成功  1 失败
                if (casingStatus == 0 || casingStatus == -1) {
                    iicpResponseBody.setResponse_result(4);//4：套料图解析中（森峰）
                }
                if (casingStatus == 1) {
                    iicpResponseBody.setResponse_result(5);//5：套料图解析失败（森峰）
                }
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                obj[0]=tasks;
                obj[1]=casings;
                obj[2]=iicpResponseBody;
                return obj;
            }
            // 根据任务编号从“生产任务表”查询套料图型号，根据入参的套料图型号和查询出的套料图型号比较，如果不一样，
            // 则提示“从中控子系统【接收钢板到达缓存工位】套料图型号（casing_model）和任务编号不一致”。
            if(StringUtils.isNotEmpty(casing_model_r)){
                if (!tasks.getCasing_model().equals(casing_model_r)) {
                    logMsg = "从中控子系统接收【接收钢板就位】入参套料图型号与生产任务的套料图型号信息不一致";
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(11);// 0成功  1 失败
                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    obj[0]=tasks;
                    obj[1]=casings;
                    obj[2]=iicpResponseBody;
                    return obj;
                }
            }
            //验证当前任务是否正在执行。根据任务编号从“生产任务表”中查找当前任务状态，
            // 如果当前任务状态为人工分拣中/打码中/机器人分拣中/桁架分拣中，则提示“从中控子系统【接收分拣任务开始信号】当前任务正在执行”。
            int task_status = tasks.getTask_status();
            if (task_status == 1) {
                logMsg = "从中控子系统接收【接收钢板就位】当前任务正在执行中";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(11);// 0成功  1 失败
                //1:任务编号或任务号已存在，不能重复下发；(森峰)
                keyFieldsMap.put("ERROR", "正在执行的任务编号为【" + task_no + "】");
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                obj[0]=tasks;
                obj[1]=casings;
                obj[2]=iicpResponseBody;
                return obj;
            }
            logMsg = "从中控子系统接收【接收钢板就位】请求报文中已提供生产任务编号，依据所提供的生产任务进行生产";
            log.debug(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        //如果入参“套料图型号”不为空，或者“生产任务数据”实体不为空，则执行以下验证
        if(StringUtils.isNotEmpty(casing_model_r) || tasks != null){
            //验证“套料图型号”是否存在。
            // 根据套料图型号从“套料图表”中查找，如果不存在，
            // 则提示“从中控子系统【接收分拣任务开始信号】套料图型号（casing_model）不存在”。
            // 如果接口返回的（解析状态）不为2（解析成功）或3（部分工件解析成功），
            // 则提示“从中控子系统【接收分拣任务开始信号】套料图型号（casing_model）正在解析或解析失败，不能下发任务”。
            if(StringUtils.isEmpty(casing_model_r))casing_model_r=casing_model;
            casings = casingService.findByField("casing_model", casing_model_r);
            if (casings == null) {
                logMsg = "从中控子系统接收【接收钢板就位】套料图型号（casing_model）不存在";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(3);// 0成功  1 失败//3：套料图型号不存在；(森峰)
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                obj[0]=tasks;
                obj[1]=casings;
                obj[2]=iicpResponseBody;
                return obj;
            } else {
                int casingsStatus = casings.getStatus();
                if (2 != casingsStatus && 3 != casingsStatus) {
                    logMsg = "从中控子系统接收【接收钢板就位】套料图型号（casing_model）正在解析中或解析失败，不能下发任务";
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(4);//4：套料图解析中（森峰）
                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    obj[0]=tasks;
                    obj[1]=casings;
                    obj[2]=iicpResponseBody;
                    return obj;
                }
            }
            casing_model=casings.getCasing_model();
            //如果入参“生产任务编号”为空，则调用“根据套料图生成生产任务”。入参为任务编号（null）和套料图型号
            if(StringUtils.isEmpty(task_no)){
                tasks = generateTaskByCasingModel(null,casing_model,offset_x,offset_y,offset_angle,center_reach_left,center_reach_right);
                task_no=tasks.getTask_no();
                logMsg = "从中控子系统接收【接收钢板就位】请求报文中未包含生产任务编号，系统将根据入参中的套料图型号，自动触发新生产任务的创建流程，并执行该任务";
                log.info(logService.formatMap(logMsg, logStationNo.get(), requestBody + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            }
            int casingStatus = tasks.getStatus();
            // 表示是分拣工作站模式，则提示“从中控子系统接收【接收钢板就位】套料图解析配置失败，不能启动分拣，请先排查图纸解析成功后再试”。
            Boolean isSortingWorkstation = stationService.getPermissions().getBoolean("sortingWorkstation");//是否分拣工作站
            boolean isSortingType = station2.getIsSortingType();
            boolean isManualSortingType = station2.getIsManualSortingType();
            boolean isCodingType = station2.getIsCodingType();
            if (isCodingType || isSortingType){
                if (1 == casingStatus) {
                    iicpResponseBody.setResponse_result(-1);// 0成功  1 失败
                    iicpResponseBody.setResponse_result(5);//5：套料图解析失败（森峰）
                    List<Map<String, Object>> casingPartInfo = casingService.casingNeedPrePartInfo(casing_model, task_no, logStationNo.get());
                    if (casingPartInfo.size() > 0) {
                        if (StringUtils.getStringValue(casingPartInfo.get(0).get("coding_failed_demand")).equals("2")) { //0：不分拣，1：分拣不码盘（流件盘），2：分拣码放正常盘，3：分拣码放混码盘（暂不实现）
                            keyFieldsMap.put("DETAIL", "当前工位无可分拣的工件。如果认为存在问题，排查步骤为：1.钢板上没有需要在当前工位分拣的工件。2.钢板曾经在当前工位已分拣工件，无需再次分拣。3.钢板上需要在当前工位分拣的工件已在其它分拣工位分拣完成，无需再次分拣。");
                        } else {
                            keyFieldsMap.put("DETAIL", "当前工位配置为“打码失败不分拣”，需分拣工件列表中工件全部为打码配置失败，请检查图纸");
                        }
                    } else {
                        keyFieldsMap.put("DETAIL", "当前工位无可分拣的工件。如果认为存在问题，排查步骤为：1.钢板上没有需要在当前工位分拣的工件。2.钢板曾经在当前工位已分拣工件，无需再次分拣。3.钢板上需要在当前工位分拣的工件已在其它分拣工位分拣完成，无需再次分拣。");
                    }
                    if (isSortingWorkstation != null && !isSortingWorkstation) {
                        keyFieldsMap.put("DETAIL", "从中控子系统接收【接收钢板就位】套料图解析配置失败，不在当前工位分拣，流到下一工位");
                        //不为空，并且不是分拣工作站权限
                        Tasks finalTasks = tasks;
                        String finalCasing_model = casing_model;
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Thread.sleep(500);
                                } catch (InterruptedException e) {
                                    throw new RuntimeException(e);
                                }
                                sortingCompletedStationService.stationCompletionReport(finalTasks.getTask_group_no(), station2.getStationNo(), finalCasing_model, 1);
                            }
                        }).start();

                        logMsg = "从中控子系统接收【接收钢板就位】套料图解析配置失败，不在当前工位分拣，流到下一工位";
                        iicpResponseBody.setResponse_data(logMsg);
                        log.warn(logService.formatMap("从中控子系统接收【接收钢板就位】套料图解析配置失败，不在当前工位分拣，流到下一工位", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        //直接报工
                        log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】调用分拣完成报工接口", logStationNo.get(), requestStr, keyFieldsMap));
                    } else {
                        logMsg = "从中控子系统接收【接收钢板就位】套料图解析配置失败，不能启动分拣，请先排查图纸解析成功后再试";
                        iicpResponseBody.setResponse_data(logMsg);
//                        log.error(logService.formatMap("从中控子系统接收【接收钢板就位】套料图解析配置失败，不能启动分拣，请先排查图纸解析成功后再试", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    }
                    obj[0]=tasks;
                    obj[1]=casings;
                    obj[2]=iicpResponseBody;
                    return obj;
                }
            }

            if (isManualSortingType){
                if (1 == casings.getParse_status()) {
                    iicpResponseBody.setResponse_result(-1);// 0成功  1 失败
                    logMsg = "从中控子系统接收【接收钢板就位】套料图解析失败，不能启动分拣，请先排查图纸解析成功后再试";
                    iicpResponseBody.setResponse_data(logMsg);
//                    log.error(logService.formatMap("从中控子系统接收【接收钢板就位】套料图解析失败，不能启动分拣，请先排查图纸解析成功后再试", logStationNo.get(), requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    obj[0]=tasks;
                    obj[1]=casings;
                    obj[2]=iicpResponseBody;
                    return obj;
                }
            }

        }
        Map<String,Object> others = new LinkedHashMap<>();
        others.put("task_no",tasks.getTask_no());
        others.put("casing_model",casings.getCasing_model());
        iicpResponseBody.setResponse_data(logMsg);
        iicpResponseBody.setOther(others);
        iicpResponseBody.setResponse_result(0);
        obj[0]=tasks;
        obj[1]=casings;
        obj[2]=iicpResponseBody;
        return obj;
    }

    /**
     * 获取最早未生产任务
     * @return
     */
    public Tasks getEarliestNotProducedTask(){
        return receiveTaskService.findTask();
    }
    /**
     * 根据套料图生成生产任务
     * @param taskNo    生产任务编号
     * @param casingModel   套料图型号
     * @param steel_x_offset    钢板X方向偏移量
     * @param steel_y_offset    钢板Y方向偏移量
     * @param steel_angle_offset    钢板角度偏移量
     * @param center_reach_left     基于排版图原点的抓取点最左侧x坐标
     * @param center_reach_right    基于排版图原点的抓取点最右侧x坐标
     * @return
     */
    public Tasks generateTaskByCasingModel(String taskNo,String casingModel,double steel_x_offset,double steel_y_offset,double steel_angle_offset,double center_reach_left,double center_reach_right){
        //如果入参“生产任务编号”不为null,根据“生产任务编号”从“生产任务表”获取数据，如果数据不为空，则返回null
        if(StringUtils.isNotEmpty(taskNo)){
            Tasks tasks = receiveTaskService.findByField("task_no", taskNo);
            if(tasks!=null)return null;
        }
        Casings casings = casingService.findByField("casing_model", casingModel);
        Tasks tasks = new Tasks();
        if(null != casings){
            int casingsStatus = casings.getStatus();
            //二、如果套料图状态为2（解析配置成功）和3（部分解析配置成功）时：
            //（1）插入生产任务表。
            //①　获取套料图信息。根据套料图型号从“套料图表”获取套料图信息。
            //②　组织数据插入到“生产任务表”。
            //插入表参数说明:
            //任务编号：如果入参的任务编号为空，则自动生成任务编号。自动生成任务编号规则：“T”+yyyyMMddHHmmssSSS。
            //子任务编号：同任务编号。
            //套料图型号：入参套料图型号。
            //套料图状态：从第①步中获取。
            //任务状态：-1（已下发）。
            //套料图文件下载路径：
            // stationService.getParam("local_data_folder")+“\..\..\”+调用getParam("sys_code")+“casings\temp\”+第①步套料图型号+“_”+第①步套料图厚度+“.dxf”。
            //钢板材质：从第①步中获取。
            //钢板长度：从第①步中获取。
            //钢板宽度：从第①步中获取。
            //钢板厚度：从第①步中获取。
            //是否自动分拣工件：1。
            String currentYYYYMMDDHHMMSSSSS = DateUtils.getCurrentYYYYMMDDHHMMSSSSS();
            if (StringUtils.isEmpty(taskNo)) {
                taskNo = "T"+ currentYYYYMMDDHHMMSSSSS;
            }
            String task_id = taskNo;
            tasks.setId(task_id);
            tasks.setTask_no(taskNo);
            tasks.setTask_group_no(taskNo+"_1");
            tasks.setCasing_model(casingModel);
            tasks.setStatus(casingsStatus);
            tasks.setTask_status(-1);
            tasks.setCasing_url("");
            tasks.setSteel_material(casings.getSteel_material());
            tasks.setSteel_length(casings.getSteel_length());
            tasks.setSteel_width(casings.getSteel_width());
            tasks.setSteel_thickness(casings.getSteel_thickness());
            tasks.setAuto_sorting(1);
            tasks.setFeedback_successful(1);
            tasks.setSteel_x_offset(steel_x_offset);
            tasks.setSteel_y_offset(steel_y_offset);
            tasks.setSteel_angle_offset(steel_angle_offset);
            tasks.setCenter_reach_left(center_reach_left);
            tasks.setCenter_reach_right(center_reach_right);
            tasks.setTask_type(0);
            receiveTaskService.save(tasks);

            //已反馈解析成功结果：0。
            //（2）插入生产任务子表。
            //①　获取套料图工件列表。根据第（1）步中的①获取套料图表id，在根据套料图表id从“套料图工件表”获取工件列表。
            List<CasingPart> casingPartList = casingPartService.findByCasingId(casings.getId());
            casingPartList.forEach(casingPart -> {
                //②　遍历第①获取的套料图工件列表，将套料图工件插入到“生产任务子表”。
                TaskParts taskParts = new TaskParts();
                taskParts.setTask_id(task_id);
                taskParts.setPart_model(casingPart.getPart_model());
                taskParts.setPart_flow(casingPart.getPart_flow());
                taskParts.setPart_no(casingPart.getPart_no());
                taskParts.setGraph_code_content(casingPart.getGraph_code_content());
                taskParts.setPlain_code_content(casingPart.getPlain_code_content());
                taskParts.setSort_number(casingPart.getSort_number());
                taskParts.setPart_model_qty(casingPart.getPart_model_qty());
                taskParts.setPart_lenth(casingPart.getPart_length());
                taskParts.setPart_width(casingPart.getPart_width());
                taskParts.setPart_thickness(casingPart.getPart_thickness());
                taskParts.setPart_weight(casingPart.getPart_weight());
                taskParts.setSize_type_no(casingPart.getSize_type_no());
                taskParts.setSize_type_id(casingPart.getSize_type_id());
                taskParts.setProcess_route(casingPart.getProcess_route());
                taskParts.setMachine_type(casingPart.getMachine_type());
                taskParts.setAuto_sorting(casingPart.getAuto_sorting());
                taskParts.setCoding_status(casingPart.getCoding_status());
                taskParts.setCoding_result(-1);
                receiveTaskPartsService.save(taskParts);
            });
        }
        return tasks;
    }
    /**
     * 结束分拣处理公共方法
     *
     * @param task_no                任务编号
     * @param station_no             二级停靠位额
     * @param station_type           一级工位类型
     * @param endSortingType         结束方式  （1：自动分拣结束，2：自动强制结束（任务超时），0：手动强制结束（页面点击），3：手动强制报工（页面点击），4 手动确认最后一个工件分拣结果）
     * @param requestId              请求id
     * @param sub_pallet_no          子托盘编号
     * @param sub_pallet_sort_number 子托盘顺序号
     * @return
     */
    public boolean endSortingDispose(String task_no, String station_no, int station_type, int endSortingType, String requestId, String sub_pallet_no,
                                     Integer sub_pallet_sort_number) {
        //（1）如果工位类型是1501（桁架静止链板线码盘），按以下逻辑处理：
        int finish_way = 1;
        if (endSortingType == 0) {
            finish_way = 99;
        } else if (endSortingType == 2 || endSortingType == 1 || endSortingType == 4) {
            finish_way = 98;
        }
        Station stationByNo = stationService.getStationByNo(station_no);
        String logStationNo = stationByNo.getStationNoL1();
        Map<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("REQUEST_ID", requestId);
        log.debug(logService.formatMap("进入结束分拣处理公共方法开始", logStationNo, null, keyFieldsMap));
        //如果工位类型是1501（桁架静止链板线码盘），按以下逻辑处理：
        if (1501 == station_type)
        {
            log.debug(logService.formatMap("进入结束分拣处理公共方法----桁架码盘", logStationNo, null, keyFieldsMap));
            // VirtualPallets virtualPallets = virtualPalletsService.findByField("task_no",task_no);
            VirtualPallets virtualPallets = virtualPalletsService.findByID(task_no);
            log.debug(logService.formatMap("进入结束分拣处理公共方法----根据批次号查询虚拟托盘基础信息表", logStationNo, null, keyFieldsMap));
            if (virtualPallets != null) {
                keyFieldsMap.put("force_finish_status", virtualPallets.getForce_finish_status());
                log.debug(logService.formatMap("进入结束分拣处理公共方法----虚拟托盘基础信息表数据有值", logStationNo, null, keyFieldsMap));
                //①　判断当前任务“强制结束任务状态”是否为1（需结束），如果不为1（需结束）则执行第②步，否则执行以下逻辑。
                if (virtualPallets.getForce_finish_status() != 1 && virtualPallets.getReport_status() != 1) {
                    keyFieldsMap.put("endSortingType", endSortingType);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----虚拟托盘基础信息表数据强制结束码盘状态不是1", logStationNo, null, keyFieldsMap));
                    //②　根据输入参数“结束方式(1：自动分拣结束，2：自动强制结束（任务超时），0：手动强制结束（页面点击）)”，如果不是自动分拣结束执行第④步，否则执行第③步。
                    if (1 == endSortingType || 4 == endSortingType) {//如果是自动分拣结束
                        //③　判断当前工位是否分拣完成。
                        boolean returnStatus = estimateFinishSortingVirtual(task_no, station_no);
                        if (!returnStatus) {
                            return returnStatus;
                        }
                    }
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----结束任务开始", logStationNo, null, keyFieldsMap));
                    //执行④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                    sortingResultStationsService.updateEndTime2(task_no, station_no);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----更新分拣结果工位记录表数据的“结束时间”为当前时间", logStationNo, null, keyFieldsMap));
                    //修改“虚拟托盘基础信息表”中“强制结束任务状态”为2“已结束”。
                    virtualPallets.setForce_finish_status(2);
                    virtualPalletsService.save(virtualPallets);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----更新虚拟托盘基础信息表数据中“强制结束任务状态”为2“已结束”", logStationNo, null, keyFieldsMap));

//                    ⑤删除异常重发表业务主键（批次号）所有的报文
                    sendFailureMessagesService.deleteByBusinessKey(task_no);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----删除异常重发表业务主键（批次号）所有的报文", logStationNo, null, keyFieldsMap));
//                    调用“发送结束分拣钢板信号”接口（如果入参结束方式为0，状态需要改成99，否则98）。
                    finishSortingService.sendFinishSorting(station_no, finish_way, task_no, null, null, endSortingType);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----结束任务结束", logStationNo, null, keyFieldsMap));
//                    删除“虚拟托盘基础信息表”和“虚拟托盘工件表”
//                    根据任务号（虚拟托盘编号）和停靠工位号从“虚拟托盘基础信息表”获取获取批次id。
                    // deleteVirtualBasic(task_no, station_no);

                } else {//①　否则执行以下逻辑。
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----虚拟托盘基础信息表数据强制结束码盘状态是1", logStationNo, null, keyFieldsMap));
                    /*a.根据任务编号从“虚拟托盘基础信息表”获取“强制结束任务状态”和“强制报工状态”。
                      b.根据任务编号和停靠位从“已请求工件信息（托盘位置）未返回码盘结果表”获取数据。*/
                    int finish_status = virtualPallets.getForce_finish_status();

                    List<GotPositionNotReturnResult> byTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(task_no, station_no, requestId);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----finish_status=" + finish_status + ",byTaskNumberAndStation2.isEmpty()=" + byTaskNumberAndStation2.isEmpty(), logStationNo, null, keyFieldsMap));
                    // 如果“强制结束任务状态”为1（需结束）并且能结束（b步得到的结果为空），则执行调用第④-⑤-⑥步。
                    if (finish_status == 1 && byTaskNumberAndStation2.isEmpty()) {
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----分支1", logStationNo, null, keyFieldsMap));
                        //④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                        sortingResultStationsService.updateEndTime2(task_no, station_no);
                        //修改“虚拟托盘基础信息表”中“强制结束任务状态”为2“已结束”。
                        virtualPallets.setForce_finish_status(2);
                        virtualPalletsService.save(virtualPallets);
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----更新虚拟托盘基础信息表数据中“强制结束任务状态”为2“已结束”", logStationNo, null, keyFieldsMap));
                        //删除“虚拟托盘基础信息表”和“虚拟托盘工件表”
                        //根据任务号（虚拟托盘编号）和停靠工位号从“虚拟托盘基础信息表”获取获取批次id。
                        // deleteVirtualBasic(task_no, station_no);

                        //⑤删除异常重发表业务主键（批次号）所有的报文
                        sendFailureMessagesService.deleteByBusinessKey(task_no);
                        //⑥调用“发送结束分拣钢板信号”接口（如果入参结束方式为0，状态需要改成99，否则98）。
                        finishSortingService.sendFinishSorting(station_no, finish_way, virtualPallets.getId(), null, null, 0);
                        return true;
                    } else {//否则不能结束（执行第②步）
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----分支2", logStationNo, null, keyFieldsMap));
                        //②　根据输入参数“结束方式(1：自动分拣结束，2：自动强制结束（任务超时），0：手动强制结束（页面点击）)”，如果不是自动分拣结束执行第④步，否则执行第③步。
                        if (1 == endSortingType || 4 == endSortingType) {//如果是自动分拣结束
                            //③　判断当前工位是否分拣完成。
                            boolean returnStatus = estimateFinishSortingVirtual(task_no, station_no);
                            if (!returnStatus) {
                                return returnStatus;
                            }
                        }
                        //执行④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                        sortingResultStationsService.updateEndTime2(task_no, station_no);
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----更新分拣结果工位记录表数据的“结束时间”为当前时间", logStationNo, null, keyFieldsMap));
                        //修改“虚拟托盘基础信息表”中“强制结束任务状态”为2“已结束”。
                        virtualPallets.setForce_finish_status(2);
                        virtualPalletsService.save(virtualPallets);
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----更新虚拟托盘基础信息表数据中“强制结束任务状态”为2“已结束”", logStationNo, null, keyFieldsMap));
                    }

                }
            }

            //如果工位类型是1603（分拣后中大件静止链板线打码）
        }
        else if (1603 == station_type)
        {
            VirtualPallets virtualPallets = virtualPalletsService.findByID(task_no);
            if (virtualPallets != null) {
                //①　判断当前任务“强制结束任务状态”是否为1（需结束），如果不为1（需结束）则执行第②步，否则执行以下逻辑。
                int force_finish_status = virtualPallets.getForce_finish_status();
                int report_status = virtualPallets.getReport_status();
                if (force_finish_status != 1 && report_status != 1) {
                    //②　根据输入参数“结束方式(1：自动分拣结束，2：自动强制结束（任务超时），0：手动强制结束（页面点击）)”，如果不是自动分拣结束执行第④步，否则执行第③步。
                    if (1 == endSortingType || 4 == endSortingType) {//如果是自动分拣结束
                        //③　判断当前工位是否分拣完成。
                        boolean returnStatus = estimateFinishSortingVirtualCoding(task_no, station_no, sub_pallet_no);
                        if (!returnStatus) {
                            return returnStatus;
                        }
                    }
                    //执行④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                    sortingResultStationsService.updateEndTime2(task_no, station_no);
                    log.debug(logService.formatMap("进入结束分拣处理公共方法----更新分拣结果工位记录表数据的“结束时间”为当前时间", logStationNo, null, keyFieldsMap));

                    //⑤删除异常重发表业务主键（批次号）所有的报文
                    sendFailureMessagesService.deleteByBusinessKey(task_no);
                    //调用“发送结束分拣钢板信号”接口（如果入参结束方式为0，状态需要改成99，否则98）。
                    finishSortingService.sendFinishSorting(station_no, finish_way, task_no, sub_pallet_no, sub_pallet_sort_number, endSortingType);
                    //删除“虚拟托盘基础信息表”和“虚拟托盘工件表”
                    //根据任务号（虚拟托盘编号）和停靠工位号从“虚拟托盘基础信息表”获取获取批次id。
                    // deleteVirtualBasic(task_no, station_no);

                } else {//①　否则执行以下逻辑。
                    /*a.根据任务编号从“虚拟托盘基础信息表”获取“强制结束任务状态”和“强制报工状态”。
                      b.根据任务编号和停靠位从“已请求工件信息（托盘位置）未返回码盘结果表”获取数据。*/

                    List<GotPositionNotReturnResult> byTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(task_no, station_no, requestId);
                    // 如果“强制结束任务状态”为1（需结束）并且能结束（b步得到的结果为空），则执行调用第④-⑤-⑥步。
                    if (force_finish_status == 1 && byTaskNumberAndStation2.isEmpty()) {
                        //④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                        sortingResultStationsService.updateEndTime2(task_no, station_no);
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----更新分拣结果工位记录表数据的“结束时间”为当前时间", logStationNo, null, keyFieldsMap));
                        //删除“虚拟托盘基础信息表”和“虚拟托盘工件表”
                        //根据任务号（虚拟托盘编号）和停靠工位号从“虚拟托盘基础信息表”获取获取批次id。
                        // deleteVirtualBasic(task_no, station_no);

                        //⑤删除异常重发表业务主键（批次号）所有的报文
                        sendFailureMessagesService.deleteByBusinessKey(task_no);
                        //⑥调用“发送结束分拣钢板信号”接口（如果入参结束方式为0，状态需要改成99，否则98）。
                        finishSortingService.sendFinishSorting(station_no, finish_way, virtualPallets.getId(), sub_pallet_no, sub_pallet_sort_number, endSortingType);
                        return true;
                    } else {//否则不能结束（执行第②步）
                        //②　根据输入参数“结束方式(1：自动分拣结束，2：自动强制结束（任务超时），0：手动强制结束（页面点击）)”，如果不是自动分拣结束执行第④步，否则执行第③步。
                        if (1 == endSortingType|| 4 == endSortingType) {//如果是自动分拣结束
                            //③　判断当前工位是否分拣完成。
                            boolean returnStatus = estimateFinishSortingVirtualCoding(task_no, station_no, sub_pallet_no);
                            if (!returnStatus) {
                                return returnStatus;
                            }
                        }
                        //执行④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                        sortingResultStationsService.updateEndTime2(task_no, station_no);
                        log.debug(logService.formatMap("进入结束分拣处理公共方法----更新分拣结果工位记录表数据的“结束时间”为当前时间", logStationNo, null, keyFieldsMap));
                    }

                }
            }


        }
        else
        {//（3）如果工位类型不是1501（桁架静止链板线码盘）和1603（分拣后中大件静止链板线打码），按以下逻辑处理：
            //①　根据当前任务的“强制结束任务状态”、“强制报工状态”、“暂停任务状态”执行不同的逻辑处理。
            Tasks task_no1 = receiveTaskService.findByField("task_no", task_no);
            if (task_no1 != null) {
                ////a.	根据任务编号从“生产任务表”获取“强制结束任务状态”、“强制报工状态”和“暂停任务状态”、“任务组编号”。
                Integer forceFinishStatus = task_no1.getForce_finish_status();//强制结束任务状态
                Integer reportStatus = task_no1.getReport_status();//强制报工状态
                Integer pauseStatus = task_no1.getPause_status();//暂停任务状态
                String taskGroupNo = task_no1.getTask_group_no();//任务组编号
                //b.	根据任务编号和停靠位从“已请求工件信息（托盘位置）未返回码盘结果表”获取数据。
                List<GotPositionNotReturnResult> byTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(task_no, station_no, requestId);
                if (forceFinishStatus != 1 && reportStatus != 1&&pauseStatus!=1) {
                    if (1 == endSortingType|| 4 == endSortingType) {//如果是自动分拣结束
                        boolean returnStatus = estimateFinishSortingReal(taskGroupNo,task_no, station_no);
                        if (!returnStatus) {
                            return returnStatus;
                        }
                    }
                    //TODO:太重步进逻辑中需要再桁架分拣2工位考虑1工位是否需要一起步进
                    isTriggerStep(station_no);
                    //④　处理预分配数据
                    disposePreAllocateData(taskGroupNo,task_no, station_no, endSortingType, requestId);
                    //⑤　根据业务主键（任务编号）和工位编号删除“异常重发表”所有的报文。
                    sendFailureMessagesService.deleteByBusinessKey(task_no);
                    //⑦　调用“发送结束分拣钢板信号”接口。
                    finishSortingService.sendFinishSorting(station_no, finish_way, task_no, null, null, endSortingType);
                } else {
                    //①　否则执行以下逻辑。
                    int finish_status = forceFinishStatus;
                    Integer report_status = reportStatus;
                    //如果“强制结束任务状态”为“1需结束”或者“暂停任务状态”为“1需暂停”，并
                    // 且能结束（b步得到的结果为空），则执行调用第④-⑤-⑥步结束。否则不能结束（执行第②步）
                    if ((finish_status == 1||pauseStatus==1) && byTaskNumberAndStation2.isEmpty()) {
                        //TODO:太重步进逻辑中需要再桁架分拣2工位考虑1工位是否需要一起步进
                        isTriggerStep(station_no);
                        //④处理预分配数据
                        disposePreAllocateData(taskGroupNo,task_no, station_no, endSortingType, requestId);
                        //⑤据业务主键（任务编号）删除“异常重发表”所有的报文
                        sendFailureMessagesService.deleteByBusinessKey(task_no);
                        endSortingType = endSortingType == 3?endSortingType: forceFinishStatus == 1 && task_no1.getAction_after_finished() != 2 ? 0 : endSortingType;
                        //⑦　调用“发送结束分拣钢板信号”接口。
                        if (task_no1.getPause_status()==1||task_no1.getPause_status()==2){
                            endSortingType = 2;//暂停任务增加补丁
                        }
                        finishSortingService.sendFinishSorting(station_no, finish_way, task_no, null, null, endSortingType);
                    } else if (report_status == 1 && byTaskNumberAndStation2.isEmpty()) {
                        //如果“强制报工状态”为1（需报工）并且能报工（b步得到的结果为空），则执行调用第④-⑤-⑧步结束，否则不能报工（执行第②步）
                        //TODO:太重步进逻辑中需要再桁架分拣2工位考虑1工位是否需要一起步进
                        isTriggerStep(station_no);
                        //④处理预分配数据
                        disposePreAllocateData(taskGroupNo,task_no, station_no, endSortingType, requestId);
                        //⑤据业务主键（任务编号）删除“异常重发表”所有的报文
                        sendFailureMessagesService.deleteByBusinessKey(task_no);
                        // ⑧模拟调用“接收安全标志”接口。入参为当前停靠位
                        simulationInvokReceiptSafeSign(station_no);
                    } else {
                        if (1 == endSortingType || 4 == endSortingType) {//如果是自动分拣结束
                            boolean returnStatus = estimateFinishSortingReal(taskGroupNo,task_no, station_no);
                            if (!returnStatus) {
                                return returnStatus;
                            }
                        }
                        //TODO:太重步进逻辑中需要再桁架分拣2工位考虑1工位是否需要一起步进
                        isTriggerStep(station_no);
                        //④处理预分配数据
                        disposePreAllocateData(taskGroupNo,task_no, station_no, endSortingType, requestId);
                        //⑤据业务主键（任务编号）删除“异常重发表”所有的报文
                        sendFailureMessagesService.deleteByBusinessKey(task_no);
                        //⑦
                        finishSortingService.sendFinishSorting(station_no, finish_way, task_no, null, null, endSortingType);

                    }
                }
            }
        }
        return true;
    }


    /**
     * 判断当前工位是否分拣完成(桁架打码)
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public boolean estimateFinishSortingVirtualCoding(String task_no, String station_no, String sub_pallet_no) {
        //②　根据输入参数“结束方式”，如果不是自动分拣结束执行第③步，否则执行第②步。
        List<Map<String, Object>> virtualPalletPartsMapList = virtualPalletPartsService.getByTaskNoAndStationCoding(task_no,
                station_no, 3, -1, sub_pallet_no);
        if (virtualPalletPartsMapList != null && virtualPalletPartsMapList.size() > 0) {
            return false;
        }
        return true;
    }

    /**
     * 判断当前工位是否分拣完成(桁架码盘)
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public boolean estimateFinishSortingVirtual(String task_no, String station_no) {
        //②　根据输入参数“结束方式”，如果不是自动分拣结束执行第③步，否则执行第②步。
        List<Map<String, Object>> virtualPalletPartsMapList = virtualPalletPartsService.getByTaskNoAndStation(task_no,
                station_no, 5, 0);
        if (virtualPalletPartsMapList != null && virtualPalletPartsMapList.size() > 0) {
            return false;
        }
        return true;
    }

    /**
     * 删除“虚拟托盘基础信息表”和“虚拟托盘工件表”
     *
     * @param task_no
     * @param station_no
     */
    public void deleteVirtualBasic(String task_no, String station_no) {
        List<VirtualPallets> virtualPalletsList = virtualPalletsService.findByTaskNoAndStationNo(task_no, station_no, null, null, null);
        if (!virtualPalletsList.isEmpty()) {
            String virtualPalletId = virtualPalletsList.get(0).getId();
            virtualPalletsService.delete(virtualPalletId);
            virtualPalletPartsService.deleteVirtualPalletId(virtualPalletId);
        }
    }

    /**
     * 判断当前工位是否分拣完成(实际钢板分拣)/判断当前工位是否打码完成
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public boolean estimateFinishSortingReal(String taskGroupNo,String task_no, String station_no) {
        Station stationByNo = stationService.getStationByNo(station_no);
        if(stationByNo.getIsCodingType()){
            List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesByTaskNo = palletPreAllocatePartRealtimesService.findPalletPreAllocatePartRealtimesByTaskNo(task_no, 0);
            if(!palletPreAllocatePartRealtimesByTaskNo.isEmpty())
            return false;
        }else{
            boolean hasRealPallets = stationByNo.getHasRealPallets();
            int sllocated = 0;
            if (hasRealPallets) {
                sllocated = 1;
            }
            int sortingStrategy = stationByNo.getSortingStrategy();
            List<Map<String, Object>> allocatedMapList =
                    palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo2(taskGroupNo, station_no, null, sllocated, "0,2",sortingStrategy);
            //根据任务组编号和停靠工位号从“托盘预分配工件实时表”查询当前停靠位状态为未分拣（0：未分拣，1：已分拣（分拣成功），2：分拣中，3：无法分拣（超出托盘等原因），4：分拣失败，5：托盘无法放置该工件）
            // “是否已分配”为不是无法分配（0：未分配，1：已分配，2：无法分配）的工件列表。
            // 如果数据大于0，返回false，否则说明钢板在该工位分拣完成，则执行第③步。
            List<Map<String, Object>> unAllocatedMapList =
                    palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(task_no, station_no);
            Map<String, Object> map = new HashMap<>();
            map.put("allocatedMapList", allocatedMapList);
            map.put("unAllocatedMapList", unAllocatedMapList);

            Map<String, Object> keyFieldsMap = new HashMap<>();
            keyFieldsMap.put("task_no", task_no);
            keyFieldsMap.put("station_no2", station_no);

            log.debug(logService.formatMap("判断当前工位是否分拣完成", stationByNo.getStationNoL1(), JSON.toJSONString(map), keyFieldsMap));

            if (unAllocatedMapList != null && unAllocatedMapList.size() > 0) {
                return false;
            }
            if (allocatedMapList != null && allocatedMapList.size() > 0) {
                return false;
            }
            try{
                String sql = "select COUNT(id) as qty,allocated,`status` FROM pallet_pre_allocate_part_realtimes WHERE task_no = '"
                        +task_no+"' AND station_no = '"+station_no+"' GROUP BY allocated,`status` ORDER BY allocated,`status`";
                List<Map<String, Object>> palletPreMapList =
                        palletPreAllocatePartRealtimesService.findListBySql(sql,null);
                map.put("palletPreMapList", palletPreMapList);
                log.debug(logService.formatMap("当前工位是实时表数据分配状态和分拣状态情况", stationByNo.getStationNoL1(), JSON.toJSONString(map), keyFieldsMap));
            }catch (Exception e){
                keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                log.debug(logService.formatMap("当前工位是实时表数据分配状态和分拣状态情况获取异常", stationByNo.getStationNoL1(), JSON.toJSONString(map), keyFieldsMap));
            }
        }
        //TODO 20240307没有发finishsorting，拦截安全标志----start
        //将当前任务的“（强制）结束任务状态”修改为“2（已结束）”
        receiveTaskService.updateForceFinishStatusByTaskNo(task_no,2);
        //TODO 20240307没有发finishsorting，拦截安全标志----end
        return true;
    }

    /**
     * ④　处理预分配数据。
     *
     * @param task_no
     * @param station_no
     * @param endSortingType
     */
    public void disposePreAllocateData(String taskGroupNo,String task_no, String station_no, int endSortingType, String requestId) {

        List<Map<String, Object>> allocatedMapList =
                palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(taskGroupNo, station_no, null, 1, 0);
        ////当前停靠位“是否已分配”为"无法分配"的工件列表
        List<Map<String, Object>> errorAllocatedMapList =
                palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(taskGroupNo, station_no, null, 2, null);
        //处理预分配数据
        //处理无法分配的工件数据
        if (errorAllocatedMapList != null && errorAllocatedMapList.size() > 0) {
            for (Map<String, Object> map : errorAllocatedMapList) {
                String layerSecondStationNo = StringUtils.getStringValue(map.get("station_no"));
                String partModel = StringUtils.getStringValue(map.get("part_model"));
                int sortNumber = StringUtils.getIntegerValue(map.get("sort_number"));

                sortingResultPartsService.updateSortedState(layerSecondStationNo, partModel, sortNumber, 3);
            }
        }
        Station layerSecondStation = palletPreAllocatePartRealtimesService.getStationByNo(station_no);
        /**
         * 2)如果“二级工位实体”的“分拣策略”为“8考虑托盘偏载的分拣码盘”，则调用“结束分拣后托盘回退处理”。
         */
        if (layerSecondStation.getSortingStrategy() == 8) {
            Tasks task = receiveTaskService.findByID(task_no);
            rollbackPalletAfterEndSorting(task, station_no);
        }
        //处理已分配未分拣的工件数据
        if(layerSecondStation.getSortingStrategy() == 12){
            List<Map<String, Object>> stackedPartsIdList = palletPostStackPartService.getStackedPartsListByStation2Id(station_no);
            Set<String> palletBasicIdSet = new HashSet<>();
            for(Map<String, Object> map : stackedPartsIdList){
                String id = StringUtils.getStringValue(map.get("id"));
                String palletBasicId = StringUtils.getStringValue(map.get("pallet_basic_id"));
                if(StringUtils.isNotEmpty(id)){
                    palletPostStackPartService.delete(id);
                    palletPreStackPartService.delete(id);
                }
                if(StringUtils.isNotEmpty(palletBasicId) && !palletBasicIdSet.contains(palletBasicId)){
                    PalletBasic palletBasic = palletBasicService.findByID(palletBasicId);
                    if(palletBasic != null && palletBasic.getPre_qty() == 0){
                        palletBasic.setPart_flow("");
                        palletBasicService.save(palletBasic);
                        palletBasicIdSet.add(palletBasicId);
                    }
                    String deleteKey = "iicp:pallet:PalletGridData:"+palletBasicId;
                    redisService.del(deleteKey);
                }
            }
        }

        if (allocatedMapList != null && allocatedMapList.size() > 0) {
            HashSet<String> palletPositionSet = new HashSet<>();
            for (Map<String, Object> map : allocatedMapList) {
                String layerSecondStationNo = StringUtils.getStringValue(map.get("station_no"));
                String partModel = StringUtils.getStringValue(map.get("part_model"));
                int sortNumber = StringUtils.getIntegerValue(map.get("sort_number"));
                requestId = StringUtils.getStringValue(map.get("request_id"));
                String palletPositionNo = StringUtils.getStringValue(map.get("pallet_position_no"));
                int sortedState = 99;
                if (0 == endSortingType) {
                    sortedState = 99;
                } else if (endSortingType == 2) {
                    sortedState = 98;
                }
                if (13==layerSecondStation.getSortingStrategy()){
                    try {
                        iicpLock.palletLock(palletPositionNo);
                        Station stationByNo = stationService.getStationByNo(station_no);
                        if (palletPositionSet.contains(palletPositionNo)){
                            continue;
                        }
                        palletCommonService.rollbackPartByPallet(palletPositionNo, stationByNo);
                        palletPositionSet.add(palletPositionNo);
                    }finally {
                        iicpLock.unPalletLock(palletPositionNo);
                    }

                }else {
//                    b.如果“二级工位实体”的“分拣策略”不为“8考虑托盘偏载的分拣码盘”和“13 联抓多工件同时抓取多次码放”，则调用“单个工件托盘数据回退”公共方法。
                    if (layerSecondStation.getSortingStrategy() !=8){
                        try {
                            iicpLock.palletLock(palletPositionNo);
                            palletizerStrategy1.singlePartPredistributionRollback(task_no, station_no, partModel, sortNumber,
                                    layerSecondStation.getSortingStrategy(), layerSecondStation.getStationType(), palletPositionNo, "", sortedState, requestId, null,null,null);//TODO 这里需要修改 最后一个参数新加的托盘编号
                        } finally {
                            iicpLock.unPalletLock(palletPositionNo);
                        }
                    }
                }

                sortingResultPartsService.updateSortedState(layerSecondStationNo, partModel, sortNumber, sortedState);
                //④修改“分拣结果工位记录表”的“结束时间”为当前时间。
                sortingResultStationsService.updateEndTime2(task_no, station_no);
            }
        }
        //3)处理未分配和未分拣的工件数据。
        Station station = stationService.getStationByNo(station_no);
        //前一个二级工位编号 同一个一级工位下有多个停靠位时，根据该字段获取兄弟级别前一个二级工位编号 没有则为空字符串
        String previousStationNoL2 = station.getPreviousStationNoL2();
        //后一个二级工位编号 同一个一级工位下有多个停靠位时，根据该字段获取兄弟级别后一个二级工位编号 没有则为空字符串
        String nextStationNoL2 = station.getNextStationNoL2();
        //如果previousStationNoL2为空 字符串nextStationNoL2为空字符串，则根据任务组编号和停靠位将“托盘预分配工件实时表”将分拣状态为“0（未分拣）”并且分配状态为“0（未分配）”的工件删除。
        //如果previousStationNoL2不为空 字符串nextStationNoL2为空字符串，则根据任务编号和停靠位将“托盘预分配工件实时表”将分拣状态为“0（未分拣）”并且分配状态为“0（未分配）”的工件删除。
        if (StringUtils.isEmpty(nextStationNoL2)) {
            String sql = "delete from pallet_pre_allocate_part_realtimes where task_group_no = '" + taskGroupNo + "' and station_no = '" + station_no + "' and status = 0 and  allocated = 0";
            palletPreAllocatePartRealtimesService.execteSql(sql, null);
            //如果nextStationNoL2不为空字符串 previousStationNoL2为空字符串，则通过任务编号和停靠位从“托盘预分配工件实时表”中修改“分配状态”为“未分配”的工件“分拣状态”为“分拣失败”。
        } else if (StringUtils.isEmpty(previousStationNoL2)) {
            String sql = "update  pallet_pre_allocate_part_realtimes set status = 4  where  allocated = 0 and status = 0 and task_group_no = '" + taskGroupNo + "'  and station_no = '" + station_no + "'";
            palletPreAllocatePartRealtimesService.execteSql(sql, null);
        }
        //将redis中托盘的缓存数据删除
        List<PalletBasic> palletBasicList = palletBasicService.getByStationNo2(station_no);
        for(PalletBasic pb : palletBasicList){
            String palletBasicId = pb.getId();
            String palletKey2 = "iicp:pallet:PalletGridData:" + palletBasicId;
            redisService.del(palletKey2);

        }


    }

    /**
     * （1）StartSortTaskService中业务处理方法名：
     * 方法名称：rollbackPalletAfterEndSorting(Task task，String station_no2)
     * 入参：task 任务实体，station_no2 二级工位编号
     * 返回值：
     */
    public void rollbackPalletAfterEndSorting(Tasks task, String station_no2){
        /**
         * (1)获取“需处理托盘列表”。从“托盘预分配工件实时表”查询出“托盘位置编号”，“三级工位编号”。
         * 查询条件：“生产任务编号”为入参“生产任务实体”的“任务编号”，“工位编号”为入参“二级工位编号”，“分配状态”为“1 已分配”。分组条件：按“托盘位置编号”、“三级工位编号”分组。
         */
        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.getByTaskNoAndStationNoAndAllocated(task.getTask_no(), station_no2, 1);

        List<PalletBasic> palletBasics = palletBasicService.findListByField("status", 1);


        //过滤托盘位置编号不在palletBasics列表实体中的位置编号存在
        palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimes.stream().filter(palletPreAllocatePartRealtime -> palletBasics.stream().anyMatch(palletBasic -> palletBasic.getPallet_position_id().equals(palletPreAllocatePartRealtime.getPallet_position_no()))).collect(Collectors.toList());

        /**
         * (2)遍历获取“需处理托盘列表”，执行以下逻辑：
         */
        for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtime : palletPreAllocatePartRealtimes) {
            /**
             * ①获取“三级工位实体”。根据当前记录“三级工位编号”调用“BaseService”类的“getStationByNo”方法。
             */
            Station station = stationService.getStationByNo(palletPreAllocatePartRealtime.getSort_station());
            /**
             * ②拉走已码放工件的托盘或回退空托盘预码放信息。调用《项目模块设计说明书(托盘处理)》中的“启动更换托盘（简化参数）”方法。入参为：
             * 拉走托盘位置编号：当前记录的“托盘位置编号”。
             * 需拉回托盘的工件型号：空字符串。
             * 三级工位实体：上面获取的“三级工位实体”。
             */
            palletCommonService.startToChangePallet(palletPreAllocatePartRealtime.getPallet_position_no(), "", station);
        }
    }

    /**
     * ⑦　模拟调用“接收安全标志”接口。入参为当前停靠位
     *
     * @param station_no
     */
    public void simulationInvokReceiptSafeSign(String station_no) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no", station_no);
        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("data", map);
        hashMap.put("message", "OK");
        hashMap.put("status", 0);

        DeviceSecurityService bean = BeanUtil.getBean(DeviceSecurityService.class);
        bean.receiveSafetyMark(new JSONObject(hashMap), null,new AtomicReference<>(),new LinkedHashMap<>());
    }

    /**
     * 是否触发步进
     *
     * @param station_no 二级工位
     */
    public void isTriggerStep(String station_no) {
        String systemCode = stationService.getParam("sys_code");
        if (systemCode.equals("tz_fj")) {
            Station station = stationService.getStationByNo(station_no);
            if (station.getStationTypeL1() == Global.stationType_1201 && station.getIsTrussSorting2Type()) {
                List<Station> stations = stationService.cloudStations(1, station_no, null,3);
                if(!stations.isEmpty()){
                    StationPalletRelation stationPalletRelation = stationPalletRelationService.findPalletByStationAndStatus(stations.get(0).getStationNo());
                    if (stationPalletRelation != null) {
                        String pallet = stationPalletRelation.getPalletPositionId();
                        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
                        if (palletBasic == null) {
                            sortingSystemDataInterfaceTransitionController.palletStep(pallet);
                        } else {
                            List<PalletPostStackPart> pallet_basic_id = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
                            if (pallet_basic_id == null || pallet_basic_id.size() <= 0) {

                                sortingSystemDataInterfaceTransitionController.palletStep(pallet);
                            }
                        }

                    }
                }
            }


        }

    }

    /**
     * 获取未超出托盘的工件列表
     * @param partPrelist 带工件长宽的工件列表
     * @param stations 停靠位下的三级工位列表
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> getAvailablePartList( List<Map<String, Object>> partPrelist, List<Station> stations,String station1,LinkedHashMap<String, Object> keyFieldsMap){
        //声明“托盘预分配工件列表”。
        List<PalletPreAllocatePartRealtimes> finalPalletPreAllocatePartRealtimesList = new ArrayList<PalletPreAllocatePartRealtimes>();
        //获取“实物托盘工件间安全距离”。从系统参数中获取“实物托盘工件间安全距离”
        int safe = Integer.valueOf(palletPostStackPartService.getParam("part_interval"));
        //获取“三级工位下的托盘尺寸列表”。“托盘类型配置表”、“托盘位置配置表”和“工位托盘关系表”联表查询去重后的托盘尺寸类型。联表条件：“托盘类型配置表”的id等于“托盘位置配置表”的“托盘类型ID”，“托盘位置配置表”的id等于“工位托盘关系表”的“托盘位置ID”。查询条件：“工位托盘关系表”的“三级工位ID”包含入参“三级工位实体列表”的“工位编号”。排序：“托盘类型配置表”的“托盘长度”倒序，“托盘宽度”倒序
        List<Map<String,Object>> palletTypes = palletTypeService.getPalletTypes(stations);
        List<Map<String,Object>> filterOutParts = new ArrayList<>();//过滤掉的工件大于托盘的工件列表
        String partModels= "";
        for(Map<String, Object> map : partPrelist){
            PalletPreAllocatePartRealtimes ppapr = new PalletPreAllocatePartRealtimes();
            boolean isIncluded =false;
            String size_type_no = StringUtils.getStringValue(map.get("size_type_no"));
            for(int i=0;i<palletTypes.size();i++){
                Map<String,Object> palletType = palletTypes.get(i);
                String partTypes = StringUtils.getStringValue(palletType.get("part_types"));
                if(StringUtils.isNotEmpty(partTypes)){
                    if(partTypes.contains(size_type_no)){
                        isIncluded =true;
                        break;
                    }
                }else{
                    //如果“三级工位下的托盘尺寸列表”长度等于当前索引，“可放置工件尺寸类型”为空，则设置“是否包含工件尺寸类型”为true。
                    //不知道“如果“三级工位下的托盘尺寸列表”长度等于当前索引，”为什么有这个条件，bug11094修改
                    isIncluded =true;
                    break;
//                    if(palletTypes.size()==i&&StringUtils.isEmpty(partTypes)){
//                        isIncluded =true;
//                    }
                }
            }
            if(!isIncluded)continue;
            //当前工位最大的托盘长度
            double max_length = StringUtils.getDoubleValue(palletTypes.get(0).get("length"));
            //当前工位最大的托盘宽度
            double max_width = StringUtils.getDoubleValue(palletTypes.get(0).get("width"));
            //当前工件包含安全距离的工件长度
            double nowPartLength = StringUtils.getDoubleValue(map.get("part_length"))+(2*safe);
            //当前工件包含安全距离的工件宽度
            double nowPartWidth = StringUtils.getDoubleValue(map.get("part_width"))+(2*safe);
//            if("150927C".equals(StringUtils.getStringValue(map.get("part_model")))){
//                System.out.println("1111111111111111111111111111111111");
//            }
            if(nowPartLength < max_length && nowPartWidth < max_width){
                ppapr.setId(StringUtils.getStringValue(map.get("id")));
                ppapr.setTask_no(StringUtils.getStringValue(map.get("task_no")));
                ppapr.setCasing_model(StringUtils.getStringValue(map.get("casing_model")));
                ppapr.setCasing_part_id(StringUtils.getStringValue(map.get("casing_part_id")));
                ppapr.setPart_model(StringUtils.getStringValue(map.get("part_model")));
                ppapr.setSort_number(StringUtils.getIntegerValue(map.get("sort_number")));
                ppapr.setPart_no(StringUtils.getStringValue(map.get("part_no")));
                ppapr.setSize_type_no(StringUtils.getIntegerValue(map.get("size_type_no")));
                ppapr.setGrab_type(StringUtils.getIntegerValue(map.get("grab_type")));
                ppapr.setPlain_code_content(StringUtils.getStringValue(map.get("plain_code_content")));
                ppapr.setGraph_code_content(StringUtils.getStringValue(map.get("graph_code_content")));
                ppapr.setPart_flow(StringUtils.getStringValue(map.get("part_flow")));
                ppapr.setVersion(StringUtils.getIntegerValue(map.get("version")));
                finalPalletPreAllocatePartRealtimesList.add(ppapr);
            }else{
                Map<String,Object> fo = new LinkedHashMap<>();
                fo.put("sort_number",StringUtils.getIntegerValue(map.get("sort_number")));
                filterOutParts.add(fo);
                partModels= partModels + StringUtils.getIntegerValue(map.get("sort_number")) + ", ";
            }
        }
        if(filterOutParts.size()>0){
            if(StringUtils.isNotEmpty(partModels))partModels=partModels.substring(0,partModels.length()-2);
            keyFieldsMap.put("PART_MODEL",partModels);
            keyFieldsMap.put("DETAIL",filterOutParts);
            log.info(logService.formatMap("从中控子系统接收【接收钢板就位】存在工件尺寸+2倍安全距离大于托盘尺寸的工件，这些不再分拣", station1, null, keyFieldsMap));
        }
        return finalPalletPreAllocatePartRealtimesList;
    }


}


