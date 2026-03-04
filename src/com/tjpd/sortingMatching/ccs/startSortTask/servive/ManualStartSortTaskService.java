package com.tjpd.sortingMatching.ccs.startSortTask.servive;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

@Service
@Transactional
public class ManualStartSortTaskService {
    protected final static Logger log = LoggerFactory.getLogger(ManualStartSortTaskService.class);

    private LogService logService = new LogService();
    @Autowired
    private CasingService casingService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private NotifySteelArriveCacheStationService notifySteelArriveCacheStationService;
    @Autowired
    private StartSortTaskService startSortTaskService;

    /**
     * 人工分拣工位钢板就位
     * @param jsonObject
     * @param atomicReference
     * @param keyFieldsMap
     * @return
     * @throws Exception
     */
    public IicpResponseBody process(JSONObject jsonObject, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap,Station station2) throws Exception {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getDate());
        iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】完成处理");
        //（2）根据入参中二级工位调用“调取缓存数据通用方法”中getStationByNo方法获取二级工位实体。
        //请求体数据
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        String task_no_r = request_data.getString("task_no");
        String casing_model_r = request_data.getString("casing_model");
        //分拣工位号(停靠位)
        String station_no = request_data.getString("station_no");


        Object[] obj = startSortTaskService.getStoppedSteelTask(request_data,iicpResponseBody,atomicReference,station2,keyFieldsMap,jsonObject);
        iicpResponseBody = (IicpResponseBody)obj[2];
        Casings nowCasing = new Casings();
        if(!"0".equals(iicpResponseBody.getResponse_result())){
            return iicpResponseBody;
        }else{
            Tasks nowTask = (Tasks)obj[0];
            task_no_r=nowTask.getTask_no();

            nowCasing = (Casings)obj[1];
            casing_model_r = nowCasing.getCasing_model();
        }
        String task_no = task_no_r;
        String casing_model = casing_model_r;
        Casings casings=nowCasing;
        Tasks tasks = receiveTaskService.findByField("task_no", task_no);

        Station stationByNo = casingService.getStationByNo(station_no);
        //（3）获取停靠位下三级工位信息列表。
        // 根据二级工位，调用“BaseService”中的“getStation3sByParentId”方法，获取“停靠位下三级工位信息列表”。
        List<Station> station3sByParentId = casingService.getStation3sByParentId(stationByNo.getId());
        Station stationL3 = station3sByParentId.get(0);
        //（4）调用“插入托盘预分配工件实时表的公共方法”。
        // 获取“当前停靠位需分拣工件列表”。
        // 根据入参停靠位和任务编号查询“托盘预分配工件实时表”查询“当前停靠位需分拣工件列表”。
        // 如果“当前停靠位需分拣工件列表”为空，则调用“反馈工位分拣/打码完成”接口，结束处理。
        notifySteelArriveCacheStationService.insertPalletPreAllocatePartRealtimes(tasks, casing_model, station_no);
        palletPreAllocatePartRealtimesService.flush();
//        List<PalletPreAllocatePartRealtimes>  byTaskNoAndStationL2 = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL2(task_no, station_no);
//        Tasks taskNo = receiveTaskService.findByField("task_no", task_no);
//        if (byTaskNoAndStationL2 == null || byTaskNoAndStationL2.size() == 0) {
//            sortingCompletedStationService.sortingCompletionReport(taskNo, station_no, casing_model, 1);
//        }
        //（5）获取“需人工分拣工件列表”。
        //①　从“托盘预分配工件实时表”获取工件列表，
        // 查询条件为：“分拣状态”不为“1（已分拣）”，
        // “工件尺寸类型”在二级工位实体的“可分拣码盘工件尺寸类型编号（多个工件尺寸类型通过逗号分割）”字符串列表中，
        // 任务编号为入参的任务编号。
        String partSizeTypeNos = stationByNo.getPartSizeTypeNos();
        // 先检查字符串是否至少有两个逗号，防止数组越界或空指针异常
        if (partSizeTypeNos != null && partSizeTypeNos.contains(",") && partSizeTypeNos.lastIndexOf(",") != partSizeTypeNos.indexOf(",")) {
            // 移除第一位的逗号
            partSizeTypeNos = partSizeTypeNos.replaceFirst(",", "");
            // 移除最后一位的逗号
            partSizeTypeNos = partSizeTypeNos.substring(0, partSizeTypeNos.lastIndexOf(","));
        }

