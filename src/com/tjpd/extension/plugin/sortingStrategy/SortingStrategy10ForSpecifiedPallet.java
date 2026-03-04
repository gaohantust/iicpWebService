package com.tjpd.extension.plugin.sortingStrategy;

import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy50;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.system.GlobalLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 按需分拣10（托盘就位或托盘区域回退）
 * 托盘就位或托盘区域回退（流件、保存失败、工位超时）时，规划需分拣工件的托盘位置。先规划托盘中已码件位置，再规划托盘中新位置。
 */
@Service
public class SortingStrategy10ForSpecifiedPallet extends SortingStrategy10{
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private PalletizerStrategy50 palletizerStrategy50;

    @Override
    public List<PartsOfStation3> execute(String requestId, Station station2, String casingModel, String taskNo,String request_log_id) throws Exception {
        return super.execute(requestId, station2, casingModel, taskNo,request_log_id);
    }

    /**
     * 托盘就位或托盘区域回退时执行的按需分拣策略
     * @param requestId
     * @param palletNo
     */
    @Override
    public void execute(String requestId, String palletNo,String request_log_id) {
        //(1)定义变量“分拣停靠位对应三级码盘工位集合”
        // Map<String sortingStationNo2//分拣停靠位工位编号, List<Station> stackStation3// 三级码盘工位列表> stackStation3sOfSortingStation2
        Map<String , List<Station>> stackStation3sOfSortingStation2 = new HashMap<>();
        //(2)定义变量“一级分拣工位生产任务集合”
        // Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表> sortingStationNo1Tasks。
        Map<String,List<Tasks>> sortingStationNo1Tasks = new HashMap<>();
        //(3)取得“托盘基础信息”PalletBasic。
        // 通过输入参数“内部托盘编号”从“托盘基础信息表”查询状态为“已就绪”的托盘基础信息。
        // 如果没有取到托盘基础信息，记录错误日志，抛出异常。
        PalletBasic palletBasic = palletBasicService.findByPalletAndStatus(palletNo, 1);
        if (palletBasic == null){
            //TODO
            return;
        }
        //(4)取得托盘所属“已启用的三级码盘工位列表”List<Station > stackStations3。
        List<Station > stackStations3 = new ArrayList<>();
        //①　根据“托盘基础信息”的“托盘位置编号”属性，
        // 从“工位托盘关系表”查询所有“托盘位置状态”为已启用的“三级工位ID”（同工位编号）。
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findByStatusAndIsSubPallet(palletBasic.getPallet_position_id(),1,0);
        if (stationPalletRelationList.isEmpty()) {
            // 如果查询结果列表为空，记录警告日志，结束处理。
            //TODO
            return;
        }
        stationPalletRelationList.forEach(stationPalletRelation -> {
            //②　遍历查询结果列表，根据每条记录中的“三级工位ID”（同工位编号）
            // 调用云缓存数据接口“返回一个工位配置参数”取得工位数据，
            // 如果该工位状态为已启用，将该工位数据加入到托盘所属“已启用的三级码盘工位列表”中。
            String stationId = stationPalletRelation.getStationId();
            Station stationByNo = getStationByNo(stationId);
            if (stationByNo.getStatus()==1){
                stackStations3.add(stationByNo);
            }
        });

        //③　如果托盘所属“已启用的三级码盘工位列表”为空，记录Info日志，结束处理。
        if (stackStations3.isEmpty()) {
            //TODO
            return;
        }
        //(5)遍历托盘所属“已启用的三级码盘工位列表”，对于每一个“三级码盘工位”：
        for (Station station: stackStations3) {
            String stationNoL3 = station.getStationNo();
            //①　如果该“三级码盘工位”的“是否（自动）码盘工位”属性值为“否”
            // 或者
            // “是否支持按需分拣”属性值为“否”，继续处理下一个“三级码盘工位”。
            if (!station.getIsStackType()||!station.getSupportOnDemand()){
                continue;
            }
            //②　取得“一级分拣工位生产任务集合”
            // Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表>。
            String sortingStationNoL1 = station.getSortingStationNoL1();
            String sortingStationNoL2s = station.getSortingStationNoL2s();//码盘工位对应的二级分拣工位编号列表(分拣停靠位编号> 多个编号用半角逗号分隔
            // 如果该“三级码盘工位”的“码盘工位对应的一级分拣工位编号”属性值
            // 在“一级分拣工位生产任务集合”的Key中不存在（还未处理该一级分拣工位编号）：
            if (!sortingStationNo1Tasks.containsKey(sortingStationNoL1)) {
                //A.取得执行中的“生产任务列表”List<Tasks> tasks。
                // 从“生产任务表”查询
                // “停靠位”在该“三级码盘工位”的“码盘工位对应的二级分拣工位编号”范围内、
                // “任务状态”为“1执行中”的生产任务。
                List<Tasks> tasksList = receiveTaskService.getStationL1Tasks(sortingStationNoL2s,1);
                //B.如果“生产任务列表”不为空，
                // 将该“三级码盘工位”的
                // “码盘工位对应的一级分拣工位编号”属性值（作为key）
                // 和“生产任务列表”（作为value）
                // 添加到变量“一级分拣工位生产任务集合”
                // Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表>中。
                if (!tasksList.isEmpty()){
                    sortingStationNo1Tasks.put(sortingStationNoL1,tasksList);
                }
                //C.取得“分拣停靠位对应三级码盘工位集合”
                // Map<String sortingStationNo2//分拣停靠位工位编号, List<Station> stackStation3// 三级码盘工位列表> 。
//                stackStation3sOfSortingStation2
                // 遍历“生产任务列表”，
                // 对于每个生产任务的“停靠位编号”，
                // 判断在变量“分拣停靠位对应三级码盘工位集合”
                //stackStation3sOfSortingStation2
                // 的key中是否存在：
                for (Tasks task:tasksList) {
                    String station_no = task.getStation_no();
                    Station stationByNo = palletBasicService.getStationByNo(station_no);
                    String stackStationNo = stationByNo.getStackStationNo();

                    if (!stackStation3sOfSortingStation2.containsKey(stackStationNo)) {
                        //a.如果不存在，新建临时变量
                        // “三级码盘工位列表”List<Station> tempStackStation3，
                        List<Station> tempStackStation3 = new ArrayList<>();
                        // 将当前“三级码盘工位”添加到变量“三级码盘工位列表”中，
                        tempStackStation3.add(station);
                        // 然后再将当前“分拣停靠位工位编号”（作为key）
                        // 和变量“三级码盘工位列表”（作为value）放到变量“分拣停靠位对应三级码盘工位集合”中。
                        stackStation3sOfSortingStation2.put(station_no,tempStackStation3);
                    }else {
                        //b.如果存在，
                        // 从变量“分拣停靠位对应三级码盘工位集合”中取得当前“分拣停靠位工位编号”
                        // 对应的“三级码盘工位列表”。
                        List<Station> stations = stackStation3sOfSortingStation2.get(station_no);
                        // 如果当前“三级码盘工位”在“三级码盘工位列表”中不存在，
                        if (stations!=null && !stations.contains(stationNoL3)){
                            // 将当前“三级码盘工位”加入“三级码盘工位列表”。
                            stations.add(station);
                        }
                    }
                }
            }
        }


        //(6)如果“一级分拣工位生产任务集合”为空，结束处理。
        if (sortingStationNo1Tasks.isEmpty()) {
            return;
        }
        //(7)根据
        // “请求Id”、
        // “一级分拣工位生产任务集合”、
        // “分拣停靠位对应三级码盘工位集合”、
        // “托盘基础信息”、
        // “分拣停靠位下三级分拣工位需分拣工件列表”（此处传null）

        // 调用“调用规划需分拣工件的托盘位置”方法。
        invokePlanPalletPositionOfSortingParts(requestId,sortingStationNo1Tasks,stackStation3sOfSortingStation2,palletBasic,request_log_id);

    }

