package com.tjpd.sortingMatching.ccs.receiveTask.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.*;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskPartsDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.CodingTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.ccs.steelRealtimes.service.SteelRealTimesService;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.controller.TaskAnalysisResultController;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.detectionResult.NotSortResultService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ReceiveTaskService extends BaseService<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReceiveTaskDao receiveTaskDao;//生产任务表
    @Autowired
    private ReceiveTaskPartsDao receiveTaskPartsDao;//生产任务字表
    @Autowired
    private VirtualPalletsService virtualPalletsService;//虚拟托盘基础信息表
    @Autowired
    private SortingResultsService sortingResultsService;//分拣结果基础表
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;//托盘预分配工件实时表
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;//托盘预分配工件历史表
    @Autowired
    private StationService stationsService;//工位表
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SteelRealTimesService steelRealTimesService;//钢板信息实时表
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private StartSortingService startSortingService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private GotPositionNotReturnResultService getGotPositionNotReturnResultService;
    @Autowired
    private CodingTaskService codingTaskService;
    @Autowired
    private DeviceSecurityService deviceSecurityService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private NotSortResultService notSortResultService;

    @Override
    public BaseDao<Tasks> getDao() {
        return receiveTaskDao;
    }

    /**
     * 根据时间段删除钢板数据和图
     *
     * @param beginDate 开始时间
     * @param EndDate   结束时间
     * @param flag  1页面调用；2接口调用
     */
    public void deleteData(String beginDate, String EndDate, String task_id,int flag) {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("TASK_NO", task_id);
        String stationNoL1 = "XTJK";
        Boolean isSaveLog = false;
        String logMsgPrefix = flag==1?"人工点击【批量删除】按钮":"从中控子系统【接收删除生产任务】";
        if (StringUtils.isEmpty(task_id)) {//根据选择时间段删除
            List<Map<String, Object>> missionList = receiveTaskDao.findByDateBatch(beginDate, EndDate);
            for (Map<String, Object> map : missionList) {
                String id = StringUtils.getStringValue(map.get("id"));
                String station_no = StringUtils.getStringValue(map.get("station_no"));
                String task_no = StringUtils.getStringValue(map.get("task_no"));
                Station stationByNo = stationsService.getStationByNo(station_no);
                stationNoL1 = stationByNo.getStationNoL1();
                if(stationByNo.getStationLevel() == 1 && stationByNo.getStationTypeL1()>1900 && stationByNo.getStationTypeL1()<1999){
                    keyFieldsMap.put("TASK_NO", task_no);
                     isSaveLog = true;
                    // 打磨任务
                    String polishWaitStations = stationByNo.getPolishWaitStations();
                    //根据逗号拆分polishWaitStations
                    String[] split = polishWaitStations.split(",");
                    for (String s : split) {
                        Station station1 = stationsService.getStationByNo(s);
                        redisService.del(Global.redis_polishPolishMessage + station1.getStationNo());
                    }
                    AtomicReference<String> logStationNo = new AtomicReference<>(stationByNo.getStationNoL1());
                    boolean process = notSortResultService.startingGrinding(stationByNo, logStationNo, keyFieldsMap);
                }else{
                    int task_status = StringUtils.getIntegerValue(map.get("task_status"));
                    if (task_status == 1) {
                        continue;//分拣中的跳过
                    }
                    List<Map<String, Object>> taskId = receiveTaskPartsDao.findTaskId(id);
                    for (Map<String, Object> stringObjectMap : taskId) {
                        String task_parts_id = StringUtils.getStringValue(stringObjectMap.get("id"));
                        receiveTaskPartsDao.delete(task_parts_id);//删除任务子表
                    }
                    palletPreAllocatePartRealtimesService.deleteByTaskNo(id);//删除托盘预分配工件实时表
                    palletPreAllocatePartHistoriesService.deleteTaskNo(id);//删除托盘预分配工件历史表
                }
                receiveTaskDao.delete(id);//删除任务表
                String logMsg = logMsgPrefix;
                log.info(logService.formatMap(logMsg, stationNoL1, null, keyFieldsMap));
            }
        } else {//根据id删除
            Tasks tasks = receiveTaskDao.findByField("task_no", task_id);
            if(tasks == null){
                throw new BusinessException("msg", "生产任务不存在!");
            }
            List<Map<String, Object>> taskNo = receiveTaskDao.findTaskNo(tasks.getTask_no());
            for (Map<String, Object> map : taskNo) {
                int task_status = StringUtils.getIntegerValue(map.get("task_status"));
                String id = StringUtils.getStringValue(map.get("id"));
                String station_no = StringUtils.getStringValue(map.get("station_no"));
                if(!StringUtils.isEmpty(station_no)){
                    Station stationByNo = stationsService.getStationByNo(station_no);
                    stationNoL1 = stationByNo.getStationNoL1();
                    if(stationByNo.getStationLevel() == 1 && stationByNo.getStationTypeL1()>1900 && stationByNo.getStationTypeL1()<1999){
                        isSaveLog = true;
                        // 打磨任务
                        // 打磨任务
                        String polishWaitStations = stationByNo.getPolishWaitStations();
                        //根据逗号拆分polishWaitStations
                        String[] split = polishWaitStations.split(",");
                        for (String s : split) {
                            Station station1 = stationsService.getStationByNo(s);
                            redisService.del(Global.redis_polishPolishMessage + station1.getStationNo());
                        }
                        AtomicReference<String> logStationNo = new AtomicReference<>(stationByNo.getStationNoL1());
                        boolean process = notSortResultService.startingGrinding(stationByNo, logStationNo, keyFieldsMap);
                    }else{
                        if (task_status == 4 || task_status == 6 || task_status == 10 || task_status == 8) {
                            throw new BusinessException("msg", "分拣中的任务不能删除!");
                        }
                        List<Map<String, Object>> taskId = receiveTaskPartsDao.findTaskId(id);
                        for (Map<String, Object> stringObjectMap : taskId) {
                            String task_parts_id = StringUtils.getStringValue(stringObjectMap.get("id"));
                            receiveTaskPartsDao.delete(task_parts_id);//删除任务子表
                        }
                        palletPreAllocatePartRealtimesService.deleteByTaskNo(id);//删除托盘预分配工件实时表
                        palletPreAllocatePartHistoriesService.deleteTaskNo(id);//删除托盘预分配工件历史表
                    }
                }else{
                    List<Map<String, Object>> taskId = receiveTaskPartsDao.findTaskId(id);
                    for (Map<String, Object> stringObjectMap : taskId) {
                        String task_parts_id = StringUtils.getStringValue(stringObjectMap.get("id"));
                        receiveTaskPartsDao.delete(task_parts_id);//删除任务子表
                    }
                    palletPreAllocatePartRealtimesService.deleteByTaskNo(id);//删除托盘预分配工件实时表
                    palletPreAllocatePartHistoriesService.deleteTaskNo(id);//删除托盘预分配工件历史表
                }

                receiveTaskDao.delete(id);
                String logMsg =  logMsgPrefix;
                log.info(logService.formatMap(logMsg,stationNoL1, null, keyFieldsMap));
            }
            if(isSaveLog){
                String logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】 手动删除任务";
                log.info(logService.formatMap(logMsg, stationNoL1, null, keyFieldsMap));
            }

        }
    }

    /**
     * 任务重置
     *
     * @param info
     * @return
     */