        if (StringUtils.isEmpty(partSizeTypeNos)){
            sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
            //（8）如果“需人工分拣工件列表”为空则调用“反馈工位分拣/打码完成”。
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】调用分拣完成报工接口，人工分拣工位未获取到可分拣的尺寸类型。");
            return iicpResponseBody;
        }

        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList =  palletPreAllocatePartRealtimesService.findManualSortTaskInfo(task_no,partSizeTypeNos);
        if (palletPreAllocatePartRealtimesList == null || palletPreAllocatePartRealtimesList.size() == 0) {
            sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_no, casing_model, 1);
            //（8）如果“需人工分拣工件列表”为空则调用“反馈工位分拣/打码完成”。
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】调用分拣完成报工接口");
            return iicpResponseBody;
        }
        //（6）更新“托盘预分配工件实时表”。
        // 遍历“需人工分拣工件列表”，
        for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : palletPreAllocatePartRealtimesList) {
            // 根据记录id更新“托盘预分配工件实时表”中相应记录的二级工位编号为入参停靠位、
            // 三级工位编号为“停靠位下第一个三级工位实体”的工位编号，分拣状态为“0（未分拣）”。
            palletPreAllocatePartRealtimes.setStation_no(station_no);
            palletPreAllocatePartRealtimes.setSort_station(stationL3.getStationNo());
            palletPreAllocatePartRealtimes.setStatus(0);

            // 2024/6/6调整:更新“分配码盘机器人”为空，“分配托盘位置编号”为空，“分配托盘id”为空，“托盘预码放工件信息表ID”为空，“分配状态”为“0”，“打码状态”为“0”，“码盘工位状态”为“0”。
            palletPreAllocatePartRealtimes.setStack_station(null);
            palletPreAllocatePartRealtimes.setPallet_position_no(null);
            palletPreAllocatePartRealtimes.setPallet_no(null);
            palletPreAllocatePartRealtimes.setPallet_pre_stack_part_id(null);
            palletPreAllocatePartRealtimes.setAllocated(0);
            palletPreAllocatePartRealtimes.setCode_status(0);
            palletPreAllocatePartRealtimes.setStack_status(0);

            palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);

        }
        //（7）遍历上一步需人工分拣列表“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”数据。
        //②　插入“分拣结果基础表”说明：
        // 其中任务组编号和任务编号为入参任务编号。
        String sortingResultsId = UUIDGenerator.getUUID();
        SortingResults sortingResults = sortingResultsService.findByField("task_no", task_no);
        //如果数据为空，则插入“分拣结果基础表”,其中任务编号为入参任务编号，套料图型号为入参套料图型号。
        if (sortingResults == null) {
            sortingResults = new SortingResults();
            sortingResults.setTask_group_no(task_no);
            sortingResults.setTask_no(task_no);
            sortingResults.setCasing_model(casing_model);
            sortingResults.setId(sortingResultsId);
            sortingResultsService.save(sortingResults);
        }else{
            sortingResultsId = sortingResults.getId();
        }

        sortingResultStationsService.deleteSortingResultsId(sortingResultsId,station_no);

        //③　插入“分拣结果工位记录表”说明：插入一级工位、停靠位、开始分拣时间（当前时间），
        // 根据第①步获取的工件列表中提取需抓取数量和工件总数，无需抓取数量等于工件总数-需抓取数量。
        SortingResultStations sortingResultStations = new SortingResultStations();
        String sorting_result_station_id = UUIDGenerator.getUUID();
        sortingResultStations.setId(sorting_result_station_id);
        sortingResultStations.setSorting_results_id(sortingResultsId);
        Date begin_time = new Date();//系统当前时间
        sortingResultStations.setStation_no(stationByNo.getStationNoL1());//一级工位
        sortingResultStations.setStart_time(begin_time);
        sortingResultStations.setStation_no2(station_no);//停靠位
        sortingResultStationsService.save(sortingResultStations);
        List<PartSizeType> partSizeTypes = partSizeTypeService.findListByField("status", 1);
        for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : palletPreAllocatePartRealtimesList) {

            //④　插入“分拣/码盘结果工件记录表”说明：遍历第①步获取的工件列表，插入到此表。
            SortingResultParts sortingResultParts = new SortingResultParts();
            sortingResultParts.setSorting_result_station_id(sorting_result_station_id);
            sortingResultParts.setStation_no(stationByNo.getStationNoL1());//一级工位
            sortingResultParts.setStation_no2(station_no);//停靠位
            sortingResultParts.setSort_number(palletPreAllocatePartRealtimes.getSort_number());
            sortingResultParts.setPart_model(palletPreAllocatePartRealtimes.getPart_model());
            sortingResultParts.setPart_no(palletPreAllocatePartRealtimes.getPart_no());
            sortingResultParts.setSorted_state(-1);//未分拣
            sortingResultParts.setData_type(2);
            sortingResultParts.setStation_no3(stationL3.getStationNo());
            sortingResultParts.setSize_type_no(palletPreAllocatePartRealtimes.getSize_type_no());
            for (PartSizeType partSizeType : partSizeTypes) {
                if (Objects.equals(partSizeType.getSizeTypeNo(), palletPreAllocatePartRealtimes.getSize_type_no())) {
                    sortingResultParts.setSize_type_id(partSizeType.getId());
                    break;
                }
            }
            sortingResultParts.setStart_time(begin_time);
            sortingResultParts.setTask_no(task_no);
            sortingResultPartsService.save(sortingResultParts);
        }

        //（8）修改“生产任务表”数据。修改停靠位为当前二级工位，开始时间（当前时间），任务状态为1（执行中），“强制结束任务状态”为0，
        // “强制报工状态”为0，“结束任务后处理”属性为0。
        tasks.setStation_no(station_no);
        tasks.setStart_time(begin_time);
        tasks.setTask_status(1);
        tasks.setForce_finish_status(0);
        tasks.setReport_status(0);
        tasks.setAction_after_finished(0);
        tasks.setPause_status(0);
        receiveTaskService.save(tasks);
        //（9）修改“工位运行状态表”中“工位运行状态”为“1（处理中）”。
        //根据停靠位通过工位编号从“工位运行状态表”查询数据是否存在。
        // 如果存在根据工位编号修改“工位运行状态表”中“工位运行状态”为“1（处理中）”，
        // 否则插入“工位运行状态表”，其中主键和工位编号都为当前停靠位，
        // 上级工位编号为一级工位，安全标志默认为0，工位运行状态为1（处理中）。
        StationRunStatus stationRunStatus = stationRunStatusService.findByField("station_no", station_no);
        if (stationRunStatus!=null){
            stationRunStatus.setRunning_status(1);
        }else {
            stationRunStatus = new StationRunStatus();
            stationRunStatus.setStation_no(station_no);
            stationRunStatus.setParent_id(stationByNo.getParentId());
            stationRunStatus.setSafety_mark_status(0);
            stationRunStatus.setRunning_status(1);
        }
        stationRunStatusService.save(stationRunStatus);
        iicpResponseBody.setResponse_result(0);
        return iicpResponseBody;
    }
}