    /**
     *三级码盘工位由禁用变为启用时执行的按需分拣策略
     * @param requestId
     * @param enabledStackStation3 禁用变启用的三级码盘工位列表
     */
    @Override
    public void execute(String requestId, List<Station> enabledStackStation3,String request_log_id) {
        //(1)定义变量“分拣停靠位对应三级码盘工位集合”
        // Map<String sortingStationNo2//分拣停靠位工位编号, List<Station> stackStation3// 三级码盘工位列表> stackStation3sOfSortingStation2。
        Map<String , List<Station>> stackStation3sOfSortingStation2 = new HashMap<>();
        //(2)定义变量“一级分拣工位生产任务集合”
        // Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表> sortingStationNo1Tasks。
        Map<String, List<Tasks>> sortingStationNo1Tasks = new HashMap<>();
        //(3)遍历入参“禁用变启用的三级码盘工位列表”，对于每一个“三级码盘工位”：
        for (int i = 0; i < enabledStackStation3.size(); i++) {
            Station station = enabledStackStation3.get(i);
            String sortingStationNoL1 = station.getSortingStationNoL1();//码盘工位对应的一级分拣工位编号
            //①　如果该“三级码盘工位”的“是否（自动）码盘工位”属性值为“否”或者“是否支持按需分拣”属性值为“否”，继续处理下一个“三级码盘工位”。
            if (!station.getIsStackType()|| !station.getSupportOnDemand()) {
                continue;
            }
            //②　取得“一级分拣工位生产任务集合”Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表>。
            // 如果该“三级码盘工位”的“码盘工位对应的一级分拣工位编号”属性值在“一级分拣工位生产任务集合”的Key中不存在：
            if (!sortingStationNo1Tasks.containsKey(sortingStationNoL1)) {
                //A.取得分拣停靠位执行中的“生产任务列表”List<Tasks> tasks。
                // 从“生产任务表”查询“停靠位”在该“三级码盘工位”的“码盘工位对应的二级分拣工位编号”范围内、“任务状态”为“1执行中”的生产任务。
                String sortingStationNoL2s = station.getSortingStationNoL2s();//码盘工位对应的二级分拣工位编号列表(分拣停靠位编号> 多个编号用半角逗号分隔
                List<Tasks> tasksList = receiveTaskService.getStationL1Tasks(sortingStationNoL2s,1);
                //B.如果“生产任务列表”不为空
                // ，将该“三级码盘工位”的“码盘工位对应的一级分拣工位编号”属性值（作为key）和“生产任务列表”（作为value）
                // 添加到变量“一级分拣工位生产任务集合”Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表>中。
                if (!tasksList.isEmpty()){
                    sortingStationNo1Tasks.put(sortingStationNoL1,tasksList);
                }
                //D.取得“分拣停靠位对应三级码盘工位集合”Map<String sortingStationNo2//分拣停靠位工位编号, List<Station> stackStation3// 三级码盘工位列表> 。
                // 遍历“生产任务列表”，对于每个生产任务的“停靠位编号”，
                // 判断在变量“分拣停靠位对应三级码盘工位集合”Map<String sortingStationNo2//分拣停靠位工位编号, List<Station> stackStation3// 三级码盘工位列表> 的key中是否存在：
                for (int k = 0; k < tasksList.size(); k++) {
                    Tasks tasks = tasksList.get(i);
                    String station_no = tasks.getStation_no();
                    if (stackStation3sOfSortingStation2.containsKey(station_no)) {
                        //b.如果存在，从变量“分拣停靠位对应三级码盘工位集合”中取得当前“分拣停靠位工位编号”对应的“三级码盘工位列表”。
                        // 如果当前“三级码盘工位”在“三级码盘工位列表”中不存在，将当前“三级码盘工位”加入“三级码盘工位列表”。
                        List<Station> stationList = stackStation3sOfSortingStation2.get(station_no);
                        if (!stationList.contains(station)){
                            stationList.add(station);
                        }
                    }else {
                        //a.如果不存在，
                        // 新建临时变量“三级码盘工位列表”List<Station> tempStackStation3，
                        // 将当前“三级码盘工位”添加到变量“三级码盘工位列表”中，
                        // 然后再将当前“分拣停靠位工位编号”（作为key）和变量“三级码盘工位列表”（作为value）放到变量“分拣停靠位对应三级码盘工位集合”中。
                        List<Station> tempStackStation3 = new ArrayList<>();
                        tempStackStation3.add(station);
                        stackStation3sOfSortingStation2.put(station_no,tempStackStation3);

                    }
                }
            }
        }
        //(4)如果“一级分拣工位生产任务集合”为空，结束处理。
        if (sortingStationNo1Tasks.isEmpty()){
            return;
        }
        //(5)根据“请求Id”、“一级分拣工位生产任务集合”、“分拣停靠位对应三级码盘工位集合”、“托盘基础信息”（此处传null）调用“调用规划需分拣工件的托盘位置”方法。
        //TODO? 这里最后一个参数呢？
        invokePlanPalletPositionOfSortingParts(requestId,sortingStationNo1Tasks,stackStation3sOfSortingStation2,null,request_log_id);
    }