//    public Map<String, String> resetTask(Map<String, Object> info) {
//        Map<String, String> result = new HashMap<>();
//        AtomicReference<String> atomicReference = new AtomicReference<>();
//        atomicReference.set("XTJK");
//        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
//
//        try {
//            String id = StringUtils.getStringValue(info.get("id"));
//            String stationNo = StringUtils.getStringValue(info.get("station_no_new"));
//            //0.1判断当前工位是否存在任务
//            List<Tasks> taskStatus = receiveTaskDao.findTaskStatus(1, stationNo);
//            if (taskStatus.size() > 0) {
//                result.put("code", "1");
//                result.put("msg", "该工位有正在执行的任务，不能重发任务");
//                return result;
//            }
//            //1根据id查询当前任务的实体
//            Tasks tasks = super.findByID(id);
//            int task_status = tasks.getTask_status();
//            if (task_status == 1) {
//                result.put("code", "2");
//                result.put("msg", "当前任务正在分拣中,不能重置任务");
//                return result;
//            }
//
//            //获得任务组编号
//            String task_group_no = tasks.getTask_no();
//            //根据任务组编号获取任务
//            List<Map<String, Object>> allMissionNo = receiveTaskDao.findTaskNo(task_group_no);
//
//            //判断是否有get没save的工件，如果存在不允许重置任务
//            for (Map<String, Object> map : allMissionNo) {
//                String task_no = StringUtils.getStringValue(map.get("task_no"));//任务编号
//                List<Map<String, Object>> allocatePart = palletPreAllocatePartRealtimesService.getNoReturnSavePart(task_no, stationNo);
//                if (allocatePart != null && allocatePart.size() > 0) {
//                    result.put("code", "3");
//                    result.put("msg", "该工件已请求托盘预码放信息，但还未实际码放工件，不能重置任务！请稍后重试");
//                    return result;
//                }
//            }
//
//            StringBuilder TASK_NO = new StringBuilder();
//            for (Map<String, Object> map : allMissionNo) {
//                String task_id = StringUtils.getStringValue(map.get("id"));
//                String task_no = StringUtils.getStringValue(map.get("task_no"));//任务编号
//                String casing_model = StringUtils.getStringValue(map.get("casing_model"));//套料图型号
////                String station_no = StringUtils.getStringValue(map.get("station_no"));//停靠位
//                //C.获取工位实体。根据停靠位调用“BaseService”类中的“getStationByNo”方法获取工位信息。
//                Station station = stationsService.getStationByNo(stationNo);
//                atomicReference.set(station.getStationNoL1());
//                //D.如果工位信息的“是否打码工位”为“true”,则执行以下逻辑：
//                // 调用“CodingTaskService”类中的“process”方法。组织JSONObject参数，参数包含task_no、casing_model和station_no。
//                if (station.getIsCodingType()) {
//                    //没有任何特殊处理，组织参数 调用钢板九位信号和分拣的一样 都放到下面公共处理了
//                } else if (station.getIsSortingType() || station.getIsManualSortingType()) {
//                    // E.如果工位信息的“是否（自动）分拣工位”为“true”或“是否人工分拣工位”为“true”，则执行原先逻辑：
//                    /**
//                     * 1)获取“生产任务列表”。根据“生产任务组号”从“生产任务表”获取生产任务列表。
//                     */
//                    String taskGroupNo = tasks.getTask_group_no();
//                    List<Tasks> taskList = receiveTaskDao.findTaskList(taskGroupNo);
//                    /**
//                     * 2)声明“任务报文列表”。List<Map<String,Object>>
//                     */
//                    List<Map<String, Object>> taskMsgList = new LinkedList<>();
//                    for (Tasks task : taskList) {
//                        //1删除发送失败报文记录表
//                        sendFailureMessagesService.deleteByBusinessKey(task.getTask_no());
//                        //4删除分拣结果基础信息表和分拣结果工位记录表和分拣/码盘结果工件记录表  根据任务组编号与任务号删除
//                        if(StringUtils.getDoubleValue(task.getCenter_reach_left())>0 || StringUtils.getDoubleValue(task.getCenter_reach_right())>0){
//                            //如果同一个工位同一个任务停靠多次，则清理最后一个批次的结果数据
//                            String sql = "select a.id from SORTING_RESULT_STATIONS a INNER JOIN SORTING_RESULTS b ON a.sorting_results_id = b.id where a.station_no2='"+stationNo+"' and b.task_no='"+task.getTask_no()+"'  ORDER BY a.start_time desc LIMIT 1";
//                            List<Map<String, Object>> list = sortingResultPartsService.findListBySql(sql,null);
//                            if(list.size()>0){
//                                String sorting_result_stations_id = StringUtils.getStringValue(list.get(0).get("id"));
//                                if(StringUtils.isNotEmpty(sorting_result_stations_id))sortingResultPartsService.execteSql("delete from SORTING_RESULT_PARTS where sorting_result_station_id='"+sorting_result_stations_id+"'",null);
//                            }
//                        }else{
//                            sortingResultsService.deleteTaskNo1(task.getTask_no(), stationNo);
//                        }
//                        if (StringUtils.isNotEmpty(stationNo)) {
//                            //获取分拣策略
//                            Station station2 = stationsService.getStationByNo(stationNo);
//                            int sortingStrategy = station2.getSortingStrategy();
//                            //如果是按需分拣，执行a、b两步
//                            if (sortingStrategy >= 50) {
//                                //根据任务编号和停靠位编号，从“托盘预分配工件实时表删除相关数据”
//                                //5调用回退方法
//                                palletPreAllocatePartRealtimesService.backspace(task.getTask_no(), stationNo);
//
//                                //根据任务编号和停靠位从"托盘预分配工件实时表"删除是否已分配为未分配的数据
//                                palletPreAllocatePartRealtimesService.deleteAllocatePart(task.getTask_no(), stationNo);
//                            } else {
//                                palletPreAllocatePartRealtimesService.deleteAllocateParts(task.getTask_no(), stationNo);
//                            }
//                        }
//                        //⑥　根据任务编号修改“生产任务表”的“任务状态”为-1（已下发）。
//                        task.setStart_time(new Date());
//                        task.setStation_no(stationNo);
//                        task.setTask_status(-1);//修改任务状态为-1已下发
//                        task.setAction_after_finished(4);
//                        super.update(task);
//                        String sql = "update task_parts set sort_time = null, palletize_time = null, pallet_type_no = null, pallet_position_no = null, ccs_pallet_no = null" +
//                                "  where task_id = '"+task.getId()+"'";
//                        batchUpdate(sql,null);
//                        /**
//                         * ⑦　将组装好的任务数据添加到“任务报文列表”中，其中组织报文中的“钢板工件定位方式”为当前任务的“钢板工件定位方式”字段
//                         */
//                        HashMap<String, Object> hashMap = new HashMap<>();
//                        hashMap.put("task_no", task_group_no);//任务组编号
//                        hashMap.put("casing_model", task.getCasing_model());//钢板编号
//                        hashMap.put("station_no", stationNo);//停靠位
//                        hashMap.put("offset_x",null == task.getSteel_x_offset()?0: task.getSteel_x_offset());
//                        if(StringUtils.getDoubleValue(task.getCenter_reach_left())>0||StringUtils.getDoubleValue(task.getCenter_reach_right())>0){
//                            hashMap.put("center_reach_left",task.getCenter_reach_left());
//                            hashMap.put("center_reach_right",task.getCenter_reach_right());
//                        }
//                        taskMsgList.add(hashMap);
//                    }
//                    /**
//                     * 4)根据“任务报文列表”组装数据调用“接收钢板就位”接口。
//                     */
//                    IicpRequestBody sanyRequestBody = new IicpRequestBody();
//                    sanyRequestBody.setRequest_name("任务重置调用接收钢板就位");
//                    sanyRequestBody.setRequest_code("任务重置调用接收钢板就位-001");
//                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//                    sanyRequestBody.setRequest_time(sdf.format(new Date()));
//                    sanyRequestBody.setRequest_data(taskMsgList);
//                    new Thread(new Runnable() {
//                        @Override
//                        public void run() {
//                            try {
//                                Thread.sleep(500);
//                            } catch (InterruptedException e) {
//                                throw new RuntimeException(e);
//                            }
//                            startSortTaskController.startSortTask(sanyRequestBody);
//                        }
//                    }).start();
//                    if (allMissionNo.size() > 1) {
//                        if (!TASK_NO.toString().isEmpty() && !task_no.isEmpty()) {
//                            TASK_NO.append(" ,").append(task_no);
//                        } else {
//                            TASK_NO.append(task_no);
//                        }
//                    } else {
//                        TASK_NO.append(TASK_NO);
//                    }
//                    keyFieldsMap.put("STATION_NO2", stationNo);
//                    keyFieldsMap.put("TASK_NO", TASK_NO);
//                    keyFieldsMap.put("CASING_MODEL", casing_model);
//                    log.info(logService.formatMap("人工点击【重置任务】按钮", atomicReference.get(), keyFieldsMap));
//                    result.put("code", "0");
//                    result.put("msg", "重发任务成功");
//                    return result;
//                }
//                //6调用公共方法"获取当前钢板可分拣工件列表"(输入参数从任务表中可以获取)
//                //            List<Object> list = new ArrayList<>();//工件记录表
//                ////            getUsablePartList(casing_model,station_no);
//                //            //7插入分拣结果基础表、分拣结果工位记录表、分拣/码盘结果工位记录表 根据6获取的工件列表将当前可用钢板数据插入到三张表中
//                //            sortingResultsService.saveSortingResults(tasks, list);//--只保存了分拣结果基础表  还有两张表需要保存
//
//                //8根据任务编号更新"生产任务表"中开始时间为当前时间
//                Tasks tasks1 = super.findByID(task_id);
//                tasks1.setStart_time(new Date());
//                tasks1.setStation_no(stationNo);
//                tasks1.setTask_status(-1);//修改任务状态为-1已下发
//                tasks1.setAction_after_finished(4);
//                super.update(tasks1);
//                //修改bug9549:在重置任务时将如下几个字段置空
//                String sql = "update task_parts set sort_time = null, palletize_time = null, pallet_type_no = null, pallet_position_no = null, ccs_pallet_no = null" +
//                        "  where task_id = '"+tasks1.getId()+"'";
//                batchUpdate(sql,null);
//                //9根据6获取的文件列表,调用视觉接口 钢板就位接口 分拣系统返回钢板的工件信息的数据接口 给视觉发送startsorting文件和第一个工件的returnPart
//                //组装数据 调用接收钢板就位接口
//                IicpRequestBody sanyRequestBody = new IicpRequestBody();
//                sanyRequestBody.setRequest_name("任务重置调用接收钢板就位");
//                sanyRequestBody.setRequest_code("任务重置调用接收钢板就位-001");
//                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//                sanyRequestBody.setRequest_time(sdf.format(new Date()));
//                HashMap<String, Object> hashMap = new HashMap<>();
//                hashMap.put("task_no", task_group_no);//任务组编号
//                hashMap.put("casing_model", tasks.getCasing_model());//钢板编号
//                hashMap.put("station_no", stationNo);//停靠位
//                hashMap.put("offset_x",null == tasks1.getSteel_x_offset()?0: tasks1.getSteel_x_offset());
//                if(StringUtils.getDoubleValue(tasks.getCenter_reach_left())>0||StringUtils.getDoubleValue(tasks.getCenter_reach_right())>0){
//                    hashMap.put("center_reach_left",tasks.getCenter_reach_left());
//                    hashMap.put("center_reach_right",tasks.getCenter_reach_right());
//                }
//                sanyRequestBody.setRequest_data(hashMap);
//                new Thread(new Runnable() {
//                    @Override
//                    public void run() {
//                        try {
//                            Thread.sleep(500);
//                        } catch (InterruptedException e) {
//                            throw new RuntimeException(e);
//                        }
//                        startSortTaskController.startSortTask(sanyRequestBody);
//                    }
//                }).start();
//
//                if (allMissionNo.size() > 1) {
//                    if (!TASK_NO.toString().isEmpty() && !task_no.isEmpty()) {
//                        TASK_NO.append(" ,").append(task_no);
//                    } else {
//                        TASK_NO.append(task_no);
//                    }
//                } else {
//                    TASK_NO.append(TASK_NO);
//                }
//                keyFieldsMap.put("STATION_NO2", stationNo);
//                keyFieldsMap.put("TASK_NO", TASK_NO);
//                keyFieldsMap.put("CASING_MODEL", casing_model);
//            }
//        } catch (Exception e) {
//            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
//        } finally {
//            log.info(logService.formatMap("人工点击【重置任务】按钮", atomicReference.get(), keyFieldsMap));
//        }
//        result.put("code", "0");
//        result.put("msg", "重发任务成功");
//        return result;
//    }
    public Map<String, String> resetTask(Map<String, Object> info) {
        Map<String, String> result = new HashMap<>();
        AtomicReference<String> atomicReference = new AtomicReference<>();
        atomicReference.set("XTJK");
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();

        try {
            String id = StringUtils.getStringValue(info.get("id"));
            String stationNo = StringUtils.getStringValue(info.get("station_no_new"));
            //0.1判断当前工位是否存在任务
            List<Tasks> taskStatus = receiveTaskDao.findTaskStatus(1, stationNo);
            if (taskStatus.size() > 0) {
                result.put("code", "1");
                result.put("msg", "该工位有正在执行的任务，不能重发任务");
                return result;
            }
            //1根据id查询当前任务的实体
            Tasks thisTask = super.findByID(id);
            int task_status = thisTask.getTask_status();
            if (task_status == 1) {
                result.put("code", "2");
                result.put("msg", "当前任务正在分拣中,不能重置任务");
                return result;
            }
            /**
             * 1)获取“生产任务列表”。根据“生产任务组号”从“生产任务表”获取生产任务列表。
             */
            //获得任务组编号
            String task_group_no = thisTask.getTask_group_no();
            if (StringUtils.isEmpty(task_group_no)) {
                task_group_no = thisTask.getTask_no()+"_1";
                thisTask.setTask_group_no(task_group_no);
                thisTask.setTask_sort_number(thisTask.getTask_sort_number()+1);
                save(thisTask);
                flush();
            }
            //根据任务组编号获取任务
            List<Tasks> tasks = receiveTaskDao.findTaskList(task_group_no);
            StringBuilder TASK_NO = new StringBuilder();
            /**
             *
             */
            List<Map<String, Object>> taskMsgList = new LinkedList<>();
            //组装数据 调用接收钢板就位接口
            IicpRequestBody sanyRequestBody = new IicpRequestBody();
            sanyRequestBody.setRequest_name("任务重置调用接收钢板就位");
            sanyRequestBody.setRequest_code("任务重置调用接收钢板就位-001");
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            sanyRequestBody.setRequest_time(sdf.format(new Date()));
            Station station = stationsService.getStationByNo(stationNo);
            atomicReference.set(station.getStationNoL1());
            if (station.getIsCodingType()){
                thisTask.setStart_time(new Date());
                thisTask.setStation_no(stationNo);
                thisTask.setTask_status(-1);//修改任务状态为-1已下发
                thisTask.setAction_after_finished(4);
                super.update(thisTask);
                //修改bug9549:在重置任务时将如下几个字段置空
                String sql = "update task_parts set sort_time = null, palletize_time = null, pallet_type_no = null, pallet_position_no = null, ccs_pallet_no = null" +
                        "  where task_id = '"+thisTask.getId()+"'";
                batchUpdate(sql,null);
                //9根据6获取的文件列表,调用视觉接口 钢板就位接口 分拣系统返回钢板的工件信息的数据接口 给视觉发送startsorting文件和第一个工件的returnPart
                HashMap<String, Object> hashMap = new HashMap<>();
                hashMap.put("task_no", thisTask.getTask_no());//任务组编号
                hashMap.put("casing_model", thisTask.getCasing_model());//钢板编号
                hashMap.put("station_no", stationNo);//停靠位
                hashMap.put("position_type", thisTask.getPosition_type());
                hashMap.put("offset_x",null == thisTask.getSteel_x_offset()?0: thisTask.getSteel_x_offset());
                if(StringUtils.getDoubleValue(thisTask.getCenter_reach_left())>0||StringUtils.getDoubleValue(thisTask.getCenter_reach_right())>0){
                    hashMap.put("center_reach_left",thisTask.getCenter_reach_left());
                    hashMap.put("center_reach_right",thisTask.getCenter_reach_right());
                }
                keyFieldsMap.put("STATION_NO2", stationNo);
                keyFieldsMap.put("TASK_NO", TASK_NO);
                keyFieldsMap.put("CASING_MODEL", thisTask.getCasing_model());
                sanyRequestBody.setRequest_data(hashMap);
                log.info(logService.formatMap("人工点击【重置任务】按钮", atomicReference.get(), keyFieldsMap));
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        startSortTaskController.startSortTask(sanyRequestBody);
                    }
                }).start();
                result.put("code", "0");
                result.put("msg", "重发任务成功");
                return result;
            }
            for (Tasks task : tasks) {
                String task_no = StringUtils.getStringValue(task.getTask_no());//任务编号
                //判断是否有get没save的工件，如果存在不允许重置任务
                List<Map<String, Object>> allocatePart = palletPreAllocatePartRealtimesService.getNoReturnSavePart(task_no, stationNo);
                if (allocatePart != null && allocatePart.size() > 0) {
                    result.put("code", "3");
                    result.put("msg", "该工件已请求托盘预码放信息，但还未实际码放工件，不能重置任务！请稍后重试");
                    return result;
                }
                String task_id = task.getId();
                String casing_model = task.getCasing_model();//套料图型号
//                String station_no = StringUtils.getStringValue(map.get("station_no"));//停靠位
                //C.获取工位实体。根据停靠位调用“BaseService”类中的“getStationByNo”方法获取工位信息。
//                Station station = stationsService.getStationByNo(stationNo);

                //D.如果工位信息的“是否打码工位”为“true”,则执行以下逻辑：
                // 调用“CodingTaskService”类中的“process”方法。组织JSONObject参数，参数包含task_no、casing_model和station_no。
                if (station.getIsCodingType()) {
                    //没有任何特殊处理，组织参数 调用钢板九位信号和分拣的一样 都放到下面公共处理了
                } else if (station.getIsSortingType() || station.getIsManualSortingType()) {
                    // E.如果工位信息的“是否（自动）分拣工位”为“true”或“是否人工分拣工位”为“true”，则执行原先逻辑：
                    //1删除发送失败报文记录表
                    sendFailureMessagesService.deleteByBusinessKey(task.getTask_no());
                    //4删除分拣结果基础信息表和分拣结果工位记录表和分拣/码盘结果工件记录表  根据任务组编号与任务号删除
                    if(StringUtils.getDoubleValue(task.getCenter_reach_left())>0 || StringUtils.getDoubleValue(task.getCenter_reach_right())>0){
                        //如果同一个工位同一个任务停靠多次，则清理最后一个批次的结果数据
                        String sql = "select a.id from SORTING_RESULT_STATIONS a INNER JOIN SORTING_RESULTS b ON a.sorting_results_id = b.id where a.station_no2='"+stationNo+"' and b.task_no='"+task.getTask_no()+"'  ORDER BY a.start_time desc LIMIT 1";
                        List<Map<String, Object>> list = sortingResultPartsService.findListBySql(sql,null);
                        if(list.size()>0){
                            String sorting_result_stations_id = StringUtils.getStringValue(list.get(0).get("id"));
                            if(StringUtils.isNotEmpty(sorting_result_stations_id))sortingResultPartsService.execteSql("delete from SORTING_RESULT_PARTS where sorting_result_station_id='"+sorting_result_stations_id+"'",null);
                        }
                    }else{
                        sortingResultsService.deleteTaskNo1(task.getTask_no(), stationNo);
                    }
                    if (StringUtils.isNotEmpty(stationNo)) {
                        //获取分拣策略
                        Station station2 = stationsService.getStationByNo(stationNo);
                        int sortingStrategy = station2.getSortingStrategy();
                        //如果是按需分拣，执行a、b两步
                        if (sortingStrategy >= 50) {
                            //根据任务编号和停靠位编号，从“托盘预分配工件实时表删除相关数据”
                            //5调用回退方法
                            palletPreAllocatePartRealtimesService.backspace(task.getTask_no(), stationNo);

                            //根据任务编号和停靠位从"托盘预分配工件实时表"删除是否已分配为未分配的数据
                            palletPreAllocatePartRealtimesService.deleteAllocatePart(task.getTask_no(), stationNo);
                        } else {
                            palletPreAllocatePartRealtimesService.deleteAllocateParts(task.getTask_no(), stationNo);
                        }
                    }
                }
                //6调用公共方法"获取当前钢板可分拣工件列表"(输入参数从任务表中可以获取)
                //            List<Object> list = new ArrayList<>();//工件记录表
                ////            getUsablePartList(casing_model,station_no);
                //            //7插入分拣结果基础表、分拣结果工位记录表、分拣/码盘结果工位记录表 根据6获取的工件列表将当前可用钢板数据插入到三张表中
                //            sortingResultsService.saveSortingResults(tasks, list);//--只保存了分拣结果基础表  还有两张表需要保存

                //8根据任务编号更新"生产任务表"中开始时间为当前时间
//                Tasks tasks1 = super.findByID(task_id);
                task.setStart_time(new Date());
                task.setStation_no(stationNo);
                task.setTask_status(-1);//修改任务状态为-1已下发
                task.setAction_after_finished(4);
                super.update(task);
                //修改bug9549:在重置任务时将如下几个字段置空
                String sql = "update task_parts set sort_time = null, palletize_time = null, pallet_type_no = null, pallet_position_no = null, ccs_pallet_no = null" +
                        "  where task_id = '"+task.getId()+"'";
                batchUpdate(sql,null);
                //9根据6获取的文件列表,调用视觉接口 钢板就位接口 分拣系统返回钢板的工件信息的数据接口 给视觉发送startsorting文件和第一个工件的returnPart
                HashMap<String, Object> hashMap = new HashMap<>();
                hashMap.put("task_no", task_no);//任务组编号
                hashMap.put("casing_model", task.getCasing_model());//钢板编号
                hashMap.put("station_no", stationNo);//停靠位
                hashMap.put("position_type", task.getPosition_type());
                hashMap.put("offset_x",null == task.getSteel_x_offset()?0: task.getSteel_x_offset());
                if(StringUtils.getDoubleValue(task.getCenter_reach_left())>0||StringUtils.getDoubleValue(task.getCenter_reach_right())>0){
                    hashMap.put("center_reach_left",task.getCenter_reach_left());
                    hashMap.put("center_reach_right",task.getCenter_reach_right());
                }
                taskMsgList.add(hashMap);
//                sanyRequestBody.setRequest_data(hashMap);
                if (tasks.size() > 1) {
                    if (!TASK_NO.toString().isEmpty() && !task_no.isEmpty()) {
                        TASK_NO.append(" ,").append(task_no);
                    } else {
                        TASK_NO.append(task_no);
                    }
                } else {
                    TASK_NO.append(TASK_NO);
                }
                keyFieldsMap.put("STATION_NO2", stationNo);
                keyFieldsMap.put("TASK_NO", TASK_NO);
                keyFieldsMap.put("CASING_MODEL", casing_model);
                log.info(logService.formatMap("人工点击【重置任务】按钮", atomicReference.get(), keyFieldsMap));
            }
            /**
             * 4)根据“任务报文列表”组装数据调用“接收钢板就位”接口。
             */
            sanyRequestBody.setRequest_data(taskMsgList);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    startSortTaskController.startSortTask(sanyRequestBody);
                }
            }).start();
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
        } finally {
//            log.info(logService.formatMap("人工点击【重置任务】按钮", atomicReference.get(), keyFieldsMap));
        }
        result.put("code", "0");
        result.put("msg", "重发任务成功");
        return result;
    }
    /**
     * 重置任务状态
     *
     * @param id
     * @return
     */