    /**
     *
     * @param requestId 请求Id
     * @param sortingStationNo1Tasks
     * 一级分拣工位生产任务集合（必填，getPallet调用时生产任务列表为空）：
     * Map<String sortingStationNo1//一级分拣工位编号, List<Tasks> tasks//生产任务列表> tasksOfSortingStation1
     * @param stackStation3sOfSortingStation2
     * 分拣停靠位对应三级码盘工位集合（必填）：
     * Map<String sortingStationNo2//分拣停靠位工位编号, List<Station> stackStation3// 三级码盘工位列表> stackStation3sOfSortingStation2
     * @param palletBasic
     * 托盘基础信息（托盘就位或区域回退时必填）：PalletBasic palletBasic
     *
     */
    public void invokePlanPalletPositionOfSortingParts(
            String requestId,
            Map<String, List<Tasks>> sortingStationNo1Tasks,
            Map<String, List<Station>> stackStation3sOfSortingStation2,
            PalletBasic palletBasic,String request_log_id)  {
        //遍历入参“一级分拣工位生产任务集合”的key Set<String>，对于每一个“一级分拣工位编号”：
        for (String sortingStationNo1:sortingStationNo1Tasks.keySet()) {
            //①　取得当前“一级分拣工位编号”对应的锁对象。根据该“一级分拣工位编号”值，
            // 从全局“分拣策略工位锁集合”中取得相应的锁对象。
            ReentrantLock lock = GlobalLock.getStationLocksOfSortingStrategy(sortingStationNo1);
            try {
                //②　在try代码块中执行以下步骤（不包括最后的释放工位锁步骤）。
                //③　通过代码“lock.lock();”取得当前一级分拣工位锁。
                lock.lock();
                //④　根据当前“一级分拣工位编号”从“一级分拣工位生产任务集合”取得对应的“生产任务列表”List<Tasks> 。
                List<Tasks> tasksList = sortingStationNo1Tasks.get(sortingStationNo1);
                //⑤　遍历该“生产任务列表”，对于每一个“生产任务”：
                for (Tasks tasks: tasksList) {
                    //A.取得当前分拣停靠位对应“三级码盘工位列表”List<Station> curStackStations。
                    // 根据当前“生产任务”的“停靠位编号”属性值，从入参“分拣停靠位对应三级码盘工位集合”中取得当前分拣停靠位对应的“三级码盘工位列表”。
                    String station_no = tasks.getStation_no();//停靠位编号
                    List<Station> curStackStations = stackStation3sOfSortingStation2.get(station_no);//三级码盘工位列表
                    //B.取得分拣停靠位下“三级分拣工位需分拣工件列表”。
                    // 如果入参未提供“分拣停靠位下三级分拣工位需分拣工件列表”
                    // ，根据当前“生产任务”中“任务编号、套料图型号、停靠位编号”属性值，
                    // 调用“获取分拣停靠位下三级分拣工位需分拣工件列表”方法。
                    Station secondLayerStation = getStationByNo(tasks.getStation_no());
                    List<PartsOfStation3> partsOfStation3List = getPartsOfStation3(secondLayerStation,
                            tasks.getCasing_model(),tasks.getTask_no());
                    // 否则使用入参的“分拣停靠位下三级分拣工位需分拣工件列表”。
                    //C.取得“分拣停靠位实体”。
                    // 根据当前“生产任务”中“停靠位编号”属性值，调用云缓存数据接口“返回一个工位配置参数”方法。
                    Station stationByNo = getStationByNo(station_no);
                    //D.规划需分拣工件的托盘位置，
                    // 取得“托盘已码放工件信息实体列表”List<PalletPostStackPart> 。
                    // 根据“请求Id”、“分拣停靠位实体”、分拣停靠位下“三级分拣工位需分拣工件列表”、“托盘基础信息”（没有传null）、
                    // 当前分拣停靠位对应“三级码盘工位列表”curStackStations，
                    // 调用“码盘策略“按需分拣10的码盘策略调用类”的“规划需分拣工件的托盘位置”方法，
                    // 该方法的返回值为“托盘已码放工件信息实体列表”List<PalletPostStackPart>。
                    List<PalletPostStackPart> palletPostStackParts = palletizerStrategy50.planPalletPositionOfSortingParts(requestId, stationByNo, partsOfStation3List, palletBasic, curStackStations,request_log_id);
                    //E.如果“托盘已码放工件信息实体列表”List<PalletPostStackPart>为空
                    // //TODO? 这个数量在哪看？
                    // 或记录数量（即本次规划成功工件数量）等于0，继续处理下一个“生产任务”。
                    if (palletPostStackParts.isEmpty()){
                        continue;
                    }
                    //声明一个Map key 是 工位号 value 是当前工位规划成功的数量
                    Map<String, Integer> stationNoAndCount = new HashMap<>();
                    //F.取得“现存已分配未分拣的工件列表”。
                    // 从“托盘预分配工件实时表”中查询数据。
                    // 查询条件：
                    // “任务编号、套料图型号、工位号”为当前“生产任务”的“任务编号、套料图型号、停靠位编号”属性值，“分配状态”为1已分配，“分拣状态”为0未分拣。
                    // 排序规则：按“机器人/桁架分拣工位号”正序、“分拣顺序号”正序。
                    List<PalletPreAllocatePartRealtimes> allocatedPartList = palletPreAllocatePartRealtimesService.getAllocatedPartList(tasks.getTask_no(), tasks.getCasing_model(), tasks.getStation_no(), 1, 0);

                    //声明一个 Map key 是工位号,value是当前工位已分配未分拣的工件数量
                    Map<String, Integer> stationNoAndAllocatedCount = new HashMap<>();
                    for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : allocatedPartList) {

                        String sortStation = palletPreAllocatePartRealtimes.getSort_station();
                        if (stationNoAndAllocatedCount.containsKey(sortStation)){
                            stationNoAndAllocatedCount.put(sortStation, stationNoAndAllocatedCount.get(sortStation) + 1);
                        }else {
                            stationNoAndAllocatedCount.put(sortStation, 1);
                        }
                    }

                    //声明一个Map key 是 工位号 value 是当前工位已分配未分拣的的一个 id
                    Map<String, String> stationNoAndAllocatedId = new HashMap<>();
                    for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : allocatedPartList) {
                        if (stationNoAndAllocatedId.containsKey(palletPreAllocatePartRealtimes.getSort_station())){
                            stationNoAndAllocatedId.put(palletPreAllocatePartRealtimes.getSort_station(), palletPreAllocatePartRealtimes.getId());
                        }else {
                            stationNoAndAllocatedId.put(palletPreAllocatePartRealtimes.getSort_station(), palletPreAllocatePartRealtimes.getId());
                        }
                    }

                    //遍历palletPostStackParts
                   for (PalletPostStackPart palletPostStackPart : palletPostStackParts) {
                        String id = palletPostStackPart.getId();
                        for (int i = 0; i < allocatedPartList.size(); i++) {
                           PalletPreAllocatePartRealtimes next = allocatedPartList.get(i);
                           String palletPreStackPartId = next.getPallet_pre_stack_part_id();
                           String sortStation = next.getSort_station();
                           if (id.equals(palletPreStackPartId)){
                               if (stationNoAndCount.containsKey(sortStation)) {
                                   stationNoAndCount.put(sortStation, stationNoAndCount.get(sortStation) + 1);
                               }else {
                                   stationNoAndCount.put(sortStation, 1);
                               }
                               allocatedPartList.remove(i);
                               break;
                           }
                        }

                    }


                    //G.如果“现存已分配未分拣的工件列表”的记录数量与“托盘已码放工件信息实体列表”的记录数量
                    // （即本次规划成功工件数量）相同，分拣停靠位实体”中“返回工件信息方式”属性值为“2分拣主动发送工件”
                    //根据“分拣停靠位实体”、
                    // “已分拣工件id”（此处传null）、
                    // 当前“生产任务”的“任务编号”、
                    // “虚拟托盘编号”（此处传null）、
                    // “套料图型号”调用“返回钢板的工件信息（发送下一个可分拣的工件）”方法向视觉下发returnPart文件
                    int returnPartInfoType = stationByNo.getReturnPartInfoType();
//                    String returnPartInfoType = palletPreAllocatePartRealtimesService.getParam("return_part_info_type");
//                    if (allocatedPartList.size() == palletPostStackParts.size() && 2==returnPartInfoType){
//                        returnPartService.invokeReturnPart(stationByNo,null,tasks.getTask_no(),null,tasks.getCasing_model());
//                    }
                    //遍历 stationNoAndCount 和 stationNoAndAllocatedCount 相同key对应的value是否相同 如果相同
                    if (returnPartInfoType==2){
                        for (String key : stationNoAndCount.keySet()) {
                            if (stationNoAndCount.get(key).equals(stationNoAndAllocatedCount.get(key))){
                                if (stationNoAndAllocatedId.containsKey(key)){
                                    //判断这个任务 这个分拣工位 在 托盘预分配实时表中是否存在分拣中的工件
                                    List<PalletPreAllocatePartRealtimes> realtimesList = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL3(tasks.getTask_no(), key, 2);
                                    if (realtimesList.isEmpty()){
                                        returnPartService.invokeReturnPart(stationByNo,stationNoAndAllocatedId.get(key),tasks.getTask_no(),null,tasks.getCasing_model(),null);
                                    }

                                }
                            }
                        }
                    }

//                    if (allocatedPartList.size() == palletPostStackParts.size() && "2".equals(returnPartInfoType)){
//                        // ，执行以下逻辑向视觉下发returnPart文件
//                        // （如果是机器人分拣工位，每个“机器人工位”只发一个；
//                        // 如果是桁架分拣工位且存在双桁架，每个双桁架只发一个，单桁架不发；如果是桁架分拣工位且只有单桁架，每个单桁架只发一个）：
//                        //a.取得“分拣停靠位下三级分拣工位列表”。
//                        // 根据当前“生产任务”中“停靠位编号”属性值，调用云缓存数据接口“返回所有工位配置参数”方法。
//                        List<Station> stationList = cloudStations(null, stationByNo.getId(), null);
//                        //b.取得“双抓三级分拣工位列表”List<Station> sortingStation3sOfDoubleGrab。
//                        // 如果“分拣停靠位实体”的“工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”，
//                        // 则“双抓三级分拣工位列表”为空。否则根据上面取得的“分拣停靠位下三级分拣工位列表”调用“获取双抓三级分拣工位列表”方法。
//                        int stationType = stationByNo.getStationType();
//                        List<Station> sortingStation3sOfDoubleGrab = new ArrayList<>();
//                        if (stationType==1101||stationType == 1102){
//
//                        }else {
//                            List<Station> station3sOfDoubleGrabList = getSortingStation3sOfDoubleGrab(stationList);
//                            BeanUtils.copyProperties(station3sOfDoubleGrabList,sortingStation3sOfDoubleGrab);
//                        }
//
//                        //c.取得“单抓三级分拣工位列表”List<Station> sortingStation3sOfSingleGrab。
//                        // 如果“分拣停靠位实体”的“工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”，
//                        // 则“分拣停靠位下三级分拣工位列表”即为“单抓三级分拣工位列表”。
//                        // 否则根据上面取得的“分拣停靠位下三级分拣工位列表”调用“获取单抓三级分拣工位列表”方法。
//                        List<Station> sortingStation3sOfSingleGrab = new ArrayList<>();
//                        if (stationType==1101||stationType == 1102){
//                            BeanUtils.copyProperties(stationList,sortingStation3sOfSingleGrab);
//                        }else {
//                            List<Station> station3sOfSingleGrabList = getSortingStation3sOfSingleGrab(stationList);
//                            BeanUtils.copyProperties(station3sOfSingleGrabList,sortingStation3sOfSingleGrab);
//                        }
//                        //d.定义变量“下发returnPart工件数量”int sendReturnPartNum = 0；
//                        AtomicReference<Integer> sendReturnPartNum = new AtomicReference<>(0);
//                        //e.定义变量“上一个三级分拣工位编号”String lastSortingStationNo3 = null;
//                        AtomicReference<String> lastSortingStationNo3 = new AtomicReference<>();
//                        //f.如果“双抓三级分拣工位列表”List<Station>不为空，
//                        // 遍历“双抓三级分拣工位列表”，对于每一个三级分拣工位：
//                        if (!sortingStation3sOfDoubleGrab.isEmpty()) {
//                            sortingStation3sOfDoubleGrab.forEach(station -> {
//                                //遍历“现存已分配未分拣的工件列表”，
//                                // 对于每一个已分配未分拣的工件记录，
//                                // 如果该记录的“机器人/桁架分拣工位号”属性值与变量“上一个三级分拣工位编号”不同，
//                                // 将该记录的“机器人/桁架分拣工位号”属性值赋给变量“上一个三级分拣工位编号”，
//                                // 然后根据“分拣停靠位实体”的
//                                // “工位编号”、“顺序号”，
//                                // 当前“生产任务”的“任务编号”、“套料图型号”，
//                                // 该记录的“工件序号”、“机器人/桁架分拣工位号”
//                                // 调用“返回钢板的工件信息”方法向视觉下发returnPart文件成功；将变量“下发returnPart工件数量”加1。
//                                allocatedPartList.forEach(item->{
//                                    String sort_station = item.getSort_station();
//                                    if (!sort_station.equals(lastSortingStationNo3.get())){
//                                        lastSortingStationNo3.set(sort_station);
//                                        JSONObject jsonObject = new JSONObject();
//                                        //工位编号(sort_station)：二级工位。
//                                        jsonObject.put("sort_station",stationByNo.getStationNo());
//                                        //工位顺序号(station_sn)：停靠位简称。
//                                        jsonObject.put("station_sn",stationByNo.getSortNumber());
//                                        //任务编号(task_no)：实际钢板时是任务编号，虚拟钢板时是批次号（“虚拟托盘基础信息表”id）。
//                                        jsonObject.put("task_no",tasks.getTask_no());
//                                        //套料图型号(casing_model):实际钢板时是套料图型号，虚拟钢板时是批次号（“虚拟托盘基础信息表”id）。
//                                        jsonObject.put("casing_model",tasks.getCasing_model());
//                                        //工件序号(sort_number)：实际钢板为工件序号，虚拟钢板为“虚拟托盘工件表”中的放置工件序号。
//                                        jsonObject.put("sort_number",item.getSort_number());
//                                        //工位编号(robot_station)：三级工位
//                                        jsonObject.put("robot_station",sort_station);
//                                        returnPartService.steelWorkpieceDataInterface(jsonObject);
//                                        sendReturnPartNum.getAndSet(sendReturnPartNum.get() + 1);
//                                    }
//                                });
//                            });
//                        }
//
//                        //g.如果变量“下发returnPart工件数量”大于0，继续处理下一个“生产任务”。
//                        if (sendReturnPartNum.get()>0){
//                            continue;
//                        }
//                        //h.将“上一个三级分拣工位编号”值设为null。
//                        lastSortingStationNo3.getAndSet("");
//                        //i.如果“单抓三级分拣工位列表”List<Station>不为空，遍历“单抓三级分拣工位列表”，对于每一个三级分拣工位：
//                        sortingStation3sOfSingleGrab.forEach(station -> {
//                            //遍历“现存已分配未分拣的工件列表”，
//                            // 对于每一个已分配未分拣的工件记录，
//                            // 如果该记录的“机器人/桁架分拣工位号”属性值与变量“上一个三级分拣工位编号”相同，则忽略当前工件，继续处理下一个工件记录。
//                            // 否则，将该记录的“机器人/桁架分拣工位号”属性值赋给变量“上一个三级分拣工位编号”。
//                            // 根据“分拣停靠位实体”的“工位编号”、“顺序号”，当前“生产任务”的“任务编号”、“套料图型号”，该记录的“工件序号”、
//                            // “机器人/桁架分拣工位号”调用“返回钢板的工件信息”方法向视觉下发returnPart文件。
//                            allocatedPartList.forEach(item->{
//                                String sort_station = item.getSort_station();
//                                if (!sort_station.equals(lastSortingStationNo3.get())){
//                                    lastSortingStationNo3.set(sort_station);
//                                    JSONObject jsonObject = new JSONObject();
//                                    //工位编号(sort_station)：二级工位。
//                                    jsonObject.put("sort_station",stationByNo.getStationNo());
//                                    //工位顺序号(station_sn)：停靠位简称。
//                                    jsonObject.put("station_sn",stationByNo.getSortNumber());
//                                    //任务编号(task_no)：实际钢板时是任务编号，虚拟钢板时是批次号（“虚拟托盘基础信息表”id）。
//                                    jsonObject.put("task_no",tasks.getTask_no());
//                                    //套料图型号(casing_model):实际钢板时是套料图型号，虚拟钢板时是批次号（“虚拟托盘基础信息表”id）。
//                                    jsonObject.put("casing_model",tasks.getCasing_model());
//                                    //工件序号(sort_number)：实际钢板为工件序号，虚拟钢板为“虚拟托盘工件表”中的放置工件序号。
//                                    jsonObject.put("sort_number",item.getSort_number());
//                                    //工位编号(robot_station)：三级工位
//                                    jsonObject.put("robot_station",sort_station);
//                                    returnPartService.steelWorkpieceDataInterface(jsonObject);
//                                    sendReturnPartNum.getAndSet(sendReturnPartNum.get() + 1);
//                                }
//                            });
//                        });
//                    }
                }
            }catch (Exception e){
                //TODO 记录日志

            }finally {
                //⑥　释放分拣工位锁。在finally代码块中通过代码“lock.unlock();”释放一级分拣工位锁。
                lock.unlock();
            }
        }

    }
}