//    public Map<String, String> restStatus(String id) {
//
//        Map<String, String> result = new HashMap<>();
//        AtomicReference<String> atomicReference = new AtomicReference<>();
//        atomicReference.set("XTJK");
//        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
//        try {
//            //1根据id查询当前任务的实体
//            Tasks tasks = super.findByID(id);
//            //获得任务组编号
//            String task_group_no = tasks.getTask_no();
//            //根据任务组编号获取任务
//            List<Map<String, Object>> allMissionNo = receiveTaskDao.findTaskNo(task_group_no);
//
//            //判断是否有get没save的工件，如果存在不允许重置任务
//            for (Map<String, Object> map : allMissionNo) {
//                String task_no = StringUtils.getStringValue(map.get("task_no"));//任务编号
//                String stationNo = StringUtils.getStringValue(map.get("station_no"));//工位号
//                if (StringUtils.isNotEmpty(stationNo)) {
//                    List<Map<String, Object>> allocatePart = palletPreAllocatePartRealtimesService.getNoReturnSavePart(task_no, stationNo);
//                    if (allocatePart != null && allocatePart.size() > 0) {
//                        result.put("code", "1");
//                        result.put("msg", "该工件已请求托盘预码放信息，但还未实际码放工件，不能重置任务！请稍后重试");
//                        return result;
//                    }
//                }
//            }
//
//            StringBuilder TASK_NO = new StringBuilder();
//            for (Map<String, Object> map : allMissionNo) {
//                String task_id = StringUtils.getStringValue(map.get("id"));
//                String task_no = StringUtils.getStringValue(map.get("task_no"));//任务编号
//                String casing_model = StringUtils.getStringValue(map.get("casing_model"));//套料图型号
//                String station_no = StringUtils.getStringValue(map.get("station_no"));//停靠位
//
//                String sub_task_no = StringUtils.getStringValue(map.get("task_no"));//分拣子任务编号
//                //删除托盘预分配工件实时表数据。根据停靠位和任务编号从托盘预分配工件实时表删除数据
//                if (StringUtils.isEmpty(station_no) || "GBYCL".equals(station_no)) {
////                    palletPreAllocatePartRealtimesService.deleteByTaskNo(task_no);
////                    log_station = "GBYCL";
//                    atomicReference.set("GBYCL");
//                } else {
////                    palletPreAllocatePartRealtimesService.deleteAllPart(task_no, station_no);
//
////                    log_station = getStationByNo(station_no).getStationNoL1();
//                    atomicReference.set(getStationByNo(station_no).getStationNoL1());
//                }
//                palletPreAllocatePartRealtimesService.deleteByTaskNo(task_no);
//                //修改生产任务表。根据停靠位和任务编号修改生产任务表中停靠位为null，任务状态为-1
//                Tasks tasks1 = super.findByID(task_id);
//                tasks1.setStart_soring_filename(null);
//                tasks1.setStart_time(null);
//                tasks1.setFinish_status(0);
//                tasks1.setReport_status(0);
//                tasks1.setTask_status(-1);
//                tasks1.setStation_no(null);
//                tasks1.setAction_after_finished(0);
//                super.update(tasks1);
//                if (allMissionNo.size() > 1) {
//                    if (!TASK_NO.toString().isEmpty() && !sub_task_no.isEmpty()) {
//                        TASK_NO.append(" ,").append(sub_task_no);
//                    } else {
//                        TASK_NO.append(sub_task_no);
//                    }
//                } else {
//                    TASK_NO.append(TASK_NO);
//                }
//
//                //根据任务编号和停靠位，删除分拣/码盘结果工件记录表，分拣结果工位记录表，和分拣结果基础表相关数据
////                sortingResultsService.deleteTaskNo(task_no, station_no);
//                sortingResultsService.deleteTaskNo(task_no);
//
//                //根据任务编号删除 钢板信息实时表
//                steelRealTimesService.deleteSteelRealtimes(sub_task_no);
//                keyFieldsMap.put("STATION_NO2", station_no);
//                keyFieldsMap.put("TASK_NO", TASK_NO);
//                keyFieldsMap.put("CASING_MODEL", casing_model);
//            }
//        } catch (Exception e) {
//            keyFieldsMap.put("ERROR", e.getMessage());
//        } finally {
//
//            log.info(logService.formatMap("人工点击【重置状态】按钮", atomicReference.get(), keyFieldsMap));
//        }
//        result.put("code", "0");
//        result.put("msg", "任务状态重置成功");
//        return result;
//    }
    public Map<String, String> restStatus(String id) {

        Map<String, String> result = new HashMap<>();
        AtomicReference<String> atomicReference = new AtomicReference<>();
        atomicReference.set("XTJK");
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        try {
            //1根据id查询当前任务的实体
            Tasks tasks = super.findByID(id);
            //获得任务组编号
            String task_group_no = tasks.getTask_group_no();
            //根据任务组编号获取任务
            List<Tasks> allMissionNo = receiveTaskDao.findTaskList(task_group_no);

            //判断是否有get没save的工件，如果存在不允许重置任务
            for (Tasks task : allMissionNo) {
                String task_no = task.getTask_no();//任务编号
                String stationNo = task.getStation_no();//工位号
                if (StringUtils.isNotEmpty(stationNo)) {
                    List<Map<String, Object>> allocatePart = palletPreAllocatePartRealtimesService.getNoReturnSavePart(task_no, stationNo);
                    if (allocatePart != null && allocatePart.size() > 0) {
                        result.put("code", "1");
                        result.put("msg", "该工件已请求托盘预码放信息，但还未实际码放工件，不能重置任务！请稍后重试");
                        return result;
                    }
                }
            }

            StringBuilder TASK_NO = new StringBuilder();
            for (Tasks task : allMissionNo) {
                String task_id = task.getId();
                String task_no = task.getTask_no();//任务编号
                String casing_model = task.getCasing_model();//套料图型号
                String station_no = task.getStation_no();//停靠位

                String sub_task_no = task.getTask_no();//分拣子任务编号
                //删除托盘预分配工件实时表数据。根据停靠位和任务编号从托盘预分配工件实时表删除数据
                if (StringUtils.isEmpty(station_no) || "GBYCL".equals(station_no)) {
//                    palletPreAllocatePartRealtimesService.deleteByTaskNo(task_no);
//                    log_station = "GBYCL";
                    atomicReference.set("GBYCL");
                } else {
//                    palletPreAllocatePartRealtimesService.deleteAllPart(task_no, station_no);

//                    log_station = getStationByNo(station_no).getStationNoL1();
                    atomicReference.set(getStationByNo(station_no).getStationNoL1());
                }
                palletPreAllocatePartRealtimesService.deleteByTaskNo(task_no);
                //修改生产任务表。根据停靠位和任务编号修改生产任务表中停靠位为null，任务状态为-1
                task.setStart_soring_filename(null);
                task.setStart_time(null);
                task.setFinish_status(0);
                task.setReport_status(0);
                task.setTask_status(-1);
                task.setStation_no(null);
                task.setAction_after_finished(0);
                task.setPosition_type(0);
                super.update(task);
                if (allMissionNo.size() > 1) {
                    if (!TASK_NO.toString().isEmpty() && !sub_task_no.isEmpty()) {
                        TASK_NO.append(" ,").append(sub_task_no);
                    } else {
                        TASK_NO.append(sub_task_no);
                    }
                } else {
                    TASK_NO.append(TASK_NO);
                }

                //根据任务编号和停靠位，删除分拣/码盘结果工件记录表，分拣结果工位记录表，和分拣结果基础表相关数据
//                sortingResultsService.deleteTaskNo(task_no, station_no);
                sortingResultsService.deleteTaskNo(task_no);

                //根据任务编号删除 钢板信息实时表
                steelRealTimesService.deleteSteelRealtimes(sub_task_no);
                keyFieldsMap.put("STATION_NO2", station_no);
                keyFieldsMap.put("TASK_NO", TASK_NO);
                keyFieldsMap.put("CASING_MODEL", casing_model);
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", e.getMessage());
        } finally {

            log.info(logService.formatMap("人工点击【重置状态】按钮", atomicReference.get(), keyFieldsMap));
        }
        result.put("code", "0");
        result.put("msg", "任务状态重置成功");
        return result;
    }
    /**
     * 继续任务
     *
     * @param maps
     * @return
     */
//    public String continueTask(Map<String, Object> maps) {
//        String id = StringUtils.getStringValue(maps.get("id"));
//        String station_no2 = StringUtils.getStringValue(maps.get("station_no"));
//        //A.获取工位实体。根据停靠位调用“BaseService”类中的“getStationByNo”方法获取工位信息。
//        Station station = stationsService.getStationByNo(station_no2);
//
//        //B.如果工位信息的“是否打码工位”为“true”,则执行一下逻辑：
//        if (station.getIsCodingType()) {
//            // 待设计。
//        } else {
//            //C.如果工位信息的“是否打码工位”为“false”，则执行原先逻辑：
//            String log_station = station.getStationNoL1();
//
//            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
//            //1根据id查询当前任务的实体
//            Tasks tasks = super.findByID(id);
//            int task_status = tasks.getTask_status();
//            if (task_status == 1) {
//                return "当前正在分拣,不能继续任务。";//分拣中的任务不能重发
//            }
//            //任务状态需要为机器人自动分拣完成或桁架分拣完成
//            if (task_status == 2 || task_status == 98 || task_status == 99) {
//                //查询分拣结果基础表、分拣结果工位记录表、分拣/码盘结果工位记录表查询是否存在分拣状态为98和99的记录
//                try {
//                    List<Map<String, Object>> taskNoState = sortingResultsService.findTaskNoState(tasks.getTask_no());
//                    if (taskNoState == null || taskNoState.size() == 0) {
//                        return "当前工位不存在可继续任务的工件。";
//                    }
//                    //获得任务组编号
//                    String task_group_no = tasks.getTask_no();
//                    //根据任务组编号获取任务
//                    List<Map<String, Object>> allMissionNo = receiveTaskDao.findTaskNo(task_group_no);
//                    StringBuilder TASK_NO = new StringBuilder();
//                    for (Map<String, Object> map : allMissionNo) {
//                        String task_id = StringUtils.getStringValue(map.get("id"));
//                        String task_no = StringUtils.getStringValue(map.get("task_no"));//任务编号
//                        String casing_model = StringUtils.getStringValue(map.get("casing_model"));//套料图型号
//                        String station_no = StringUtils.getStringValue(map.get("station_no"));//停靠位
//                        String sub_task_no = StringUtils.getStringValue(map.get("task_no"));//分拣子任务编号
//                        //1删除"发送失败报文记录表"。如果是机器人分拣工位，需要删除“发送失败报文记录”
//                        sendFailureMessagesService.deleteByBusinessKey(task_no);
//                        //2根据任务编号和停靠位从“托盘预分配工件实时表”删除是否已分配为未分配的数据
//                        // palletPreAllocatePartRealtimesService.deleteAllocatePart(task_no, station_no);
//
//                        //4根据任务编号更新“生产任务表”中开始时间为当前时间
//                        Tasks tasks1 = super.findByID(task_id);
//                        tasks1.setStart_time(new Date());
//                        tasks1.setAction_after_finished(4);
//                        super.update(tasks1);
//                        if (allMissionNo.size() > 1) {
//                            if (!TASK_NO.toString().isEmpty() && !sub_task_no.isEmpty()) {
//                                TASK_NO.append(" ,").append(sub_task_no);
//                            } else {
//                                TASK_NO.append(sub_task_no);
//                            }
//                        } else {
//                            TASK_NO.append(TASK_NO);
//                        }
//                        String stationShortName = stationsService.getStationByNo(station_no).getStationShortName();
//                        keyFieldsMap.put("STATION_NO2", station_no + ", " + stationShortName);
//                        keyFieldsMap.put("TASK_NO", TASK_NO);
//                        keyFieldsMap.put("CASING_MODEL", casing_model);
//
//                    }
//
//                    //⑥　获取“分拣/码盘结果工件记录表”中分拣状态是98（自动强制结束）、99（手动强制结束）的工件。根据任务编号、二级工位号从“分拣结果基础表”、
//                    // “分拣结果工位记录表”、“分拣/码盘结果工件记录表”、“生产任务子表”四表联查，获取分拣状态是98（自动强制结束）、99（手动强制结束）的工件列表。
//                    String sortNos = "";
//                    List<Map<String, Object>> sortingResultParts = sortingResultPartsService.findDataByTaskAndStation(tasks.getTask_no(), tasks.getStation_no());
//                    if (sortingResultParts != null && sortingResultParts.size() > 0) {
//                        sortNos = "(";
//                        //⑦　遍历上一步获取的工件列表，存入“托盘预分配工件实时表”。
//                        for (Map<String, Object> sortingResultPart : sortingResultParts) {
//                            String sortPartId = StringUtils.getStringValue(sortingResultPart.get("srpid"));
//                            //修改“分拣/码盘结果工件记录表”中分拣状态为-1（未分拣）
//                            sortingResultPartsService.updateStatusById(sortPartId, -1);
//
//                            //         String part_model = StringUtils.getStringValue(sortingResultPart.get("part_model"));
//                            //         String graph_code_content = StringUtils.getStringValue(sortingResultPart.get("graph_code_content"));
//                            //         String plain_code_content = StringUtils.getStringValue(sortingResultPart.get("plain_code_content"));
//                            //         String part_no = StringUtils.getStringValue(sortingResultPart.get("part_no"));
//                            //         String cpid = StringUtils.getStringValue(sortingResultPart.get("cpid"));
//                            //         String part_flow = StringUtils.getStringValue(sortingResultPart.get("part_flow"));
//                            Integer sort_number = StringUtils.getIntegerValue(sortingResultPart.get("sort_number"));
//                            //         Integer size_type_no = StringUtils.getIntegerValue(sortingResultPart.get("size_type_no"));
//                            //         Integer grab_type = StringUtils.getIntegerValue(sortingResultPart.get("grab_type"));
//                            //         PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
//                            //         palletPreAllocatePartRealtimes.setTask_no(tasks.getTask_no());
//                            //         palletPreAllocatePartRealtimes.setCasing_model(tasks.getCasing_model());
//                            //         palletPreAllocatePartRealtimes.setPart_model(part_model);
//                            //         palletPreAllocatePartRealtimes.setPart_no(part_no);
//                            //         palletPreAllocatePartRealtimes.setSort_number(sort_number);
//                            //         palletPreAllocatePartRealtimes.setPlain_code_content(plain_code_content);
//                            //         palletPreAllocatePartRealtimes.setGraph_code_content(graph_code_content);
//                            //         palletPreAllocatePartRealtimes.setSize_type_no(size_type_no);
//                            //         palletPreAllocatePartRealtimes.setCasing_part_id(cpid);
//                            //         palletPreAllocatePartRealtimes.setGrab_type(grab_type);
//                            //         palletPreAllocatePartRealtimes.setPart_flow(part_flow);
//                            //         palletPreAllocatePartRealtimes.setPart_no(part_no);
//                            //         palletPreAllocatePartRealtimes.setStation_no(station_no2);
//                            //         palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
//                            //         palletPreAllocatePartRealtimesService.flush();
//                            sortNos += sort_number + ",";
//                        }
//                        sortNos = sortNos.substring(0, sortNos.length() - 1) + ")";
//                    }
//
//                    //⑤　更新“托盘预分配工件实时表”中当前任务编号，停靠位为空，分拣状态为4（分拣失败）的数据分拣状态改为0（未分拣）。
//                    palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndStatus(tasks.getTask_no(), tasks.getStation_no(), 0, sortNos);
//
//                    //3将99与98(强制结束)的工件修改状态为-1(未分拣)
//                    // sortingResultsService.updateTaskNoState(tasks.getTask_no());
//                    // 调用“接收开始分拣任务”接口
//                    // 调用“接收钢板就位”接口
//                    IicpRequestBody sanyRequestBody = new IicpRequestBody();
//                    sanyRequestBody.setRequest_name("继续任务调用接收钢板就位");
//                    sanyRequestBody.setRequest_code("继续任务调用接收钢板就位-001");
//                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//                    sanyRequestBody.setRequest_time(sdf.format(new Date()));
//                    HashMap<String, Object> hashMap = new HashMap<>();
//                    hashMap.put("task_no", task_group_no);//任务组编号
//                    hashMap.put("casing_model", tasks.getCasing_model());//钢板编号
//                    hashMap.put("station_no", tasks.getStation_no());//停靠位
//                    Integer position_type = tasks.getPosition_type();
//                    hashMap.put("position_type", position_type);
//                    sanyRequestBody.setRequest_data(hashMap);
//
//                    new Thread(new Runnable() {
//                        @Override
//                        public void run() {
//                            try {
//                                Thread.sleep(500);
//                            } catch (InterruptedException e) {
//                                throw new RuntimeException(e);
//                            }
//                            startSortTaskController.startSortTask(sanyRequestBody);
//                        }
//                    }).start();
//
//                    //根据任务号从“托盘预分配工件实时表”获取下一个需要分拣的工件
//                    // Map<String, Object> nextPartModel = palletPreAllocatePartRealtimesService.findNextPartModel(tasks.getTask_no());
////            if (nextPartModel == null) {
////                return "";
////            }
////            调用视觉接口“分拣系统返回钢板的工件信息的数据接口”给视觉下一个工件的returnPart
//                    //返回钢板的工件信息（发送下一个可分拣的工件 第二批）
//                    //工位实体
//                    // String station_no = tasks.getStation_no();
//                    // Station station = stationsService.getStationByNo(station_no);
//                    // log_station = station.getStationNoL1();
//                    // returnPartService.invokeReturnPart(station, null, tasks.getTask_no(), null, tasks.getCasing_model());
//                } catch (Exception e) {
//                    keyFieldsMap.put("ERROR", e.getMessage());
//                } finally {
//                    log.info(logService.formatMap("人工点击【继续任务】按钮", log_station, keyFieldsMap));
//                }
//
//                return "继续任务成功。";
//            } else {
//                return "当前任务不是强制结束，不能继续分拣。";
//            }
//        }
//        return "继续任务成功。";
//    }
    public String continueTask(Map<String, Object> maps) {
        String id = StringUtils.getStringValue(maps.get("id"));
        String station_no2 = StringUtils.getStringValue(maps.get("station_no"));
        //A.获取工位实体。根据停靠位调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        Station station = stationsService.getStationByNo(station_no2);

        //B.如果工位信息的“是否打码工位”为“true”,则执行一下逻辑：
        if (station.getIsCodingType()) {
            // 待设计。
        } else {
            //C.如果工位信息的“是否打码工位”为“false”，则执行原先逻辑：
            String log_station = station.getStationNoL1();

            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            //1根据id查询当前任务的实体
            Tasks tasks = super.findByID(id);
            int task_status = tasks.getTask_status();
            if (task_status == 1) {
                return "当前正在分拣,不能继续任务。";//分拣中的任务不能重发
            }
            //任务状态需要为机器人自动分拣完成或桁架分拣完成
            if (task_status == 2 || task_status == 98 || task_status == 99) {
                //查询分拣结果基础表、分拣结果工位记录表、分拣/码盘结果工位记录表查询是否存在分拣状态为98和99的记录
                try {
                    List<Map<String, Object>> taskNoState = sortingResultsService.findTaskNoState(tasks.getTask_no());
                    if (taskNoState == null || taskNoState.size() == 0) {
                        return "当前工位不存在可继续任务的工件。";
                    }
                    //获得任务组编号
                    String task_group_no = tasks.getTask_group_no();
                    //根据任务组编号获取任务
                    /**
                     * 1)获取“生产任务列表”。根据“生产任务组号”从“生产任务表”获取生产任务列表。
                     */
                    List<Tasks> taskList = receiveTaskDao.findTaskList(task_group_no);
                    /**
                     * 2)声明“任务报文列表”。List<Map<String,Object>>
                     */
                    List<Map<String, Object>> taskMsglist = new LinkedList<>();
                    IicpRequestBody sanyRequestBody = new IicpRequestBody();
                    sanyRequestBody.setRequest_name("继续任务调用接收钢板就位");
                    sanyRequestBody.setRequest_code("继续任务调用接收钢板就位-001");
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    sanyRequestBody.setRequest_time(sdf.format(new Date()));
                    StringBuilder TASK_NO = new StringBuilder();
                    for (Tasks taskOneOf : taskList) {
                        String task_id = taskOneOf.getId();
                        String task_no = taskOneOf.getTask_no();//任务编号
                        String casing_model = taskOneOf.getCasing_model();//套料图型号
                        String station_no = taskOneOf.getStation_no();//停靠位
//                        String sub_task_no = StringUtils.getStringValue(map.get("task_no"));//分拣子任务编号
                        //1删除"发送失败报文记录表"。如果是机器人分拣工位，需要删除“发送失败报文记录”
                        sendFailureMessagesService.deleteByBusinessKey(task_no);
                        //2根据任务编号和停靠位从“托盘预分配工件实时表”删除是否已分配为未分配的数据
                        // palletPreAllocatePartRealtimesService.deleteAllocatePart(task_no, station_no);

                        //4根据任务编号更新“生产任务表”中开始时间为当前时间
//                        Tasks tasks1 = super.findByID(task_id);
                        taskOneOf.setStart_time(new Date());
                        taskOneOf.setAction_after_finished(4);
                        super.update(taskOneOf);
                        if (taskList.size() > 1) {
//                            if (!TASK_NO.toString().isEmpty() && !sub_task_no.isEmpty()) {
//                                TASK_NO.append(" ,").append(sub_task_no);
//                            } else {
//                                TASK_NO.append(sub_task_no);
//                            }
                        } else {
                            TASK_NO.append(TASK_NO);
                        }
                        String stationShortName = stationsService.getStationByNo(station_no).getStationShortName();
                        keyFieldsMap.put("STATION_NO2", station_no + ", " + stationShortName);
                        keyFieldsMap.put("TASK_NO", TASK_NO);
                        keyFieldsMap.put("CASING_MODEL", casing_model);
                        //⑥　获取“分拣/码盘结果工件记录表”中分拣状态是98（自动强制结束）、99（手动强制结束）的工件。根据任务编号、二级工位号从“分拣结果基础表”、
                        // “分拣结果工位记录表”、“分拣/码盘结果工件记录表”、“生产任务子表”四表联查，获取分拣状态是98（自动强制结束）、99（手动强制结束）的工件列表。
                        String sortNos = "";
                        List<Map<String, Object>> sortingResultParts = sortingResultPartsService.findDataByTaskAndStation(taskOneOf.getTask_no(), taskOneOf.getStation_no());
                        if (sortingResultParts != null && sortingResultParts.size() > 0) {
                            sortNos = "(";
                            //⑦　遍历上一步获取的工件列表，存入“托盘预分配工件实时表”。
                            for (Map<String, Object> sortingResultPart : sortingResultParts) {
                                String sortPartId = StringUtils.getStringValue(sortingResultPart.get("srpid"));
                                //修改“分拣/码盘结果工件记录表”中分拣状态为-1（未分拣）
                                sortingResultPartsService.updateStatusById(sortPartId, -1);

                                //         String part_model = StringUtils.getStringValue(sortingResultPart.get("part_model"));
                                //         String graph_code_content = StringUtils.getStringValue(sortingResultPart.get("graph_code_content"));
                                //         String plain_code_content = StringUtils.getStringValue(sortingResultPart.get("plain_code_content"));
                                //         String part_no = StringUtils.getStringValue(sortingResultPart.get("part_no"));
                                //         String cpid = StringUtils.getStringValue(sortingResultPart.get("cpid"));
                                //         String part_flow = StringUtils.getStringValue(sortingResultPart.get("part_flow"));
                                Integer sort_number = StringUtils.getIntegerValue(sortingResultPart.get("sort_number"));
                                //         Integer size_type_no = StringUtils.getIntegerValue(sortingResultPart.get("size_type_no"));
                                //         Integer grab_type = StringUtils.getIntegerValue(sortingResultPart.get("grab_type"));
                                //         PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
                                //         palletPreAllocatePartRealtimes.setTask_no(tasks.getTask_no());
                                //         palletPreAllocatePartRealtimes.setCasing_model(tasks.getCasing_model());
                                //         palletPreAllocatePartRealtimes.setPart_model(part_model);
                                //         palletPreAllocatePartRealtimes.setPart_no(part_no);
                                //         palletPreAllocatePartRealtimes.setSort_number(sort_number);
                                //         palletPreAllocatePartRealtimes.setPlain_code_content(plain_code_content);
                                //         palletPreAllocatePartRealtimes.setGraph_code_content(graph_code_content);
                                //         palletPreAllocatePartRealtimes.setSize_type_no(size_type_no);
                                //         palletPreAllocatePartRealtimes.setCasing_part_id(cpid);
                                //         palletPreAllocatePartRealtimes.setGrab_type(grab_type);
                                //         palletPreAllocatePartRealtimes.setPart_flow(part_flow);
                                //         palletPreAllocatePartRealtimes.setPart_no(part_no);
                                //         palletPreAllocatePartRealtimes.setStation_no(station_no2);
                                //         palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                                //         palletPreAllocatePartRealtimesService.flush();
                                sortNos += sort_number + ",";
                            }
                            sortNos = sortNos.substring(0, sortNos.length() - 1) + ")";
                        }

                        //⑤　更新“托盘预分配工件实时表”中当前任务编号，停靠位为空，分拣状态为4（分拣失败）的数据分拣状态改为0（未分拣）。
                        palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndStatus(taskOneOf.getTask_no(), taskOneOf.getStation_no(), 0, sortNos);
                        //3将99与98(强制结束)的工件修改状态为-1(未分拣)
                        // sortingResultsService.updateTaskNoState(tasks.getTask_no());
                        // 调用“接收开始分拣任务”接口
                        // 调用“接收钢板就位”接口
                        HashMap<String, Object> hashMap = new HashMap<>();
                        hashMap.put("task_no", taskOneOf.getTask_no());//任务组编号
                        hashMap.put("casing_model", taskOneOf.getCasing_model());//钢板编号
                        hashMap.put("station_no", taskOneOf.getStation_no());//停靠位
                        Integer position_type = taskOneOf.getPosition_type();
                        hashMap.put("position_type", position_type);
                        taskMsglist.add(hashMap);
                    }
                    sanyRequestBody.setRequest_data(taskMsglist);

                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Thread.sleep(500);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                            startSortTaskController.startSortTask(sanyRequestBody);
                        }
                    }).start();

                    //根据任务号从“托盘预分配工件实时表”获取下一个需要分拣的工件
                    // Map<String, Object> nextPartModel = palletPreAllocatePartRealtimesService.findNextPartModel(tasks.getTask_no());
//            if (nextPartModel == null) {
//                return "";
//            }
//            调用视觉接口“分拣系统返回钢板的工件信息的数据接口”给视觉下一个工件的returnPart
                    //返回钢板的工件信息（发送下一个可分拣的工件 第二批）
                    //工位实体
                    // String station_no = tasks.getStation_no();
                    // Station station = stationsService.getStationByNo(station_no);
                    // log_station = station.getStationNoL1();
                    // returnPartService.invokeReturnPart(station, null, tasks.getTask_no(), null, tasks.getCasing_model());
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                } finally {
                    log.info(logService.formatMap("人工点击【继续任务】按钮", log_station, keyFieldsMap));
                }

                return "继续任务成功。";
            } else {
                return "当前任务不是强制结束，不能继续分拣。";
            }
        }
        return "继续任务成功。";
    }
    /**
     * 获取停靠位
     *
     * @return
     */
    public Map<String, Object> findStation() {
        Map<String, Object> map = new HashMap<>();
        List<Map<String, Object>> stationType = stationsService.findStationType();
        map.put("stationInfos", stationType);
        return map;
    }

    /**
     * 修改停靠位
     *
     * @param info
     */
    public void updateStation(Map<String, Object> info) {
        String id = StringUtils.getStringValue(info.get("id"));
        String station_no = StringUtils.getStringValue(info.get("station_no_new"));
        Tasks tasks = super.findByID(id);
        tasks.setStation_no(station_no);
        receiveTaskDao.update(tasks);
    }

    public void updateTaskStatus(String sub_task_no, int task_status) {
        receiveTaskDao.updateTaskStatus(sub_task_no, task_status);
    }

    public void updateStartSortingFilenameByTaskNo(String taskNo, String fileName) {
        receiveTaskDao.updateStartSortingFilenameByTaskNo(taskNo, fileName);
    }

    public List<Map<String, Object>> getTaskByStationNoAndTaskStatus(String station_no, int task_status) {
        return receiveTaskDao.getTaskByStationNoAndTaskStatus(station_no, task_status);
    }

    //下发任务数据校验
    public IicpResponseBody validate(JSONObject data, AtomicReference<String> logStationNo, Map<String, Object> keyFieldsMap) {
        //是否使用中控打码内容
        String isControlCodingContent = stationsService.getParam("is_control_coding_content");
        //打码处理方式
        String codingMode = stationsService.getParam("coding_mode");
        //打码显示方式
        String codingForm = stationsService.getParam("coding_form");
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(data.get("request_code"));
        responseBody.setRequest_code(request_code);
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        //转换json对象
        String s = JSON.toJSONString(data.get("request_data"));
        JSONObject jsonObject = JSON.parseObject(s);

        //获取原始报文内容
        JSONObject oldRequestData = jsonObject.getJSONObject("oldRequestData");
        if(oldRequestData != null && !oldRequestData.isEmpty()){
            requestLogString = JSON.toJSONString(oldRequestData, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
            jsonObject.remove("oldRequestData");
        }

        //获取报文内容
        JSONArray task = jsonObject.getJSONArray("tasks");
        //（1）验证“任务列表”是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】任务列表（tasks）不能为空”
        if (task == null || task.size() == 0) {
            logMsg = "从中控子系统接收【下发图纸任务】任务列表（tasks）不能为空";
            responseBody.setResponse_result(1);
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }
        //（2）验证“任务列表”是否超过2张钢板。判断任务列表中的数量，如果超过两张，
        // 提示“从中控子系统接收【下发图纸任务】只能为单板或双板任务”。
//        if (task.size() > 2) {
//            logMsg = "从中控子系统接收【下发图纸任务】只能为单板或双板任务";
//            responseBody.setResponse_result(1);
//            responseBody.setResponse_data(logMsg);
//            log.error(logService.formatMap(logMsg, logStationNo.get(),
//                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//            return responseBody;
//        }
//        String task_group_no = jsonObject.getString("task_group_no");//任务组编号


//        if (task.size() == 2) {
//            //如果是双板，则验证任务组编号是否为空，如果为空，则提示“从中控子系统接收【下发图纸任务】任务组编号不能为空”
//            if (StringUtils.isEmpty(task_group_no)) {
//                logMsg = "从中控子系统接收【下发图纸任务】双板任务的任务组编号（task_group_no）不能为空";
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                return responseBody;
//            }
//            String casing_model0 = task.getJSONObject(0).getString("casing_model");
//            String casing_model1 = task.getJSONObject(1).getString("casing_model");
//            //判断两张钢板的套料图型号是否一致，如果不一致，则提示“从中控子系统接收【下发图纸任务】双板任务仅能使用相同的套料图型号”
//            if (!casing_model0.equals(casing_model1)) {
//                logMsg = "从中控子系统接收【下发图纸任务】双板任务仅能使用相同的套料图型号";
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                return responseBody;
//            }
//
//            //获取已存在的任务记录。根据任务组编号从“生产任务表”查询任务记录
//            List<Map<String, Object>> taskList = findTaskByTaskGroupNo(task_group_no);
//
//            /*判断“数据库已存在的任务编号列表”和“当前子任务编号列表”存在相同的任务编号，也存在不同的任务编号，
//            则提示“从中控子系统接收【下发图纸任务】任务{A}已存在双板任务{相同的任务编号}中存在，不能再次下发为新的双板任务”。*/
//            String task_no0 = task.getJSONObject(0).getString("task_no");
//            String task_no1 = task.getJSONObject(1).getString("task_no");
//
//            StringBuilder sub_task_no = new StringBuilder();
//            String task_no = "";
//            if (taskList.size() == 2) {//如果数据库存在该任务组号的双板任务
//                for (int i = 0; i < taskList.size(); i++) {
//                    task_no = StringUtils.getStringValue(taskList.get(i).get("task_no"));
//                    sub_task_no.append(taskList.get(i).get("task_no")).append(",");
//                }
//                if (sub_task_no.indexOf(task_no0) != -1) {
//                    if (sub_task_no.indexOf(task_no1) == -1) { //两条子任务，子任务1数据库存在，子任务2不存在
//                        logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                        keyFieldsMap.put("ERROR", "任务" + task_no0 + "已在双板任务" + task_no + "中存在，不能再次下发为新的双板任务");
//                        responseBody.setResponse_result(1);
//                        responseBody.setResponse_data(logMsg);
//                        log.error(logService.formatMap(logMsg, logStationNo.get(),
//                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                        return responseBody;
//                    }
//                } else if (sub_task_no.indexOf(task_no0) == -1) {
//                    if (sub_task_no.indexOf(task_no1) == -1) {      //两条子任务在数据库都不存在
//                        logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                        keyFieldsMap.put("ERROR", "已有双板任务" + task_no + "（子任务编号" + task_no0 + "，子任务编号" + task_no1 + "），如需再次下发该双板任务，子任务应与上次下发的一致");
//                        responseBody.setResponse_result(1);
//                        responseBody.setResponse_data(logMsg);
//                        log.error(logService.formatMap(logMsg, logStationNo.get(),
//                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                        return responseBody;
//                    } else {     //两条子任务，子任务1数据库不存在，子任务2存在
//                        logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                        keyFieldsMap.put("ERROR", "任务" + task_no1 + "已在双板任务" + task_no + "中存在，不能再次下发为新的双板任务");
//                        responseBody.setResponse_result(1);
//                        responseBody.setResponse_data(logMsg);
//                        log.error(logService.formatMap(logMsg, logStationNo.get(),
//                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                        return responseBody;
//
//                    }
//                }
//            }
//            //查询子任务号等于task_no0或task_no1的任务
//            Tasks bySubTaskNo0 = findBySubTaskNo(task_no0);
//            Tasks bySubTaskNo1 = findBySubTaskNo(task_no1);
//            //两个子任务编号查出1条报错提示
//            if (bySubTaskNo0 != null && bySubTaskNo1 == null) {
//                logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                keyFieldsMap.put("ERROR", "任务" + task_no0 + "已下发为单板任务，不能再次下发为双板任务");
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                return responseBody;
//            } else if (bySubTaskNo0 == null && bySubTaskNo1 != null) {
//                logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                keyFieldsMap.put("ERROR", "任务" + task_no1 + "已下发为单板任务，不能再次下发为双板任务");
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                return responseBody;
//            } else if (bySubTaskNo0 != null && bySubTaskNo1 != null) {
//                //如果数据库存在两条
//                if (bySubTaskNo0.getTask_no().equals(bySubTaskNo1.getTask_no())
//                        && !bySubTaskNo0.getTask_no().equals(task_group_no)) {
//
//                    logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                    keyFieldsMap.put("ERROR", "任务编号【" + task_no0 + "," + task_no1 + "】已在其他双板任务中存在，不能再次下发");
//                    responseBody.setResponse_result(1);
//                    responseBody.setResponse_data(logMsg);
//                    log.error(logService.formatMap(logMsg, logStationNo.get(),
//                            requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                    return responseBody;
//                }
//            }
//
//
//        } else if (task.size() == 1) {
//            //校验-下发单板任务任务组编号和任务编号应一致
//            if (StringUtils.isNotEmpty(task_group_no)) {
//                String task_no = task.getJSONObject(0).getString("task_no");
//                if (StringUtils.isNotEmpty(task_no) && !task_group_no.equals(task_no)) {
//                    logMsg = "从中控子系统接收【下发图纸任务】任务为单板，任务编号（task_no）与任务组编号（task_group_no）应一致";
//                    responseBody.setResponse_result(1);
//                    responseBody.setResponse_data(logMsg);
//                    log.error(logService.formatMap(logMsg, logStationNo.get(),
//                            requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                    return responseBody;
//                }
//            }
//        }

        //（9）验证工件列表类型。如果工件列表类型不为1、2、3，则提示“从中控子系统接收【下发图纸任务】工件列表类型错误，必须为1或2或3”。
        for (Object taskData : task) {
            JSONObject jsonTask = JSONObject.parseObject(JSON.toJSONString(taskData));
            Integer part_list_type = jsonTask.getInteger("part_list_type");
            if(part_list_type==null || 0==part_list_type)part_list_type=1;
            jsonTask.put("part_list_type",part_list_type);
            if (null !=part_list_type && part_list_type != 1 && part_list_type != 2 && part_list_type != 3) {
                logMsg = "从中控子系统接收【下发图纸任务】工件列表类型错误，必须为1或2或3";
                keyFieldsMap.put("ERROR", "工件列表类型" + part_list_type + "为错误的工件列表类型");
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
        }


        JSONObject taskObject;
        String task_no;
        String casing_model;
        int steel_qty=0;
        String casing_url;
        JSONArray part;    //工件列表
        JSONObject partJsonObject;
        String graph_code_content; //图形码内容(例如二维码打码内容)
        String plain_code_content; //明码内容
        Integer part_num;           //工件数量
        Integer part_list_type;         //工件列表类型 1：工件列表  2：工件型号列表  默认为1
        for (int i = 0; i < task.size(); i++) {
            taskObject = task.getJSONObject(i);
            task_no = taskObject.getString("task_no");
            casing_model = taskObject.getString("casing_model");
            steel_qty = StringUtils.getIntegerValue(taskObject.getInteger("steel_qty"));
            casing_url = taskObject.getString("casing_url");
            part_list_type = taskObject.getInteger("part_list_type");
            if (null == part_list_type || 0 == part_list_type){
                part_list_type =1;
            }
            part = taskObject.getJSONArray("parts");
            //开始任务数据验证
//            if (StringUtils.isEmpty(task_no) && steel_qty <= 0) {
//                logMsg = "从中控子系统接收【下发图纸任务】任务编号（task_no）不能为空";
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(), requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                return responseBody;
//            }

            if (StringUtils.isEmpty(casing_model)) {
                logMsg = "从中控子系统接收【下发图纸任务】套料图型号（casing_model）不能为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
            if (StringUtils.isEmpty(casing_url)) {
                logMsg = "从中控子系统接收【下发图纸任务】套料图文件下载路径（casing_url）不能为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }


            //获取已存在的任务记录。根据任务组编号从“生产任务表”查询任务记录
//            List<Map<String, Object>> taskList = findTaskByTaskGroupNo(task_group_no);
            //验证已存在的任务（单板/双板），当前下发的任务（单板/双板）是否数量一致
            //如果“已存在的任务列表记录”数量小于“当前任务数”，则提示“从中控子系统接收【下发图纸任务】任务A已下发为单板任务，
            // 不能再次下发为双板任务”
//            if (taskList.size() > 0) {
//                if (taskList.size() > task.size()) {
//                    logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                    keyFieldsMap.put("ERROR", "任务" + task_group_no + "已下发为双板任务，不能再次下发为单板任务");
//                    responseBody.setResponse_result(1);
//                    responseBody.setResponse_data(logMsg);
//                    log.error(logService.formatMap(logMsg, logStationNo.get(),
//                            requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                    return responseBody;
//                }
//                //如果“已存在的任务列表记录”数量小于“当前任务数”，则提示“从中控子系统接收【下发图纸任务】任务A已下发为单板任务，
//                // 不能再次下发为双板任务”
//                if (taskList.size() < task.size()) {
//                    logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
//                    keyFieldsMap.put("ERROR", "任务" + task_group_no + "已下发为单板任务，不能再次下发为双板任务");
//                    responseBody.setResponse_result(1);
//                    responseBody.setResponse_data(logMsg);
//                    log.error(logService.formatMap(logMsg, logStationNo.get(),
//                            requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                    return responseBody;
//                }
//            }

            if (part_list_type == 2) {
                for (int j = 0; j < part.size(); j++) {
                    partJsonObject = part.getJSONObject(j);
//                    part_num = partJsonObject.getInteger("part_num");
                    Object partNumObj = partJsonObject.get("part_num");
                    if (partNumObj instanceof Integer || partNumObj instanceof Long) {
                        part_num = partJsonObject.getInteger("part_num"); // 或者使用((Number) partNumObj).intValue()，但注意Long转int可能丢失精度
                        // 注意：如果part_num可能超过int范围，你应该使用long来接收，然后使用getLong
                    } else {
                        logMsg = "从中控子系统接收【下发图纸任务】工件数量（part_num）必须是正整数";
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(), requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }
//                    if (part_num <= 0) {
//                        logMsg = "从中控子系统接收【下发图纸任务】工件数量（part_num）需为大于0的整数";
//                        responseBody.setResponse_result(1);
//                        responseBody.setResponse_data(logMsg);
//                        log.error(logService.formatMap(logMsg, logStationNo.get(),
//                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                        return responseBody;
//                    }
                    //验证工件数据量（part_num）与明码（plain_code_content）或者二维码（graph_code_content）数量是否匹配
//                    if("1".equals(isControlCodingContent)){
//                        graph_code_content = partJsonObject.getString("graph_code_content");
//                        plain_code_content = partJsonObject.getString("plain_code_content");
//                        if((StringUtils.isEmpty(graph_code_content) && StringUtils.isEmpty(plain_code_content))
//                                || (StringUtils.isNotEmpty(graph_code_content) && graph_code_content.split(",").length!=part_num )
//                                || ( StringUtils.isNotEmpty(plain_code_content) &&plain_code_content.split(",").length!=part_num)){
//                            logMsg = "从中控子系统接收【下发图纸任务】工件数据量（part_num）与明码（plain_code_content）或者二维码（graph_code_content）数量均不匹配";
//                            responseBody.setResponse_result(1);
//                            responseBody.setResponse_data(logMsg);
//                            log.error(logService.formatMap(logMsg, logStationNo.get(),
//                                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//                            return responseBody;
//                        }
//                    }
                }
            }

            if(StringUtils.isNotEmpty(task_no)){
                Tasks tasks = this.findByField("task_no", task_no);
                if (null != tasks  && tasks.getTask_status() != -1) {
                    logMsg = "从中控子系统接收【下发图纸任务】任务编号（task_no）已存在";
                    responseBody.setResponse_result(1);
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                    return responseBody;
                }
            }
            if (null !=part && part.size()>0 && "1".equals(isControlCodingContent) && !"0".equals(codingMode)) {
                for (int j = 0; j < part.size(); j++) {
                    partJsonObject = part.getJSONObject(j);
                    graph_code_content = partJsonObject.getString("graph_code_content");
                    plain_code_content = partJsonObject.getString("plain_code_content");
                    part_num = partJsonObject.getInteger("part_num");

                    if (part_num <= 0) {
                        logMsg = "从中控子系统接收【下发图纸任务】工件列表的工件数量必须大于等于0的正整数";
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(),
                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }


                }
            }


        }
        responseBody.setResponse_result(0);
        return responseBody;
    }

    //查询子任务号等于sub_task_no1或sub_task_no2的任务
    private List<Tasks> findBySubTaskNoOne(String sub_task_no1, String sub_task_no2) {
        return receiveTaskDao.findBySubTaskNoOne(sub_task_no1, sub_task_no2);
    }

    /**
     * 根据任务组编号查询生产任务表
     *
     * @param task_group_no
     * @return
     */
    public List<Map<String, Object>> findTaskByTaskGroupNo(String task_group_no) {
        return receiveTaskDao.findTaskByTaskGroupNo(task_group_no);
    }

    //下发任务的业务处理
    public IicpResponseBody process(JSONObject data, String logStationNo, Map<String, Object> keyFieldsMap) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(data.get("request_code"));
        responseBody.setRequest_code(request_code);

        //记日志用
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);


        //打码处理方式
        String codingMode = getParam("coding_mode");
        //监控中心网址前缀
        String monitorCenterUrl = getParam("monitor_center_url");
        //反馈套料图解析结果接口路径
        TaskAnalysisResultController taskAnalysisResultController = BeanUtil.getBean(TaskAnalysisResultController.class);
        //下发套料图路径
        String postUrl = monitorCenterUrl + "/iicp/drawing/issueCasing";

        String s = JSON.toJSONString(data.get("request_data"));
        JSONObject jsonObject = JSON.parseObject(s);
        //获取报文内容
        JSONArray task = jsonObject.getJSONArray("tasks");
        String task_group_no = jsonObject.getString("task_group_no");

        if (task.size() == 1) {//单板任务
            if (StringUtils.isEmpty(task_group_no)) {
                task_group_no = task.getJSONObject(0).getString("task_no");
            }
        } else if (task.size() == 2) {
            if (StringUtils.isEmpty(task_group_no)) {
                task_group_no = UUIDGenerator.getUUID();
            }
        }

        JSONObject taskObject;              //任务对象
        String task_no;                     //任务编号
        String casing_model;                //套料图型号（图号）
        int steel_qty;                      //钢板数量
        String steel_material;              //钢板材质
        Double steel_length;                //钢板长（mm）
        Double steel_width;                 //钢板宽（mm）
        Double steel_thickness;             //钢板厚度（mm）。接口报文或图纸中必须提供
        Double steelDegrees;             //旋转角度
        String casing_url;                  //套料图文件下载路径
        JSONArray part;                     //工件列表
        JSONObject partJsonObject;          //工件对象
        String part_no;                     //工件SN号（与喷码内容相同）
        String part_model;                  //工件型号（同物料编号）
        String part_model_num;              //工件编号（图纸上对应数字标号）
        Integer size_type;                  //工件尺寸类型 1-mini件2-小件3-中件4-大件5-超长6-超宽
        Integer part_num;                   //工件数量
        Double part_weight;                 //工件重量（单位kg）
        String process_route;               //工艺路线编码
        String graph_code_content;          //图形码内容(例如二维码打码内容)
        String plain_code_content;          //明码内容
        String part_url;                    //标准工件图路径（用于解析打码位置）
        String is_pk;                       //坡口切 （0：是  1：否 ）
        String pk_type;                     //坡口类型0:正向，1：反向
        Integer part_list_type;         //工件列表类型 1：工件列表  2：工件型号列表  默认为1
        JSONObject others;
        JSONObject othersPart;

        List<Map<String, Object>> partList = new ArrayList<>();
        Map<String, Object> partMap = new HashMap<>();
        Map<String, Object> partOthersMap = new HashMap<>();

        //标记是否已经将套料图发送给图纸解析，用于双板任务（双板任务用的套料图一样，下发一次就够了），
        // 防止二次调用图纸解析接口下发重复的套料图
        boolean is_distribute = false;
        String status = "";
        for (int i = 0; i < task.size(); i++) {
            taskObject = task.getJSONObject(i);
            task_no = taskObject.getString("task_no");
            casing_model = taskObject.getString("casing_model");
            casing_url = taskObject.getString("casing_url");
            part_list_type = taskObject.getInteger("part_list_type");
            if (null == part_list_type){
                part_list_type = 1;
            }
            steel_material = taskObject.getString("steel_material");
            steel_length = taskObject.getDouble("steel_length");
            steel_width = taskObject.getDouble("steel_width");
            steel_thickness = taskObject.getDouble("steel_thickness");
            steelDegrees =  taskObject.getDouble("steelDegrees")==null?taskObject.getDouble("steel_degrees"):taskObject.getDouble("steelDegrees");
            part = taskObject.getJSONArray("parts");
            others = taskObject.getJSONObject("others");
            String part_group_name = taskObject.get("part_group_name") == null ? "" : taskObject.getString("part_group_name");

            if (null !=part ) {
                for (int j = 0; j < part.size(); j++) {

                    partMap = new HashMap<>();
                    partOthersMap = new HashMap<>();


                    partJsonObject = part.getJSONObject(j);
                    part_no = partJsonObject.getString("part_no");
                    part_model = partJsonObject.getString("part_model");
                    part_group_name = StringUtils.isEmpty(StringUtils.getStringValue(partJsonObject.get("part_group_name"))) ? part_model : partJsonObject.getString("part_group_name");
                    part_model_num = partJsonObject.getString("part_model_num");
                    size_type = partJsonObject.getInteger("size_type");
                    part_num = partJsonObject.getInteger("part_num");
                    part_weight = partJsonObject.getDouble("part_weight");
                    process_route = partJsonObject.getString("process_route");
                    graph_code_content = partJsonObject.getString("graph_code_content");
                    plain_code_content = partJsonObject.getString("plain_code_content");
                    part_url = partJsonObject.getString("part_url");
                    is_pk = partJsonObject.getString("is_pk");
                    pk_type = partJsonObject.getString("pk_type");
                    othersPart = partJsonObject.getJSONObject("others");//太重外挂里已经组装好了

                    partOthersMap.put("graph_code_content", graph_code_content);
                    partOthersMap.put("plain_code_content", plain_code_content);
                    partOthersMap.put("is_pk", is_pk);
                    partOthersMap.put("pk_type", pk_type);
                    partOthersMap.put("part_no", part_no);

                    partMap.put("partModel", part_group_name);
                    partMap.put("partModelNum", part_model_num);
                    partMap.put("partModelQty", part_num);
                    partMap.put("partThickness", null);
                    partMap.put("partWeight", part_weight);
                    partMap.put("sizeType", size_type);
                    partMap.put("partUrl", part_url);
                    partMap.put("processRoute", process_route);

                    partMap.put("machineType", null);
                    //将参数“is_auto_sorting”的值传到autoSorting(0转换为false，1转换为true，没有的为null)
                    if (partJsonObject.containsKey("is_auto_sorting")) {
                        partMap.put("autoSorting", partJsonObject.getBoolean("is_auto_sorting"));
                    } else {
                        partMap.put("autoSorting", null);
                    }
                    if (othersPart == null) {
                        partMap.put("others", partOthersMap);
                    } else {
                        partMap.put("others", othersPart);
                    }
                    partList.add(partMap);
                }
            }

            //组织图纸解析报文
            Map<String, Object> map = new HashMap<>();
            map.put("requestId", request_code);
            map.put("casingModel", casing_model);
            map.put("casingUrl", casing_url);
            map.put("steelMaterial", steel_material);
            map.put("steelLength", steel_length);
            map.put("steelWidth", steel_width);
            map.put("steelThickness", steel_thickness);
            map.put("autoSorting", null);
            map.put("source", 0);
            map.put("codingMode", Integer.parseInt(codingMode));
            map.put("steelDegrees", steelDegrees);

            if (taskObject.containsKey("is_auto_sorting")) {
                map.put("autoSorting", taskObject.getBoolean("is_auto_sorting"));
            }else {
                map.put("autoSorting", null);
            }
            map.put("steelUseRatio", null);
            map.put("partModelLevel", 1 == part_list_type ? false : true);
            if (others == null) {
                map.put("others", new Object());
            } else {
                map.put("others", others);
            }

            map.put("parts", partList);
            String json_str = JSON.toJSONString(map, SerializerFeature.WriteMapNullValue);
            try {

                if (part_list_type == 3) {
                    for (int j = 0; j < part.size(); j++) {
                        partJsonObject = part.getJSONObject(j);
                        Integer part_num1 = partJsonObject.getInteger("part_num");
                        graph_code_content = partJsonObject.getString("graph_code_content");
                        plain_code_content = partJsonObject.getString("plain_code_content");
                        if (part_num1 > 1) {//大于1的为工件型号列表的
                            String[] graph_code_contents = new String[0];
                            String[] plain_code_contents = new String[0];
                            if (StringUtils.isNotEmpty(graph_code_content)) {
                                graph_code_contents = graph_code_content.split(",");
                            }
                            if (StringUtils.isNotEmpty(plain_code_content)) {
                                plain_code_contents = plain_code_content.split(",");
                            }
                            int graphLength = graph_code_contents.length;
                            int plainLength = plain_code_contents.length;
                            if (graphLength < part_num1 && graphLength > 0) {
                                logMsg = "从中控子系统成功接收【下发图纸任务】图形码内容（graph_code_content）数量必须大于等于工件型号数量";
                                responseBody.setResponse_result(1);
                                responseBody.setResponse_data(logMsg);
                                return responseBody;
                            }
                            if (plainLength < part_num1 && plainLength > 0) {
                                logMsg = "从中控子系统成功接收【下发图纸任务】明码内容（plain_code_content）数量必须大于等于工件型号数量";
                                responseBody.setResponse_result(1);
                                responseBody.setResponse_data(logMsg);
                                return responseBody;
                            }
                        }
                    }
                }
                if (part_list_type == 2) {
                    for (int j = 0; j < part.size(); j++) {
                        partJsonObject = part.getJSONObject(j);
                        Integer part_num1 = partJsonObject.getInteger("part_num");
                        graph_code_content = partJsonObject.getString("graph_code_content");
                        plain_code_content = partJsonObject.getString("plain_code_content");
                        String[] graph_code_contents = new String[0];
                        String[] plain_code_contents = new String[0];
                        if (StringUtils.isNotEmpty(graph_code_content)) {
                            graph_code_contents = graph_code_content.split(",");
                        }
                        if (StringUtils.isNotEmpty(plain_code_content)) {
                            plain_code_contents = plain_code_content.split(",");
                        }
                        int graphLength = graph_code_contents.length;
                        int plainLength = plain_code_contents.length;
                        if (graphLength < part_num1 && graphLength > 0) {
                            logMsg = "从中控子系统成功接收【下发图纸任务】图形码内容（graph_code_content）数量必须大于等于工件型号数量";
                            responseBody.setResponse_result(1);
                            responseBody.setResponse_data(logMsg);
                            return responseBody;
                        }
                        if (plainLength < part_num1 && plainLength > 0) {
                            logMsg = "从中控子系统成功接收【下发图纸任务】明码内容（plain_code_content）数量必须大于等于工件型号数量";
                            responseBody.setResponse_result(1);
                            responseBody.setResponse_data(logMsg);
                            return responseBody;
                        }
                    }
                }


                //下发套料图
                Map<String, Object> returnMap = null;
                if (!is_distribute) {
                    logMsg = "开始调用“下发套料图”接口";
                    log.info(logService.formatMap(logMsg, logStationNo, null, keyFieldsMap));
                    returnMap = PostUtil.sendPost("",postUrl, json_str);
                    is_distribute = true;
                    status = StringUtils.getStringValue(returnMap.get("status"));
                }
                if ("200".equals(status)) {

                    JSONObject responseObject = JSONObject.parseObject(returnMap.get("response").toString());
                    int code = responseObject==null?99:responseObject.getIntValue("code");
                    if (code == 0 || code == 1) {
                        logMsg = "完成调用“下发套料图”接口,接口返回处理成功";
                        log.info(logService.formatMap(logMsg, logStationNo,  json_str, keyFieldsMap));

                        logMsg = "从中控子系统接收【下发图纸任务】开始处理图纸任务数据";
                        log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        createTask(jsonObject,request_code,logStationNo);
                        logMsg = "从中控子系统接收【下发图纸任务】结束处理图纸任务数据";
                        log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    } else {
                        String errorMsg = responseObject.getString("message");
                        keyFieldsMap.put("ERROR",errorMsg);
                        logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                        log.debug(logService.formatMap(logMsg, logStationNo, json_str + JSON.toJSONString(returnMap), keyFieldsMap));

                        //调用图纸解析模块失败，没调起来 调用“反馈套料图解析结果”
                        //组织响应数据
                        Map<String, Object> receiveMap = new HashMap<>();
                        receiveMap.put("requestId", request_code);
                        receiveMap.put("task_no", task_no);
                        receiveMap.put("casingModel", casing_model);
                        receiveMap.put("result", 2);
                        receiveMap.put("code", 1);
                        receiveMap.put("source", 0);
                        receiveMap.put("err_msg", errorMsg);
                        String requestDataStr = JSON.toJSONString(receiveMap);
                        taskAnalysisResultController.taskAnalysisResult2(requestDataStr);
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(errorMsg);
                        return responseBody;
                    }
                } else {
                    logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                    log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) + JSON.toJSONString(returnMap), keyFieldsMap));

                    //调用图纸解析模块失败，没调起来 调用“反馈套料图解析结果”
                    //组织响应数据
                    Map<String, Object> receiveMap = new HashMap<>();
                    receiveMap.put("requestId", request_code);
                    receiveMap.put("task_no", task_no);
                    receiveMap.put("casingModel", casing_model);
                    receiveMap.put("result", 2);
                    receiveMap.put("code", 1);
                    receiveMap.put("source", 0);
                    receiveMap.put("err_msg", returnMap.get("errorStr"));
                    String requestDataStr = JSON.toJSONString(receiveMap);
                    String requestDataStrForISO = new String(requestDataStr.getBytes("UTF-8"), "ISO-8859-1");
                    taskAnalysisResultController.taskAnalysisResult2(requestDataStrForISO);
                    responseBody.setResponse_result(1);
                    responseBody.setResponse_data("调用图纸解析模块失败");
                    return responseBody;
                }

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收任务下发信号");
        return responseBody;
    }

    public Tasks findByStationNoAndStatus(String station_no, Integer task_status) {
        return receiveTaskDao.findByStationNoAndStatus(station_no, task_status);
    }

    public List<Tasks> findByStationNoAndStatusAndType(String station_no, Integer task_status, Integer task_type) {
        return receiveTaskDao.findByStationNoAndStatusAndType(station_no, task_status, task_type);
    }

    public Tasks findByStationNo3AndStatus(String station_no, Integer task_status) {
        return receiveTaskDao.findByStationNo3AndStatus(station_no, task_status);
    }

    public Tasks findByStationNo3AndStatus(String station_no, List<Integer> taskStatusList) {
        return receiveTaskDao.findByStationNo3AndStatus(station_no, taskStatusList);
    }

    public List<Tasks> getByStationNoAndStatus(String station_no, Integer task_status) {
        return receiveTaskDao.getByStationNoAndStatus(station_no, task_status);
    }

    public Tasks getByTaskNoAndCasingModel(String sub_task_no, String casingModel) {
        return receiveTaskDao.selectByTaskNoAndCasingModel(sub_task_no, casingModel);
    }

    public List<Map<String, Object>> findUseCodeContent(String sub_task_no, String partType) {
        return receiveTaskDao.findUseCodeContent(sub_task_no, partType);
    }

    public List<Tasks> getStationL1Tasks(String sortingStationNoL2s, int task_status) {
        return receiveTaskDao.getStationL1Tasks(sortingStationNoL2s, task_status);

    }

    /**
     * 判断是否发送finishsorting文件
     *
     * @param station_id
     * @return 已发送为true，未发送为false
     */
    public boolean estimateStation(String station_id) {
        Station stationByNo = stationsService.getStationByNo(station_id);
        boolean isVirtualSteel = stationByNo.getIsVirtualSteel();//是否虚拟钢板
        if (isVirtualSteel) {//如果是虚拟钢板
            VirtualPallets virtualPallets = virtualPalletsService.findByField("stack_station_no", stationByNo.getStationNo());
            if (virtualPallets.getStart_soring_filename().isEmpty()) {
                return true;
            } else {
                return false;
            }
        } else {//如果是实际钢板
            Tasks tasks = findByField("station_no", station_id);
            if (tasks != null) {
                String start_soring_filename = tasks.getStart_soring_filename();
                if (StringUtils.isEmpty(start_soring_filename)) {
                    return true;
                } else {
                    return false;
                }
            }
        }

        return false;
    }

    /**
     * 根据工位号从“生产任务表”中查询“任务状态”为“执行中（1）”的任务
     *
     * @param secondLayerStationNo
     */
    public List<Map<String, Object>> findTaskByStation(String secondLayerStationNo) {
        return receiveTaskDao.findTaskByStation(secondLayerStationNo);
    }

    /**
     * 根据套料图型号与任务状态查询任务
     *
     * @param casing_model
     * @return
     */
    public List<Map<String, Object>> findByCasingModelAndStatus(String casing_model, Integer status) {
        return receiveTaskDao.findByCasingModelAndStatus(casing_model, status);
    }

    public List<Tasks> findByCasingAndFeedback(String casing_model, Integer task_status, Integer feedback_successful) {
        return receiveTaskDao.findByCasingAndFeedback(casing_model, task_status, feedback_successful);
    }

    /**
     * 查找当前任务下是否为双板任务
     *
     * @param task_no
     * @return
     */
    public boolean findIsDoubleSteel(String task_no) {
        List<Map<String, Object>> tasks = receiveTaskDao.findIsDoubleSteel(task_no);
        return tasks != null && tasks.size() > 1 ? true : false;
    }


    public void deleteById(String id) {
        receiveTaskDao.deleteById(id);
    }

    public Tasks findBySubTaskNo(String sub_task_no) {
        return receiveTaskDao.findBySubTaskNo(sub_task_no);
    }

    public List<Tasks> findByCasingModelAndTaskStatus(String casing_model, Integer task_status) {
        return receiveTaskDao.findByCasingModelAndTaskStatus(casing_model, task_status);
    }

    /**
     * 强制结束报工
     *
     * @param station_id
     * @return
     */
    public Map<String, Object> forcedEndOfWorkReporting(String station_id) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("status", 0);
        linkedHashMap.put("message", "强制结束报工成功。");
        //①　根据停靠位从“生产任务表”中查询任务状态为“-1”中的任务编号。
//        Tasks tasks = findByStationNoAndStatus(station_id, -1);
//        if (tasks==null){
//            linkedHashMap.put("status",1);
//            linkedHashMap.put("message","强制结束报工异常!未找到停靠位"+station_id+"下任务状态-1的任务");
//            return linkedHashMap;
//        }
        List<Tasks> tasksList = getByStationNoAndStatus(station_id, 1);
        boolean flog = false;
        if (tasksList != null && tasksList.size() > 0) {
//            Tasks tasks = tasksList.get(0);
             for (Tasks tasks : tasksList) {
                //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
                // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
                List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(tasks.getTask_no(), station_id, -1);
                //查询当前任务已请求未返回的结果信息
                List<GotPositionNotReturnResult> gotPositionNotReturnResultList = getGotPositionNotReturnResultService.findByTaskNumberAndStation2(tasks.getTask_no(), tasks.getStation_no());

                sortingResultPartsList.forEach(sortingResultPart -> {
                    int sort_number_result = sortingResultPart.getSort_number();
                    AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                    gotPositionNotReturnResultList.forEach(item -> {
                        int sort_number = item.getSort_number();
                        if (sort_number_result == sort_number) {
                            atomicBoolean.set(true);
                        }
                    });
                    if (!atomicBoolean.get()) {
                        sortingResultPart.setSorted_state(99);
                        sortingResultPartsService.save(sortingResultPart);
                    }
                });

                //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
                List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(tasks.getTask_no(), station_id);
                if (gotPositionNotReturnResultServiceByTaskNumberAndStation2 != null && gotPositionNotReturnResultServiceByTaskNumberAndStation2.size() > 0) {
                    //如果有数据首先根据第①步获取的任务编号，修改“生产任务表”中“强制报工状态”为1（需报工）。
                    tasks.setReport_status(2);//不能为1  状态1 取消了，状态直接为2吧
                    this.save(tasks);
                    linkedHashMap.put("status", 2);
                    linkedHashMap.put("message", "托盘已码放数量不等于预码放数量，无法强制报工。请耐心等待，工件码放完成后，自动处理报工。<br/>" +
                            "若长时间未完成报工，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
                } else {
                    //2024年8月12日15:34:41  点击强制报工必须状态必须是2
                    tasks.setReport_status(2);
                    this.save(tasks);
                    //如果没有数据处理预分配实时表数据
                    startSortTaskService.disposePreAllocateData(tasks.getTask_group_no(),tasks.getTask_no(), station_id, 2, null);
                    flog = true;
                }
             }
             if (flog){
                 Tasks task = tasksList.get(0);
                 Station secondLayerStation = stationsService.getStationByNo(station_id);
                 startSortTaskService.endSortingDispose(task.getTask_no(), station_id, secondLayerStation.getStationTypeL1(), 3, null, null, null);
             }
        }
        //然后界面提示：
        //“托盘已码放数量不等于预码放数量，无法强制报工。请耐心等待，工件码放完成后，自动处理报工。”
        //“若长时间未完成报工，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题”。
        //如果无数据，则调用“接收安全标志”方法
        return linkedHashMap;
    }

    public Tasks getByTaskNoAndStationNo2(String taskNo, String stationNo2) {
        return receiveTaskDao.getByTaskNoAndStationNo2(taskNo, stationNo2);
    }

    public void updateStatusByTaskNo(String taskNo, int status) {
        receiveTaskDao.updateStatusByTaskNo(taskNo, status);
    }

    /**
     * @author maohaiyang
     * @date 2023/10/23
     */
    public List<Map<String, Object>> getTasksByCondition(String ccs_pallet_no, String[] taskTypeAll, String[] taskStatusAll) {
        List<Map<String, Object>> list = receiveTaskDao.getTasksByCondition(ccs_pallet_no, taskTypeAll, taskStatusAll);
        return list;
    }

    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public void deleteByTaskNo(String taskNo) {
        receiveTaskDao.deleteByTaskNo(taskNo);
    }

    public Page<Map<String, Object>> queryDistributeTasks(QueryCondition condition) {
        Page<Map<String, Object>> mapList = receiveTaskDao.queryDistributeTasks(condition);
        return mapList;
    }

    /**
     * @author maohaiyang
     * @date 2023/11/16
     */
    public Tasks findBySto2AndStatus(String station2, int task_status) {
        return receiveTaskDao.findBySto2AndStatus(station2, task_status);
    }

    public Tasks queryByStatusAndStationNo2AndNo3(List<Integer> taskStatusList, String station_no2, List<String> station_no3s) {
        return receiveTaskDao.queryByStatusAndStationNo2AndNo3(taskStatusList, station_no2, station_no3s);
    }

    public void updateStatus(Tasks tasks) {
        receiveTaskDao.updateStatus(tasks);
    }

    public void updateStatusById(String id, int task_status, String parentId, String station_no3, String ccs_pallet_no) {
        receiveTaskDao.updateStatusById(id, task_status, parentId, station_no3, ccs_pallet_no);
    }

    public void updateCcsNoById(String id) {
        receiveTaskDao.updateCcsNoById(id);
    }

    public Map<String, Object> findByStationNo3AndNoStatus(String station_no3, int i) {
        return receiveTaskDao.findByStationNo3AndNoStatus(station_no3, i);
    }

    public List<Map<String, Object>> getTaskByStationNo3AndStatus(String station_no3, int i) {
        return receiveTaskDao.getTaskByStationNo3AndStatus(station_no3, i);
    }

    public List<Map<String, Object>> queryByStructureAndStatus(String structure_model) {
        return receiveTaskDao.queryByStructureAndStatus(structure_model);
    }

    public String findPageInfo(QueryCondition condition) {
        Page<Map<String, Object>> pageInfo = receiveTaskDao.findPage(condition);
        List<Map<String, Object>> data = pageInfo.getData();
        if (!data.isEmpty()) {
            for (Map<String, Object> datum : data) {
                String station_no = StringUtils.getStringValue(datum.get("station_no"));
                if (null == station_no || "".equals(station_no)) {
                    datum.put("isCodingType", false);
                } else {
                    Station stationByNo = stationsService.getStationByNo(station_no);
                    if(stationByNo!=null){ //防止工位删除后，此处报空指针异常
                        datum.put("isCodingType", stationByNo.getIsCodingType());
                    }
                }
            }
        }
        return pageInfo.toJson();
    }

    /**
     * 验证套料图或者标准工件是否正在被执行中任务使用
     *
     * @param ids  套料图或者标准工件ID
     * @param type 1.套料图 2.标准工件
     * @return
     */
    public String checkCasingsOrParts(String ids, int type) {
        String sql = "select distinct c.casing_model ";
        if (type == 2) {
            sql += " , d.external_part_model";
        }
        sql += " from (" +
                "    select distinct a.id, a.task_no, a.task_type, a.task_status, a.casing_model" +
                "    from tasks as a" +
                "    where a.task_type=0 and a.task_status in (1,2,98,99)" +
                "    union" +
                "    select distinct a.id, a.task_no, a.task_type, a.task_status, b.casing_model" +
                "    from tasks as a" +
                "    inner join task_layers as b on b.task_no=a.id" +
                "    where a.task_type=2 and a.task_status in (1,2,98,99) " +
                " ) as c ";
        if (type == 1) {
            sql += " where c.casing_model in (" + StringUtils.parseToSqlUse(ids) + ")";
        } else {
            sql += " inner join casing_parts as d on d.casing_id=c.casing_model and d.external_part_model in (" + StringUtils.parseToSqlUse(ids) + ")" +
                    " order by c.id, d.id";
        }
        List<Map<String, Object>> mapList = findListBySql(sql, null);
        return JSONUtil.getJson(mapList);
    }

    public String checkCasingsOrParts2(String ids) {
        String sql = "select distinct d.external_part_model from casings c inner join casing_parts d on d.casing_id=c.casing_model " +
                " where d.external_part_model in (" + StringUtils.parseToSqlUse(ids) + ")";
        List<Map<String, Object>> mapList = findListBySql(sql, null);
        return JSONUtil.getJson(mapList);
    }

    public void updateForceFinishStatusByTaskNo(String taskNo, int forceFinishStatus) {
        receiveTaskDao.updateForceFinishStatusByTaskNo(taskNo, forceFinishStatus);
    }

    /**
     * 模拟安全信号
     *
     * @param stationL2
     * @return
     */
    public String simulationSecuritySign(String stationL2) {
        String logMsg = "人工点击【模拟安全信号】按钮";
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        Station stationByNo = getStationByNo(stationL2);
        String logStationNo = stationByNo.getStationNoL1();
        boolean isSortingType = stationByNo.getIsSortingType();
        boolean isStackType = stationByNo.getIsStackType();
        boolean isCodingType = stationByNo.getIsCodingType();
        String stationShortName = stationByNo.getStationShortName();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2", stationL2 + ", " + stationShortName);
        String casing_model = "";
        String taskNo = "";
        if (isSortingType) {
            //①　根据停靠位从“生产任务表”中查询任务状态为“1（执行中）”中的任务编号。
            Tasks tasks = receiveTaskDao.findByStationNoAndStatus(stationL2, 1);
            // ②　如果第①步获取的任务数据为空，则提示“未找到正在执行中的任务，不能模拟安全信号”。
            if (tasks == null) {
                linkedHashMap.put("status", -1);
                linkedHashMap.put("message", "未找到正在执行中的任务，不能模拟安全信号");
                return JSONUtil.getJson(linkedHashMap);
            }

            //③　如果第①步获取获取的任务数据中的“（强制）结束任务状态”和“暂停任务状态”为“0”时，提示“请先点击强制结束或暂停任务后，在点击此按钮”
            Integer force_finish_status = tasks.getForce_finish_status();
            Integer pause_status = tasks.getPause_status();
            taskNo = tasks.getTask_no();
            casing_model = tasks.getCasing_model();
            keyFieldsMap.put("TASK_NO", taskNo);
            keyFieldsMap.put("CASING_MODEL", casing_model);
            if (force_finish_status == 0 && pause_status == 0) {
                linkedHashMap.put("status", -1);
                linkedHashMap.put("message", "请先点击强制结束或暂停任务后，再点击此按钮");
                return JSONUtil.getJson(linkedHashMap);
            }


        } else if (isCodingType || isStackType) {
            int status = 0;
            if (isCodingType) {
                status = 3;
            }
            if (isStackType) {
                status = 5;
            }
            //    ①　根据停靠位从“虚拟托盘基础信息表”和“虚拟托盘工件表”联表查询获取“状态”为“3（打码进行中）”的虚拟钢板数据。
            VirtualPallets virtualPallets = virtualPalletsService.findByStationNoAndStatus(stationL2, status);
            // ②　如果第①步获取的虚拟钢板数据为空，则提示“未找到正在执行中的虚拟钢板，不能模拟安全信号”。
            if (virtualPallets == null) {
                linkedHashMap.put("status", -1);
                linkedHashMap.put("message", "未找到正在执行中的虚拟钢板，不能模拟安全信号");
                return JSONUtil.getJson(linkedHashMap);
            }
            int force_finish_status = virtualPallets.getForce_finish_status();
            taskNo = virtualPallets.getId();
            casing_model = virtualPallets.getCasing_model();
            keyFieldsMap.put("TASK_NO", taskNo);
            keyFieldsMap.put("CASING_MODEL", casing_model);
            //    ③　如果第①步获取的虚拟钢板数据中的“（强制）结束任务状态”时，提示“请先点击强制结束，在点击此按钮”。
            if (force_finish_status == 0) {
                linkedHashMap.put("status", -1);
                linkedHashMap.put("message", "请先点击强制结束，再点击此按钮");
                return JSONUtil.getJson(linkedHashMap);
            }

        }

        //    ④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
        List<GotPositionNotReturnResult> byTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(taskNo, stationL2);
        // ⑤　如果第④步存在数据，则执行以下逻辑：
        if (!byTaskNumberAndStation2.isEmpty()) {
            linkedHashMap.put("status", -1);
            linkedHashMap.put("message", "托盘已码放数量不等于预码放数量，无法暂停任务。请耐心等待，工件码放完成后，自动发送结束信号。\n" +
                    "若长时间未暂停任务，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
            return JSONUtil.getJson(linkedHashMap);
        } else {//⑥　如果第④步无数据，则调用接收安全标志方法（“DeviceSecurityService”类的“receiveSafetyMark”方法）。入参为当前停靠位。
            Map<String, Object> map = new HashMap<>();
            Map<String, Object> map1 = new HashMap<>();
            map1.put("station_no", stationL2);
            map.put("data", map1);
            map.put("message", "OK");
            map.put("status", 0);
            deviceSecurityService.receiveSafetyMark(new JSONObject(map), null,new AtomicReference<>(),new LinkedHashMap<>());
        }
        log.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
        linkedHashMap.put("status", 0);
        linkedHashMap.put("message", "模拟安全信号成功");
        return JSONUtil.getJson(linkedHashMap);
    }

    public List<Map<String, Object>> findByStationNoAndStatusAndPartModel(String parentStation, String part_model, int status) {
        return receiveTaskDao.findByStationNoAndStatusAndPartModel(parentStation,part_model,status);
    }


    /**
     * 生成任务数据处理
     * @param jsonObject
     * @param request_code
     */
    public void createTask(JSONObject jsonObject,String request_code,String logStationNo) {

        //获取报文内容
        JSONArray task = jsonObject.getJSONArray("tasks");
        task = getPendingTasks(task,request_code,logStationNo);//调用是否根据钢板数量拆分任务
        if(task.size()>0){
            String task_group_no = jsonObject.getString("task_group_no");

            if (task.size() == 1) {//单板任务
                if (StringUtils.isEmpty(task_group_no)) {
                    task_group_no = task.getJSONObject(0).getString("task_no");
                }
            } else if (task.size() == 2) {
                if (StringUtils.isEmpty(task_group_no)) {
                    task_group_no = UUIDGenerator.getUUID();
                }
            }

            JSONObject taskObject;              //任务对象
            String task_no;                     //任务编号
            String casing_model;                //套料图型号（图号）
            String casing_url;                  //套料图文件下载路径
            JSONArray part;                     //工件列表
            JSONObject partJsonObject;          //工件对象
            String part_no;                     //工件SN号（与喷码内容相同）
            String part_model;                  //工件型号（同物料编号）
            String graph_code_content;          //图形码内容(例如二维码打码内容)
            String plain_code_content;          //明码内容
            String part_url;                    //标准工件图路径（用于解析打码位置）
            Integer part_list_type;         //工件列表类型 1：工件列表  2：工件型号列表  默认为1
            String refCasingDxfUrl;             //参考套料图DXF文件路径
            String newCasingDxfUrl = "";

            //标记是否已经将套料图发送给图纸解析，用于双板任务（双板任务用的套料图一样，下发一次就够了），
            // 防止二次调用图纸解析接口下发重复的套料图
            boolean is_distribute = false;
            String status = "";
            for (int i = 0; i < task.size(); i++) {
                taskObject = task.getJSONObject(i);
                task_no = taskObject.getString("task_no");
                casing_model = taskObject.getString("casing_model");
                casing_url = taskObject.getString("casing_url");
                refCasingDxfUrl = taskObject.getString("refCasingDxfUrl");
                JSONObject others = taskObject.getJSONObject("others");
                //生产任务子表中套料图文件下载路径只存dxf的路径,以.dxf结尾，如果不是存空
                if (casing_url.endsWith(".dxf")){
                    newCasingDxfUrl = casing_url;
                }else if (StringUtils.isNotEmpty(refCasingDxfUrl) && refCasingDxfUrl.endsWith(".dxf")){
                    newCasingDxfUrl = refCasingDxfUrl;
                }

                part_list_type = taskObject.getInteger("part_list_type");
                if (null == part_list_type){
                    part_list_type = 1;
                }
                part = taskObject.getJSONArray("parts");
//            String part_group_name = taskObject.get("part_group_name") == null ? "" : taskObject.getString("part_group_name");
                //根据子任务编号删除相应生产任务表和生产任务子表。
                Tasks tasks = this.findByField("task_no", task_no);
                if (tasks != null) {
                    receiveTaskDao.delete(tasks.getId());
                    //根据任务id删除任务子表数据

                }
                receiveTaskPartsService.deleteByTaskId(task_no);
                //插入生产任务表描述
                Tasks tasksNew = new Tasks();
                tasksNew.setId(task_no);
                tasksNew.setTask_no(task_no);
//                tasksNew.setTask_group_no(StringUtils.isEmpty(task_group_no) ? task_no : task_group_no);
                tasksNew.setTask_group_no("");
                tasksNew.setTask_sort_number(0);
//                tasksNew.setSub_task_no(request_code);
                tasksNew.setCasing_model(casing_model);
                tasksNew.setStatus(-1);
                tasksNew.setTask_status(-1);
                tasksNew.setFinish_status(0);
                tasksNew.setCasing_url(newCasingDxfUrl);
                tasksNew.setFeedback_successful(0);
                tasksNew.setPosition_type(0);
                tasksNew.setSteel_angle_offset(0.0);
                tasksNew.setSteel_x_offset(0.0);
                tasksNew.setSteel_y_offset(0.0);
                tasksNew.setTask_type(0);
                tasksNew.setOthers(null==others?"":others.toJSONString());
                this.save(tasksNew);
                if (part_list_type == 3) {
                    int count = 0;
                    for (int j = 0; j < part.size(); j++) {
                        partJsonObject = part.getJSONObject(j);
                        Integer part_num1 = partJsonObject.getInteger("part_num");
                        Integer is_auto_sorting = partJsonObject.getInteger("is_auto_sorting");
                        if (is_auto_sorting == null) {
                            is_auto_sorting = 1;
                        }
                        //为工件列表
                        part_no = partJsonObject.getString("part_no");
                        if (StringUtils.isEmpty(part_no)) {
                            part_no = UUIDGenerator.getUUID();
                        }
                        part_model = partJsonObject.getString("part_model");
                        String part_group_name = StringUtils.isEmpty(StringUtils.getStringValue(partJsonObject.get("part_group_name"))) ? part_model : partJsonObject.getString("part_group_name");

                        part_url = partJsonObject.getString("part_url");
                        graph_code_content = partJsonObject.getString("graph_code_content");
                        plain_code_content = partJsonObject.getString("plain_code_content");
                        if (part_num1 > 1) {//大于1的为工件型号列表的
                            String[] graph_code_contents = new String[0];
                            String[] plain_code_contents = new String[0];
                            if (StringUtils.isNotEmpty(graph_code_content)) {
                                graph_code_contents = graph_code_content.split(",");
                            }
                            if (StringUtils.isNotEmpty(plain_code_content)) {
                                plain_code_contents = plain_code_content.split(",");
                            }


                            for (int k = 0; k < part_num1; k++) {
                                part_no = partJsonObject.getString("part_no");
                                if (StringUtils.isEmpty(part_no)) {
                                    part_no = UUIDGenerator.getUUID();
                                }
                                //保存任务子表数据
                                TaskParts taskParts = new TaskParts();
                                taskParts.setId(task_no + "_" + count);
                                taskParts.setTask_id(task_no);
                                taskParts.setCoding_result(-1);
                                // 如果上一步获取的“工件列表类型”为“工件列表”，则中控记录行号为工件列表索引
                                taskParts.setCcs_line_no(String.valueOf(count));
                                count++;
                                taskParts.setPart_url(part_url);
                                taskParts.setPart_model(part_model);
                                taskParts.setPart_no(part_no);
                                taskParts.setPart_model_qty(part_num1);
                                taskParts.setCcs_part_model(part_model);
                                taskParts.setPart_group_name(part_group_name);
                                taskParts.setAuto_sorting(is_auto_sorting);
                                if (graph_code_contents.length > 0 && k < graph_code_contents.length) {
                                    taskParts.setGraph_code_content(graph_code_contents[k]);
                                }
                                if (plain_code_contents.length > 0 && k < plain_code_contents.length) {
                                    taskParts.setPlain_code_content(plain_code_contents[k]);
                                }
                                receiveTaskPartsService.save(taskParts);
                            }
                        } else{

                            //保存任务子表数据
                            TaskParts taskParts = new TaskParts();
                            taskParts.setId(task_no + "_" + count);
                            taskParts.setTask_id(task_no);
                            // 如果上一步获取的“工件列表类型”为“工件列表”，则中控记录行号为工件列表索引
                            taskParts.setCcs_line_no(String.valueOf(count));
                            count++;
                            taskParts.setPart_url(part_url);
                            taskParts.setPart_model(part_model);
                            taskParts.setPart_no(part_no);
                            taskParts.setPart_model_qty(part_num1);
                            taskParts.setCcs_part_model(part_model);
                            taskParts.setPart_group_name(part_group_name);
                            taskParts.setAuto_sorting(is_auto_sorting);
                            taskParts.setGraph_code_content(graph_code_content);
                            taskParts.setPlain_code_content(plain_code_content);
                            taskParts.setCoding_result(-1);
                            receiveTaskPartsService.save(taskParts);
                        }
                    }
                }
                if (part_list_type == 2) {
                    int count = 0;
                    for (int j = 0; j < part.size(); j++) {
                        partJsonObject = part.getJSONObject(j);
                        Integer part_num1 = partJsonObject.getInteger("part_num");
                        part_model = partJsonObject.getString("part_model");
                        String part_group_name = StringUtils.isEmpty(StringUtils.getStringValue(partJsonObject.get("part_group_name"))) ? part_model : partJsonObject.getString("part_group_name");

                        part_url = partJsonObject.getString("part_url");
                        graph_code_content = partJsonObject.getString("graph_code_content");
                        plain_code_content = partJsonObject.getString("plain_code_content");
                        Integer is_auto_sorting = partJsonObject.getInteger("is_auto_sorting");
                        if (is_auto_sorting == null) {
                            is_auto_sorting = 1;
                        }
                        String[] graph_code_contents = new String[0];
                        String[] plain_code_contents = new String[0];
                        if (StringUtils.isNotEmpty(graph_code_content)) {
                            graph_code_contents = graph_code_content.split(",");
                        }
                        if (StringUtils.isNotEmpty(plain_code_content)) {
                            plain_code_contents = plain_code_content.split(",");
                        }
                        for (int k = 0; k < part_num1; k++) {
                            part_no = partJsonObject.getString("part_no");
                            if (StringUtils.isEmpty(part_no)) {
                                part_no = UUIDGenerator.getUUID();
                            }
                            //保存任务子表数据
                            TaskParts taskParts = new TaskParts();
                            taskParts.setId(task_no + "_" + count);
                            taskParts.setTask_id(task_no);
                            // 如果上一步获取的“工件列表类型”为“工件列表”，则中控记录行号为工件列表索引
                            taskParts.setCcs_line_no(String.valueOf(count));
                            count++;
                            taskParts.setPart_url(part_url);
                            taskParts.setPart_model(part_group_name);
                            taskParts.setPart_no(part_no);
                            taskParts.setPart_model_qty(part_num1);
                            taskParts.setCcs_part_model(part_model);
                            taskParts.setPart_group_name(part_group_name);
                            taskParts.setAuto_sorting(is_auto_sorting);
                            if (graph_code_contents.length > 0 && k < graph_code_contents.length) {
                                taskParts.setGraph_code_content(graph_code_contents[k]);
                            }
                            if (plain_code_contents.length > 0 && k < plain_code_contents.length) {
                                taskParts.setPlain_code_content(plain_code_contents[k]);
                            }
                            taskParts.setCoding_result(-1);
                            receiveTaskPartsService.save(taskParts);
                        }
                    }
                }
                if (part_list_type == 1) {
                    if (null != part) {
                        //插入生产任务子表描述
                        for (int j = 0; j < part.size(); j++) {
                            partJsonObject = part.getJSONObject(j);
                            Integer part_num1 = partJsonObject.getInteger("part_num");
                            Integer is_auto_sorting = partJsonObject.getInteger("is_auto_sorting");
                            if (is_auto_sorting == null) {
                                is_auto_sorting = 1;
                            }
                            part_no = partJsonObject.getString("part_no");
                            if (StringUtils.isEmpty(part_no)) {
                                part_no = UUIDGenerator.getUUID();
                            }
                            part_model = partJsonObject.getString("part_model");
                            String part_group_name = StringUtils.isEmpty(StringUtils.getStringValue(partJsonObject.get("part_group_name"))) ? part_model : partJsonObject.getString("part_group_name");

                            part_url = partJsonObject.getString("part_url");
                            graph_code_content = partJsonObject.getString("graph_code_content");
                            plain_code_content = partJsonObject.getString("plain_code_content");
                            //保存任务子表数据
                            TaskParts taskParts = new TaskParts();
                            taskParts.setId(task_no + "_" + j);
                            taskParts.setTask_id(task_no);
                            // 如果上一步获取的“工件列表类型”为“工件列表”，则中控记录行号为工件列表索引
                            taskParts.setCcs_line_no(String.valueOf(j));
                            taskParts.setPart_url(part_url);
                            taskParts.setPart_model(part_model);
                            taskParts.setPart_no(part_no);
                            taskParts.setPart_model_qty(part_num1 == null ? 1 : part_num1);
                            taskParts.setCcs_part_model(part_model);
                            taskParts.setPart_group_name(part_group_name);
                            taskParts.setAuto_sorting(is_auto_sorting);
                            taskParts.setGraph_code_content(graph_code_content);
                            taskParts.setPlain_code_content(plain_code_content);
                            taskParts.setCoding_result(-1);
                            receiveTaskPartsService.save(taskParts);
                        }
                    }
                }
            }
        }

    }

    /**
     * 获得需要创建的生产任务列表
     * @param task
     * @param request_code
     * @param logStationNo
     * @return
     */
    private JSONArray getPendingTasks(JSONArray task,String request_code,String logStationNo){
        JSONArray tasks = new JSONArray();
        for (int i = 0; i < task.size(); i++) {
           JSONObject taskObject = task.getJSONObject(i);
           String task_no = StringUtils.getStringValue(taskObject.getString("task_no"));
           String casing_model = StringUtils.getStringValue(taskObject.getString("casing_model"));
           int steel_qty = StringUtils.getIntegerValue(taskObject.getInteger("steel_qty"));//如果没有“钢板数量”设置为0
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            if(StringUtils.isNotEmpty(task_no)){
               return task;
           }else{
                keyFieldsMap.put("REQUEST_ID",request_code);
                keyFieldsMap.put("MODULE","下发任务");
                keyFieldsMap.put("TASK_NO",task_no);
                keyFieldsMap.put("CASING_MODEL",casing_model);
                keyFieldsMap.put("DETAIL","钢板数量为"+steel_qty);
               if(steel_qty<=0){
                   log.info(logService.formatMap("从中控子系统接收【下发图纸任务】请求报文中未提供“生产任务编号”和“钢板数量”，将不在系统中创建生产任务", logStationNo, keyFieldsMap));
                    return new JSONArray();
               }else{
                   log.info(logService.formatMap("从中控子系统接收【下发图纸任务】请求报文中未提供“生产任务编号”，根据钢板数量在系统中创建任务", logStationNo, keyFieldsMap));
                   for(int j=0;j<steel_qty;j++){
                       String currentYYYYMMDDHHMMSSSSS = DateUtils.getCurrentYYYYMMDDHHMMSSSSS();
                       String taskNo = "T"+ currentYYYYMMDDHHMMSSSSS+"_"+(j+1);
                       JSONObject nowTask = StringUtils.deepCopy(taskObject);
                       nowTask.put("task_no",taskNo);
                       nowTask.put("steel_qty",0);
                       tasks.add(nowTask);
                   }
               }
           }
        }
        return tasks;
    }

    /**
     * 下划线转驼峰
     * @param map
     * @return
     */
    public static Map<String, Object> convertKeysToCamelCase(Map<String, Object> map) {
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            String camelCaseKey = toCamelCase(key);
            result.put(camelCaseKey, value);
        }
        return result;
    }

    private static String toCamelCase(String str) {
        StringBuilder result = new StringBuilder();
        boolean nextUpperCase = false;
        for (char c : str.toCharArray()) {
            if (c == '_') {
                nextUpperCase = true;
            } else if (nextUpperCase) {
                result.append(Character.toUpperCase(c));
                nextUpperCase = false;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    public Tasks getFirstTaskBeforeDate(Date entity_createdate){
        return receiveTaskDao.getFirstTaskBeforeDate(entity_createdate);
    }

    public Tasks findTask(){
        return receiveTaskDao.findTask();
    }

    public String getUnFinishTasNo(String stationNo2) {
        List<SendFailureMessages> sendFailureMessagesList = sendFailureMessagesService.findListByField("interface_id","2107");
        for(SendFailureMessages sfm : sendFailureMessagesList){
            String pendingContent = sfm.getPending_content();
            JSONObject pendingContentJson = JSONObject.parseObject(pendingContent);
            String finishStationNo2 = pendingContentJson.getString("station_no2");
            if(stationNo2.equals(finishStationNo2)){
                String buisnessKey = sfm.getBusiness_key();
                return buisnessKey;
            }
        }
       return null;
    }

}
