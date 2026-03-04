package com.tjpd.matching.ccs.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.RequestPalletService;
import com.tjpd.matching.ccs.pallet.RequestSourcePalletListService;
import com.tjpd.matching.ccs.pallet.RequestTakeAwayPalletService;
import com.tjpd.matching.ccs.pallet.service.PalletService;
import com.tjpd.matching.ccs.schedue.LaunchNextTaskService;
import com.tjpd.matching.ccs.schedue.ReceivePalletReadyService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.matching.sourcepalletpreplan.service.SourcePalletPreplanService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.pallet.IdentifyPalletService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import lombok.val;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author hanyubao
 */
@Service
public class SchedueTaskService extends CommonMethod {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(SchedueTaskService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private PalletService palletService;
    @Autowired
    private RequestPalletService requestPalletService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private IdentifyPalletService identifyPalletService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private RequestTakeAwayPalletService requestTakeAwayPalletService;
    @Autowired
    private ReceivePalletReadyService receivePalletReadyService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private SourcePalletPreplanService sourcePalletPreplanService;
    @Autowired
    private RequestSourcePalletListService requestSourcePalletListService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private LaunchNextTaskService launchNextTaskService;

    /**
     * 6.1.1.	分配执行任务的三级工位
     * @param task 	生产任务实体
     * @return 	三级工位实体
     */
    public Station assignStation3ToTask(Tasks task){
        //(1)	取得“空闲的三级工位实体列表”List<Station> idleStation3s。
        List<Station> idleStation3s = new ArrayList<>();
        //①　首先取得“三级工位实体列表”List<Station> station3s。
        List<Station> station3s = new ArrayList<>();
        String station_no3 = task.getStation_no3();
        if (station_no3 != null && !station_no3.isEmpty()){
            Station station3 = stationService.getStationByNo(station_no3);
            station3s.add(station3);
        }else {
            String station_no = task.getStation_no();//二级工位编号
            List<Station> stations = stationService.cloudStations(1, station_no,null, 3);
            for (Station station : stations) {
                station3s.add(station);
            }
        }
        if (station3s.size() == 0){
            return null;
        }
        //获取工位托盘类型。
        String taskPalletTypeNo = task.getTarget_pallet_type_id();
        List<String> stationNo3List = new ArrayList<>();
        for(Station station3 : station3s){
            stationNo3List.add(station3.getStationNo());
        }
        List<Map<String, Object>> stationPalletTypeList = stationPalletRelationService.getPalletTypeByStationNos(stationNo3List);
        Map<String,List<String>> stationPalletTypeMap = new HashMap<>();
        for(Map<String, Object> map : stationPalletTypeList){
            String stationNo = StringUtils.getStringValue(map.get("station_id"));
            String palletTypeNo = StringUtils.getStringValue(map.get("pallet_type_id"));
            if(stationPalletTypeMap.containsKey(stationNo)){
                stationPalletTypeMap.get(stationNo).add(palletTypeNo);
            }else{
                List<String> palletTypeNoList = new ArrayList<>();
                palletTypeNoList.add(palletTypeNo);
                stationPalletTypeMap.put(stationNo,palletTypeNoList);
            }
        }

        //②　其次取得“已占用的三级工位编号集合”Set<String//三级工位编号> engagedStationNo3s。遍历“三级工位实体列表”station3s，对于每一个“三级工位实体”：
        //从“生产任务目标托盘表”中查询数据，查询条件：“三级工位编号”为当前“三级工位实体”的“工位编号”属性值，“目标托盘执行状态”不为“2已完成”。
        //托盘就绪的时候已经把托盘的生产任务目标托盘表的状态改为0了，现在查询不等于2的肯定会有一条，然后这个工位就不能用了，不符合逻辑，
        // 所以去掉了查询生生产任务目标托盘表的步骤，只看任务是否存在，转运任务的状态目前是2  不知道是否对新任务是否有影响
        Set<String> engagedStationNo3s = new HashSet<>();
        for (Station station3 : station3s) {
            String station_no = station3.getStationNo();
//            List<TaskTargetPallets> taskTargetPalletsList = taskTargetPalletsService.queryByStationNo3AndStatus(station_no, 2);
            Tasks tasks = receiveTaskService.findByStationNo3AndStatus(station_no,0);
            if(tasks == null){
                tasks = receiveTaskService.findByStationNo3AndStatus(station_no,1);
            }
//            if (taskTargetPalletsList.size()>0 || tasks != null){
            if (tasks != null){
                // 如果能查询到数据，说明当前三级工位已被占用，执行以下子步骤：
                // A.	将当前“三级工位实体”的“工位编号”属性值添加到“已占用的三级工位编号集合”engagedStationNo3s。
                engagedStationNo3s.add(station_no);
                // B.	如果当前“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）不为空
                String doubleTrussStationNos = station3.getDoubleTrussStationNos();
                if (doubleTrussStationNos != null && !("".equals(doubleTrussStationNos))){
                    String[] stationNos = doubleTrussStationNos.split(",");
                    for (String stationNo : stationNos) {
                        engagedStationNo3s.add(stationNo);
                    }
                }
                // C.	如果当前“三级工位实体”的“单桁架对应的双桁架工位编号”属性值（多个工位编号时逗号分隔）不为空
                String singleTrussStationNos = station3.getSingleTrussStationNos();
                if (singleTrussStationNos != null && !("".equals(singleTrussStationNos))){
                    String[] stationNos = singleTrussStationNos.split(",");
                    for (String stationNo : stationNos) {
                        engagedStationNo3s.add(stationNo);
                    }
                }
            }else{
                //如果是双桁架判断单桁架是否有任务  如果有任务添加到不能执行集合中
                if (station3.getIsDoubleTruss()){
                    String[] split = station3.getSingleTrussStationNos().split(",");
                    for (String station3SingleTruss : split) {
                        tasks = receiveTaskService.findByStationNo3AndStatus(station3SingleTruss,0);
                        if(tasks == null){
                            tasks = receiveTaskService.findByStationNo3AndStatus(station3SingleTruss,1);
                        }
                        if (tasks!=null){
                            engagedStationNo3s.add(station_no);
                        }
                    }
                }
                //如果是单桁架，判断双桁架是否有任务，如果有任务添加到不能执行集合中
                if (station3.getIsSingleTruss()){
                    String[] split = station3.getDoubleTrussStationNos().split(",");
                    for (String station3SingleTruss : split) {
                        tasks = receiveTaskService.findByStationNo3AndStatus(station3SingleTruss,0);
                        if(tasks == null){
                            tasks = receiveTaskService.findByStationNo3AndStatus(station3SingleTruss,1);
                        }
                        if (tasks!=null){
                            engagedStationNo3s.add(station_no);
                        }
                    }
                }
            }
        }
        //③　最后取得“空闲的三级工位实体列表” idleStation3s。遍历“三级工位实体列表”，
        // 如果当前“三级工位实体”的“工位编号”属性值在“已占用的三级工位编号集合”engagedStationNo3s中不存在，
        // 则将当前“三级工位实体”添加到“空闲的三级工位实体列表”idleStation3s。
        for (Station station3 : station3s) {
            String stationNo = station3.getStationNo();
            List<String> palletTypeNoList = stationPalletTypeMap.get(stationNo);
            if (!engagedStationNo3s.contains(stationNo) && palletTypeNoList != null && palletTypeNoList.contains(taskPalletTypeNo)){
                idleStation3s.add(station3);
            }
        }
        //④　如果“空闲的三级工位实体列表”idleStation3s中没有数据，返回null。
        if (idleStation3s.size() == 0){
            return null;
        }



        // (2)	取得当前一级工位“可配盘合盘工件尺寸类型”。从“空闲的三级工位实体列表”的第一条记录中取得“可配盘合盘工件尺寸类型”属性值。

        String partType = "";
        String[] split = idleStation3s.get(0).getPartSizeTypeNos().split(",");
        if (split.length>1){
            for (int i = 0; i < split.length; i++) {
                if (!"".equals(split[i])){
                    if (i==split.length-1){
                        partType += split[i];
                    }else{
                        partType += split[i] + ",";
                    }
                }
            }
        }else{
            partType = split[0];
        }
        //(3)	取得任务在当前工位需分拣工件“抓取工件类型列表”。
        List<Map<String, Object>> mapList = matchingPartRealtimesService.queryByCondition(task.getTask_no(), partType, 5);
        if (mapList.size() == 0){
            log.debug(logService.formatMap("分配执行任务的三级工位方法没有找到工位可以分拣的工件",station3s.get(0).getStationNoL1(),null,null));
            return null;
        }
        //(4)	定义变量：
        //“是否存在单抓” boolean existSingleGrab = false(初始值);
        //“是否存在桁架双抓” boolean existDoubleGrab = false(初始值);
        //“选中执行的三级工位实体”Station selectedStation3 = null;
        boolean existSingleGrab = false;//是否存在单抓
        boolean existDoubleGrab = false;//是否存在桁架双抓
        Station selectedStation3 = null;//选中执行的三级工位实体
        //(5)	遍历“抓取工件类型列表”，如果当前“抓取工件类型”为“1单抓”，将变量“是否存在单抓”设为true；如果当前“抓取工件类型”为“2桁架双抓”，将变量“是否存在桁架双抓”设为true。
        for (Map<String, Object> map : mapList) {
            String value = StringUtils.getStringValue(map.get("grab_type"));
            String grab_type = value;
            if ("1".equals(grab_type)){
                existSingleGrab = true;
            } else if ("2".equals(grab_type)) {
                existDoubleGrab = true;
            }
        }
        //(6)	取得“选中执行的三级工位实体”。
        if (existDoubleGrab){
            for (Station idleStation3 : idleStation3s) {
                boolean isDoubleTruss = idleStation3.getIsDoubleTruss();
                if (isDoubleTruss){
                    selectedStation3 = idleStation3;
                }
            }
        }
//        for (Station idleStation3 : idleStation3s) {
//            boolean isRobot = idleStation3.getIsRobot();
//            boolean isSingleTruss = idleStation3.getIsSingleTruss();
//            if (selectedStation3 == null && existSingleGrab){
//                if (isRobot||isSingleTruss){
//                    selectedStation3 = idleStation3;
//                }
//            }
//        }
        if(selectedStation3 == null){
            for (Station idleStation3 : idleStation3s) {
                if(existSingleGrab && existDoubleGrab){//如果既有单抓又有双抓
                    if(StringUtils.isNotEmpty(idleStation3.getSingleTrussStationNos()) || StringUtils.isNotEmpty(idleStation3.getDoubleTrussStationNos())){
                        //选择双桁架或者双桁架下的单桁架
                        selectedStation3 = idleStation3;
                        break;
                    }
                }else if(existSingleGrab && !existDoubleGrab){//如果只有单抓没有双抓
                    boolean isRobot = idleStation3.getIsRobot();
                    boolean isSingleTruss = idleStation3.getIsSingleTruss();
                    if (isRobot||isSingleTruss){//选择单桁架或者机器人
                        selectedStation3 = idleStation3;
                        break;
                    }
                }else if(!existSingleGrab && existDoubleGrab){//如果只有双抓没有单抓
                    boolean isDoubleTruss = idleStation3.getIsDoubleTruss();
                    if(isDoubleTruss){//选择双桁架
                        selectedStation3 = idleStation3;
                        break;
                    }
                }
            }
        }

        //返回变量“选中执行的三级工位实体”。
        return selectedStation3;
    }

    /**
     * 6.1.2.	设置实时表分拣工件的三级工位
     * @param task 	生产任务实体
     * @param station 	三级工位实体
     * @return
     */
    public boolean assignStation3ToParts(Tasks task,Station station){
        try{
            //(1)	定义变量“抓取工件类型”。
            int grabType;
            //(2)	取得“抓取工件类型”。如果入参“三级工位实体”的“是否双桁架”属性值为“false”，则变量“抓取工件类型”为“1单抓”，否则为“2桁架双抓”。
            boolean isDoubleTruss = station.getIsDoubleTruss();
            if (isDoubleTruss){
                grabType = 2;
            }else {
                grabType = 1;
            }
            task.setStation_no3(station.getId());
            if (task.getTask_status()==-1){
                //更新“生产任务表”中相应记录的“任务状态”为“0已分配”
                task.setTask_status(0);
            }
            receiveTaskService.update(task);
            //(3)	更新“配盘合盘工件实时表”的“二级工位编号”为入参“三级工位实体”的“上级工位ID”属性值、“三级工位编号”为入参“三级工位实体”的“ID”属性值、“码盘状态”为“-1未分拣”。
            // 更新条件：“任务编号”为入参“生产任务实体”的“任务编号”属性值，“抓取工件类型”为变量“抓取工件类型” ，“码盘状态”不为“5分拣（码盘）成功”。
            matchingPartRealtimesService.updateByCondition(station.getParentId(),station.getId(),-1,task.getTask_no(),grabType,station.getPartSizeTypeNos(),5);
            return true;
        }catch (Exception e){
            e.printStackTrace();
            return false;
        }

    }

    /**
     * 6.1.3.	准备目标托盘
     * @param task 	生产任务实体
     * @param station3 	三级工位实体
     * @param taskTargetPallets 	生产任务目标托盘实体（可空）
     * @return 	生产任务目标托盘实体
     */
    public TaskTargetPallets prepareTargetPallet(Tasks task,Station station3,TaskTargetPallets taskTargetPallets){
        String logStationNo = "XTJK";
        logStationNo = station3.getStationNoL1();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //(1)	如果入参“生产任务目标托盘实体”为空，则查询数据：
        //从“生产任务目标托盘表”查询数据，查询条件：“任务编号”为入参“生产任务实体”的“任务编号”属性值、“三级工位编号”为入参“三级工位实体”的“工位编号”。
        //如果查询到数据，赋给入参“生产任务目标托盘实体”。
        if (taskTargetPallets == null){
            List<TaskTargetPallets> taskTargetPalletsList = taskTargetPalletsService.queryByTaskNoAndStation3No(task.getTask_no(), station3.getStationNo());
            if (taskTargetPalletsList.size() > 0){
                taskTargetPallets = taskTargetPalletsList.get(0);
            }
        }
        //(2)	如果入参“生产任务目标托盘实体”为空 或 入参“生产任务目标托盘实体”的“目标托盘执行状态”属性值为“2已完成”，则申请目标托盘
        if (taskTargetPallets == null || taskTargetPallets.getTarget_pallet_status() == 2){
            //取得“可用目标托盘位置编号”。
            List<String> targetPalletPositionNoList = new ArrayList<>();
            // 取得“可用目标托盘位置编号”。调用“获取工位现有可用的目标托盘位置编号列表”公共方法     设计文档7.5
            targetPalletPositionNoList = palletService.getUsableTargetPalletPositionNos(task, station3, task.getTarget_pallet_type_id());
            String targetPalletPositionNo = null;//可用目标托盘位置编号
            if (targetPalletPositionNoList.size()>0){
                targetPalletPositionNo = targetPalletPositionNoList.get(0);//从列表中取得第一个“可用目标托盘位置编号
            }
            //取得“目标托盘编号”。
            String targetPalletNo = null;
            if (task.getStatus() == 0){
                targetPalletNo=task.getTarget_ccs_pallet_no();
            }
            //异步呼叫目标托盘。
            if (targetPalletPositionNo != null && !targetPalletPositionNo.isEmpty()){
                log.debug(logService.formatMap("异步呼叫目标托盘。托盘编号为："+targetPalletPositionNo,logStationNo,null,keyFieldsMap));
                String finalTargetPalletPositionNo = targetPalletPositionNo;
                String finalTargetPalletNo = targetPalletNo;
                String logStationNo1 = logStationNo;
                requestPalletService.requestPallet(null,finalTargetPalletPositionNo, finalTargetPalletNo,2,Integer.valueOf(task.getTarget_pallet_type_id()),task.getTask_no(),station3);
                return null;
            }else{
                String logStationNo1 = logStationNo;
                String target_pallet_type_id = task.getTarget_pallet_type_id();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(1000);
                            String msg = "【准备目标托盘】调用【规划出空托盘位置】，pallet_type_id 为【"+target_pallet_type_id+"】";
                            schedueTaskService.planEmptyPalletPosition(task, station3,target_pallet_type_id,msg);
                        }catch (Exception e){
                            log.debug(logService.formatMap("调用规划出空托盘位置方法时出错", logStationNo1,JSON.toJSONString(e),keyFieldsMap));
                            e.printStackTrace();
                        }
                    }
                }).start();
                return null;
            }

        }
        //(3)	如果入参“生产任务目标托盘实体”的“目标托盘执行状态”＜0，返回null，结束处理。
        if (taskTargetPallets == null || taskTargetPallets.getTarget_pallet_status() < 0){
            return null;
        }
        //(4)异步让视觉拍照识别目标托盘方向。
        // 如果入参“生产任务目标托盘实体”的“目标托盘执行状态”等于0（未执行），并且“是否转运后第一次使用”为1是，
        // 新启一个线程，调用ATS与视觉接口方法“发送识别托盘工件码放位置信息”。
        if(taskTargetPallets.getTarget_pallet_status() == 0 && taskTargetPallets.getIs_first_use() == 1){
            TaskTargetPallets finalTaskTargetPallets = taskTargetPallets;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        log.debug(logService.formatMap("准备目标托盘方法中调用发送识别托盘工件码放位置信息", station3.getStationNoL1(),"", keyFieldsMap));
                        identifyPalletService.identifyPallet(finalTaskTargetPallets.getTarget_pallet_no(),2, station3);//托盘用途 1为来料 2为目标
                    }catch (Exception e){
                        log.debug(logService.formatMap("准备目标托盘方法中调用发送识别托盘工件码放位置信息方法时出错", station3.getStationNoL1(),JSON.toJSONString(e),keyFieldsMap));
                    }
                }
            }).start();
        }

        //(4)	如果入参“生产任务目标托盘实体”的“目标托盘执行状态”等于0（未执行）或1（执行中），返回入参“生产任务目标托盘实体”，结束处理。
        if (taskTargetPallets.getTarget_pallet_status() == 0 || taskTargetPallets.getTarget_pallet_status() == 1){
            return taskTargetPallets;
        }
        if (taskTargetPallets!=null){
            String station_no2 = taskTargetPallets.getStation_no2();
            Station station2 = stationService.getStationByNo(station_no2);
            logStationNo = station2.getParentId();
        }
        //(5)	否则记录错误日志“准备目标托盘失败，目标托盘正在执行中”。返回null，结束处理。
        log.debug(logService.formatMap("没有托盘位置，等待拉走托盘后再准备目标托盘",logStationNo,null,keyFieldsMap));
        return null;
    }

    /**
     * 6.1.4.	准备来料托盘
     * @param task 	生产任务实体
     * @param station3 	三级工位实体
     * @param taskSourcePallets 	生产任务来料托盘实体（可空）
     * @return 	生产任务来料托盘实体
     */
    public TaskSourcePallets prepareSourcePallet(Tasks task,Station station3,TaskSourcePallets taskSourcePallets,String completedSourcePalletNo){
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        String task_no = task.getTask_no();
        String station_no3 = station3.getStationNo();
        //(1)	如果入参“生产任务来料托盘实体”为空，则查询数据：
        //取得“生产任务来料托盘列表”。
        //取得“生产任务来料托盘列表”。从“生产任务来料托盘表”查询数据，查询条件：“任务编号”为入参“生产任务实体”的“任务编号”属性值、“三级工位编号”为入参“三级工位实体”的“工位编号”。
        if (taskSourcePallets == null){
            //生产任务来料托盘列表
            List<TaskSourcePallets> taskSourcePalletsList = taskSourcePalletsService.queryByTaskNoAndStationNo3(task_no, station_no3);
            if(taskSourcePalletsList == null || taskSourcePalletsList.size() == 0){
                TaskSourcePallets taskSourcePallets1 = taskSourcePalletsService.findIsOrNot(task_no,station_no3,"INIT",-3);
                if(taskSourcePallets1 != null){
                    taskSourcePalletsList.add(taskSourcePallets1);
                }
            }
            //遍历“生产任务来料托盘列表”,如果当前记录的“执行状态”为0未执行，则将当前记录赋给入参“生产任务来料托盘实体”；
            // 如果当前记录的“执行状态”为1执行中或-2已呼叫，返回null，结束处理。如果当前记录的“执行状态”为 -3已申请，异步调用“ATS向LES申请来料托盘清单”接口，返回null，结束处理。
            for (TaskSourcePallets sourcePallet : taskSourcePalletsList) {
                Integer source_pallet_status = sourcePallet.getSource_pallet_status();
                if (source_pallet_status == 1 || source_pallet_status == 0){
                    taskSourcePallets=sourcePallet;
                }else if (source_pallet_status == -2){
                    return null;
                }else if (source_pallet_status == -3){
                    log.debug(logService.formatMap("准备来料托盘方法中调用ATS向LES请求来料托盘清单方法",station3.getStationNoL1(),null,null));
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Thread.sleep(1000);
                                requestSourcePalletListService.requestSourcePalletList(task_no,station_no3,null);
                            }catch (Exception e){
                                e.printStackTrace();
                            }
                        }
                    }).start();
                    return null;
                }
            }
        }

        //(2)	如果入参“生产任务来料托盘实体”仍为空，则规划来料托盘：
        if (taskSourcePallets == null){
            try {
                log.debug(logService.formatMap("准备来料托盘方法中调用预规划下一个来料托盘方法",station3.getStationNoL1(),null,null));
                planNextSourcePallet(task,station3,completedSourcePalletNo);
            }catch (Exception e){
                e.printStackTrace();
            }
            return null;
        }
        //(3)	从该实体中取得“来料托盘执行状态”属性值：
        Integer source_pallet_status = taskSourcePallets.getSource_pallet_status();
        String station_no2 = taskSourcePallets.getStation_no2();
        String logStationNo = stationService.getStationByNo(station_no2).getStationNoL1();
        if (source_pallet_status < 0){
            return null;
        } else if (source_pallet_status == 0 || source_pallet_status == 1) {
            return taskSourcePallets;
        }else {
            log.error(logService.formatMap("准备来料托盘失败，来料托盘执行状态异常",logStationNo,null,keyFieldsMap));
            return null;
        }
    }

    /**
     * 6.1.5.	启动开始分拣工件
     * @param task 	生产任务实体（可空）
     * @param station3 	三级工位实体（可空）
     * @param taskTargetPallets 	生产任务目标托盘实体（必须）
     * @param taskSourcePallets 	生产任务来料托盘实体（必须）
     */
    public void startSortingParts(Tasks task,Station station3,TaskTargetPallets taskTargetPallets,TaskSourcePallets taskSourcePallets){
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        String logStationNo =stationService.getStationByNo(taskTargetPallets.getStation_no3()).getStationNoL1();//一级工位编号
        if (logStationNo == null || "".equals(logStationNo)){
            logStationNo = "XTJK";
        }
        Integer target_pallet_status = taskTargetPallets.getTarget_pallet_status();
        Integer source_pallet_status = taskSourcePallets.getSource_pallet_status();
        //(1)	验证入参：
        if (!(target_pallet_status != 1 || target_pallet_status != 0)){
            log.error(logService.formatMap("启动开始分拣工件失败，目标托盘不为未执行或执行中。",logStationNo,null,keyFieldsMap));
            return;
        }
        //如果入参“生产任务目标托盘实体”的“是否转运后第一次使用”为1是，结束处理。
        if(taskTargetPallets.getIs_first_use() > 0){
            keyFieldsMap.put("task_no",taskTargetPallets.getTask_no());
            log.info(logService.formatMap("等待目标托盘识别完成后开始任务",logStationNo,null,keyFieldsMap));
            return;
        }
        if (!(source_pallet_status != 1 || source_pallet_status != 0)){
            log.error(logService.formatMap("启动开始分拣工件失败，来料托盘不为未执行或执行中。",logStationNo,null,keyFieldsMap));
            return;
        }
        if (source_pallet_status == 1 && target_pallet_status == 1){
            log.error(logService.formatMap("启动开始分拣工件失败，来料托盘和目标托盘执行状态不能同时为执行中。",logStationNo,null,keyFieldsMap));
            return;
        }
        //(2)	如果入参“生产任务实体”为空：
        if (task == null){
            String task_no = taskTargetPallets.getTask_no();
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
            //如果查询结果不为空，将查询结果中记录赋给入参“生产任务实体”。
            if (tasks != null){
                task = tasks;
            }else {
                //如果查询结果为空，记录错误日志：启动开始分拣工件失败，目标托盘的生产任务不存在。结束处理。
                log.error(logService.formatMap("生产任务表中不存在该生产任务目标托盘的任务编号",logStationNo,null,keyFieldsMap));
                return;
            }
        }
        //(3)	如果入参“三级工位实体”为空：
        if (station3 == null){
            String station_no3 = taskTargetPallets.getStation_no3();
            Station stationByNo = stationService.getStationByNo(station_no3);
            if (stationByNo != null && stationByNo.getStatus() == 1){
                station3 = stationByNo;
            }else {
                log.error(logService.formatMap("启动开始分拣工件失败，目标托盘的三级工位不存在或已禁用。",logStationNo,null,keyFieldsMap));
                return;
            }
        }
        //(4)	更新生产任务状态、二级工位编号和三级工位编号,目标托盘中控编号。
        receiveTaskService.updateStatusById(task.getId(),1,station3.getParentId(),station3.getStationNo(),taskTargetPallets.getTarget_ccs_pallet_no());
        //(5)	更新生产任务目标托盘表。如果入参“生产任务目标托盘实体”的“执行状态”不为1执行中
        if (taskTargetPallets.getTarget_pallet_status() !=1 ){
            taskTargetPalletsService.updateTargetPalletStatusById(taskTargetPallets.getId());
        }
        int sourcePalletStatus = taskSourcePallets.getSource_pallet_status();
        //(6)	更新生产任务来料托盘表。
        taskSourcePalletsService.updateSourcePalletStatusById(taskSourcePallets.getId(),taskTargetPallets.getTarget_pallet_no());
        if(sourcePalletStatus == 1){
            matchingPartRealtimesService.updateTargetInfoBySourcePalletNo(taskTargetPallets,taskSourcePallets.getSource_pallet_no());
        }else{
            //(7)	更新配盘合盘工件实时表当前来料托盘可用工件。
            //①　取得“当前任务当前工位需分拣的工件型号及数量列表”List<Map<String, Object>> TaskPartModelQtyList。
            List<Map<String, Object>> TaskPartModelQtyList = new ArrayList<>();
            //A.	从“配盘合盘工件实时表”中按“工件型号”分组查询“工件型号”、“工件数量”[count(1) as partQty]。
            /** 2024.1.17
             * 从“配盘合盘工件实时表”中按“层号”（配盘任务都为0）、“工件型号”分组查询“工件型号”、“工件数量”[count(1) as partQty]。
             * 查询条件：“任务编号”为“生产任务实体”的“任务编号”属性值，“三级工位编号”为“三级工位实体”的“工位编号”属性值，
             * “码盘状态”不为“5分拣（码盘）成功”。Having条件：层号 = min(层号)。
             */
            TaskPartModelQtyList = matchingPartRealtimesService.queryByPartModel(task.getTask_no(), station3.getStationNo(), 5);
            //B.	如果查询结果中没有数据，记录错误日志：启动开始分拣工件失败，任务在当前三级工位没有可分拣工件。结束处理。
            if (TaskPartModelQtyList.size() == 0){
                log.error(logService.formatMap("启动开始分拣工件失败，任务在当前三级工位没有可分拣工件。",logStationNo,null,keyFieldsMap));
                return;
            }
            Map<String,Integer> partModelQtyMap = new HashMap<>();
            for(Map<String, Object> map : TaskPartModelQtyList){
                String part_model = StringUtils.getStringValue(map.get("part_model"));
                Integer partModelQty = StringUtils.getIntegerValue(map.get("partqty"));
                if (part_model.contains("$$")){
                    part_model = part_model.split("\\$\\$")[0];
                }
                if(partModelQtyMap.containsKey(part_model)){
                    partModelQty += partModelQtyMap.get(part_model);
                }
                partModelQtyMap.put(part_model,partModelQty);
            }


            //②　取得“当前来料托盘剩余工件型号及数量集合”Map<String//工件型号, int//型号数量> sourcePalletPartModelQtyMap。
            Map<String, Integer> sourcePalletPartModelQtyMap = new HashMap<>();
            //A.	从“来料托盘工件型号详情表”查询“工件型号”、“上一次工件总数量”。查询条件：“托盘编号”为“生产任务来料托盘实体”的“来料托盘编号”属性。
            List<SourcePalletPartModelDetail> sourcePalletPartModelDetails = sourcePalletPartModelDetailService.findListByField("pallet_no", taskSourcePallets.getSource_pallet_no());
            if (sourcePalletPartModelDetails == null){
                //B.	如果查询结果中没有数据，记录错误日志：启动开始分拣工件失败，任务的来料托盘中没有剩余工件。结束处理。
                log.error(logService.formatMap("启动开始分拣工件失败，任务的来料托盘中没有剩余工件。",logStationNo,null,keyFieldsMap));
                return;
            }else {
                for (SourcePalletPartModelDetail sourcePalletPartModelDetail : sourcePalletPartModelDetails) {
                    //C.	将查询结果每条记录的“工件型号”属性值作为key、“上一次工件总数量”属性值作为value，添加到“当前来料托盘剩余工件型号及数量集合”中。
                    sourcePalletPartModelQtyMap.put(sourcePalletPartModelDetail.getPart_model(),sourcePalletPartModelDetail.getLast_palletized_qty());
                }
            }
            //③　更新“配盘合盘工件实时表”中当前来料托盘可用工件。遍历“当前任务当前工位需分拣的工件型号及数量列表”中每条记录：
            for(Map.Entry<String,Integer> entry : partModelQtyMap.entrySet()){
                //A.	取得“当前工件型号”。从当前记录中取得“工件型号”属性值。
                String part_model = entry.getKey();
                //B.	取得“当前任务当前工位需分拣的工件型号数量”。从当前记录中取得“工件数量”partQty属性值。
                int partQty = entry.getValue();
                //C.	取得“来料托盘该工件型号剩余数量”。根据“当前工件型号”，从“当前来料托盘剩余工件型号及数量集合”中取得对应value值。
                int palletizedQty = StringUtils.getIntegerValue(sourcePalletPartModelQtyMap.get(part_model));
                //D.	取得“当前工件型号需要更新的数量”。为“当前任务当前工位需分拣的工件型号数量”和“来料托盘该工件型号剩余数量”中值小的那一个。
                int Qty = 0;//当前工件型号需要更新的数量
                if (partQty > palletizedQty){
                    Qty = palletizedQty;
                }else {
                    Qty = partQty;
                }
                //E.	更新“配盘合盘工件实时表”
                String source_pallet_no = taskSourcePallets.getSource_pallet_no();
                String source_pallet_position_no = taskSourcePallets.getSource_pallet_position_no();
                String source_ccs_pallet_no = taskSourcePallets.getSource_ccs_pallet_no();
                String target_pallet_no = taskTargetPallets.getTarget_pallet_no();
                String target_pallet_position_no = taskTargetPallets.getTarget_pallet_position_no();
                String target_ccs_pallet_no = taskTargetPallets.getTarget_ccs_pallet_no();
                matchingPartRealtimesService.updByCondition(1,source_pallet_no,source_pallet_position_no,
                        source_ccs_pallet_no,target_pallet_no,target_pallet_position_no,target_ccs_pallet_no,
                        task.getTask_no(),station3.getStationNo(),part_model,Qty);
            }
        }

        //(8)	异步让视觉拍照识别来料托盘。
        //新启一个线程，调用ATS与视觉接口方法“发送识别托盘工件码放位置信息”。
        Station finalStation3 = station3;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    log.debug(logService.formatMap("启动开始分拣工件方法中调用发送识别托盘工件码放位置信息", finalStation3.getStationNoL1(),"", null));
                    identifyPalletService.identifyPallet(taskSourcePallets.getSource_pallet_no(),1, finalStation3);//托盘用途 1为来料 2为目标
                }catch (Exception e){
                    log.error(logService.formatMap("启动开始分拣工件方法中调用发送识别托盘工件码放位置信息异常", finalStation3.getStationNoL1(),"", null));
                    e.printStackTrace();
                }
            }
        }).start();
    }

    /**
     * 6.1.6.	规划出空托盘位置
     * @param task 	生产任务实体
     * @param station3 	三级工位实体
     * @param palletType 		托盘类型（可空）
     */
    public synchronized void planEmptyPalletPosition(Tasks task,Station station3,String palletType,String msg){
        log.debug(logService.formatMap(msg, station3.getStationNoL1(),"", null));
        //1、获取“最小空闲托盘位置数量”和“最小目标托盘位置数量”参数。从入参“三级工位实体”获取。
        Integer count1 = 0;
        Integer count2 = 0;
        if (station3 != null){
            count1 = station3.getMinIdlePalletQty();
            count2 = station3.getMinTargetPalletQty();
            if (count1 == null){
                count1 = 0;
            }
            if (count2 == null){
                count2 = 0;
            }
        }
        int min_idle_pallet_qty = Integer.parseInt(StringUtils.getStringValue(count1));///最小空闲托盘位置数量
        int min_target_pallet_qty = Integer.parseInt(StringUtils.getStringValue(count2));//最小目标托盘位置数量

        List<Map<String, Object>> emptyPalletList = new ArrayList<>();
        List<Map<String, Object>> emptyFlexiblePalletList = new ArrayList<>();
        List<Map<String, Object>> needTakeAwayPalletList = new ArrayList<>();
        List<Map<String, Object>> needTakeAwayFlexiblePalletList = new ArrayList<>();
        Map<String,List<Map<String, Object>>> needFlexiblePalletMap = new HashMap<>();
        Map<String,List<Map<String,Object>>> fexiblePalletInterferenceMap = new HashMap<>();
        palletService.getStation3PalletInfo(station3,1,emptyPalletList,emptyFlexiblePalletList,needTakeAwayPalletList,
                needTakeAwayFlexiblePalletList,needFlexiblePalletMap,fexiblePalletInterferenceMap);

        //按照托盘中的工件数量对非柔性可以拉走的托盘进行排序
        Comparator<Map<String, Object>> palletizedQtyComparator = (s1, s2) -> StringUtils.getIntegerValue(s1.get("palletized_qty")) - StringUtils.getIntegerValue(s2.get("palletized_qty"));
        needTakeAwayPalletList = needTakeAwayPalletList.parallelStream().sorted(palletizedQtyComparator).collect(Collectors.toList());
        String palletDetail = "非柔性空托盘位置列表:";
        for (Map<String, Object> map : emptyPalletList) {
            String pallet_position_id = StringUtils.getStringValue(map.get("pallet_position_id"));
            String pallet_type_id = StringUtils.getStringValue("pallet_type_id");
            palletDetail += "托盘位置编号"+pallet_position_id+" 托盘类型编号"+pallet_type_id+"; ";
        }
        /**
         * 4、获取与入参托盘类型相同的可使用的托盘位置。如果入参“托盘类型”不为空执行以下逻辑：
         */
        LinkedHashMap<String,Object> keyMap = new LinkedHashMap<>();
        keyMap.put("PALLET_DETAIL",palletDetail);
        if (StringUtils.isNotEmpty(palletType)){
            keyMap.put("palletType",palletType);
            //查找非柔性空托盘位置是否存在与入参托盘类型相同的托盘位置，如果存在，结束处理
//            for(Map<String, Object> map : emptyPalletList){
//                String mapPalletType = StringUtils.getStringValue(map.get("pallet_type_id"));
//                if(mapPalletType.equals(palletType)){
//                    String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
//                    keyMap.put("palletPositionNo",mapPalletPositionNo);
//                    log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-存在该类型的非柔性空托盘位置，不做处理", station3.getStationNoL1(),"", keyMap));
//                    return;
//                }
//            }
//            //查找柔性空托盘位置是否存在与入参托盘类型相同的托盘位置，如果存在，结束处理
//            for(Map<String, Object> map : emptyFlexiblePalletList){
//                String mapPalletType = StringUtils.getStringValue(map.get("pallet_type_id"));
//                if(mapPalletType.equals(palletType)){
//                    String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
//                    keyMap.put("palletPositionNo",mapPalletPositionNo);
//                    log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-存在该类型的柔性空托盘位置，不做处理", station3.getStationNoL1(),"", keyMap));
//                    return;
//                }
//            }
            //查找非柔性可以拉走的托盘是否存在与入参托盘类型相同的托盘位置，如果存在，拉走托盘，结束处理
            for(Map<String, Object> map : needTakeAwayPalletList){
                String mapPalletType = StringUtils.getStringValue(map.get("pallet_type_id"));
                String mapPalletNo = StringUtils.getStringValue(map.get("pallet_no"));
                if(mapPalletType.equals(palletType)){
                    keyMap.put("palletPositionNo",mapPalletNo);
                    log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-拉走非柔性托盘", station3.getStationNoL1(),"", keyMap));
                    requestTakeAwayPalletService.requestTakeAwayPallet(mapPalletNo,task);
                    return;
                }
            }

            //查找柔性可以拉走的托盘是否存在与入参托盘类型相同的托盘位置，如果存在，拉走最少的干涉托盘，结束处理
            String needFlexiblePalletNo = null;
            int needTakeAwayQty = 9999;
            for(Map<String, Object> map : needTakeAwayFlexiblePalletList){
                String mapPalletType = StringUtils.getStringValue(map.get("pallet_type_id"));
                String palletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
                String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_no"));
                if(mapPalletType.equals(palletType)){
                    if(needFlexiblePalletMap.containsKey(palletPositionNo)){
                        List<Map<String, Object>> currentList = needFlexiblePalletMap.get(palletPositionNo);
                        if(currentList.size() < needTakeAwayQty){
                            needTakeAwayQty = currentList.size();
                            needFlexiblePalletNo = palletPositionNo;
                        }
                    }
                }
            }
            if(StringUtils.isNotEmpty(needFlexiblePalletNo)){
                List<Map<String, Object>> needTakeAwayPalletMap = needFlexiblePalletMap.get(needFlexiblePalletNo);
                for(Map<String, Object> map : needTakeAwayPalletMap){
                    String mapPalletNo = StringUtils.getStringValue(map.get("pallet_no"));
                    String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
                    keyMap.put("palletPositionNo",mapPalletPositionNo);
                    keyMap.put("palletNo",mapPalletNo);
                    log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-拉走干涉柔性托盘", station3.getStationNoL1(),"", keyMap));
                    requestTakeAwayPalletService.requestTakeAwayPallet(mapPalletNo,task);
                }
            }else{
                log.debug(logService.formatMap("无法规划出空托盘位置，请查看来料托盘和目标托盘就绪情况", station3.getStationNoL1(),"", keyMap));
            }
            return;
        }
        /**
         * 5、获得当前三级工位下目标托盘数量。
         */

        int targetPalletQty = 0;//当前三级工位下目标托盘数量
        //获取当前工位下规定为目标托盘的托盘位置数量
        List<Map<String,Object>> targetPalletPositionList = new ArrayList<>();
        targetPalletPositionList = palletPositionService.getTargetPalletPositionBySationNo3(station3.getStationNo());
        //获取物理上还在当前工位的托盘数量
        List<Map<String,Object>> targetPalletBasicList = new ArrayList<>();
        targetPalletBasicList = palletBasicService.getPalletBasicByStationNo3(station3.getStationNo());

        //当前三级工位下目标托盘数量 等于 max（规定的目标托盘的托盘位置数量，物理上还在当前工位的托盘数量）
        if(targetPalletPositionList.size() > targetPalletBasicList.size()){
            targetPalletQty = targetPalletPositionList.size();
        }else{
            targetPalletQty =  targetPalletBasicList.size();
        }

        /**
         * 6、计算空托盘位置数量
         */
        int emptyPalletQty = 0;//当前三级工位下空托盘位置数量

        if(emptyPalletList != null && emptyPalletList.size() > 0){
            emptyPalletQty += emptyPalletList.size();
        }
        if(emptyFlexiblePalletList != null && emptyFlexiblePalletList.size() > 0){
            Map<String,String> realEmptyFlexiblePalletResult = getRealEmptyPallet(null,emptyFlexiblePalletList);
            int count = StringUtils.getIntegerValue(realEmptyFlexiblePalletResult.get("count"));
            emptyPalletQty += count;
        }

        /**
         * 7、获得“修正后的最小空闲托盘位置数量”变量值。
         * 修正后的最小空闲托盘位置数量 = max(“最小目标托盘位置数量” - 当前三级工位下目标托盘数量, “最小空闲托盘位置数量”)
         */
        int count = min_target_pallet_qty - targetPalletQty;
        if (count > min_idle_pallet_qty){
            min_idle_pallet_qty = count;
        }
        /**
         * 8、计算实际“需要申请的空托盘位置”变量。
         * 需要申请的空托盘位置 = 修正后的最小空闲托盘位置数量 - 当前三级工位下空托盘位置数量
         */
        int qty = min_idle_pallet_qty - emptyPalletQty;//需要申请的空托盘位置数量
        /**
         * 9、如果“需要申请的空托盘位置”变量小于等于0，结束处理。
         */
        if (qty <= 0){
            return;
        }
        /**
        * 10、获得不在任务中的、使用率最低的来料托盘。
        */

        for(Map<String, Object> map : needTakeAwayPalletList){
            String mapPalletNo = StringUtils.getStringValue(map.get("pallet_no"));
            String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
            keyMap.put("palletPositionNo",mapPalletPositionNo);
            keyMap.put("palletNo",mapPalletNo);
            log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-拉走非柔性托盘(不规定托盘类型)", station3.getStationNoL1(),"", keyMap));
            requestTakeAwayPalletService.requestTakeAwayPallet(mapPalletNo,task);
            return;
        }
        for(Map<String, Object> map : needTakeAwayFlexiblePalletList){
            String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
            String mapPalletNo = StringUtils.getStringValue(map.get("pallet_no"));

            if(!needFlexiblePalletMap.containsKey(mapPalletPositionNo)){
                keyMap.put("palletPositionNo",mapPalletPositionNo);
                keyMap.put("palletNo",mapPalletNo);
                log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-拉走柔性托盘(不规定托盘类型)", station3.getStationNoL1(),"", null));
                requestTakeAwayPalletService.requestTakeAwayPallet(mapPalletNo,task);
                return;
            }else{
                List<Map<String, Object>> needTakeAwayPalletMap = needFlexiblePalletMap.get(mapPalletPositionNo);
                for(Map<String, Object> valueMap : needTakeAwayPalletMap){
                    String valueMapPalletPositionNo = StringUtils.getStringValue(valueMap.get("pallet_position_id"));
                    String valueMapPalletNo = StringUtils.getStringValue(valueMap.get("pallet_no"));
                    String valueMapPalletTypeId = StringUtils.getStringValue(valueMap.get("pallet_type_id"));
                    keyMap.put("palletPositionNo",valueMapPalletPositionNo);
                    keyMap.put("palletNo",valueMapPalletNo);
                    log.debug(logService.formatMap("规划出空托盘位置方法中调用ATS向LES申请拉走托盘方法-拉走干涉柔性托盘(不规定托盘类型)", station3.getStationNoL1(),"", null));
                    requestTakeAwayPalletService.requestTakeAwayPallet(valueMapPalletNo,task);
                   return;
                }
            }
        }
    }


    private Map<String,String> getRealEmptyPallet(String palletTypeId ,List<Map<String, Object>> mapList){
        Map<String,String> result = new HashMap<>();
        Set<String> palletPositionNoSet = new HashSet<>();
        if(mapList != null && mapList.size() > 0){
            Comparator<Map<String, Object>> palletTypeComparator = (s1, s2) -> StringUtils.getIntegerValue(s1.get("pallet_type_id")) - StringUtils.getIntegerValue(s2.get("pallet_type_id"));
            mapList = mapList.parallelStream().sorted(palletTypeComparator).collect(Collectors.toList());
            if(StringUtils.isEmpty(palletTypeId)){
                palletTypeId = StringUtils.getStringValue(mapList.get(0).get("pallet_type_id"));
            }else{
                int mapListMixPalletTypeIdInt = StringUtils.getIntegerValue(mapList.get(0).get("pallet_type_id"));
                if( mapListMixPalletTypeIdInt < StringUtils.getIntegerValue(palletTypeId)){
                    palletTypeId = mapListMixPalletTypeIdInt + "";
                }
            }

            for(Map<String, Object> map : mapList){
                String vaulePalletTypeId = StringUtils.getStringValue(map.get("pallet_type_id"));
                String valuePalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
                if(palletTypeId.equals(vaulePalletTypeId)){
                    palletPositionNoSet.add(valuePalletPositionNo);
                }
            }

        }
        result.put("count",palletPositionNoSet.size()+"");
        String palletPositionNos = "";
        for(String s : palletPositionNoSet){
            palletPositionNos += s + ",";
        }
        if(StringUtils.isNotEmpty(palletPositionNos) && palletPositionNos.endsWith(",")){
            palletPositionNos = palletPositionNos.substring(0,palletPositionNos.length()-1);
        }
        result.put("palletPositionNos",palletPositionNos);
        if(StringUtils.isNotEmpty(palletTypeId)){
            result.put("palletTypeId",palletTypeId);
        }
        return result;
    }


    /**
     * 6.1.7.	预规划下一个来料托盘
     * @param task 	生产任务实体
     * @param station3 	三级工位实体
     */
    public synchronized void planNextSourcePallet(Tasks task,Station station3,String completedSourcePalletNo){
        String task_no = task.getTask_no();
        String station_no3 = station3.getStationNo();
        //1、生产任务没有来料托盘或者有执行中未规划的来料托盘可以进行规划。否则不规划结束处理。
        //(1)	获取生产任务来料托盘实体列表taskSourcePalletList。通过“生产任务来料托盘表”查询，
        // 查询条件：生产任务编号为入参“生产任务实体”的生产任务编号，三级工位编号为入参“三级工位实体”的工位编号。
        List<TaskSourcePallets> taskSourcePalletList = taskSourcePalletsService.queryByTaskNoAndStationNo(task_no, station_no3);
        //(2)	定义变量“未规划来料托盘编号”unPlanedSourcePalletNo。
        String unPlanedSourcePalletNo = "";
        //(3)	获取变量“未规划来料托盘编号”。
        for (TaskSourcePallets taskSourcePallets : taskSourcePalletList) {
            Integer source_pallet_status = taskSourcePallets.getSource_pallet_status();
            Integer preplan_status = taskSourcePallets.getPreplan_status();
            if (source_pallet_status == 1 && preplan_status == 0){
                unPlanedSourcePalletNo = taskSourcePallets.getSource_pallet_no();
            }
        }
        //(4)	如果“生产任务来料托盘实体列表”不为空并且变量“未规划来料托盘编号”为空，结束处理。
        if ((taskSourcePalletList!=null&&taskSourcePalletList.size()>0) && (unPlanedSourcePalletNo == null&&"".equals(unPlanedSourcePalletNo))){
            return;
        }
        //2、已规划所有工件，无需再规划。
        // 判断配盘合盘工件实时表中当前三级工位、当前任务不存在来料托盘编号为空的记录，更新生产任务来料托盘表中预规划状态为“1已规划”，结束处理。

        //(5)	获取未规划的配盘合盘工件列表planedMatchingPartRealtimesList。
        /**
         * (5)	获取“未规划的配盘合盘工件列表”planedMatchingPartRealtimesList。
         * 通过“配盘合盘工件实时表”查询“工件型号”、“工件尺寸类型编号”、“工件尺寸类型id”、计算该工件型号数量，
         * 查询条件：生产任务编号为入参“生产任务实体”的生产任务编号，三级工位编号为入参“三级工位实体”的工位编号，预规划可分拣为0否，
         * “码盘状态”不为“5分拣（码盘）成功”。分组条件：按“层号”（配盘任务都为0）、“工件型号”、“工件尺寸类型编号”、“工件尺寸类型id”分组。
         * Having条件：层号 = min(层号)。排序规则：按“工件尺寸类型编号”倒序排序。
         */
        List<SourcePalletPreplan> sourcePalletPreplanList = matchingPartRealtimesService.queryByTaskNoAndStationNoAndPreplanStatus(task_no, station_no3, 0);
        //(6)	如果“未规划的配盘合盘工件列表”planedMatchingPartRealtimesList为空，表示没有需要规划的工件，
        // 更新“生产任务来料托盘表”的“预规划状态”为1已规划，更新条件：生产任务编号为入参“生产任务实体”的生产任务编号，三级工位编号为入参“三级工位实体”的工位编号。结束处理。
        if (null == sourcePalletPreplanList || sourcePalletPreplanList.size() == 0) {
            taskSourcePalletsService.updateByTaskNoAndStationNo3(task_no, station_no3);
            return;
        }
        //3、优先使用工位现有可用的来料托盘。
        //(7)	查找工位现有可用的来料托盘canUseTaskSourcePallet。
        // 调用“获取工位现有可用来料托盘”方法，如果返回“来料托盘编号”不为空，根据“来料托盘编号”从“生产任务来料托盘表”获取“工位现有可用的来料托盘”（canUseTaskSourcePallet）。
        String sourcePalletNo = palletService.findUsableSourcePallet(task, station3,completedSourcePalletNo);
        TaskSourcePallets canUseTaskSourcePallet = null;
        if (sourcePalletNo!=null && !("".equals(sourcePalletNo))){
            canUseTaskSourcePallet = taskSourcePalletsService.findByField("source_pallet_no", sourcePalletNo);
        }
        //(8)	如果“工位现有可用的来料托盘”（canUseTaskSourcePallet）不为空，执行以下逻辑：
        if (canUseTaskSourcePallet != null){
            //①　更新“工位现有可用的来料托盘”（canUseTaskSourcePallet）的生产任务编号为入参“生产任务实体”的生产任务编号，规划状态为0未规划。
            /**2024.1.17
             * ①　更新“工位现有可用的来料托盘”（canUseTaskSourcePallet）的生产任务编号为入参“生产任务实体”的生产任务编号、
             * 三级工位编号为入参“三级工位编号”、规划状态为0未规划。
             */
            canUseTaskSourcePallet.setTask_no(task_no);
            canUseTaskSourcePallet.setPreplan_status(0);
            canUseTaskSourcePallet.setStation_no3(station_no3);
            String source_pallet_position_no = canUseTaskSourcePallet.getSource_pallet_position_no();
            taskSourcePalletsService.save(canUseTaskSourcePallet);
            //②　如果变量“未规划来料托盘编号”（unPlanedSourcePalletNo）为空，
            // 说明任务下起初没有来料托盘，调用“收到托盘已就绪信号后处理”方法，模拟“工位现有可用的来料托盘”就绪，结束处理。
            if (unPlanedSourcePalletNo == null || ("".equals(unPlanedSourcePalletNo))) {
                log.debug(logService.formatMap("预规划下一个来料托盘方法中调用收到托盘就绪后处理方法", station3.getStationNoL1(), null, null));
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(1000);
                            receivePalletReadyService.processAfterReceivePalletReady(source_pallet_position_no, 1);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }).start();
                return;
            }else {
                //③　如果变量“未规划来料托盘编号”（unPlanedSourcePalletNo）不为空，说明任务下起初有执行中的来料托盘，
                // 更新“生产任务来料托盘表”预规划状态为1已规划，更新条件：来料托盘编号为变量“未规划来料托盘编号”（unPlanedSourcePalletNo），结束处理。
                taskSourcePalletsService.updateByPalletNo(unPlanedSourcePalletNo);
                return;
            }
        }
        //4、查找可用托盘位置，如果没有位置，异步调用“规划出空托盘位置”，结束处理。
        //(9)	获取可用托盘位置编号palletPositionNo。调用“获取工位现有可用的来料托盘位置编号列表”方法（托盘类型编号传null），如果返回值不为空，获取第一条数据。
        String palletPositionNo = "";
        List<String> usableSourcePalletPositionNos = palletService.getUsableSourcePalletPositionNos(task, station3, null,1);
        if (usableSourcePalletPositionNos.size()>0){
            palletPositionNo = usableSourcePalletPositionNos.get(0);
        }
        /*//(10)	如果“可用托盘位置编号”（palletPositionNo）为空，异步调用“规划出空托盘位置”方法，结束处理。
        if (palletPositionNo == null || "".equals(palletPositionNo)){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(1000);
                        planEmptyPalletPosition(task,station3);
                    }catch (Exception e){
                        e.printStackTrace();
                    }
                }
            }).start();
            return;
        }*/
        //5、进行预规划操作
        //	获取托盘位置配置实体palletPosition。根据“可用托盘位置编号”（palletPositionNo）从“托盘位置配置表”查询数据。
        //PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", palletPositionNo);
        //	获取托盘类型实体palletType。根据“托盘位置配置实体”（palletPosition）的托盘类型id“pallet_type_id”属性从“托盘类型配置表”查询数据。
        //String pallet_type_id = palletPosition.getPallet_type_id();
        //PalletType palletType = palletTypeService.findByField("id", pallet_type_id);


        //(11)	插入托盘基础信息，向托盘基础信息表插入数据。
        PalletBasic palletBasic = new PalletBasic();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String time = simpleDateFormat.format(new Date());
        palletBasic.setPallet_no("PA1"+time);
        palletBasic.setId(palletBasic.getPallet_no());
        palletBasic.setCcs_pallet_no(null);
        palletBasic.setPart_types(null);
        palletBasic.setPallet_position_id("INIT");
        palletBasic.setPallet_type_id("INIT");
        palletBasic.setPart_flow(null);
        palletBasic.setPallet_strategy(null);
        palletBasic.setPut_part_type(null);
        palletBasic.setSucker_fixed_height(0);
        palletBasic.setSucker_max_height(0);
        palletBasic.setPre_weight(0);
        palletBasic.setPallet_usage(1);
        palletBasic.setPre_qty(0);
        palletBasic.setPalletized_qty(0);
        palletBasic.setPalletized_weight(0);
        palletBasic.setIs_pre_palletized(0);
        palletBasic.setIs_mixed(0);
        palletBasic.setIs_full(0);
        //⑦　工件间安全距离等于系统参数“实物托盘工件间安全距离”；
        int partInterval = Integer.parseInt(getParam("part_interval"));
        palletBasic.setPart_interval(partInterval);
        //⑧　托盘网格行数等于托盘宽/工件安全距离，向下取整；
        //Double width = palletType.getWidth();
        //Double length = palletType.getLength();
        palletBasic.setPallet_grid_rows(0);
        //⑨　托盘网格列数等于托盘长/工件安全距离，向下取整；
        palletBasic.setPallet_grid_columns(0);
        palletBasic.setStatus(-3);
        palletBasic.setEmpty_grid_rate(1);
        palletBasic.setIs_first_use(1);
        //14 　码盘策略等于1按型号码垛。  前面不是定义过了吗？
        palletBasic.setPallet_strategy(1);
        palletBasicService.save(palletBasic);
        //(14)	插入生产任务来料托盘信息，向生产任务来料托盘表插入数据。
        TaskSourcePallets taskSourcePallets = new TaskSourcePallets();
        taskSourcePallets.setSource_pallet_no(palletBasic.getPallet_no());
        taskSourcePallets.setSource_pallet_position_no(palletBasic.getPallet_position_id());
        taskSourcePallets.setSource_ccs_pallet_no(null);
        taskSourcePallets.setSource_pallet_status(-3);
        taskSourcePallets.setPreplan_status(0);
        taskSourcePallets.setTask_no(task_no);
        taskSourcePallets.setStation_no3(station_no3);
        taskSourcePallets.setStation_no2(station3.getParentId());
        taskSourcePalletsService.save(taskSourcePallets);
        //(15)	插入来料托盘预规划记录信息，向来料托盘预规划记录表插入数据。
        // 遍历变量“未规划的配盘合盘工件列表”（planedMatchingPartRealtimesList）插入来料托盘预规划记录表，“任务编号”为入参“生产任务实体”的生产任务编号。
        for (SourcePalletPreplan sourcePalletPreplan : sourcePalletPreplanList) {
            sourcePalletPreplanService.save(sourcePalletPreplan);
        }
        //如果变量“未规划来料托盘编号”（unPlanedSourcePalletNo）不为空
        if (StringUtils.isNotEmpty(unPlanedSourcePalletNo)) {
            //明任务下起初有执行中的来料托盘，更新“生产任务来料托盘表”预规划状态为1已规划
            taskSourcePalletsService.updateByUnPlanNo(unPlanedSourcePalletNo);

        }
        //(16)	调用“ATS向LES申请来料托盘清单”接口。
        log.debug(logService.formatMap("预规划下一个来料托盘方法中调用ATS向LES请求来料托盘清单方法",station3.getStationNoL1(),null,null));
        requestSourcePalletListService.requestSourcePalletList(task_no,station_no3,null);
    }

    /**
     * 6.4.1.	继续任务处理
     * @param taskTargetPallets 	生产任务目标托盘实体（必须）
     * @param tasks 	生产任务实体（必须）
     * @param station3 	原来执行任务的三级工位实体（必须）
     * @param existSingleGrab 	是否存在单抓（必须）
     * @param existDoubleGrab 	是否存在桁架双抓（必须）
     * @return 	是否能继续任务：boolean canContinueTask
     */
    public boolean processForContinueTask(TaskTargetPallets taskTargetPallets,Tasks tasks,Station station3,boolean existSingleGrab,boolean existDoubleGrab){

        /**
         * (1)分配任务继续执行的三级工位。
         */
        //继续执行任务的三级工位实体
        Station continueStation3 = null;
        //目标托盘关联的三级工位编号列表
        List<String> stationNo3s = null;
        //需要启动新任务的三级工位实体
//        Station newTaskStation3 = null;
        //空闲的三级工位集合
        Map<String,String> freeStation3Map = new HashMap<>();

        //获取空闲的三级工位-----start
        //获取所有相关的三级工位
        freeStation3Map.put(station3.getStationNo(),"0");
        String doubleTrussStationNosForFree = station3.getDoubleTrussStationNos();
        if (StringUtils.isNotEmpty(doubleTrussStationNosForFree)){
            String[] split = doubleTrussStationNosForFree.split(",");
            for (String station : split) {
                freeStation3Map.put(station,"0");
            }
        }
        String singleTrussStationNosForFree = station3.getSingleTrussStationNos();
        if (StringUtils.isNotEmpty(singleTrussStationNosForFree)){
            String[] split = singleTrussStationNosForFree.split(",");
            for (String station : split) {
                freeStation3Map.put(station,"0");
            }
        }
        Map<String, String> map = new HashMap<>();
        map.putAll(freeStation3Map);
        //判断三级工位是否存在任务，如果存在则移除
        for (Map.Entry<String, String> entry : map.entrySet()) {
            String stationNo = entry.getKey();
            boolean isExistTask = false;
            //先判断目标托盘的状态不等于2的数据，如果存在，说明存在正在实行中的任务
            List<TaskTargetPallets> taskTargetPalletsList = taskTargetPalletsService.queryByStationNo3AndStatus(stationNo, 2);
            if (taskTargetPalletsList != null && taskTargetPalletsList.size() > 0) {
                if (taskTargetPalletsList.size() != 1 || !taskTargetPalletsList.get(0).getTarget_pallet_no().equals(taskTargetPallets.getTarget_pallet_no())) {
                    isExistTask = true;
                }
            }
            //目标托盘状态判断完成后再判断是否存在已分配和执行中的任务，如果存在，说明存在正在实行中的任务
            if (!isExistTask) {
                Integer[] taskStatusArray = {0, 1};
                Tasks runTasks = receiveTaskService.findByStationNo3AndStatus(stationNo, Arrays.asList(taskStatusArray));
                if (runTasks != null && !runTasks.getTask_no().equals(tasks.getTask_no())) {
                    isExistTask = true;
                }
            }
            //如果存在正在实行中的任务,将三级工位和对应的关联三级工位从“空闲的三级工位集合”中移除
            if (isExistTask) {
                //从“空闲的三级工位集合”中移除关联的三级工位
                Station removeStation = receiveTaskService.getStationByNo(stationNo);
                String removeDoubleTrussStationNos = removeStation.getDoubleTrussStationNos();
                if (StringUtils.isNotEmpty(removeDoubleTrussStationNos)) {
                    String[] split = removeDoubleTrussStationNos.split(",");
                    for (String station : split) {
                        freeStation3Map.remove(station);
                    }
                }
                String removeSingleTrussStationNos = removeStation.getSingleTrussStationNos();
                if (StringUtils.isNotEmpty(removeSingleTrussStationNos)) {
                    String[] split = removeSingleTrussStationNos.split(",");
                    for (String station : split) {
                        freeStation3Map.remove(station);
                    }
                }
                //从“空闲的三级工位集合”中移除三级工位
                freeStation3Map.remove(stationNo);
            }
        }
        if (freeStation3Map == null || freeStation3Map.size() == 0){
            return false;
        }
        //获取空闲的三级工位-----end

        /**
         * 取得“目标托盘关联的三级工位编号列表”。
         * 从“工位托盘关系表”中查询“三级工位ID”（去重），
         * 查询条件：“托盘位置ID”为入参“生产任务目标托盘实体”的“目标托盘位置编号”、
         * “托盘位置状态”为“1已启用”、“是否子托盘”为“0否”、“是否备用工位”为“0否”。
         */
        stationNo3s = stationPalletRelationService.findStation3List(taskTargetPallets.getTarget_pallet_position_no());

        boolean isDoubleTruss = station3.getIsDoubleTruss();
        boolean isSingleTruss = station3.getIsSingleTruss();
        if(station3.getIsRobot()){
            isSingleTruss = true;
        }

        /**
         * 如果“原来执行任务的三级工位实体”的“是否双桁架”为true 并且入参“是否存在桁架双抓”为true，
         * 将“原来执行任务的三级工位实体”赋给变量“继续执行任务的三级工位实体”；
         */
        if (isDoubleTruss && existDoubleGrab && freeStation3Map.containsKey(station3.getStationNo())){
            continueStation3 = station3;
        }

        /**
         * 如果“原来执行任务的三级工位实体”的“是否单桁架”为true
         * 并且入参“是否存在单抓”为true，将“原来执行任务的三级工位实体”赋给变量“继续执行任务的三级工位实体”；
         */
        if (isSingleTruss && existSingleGrab && freeStation3Map.containsKey(station3.getStationNo())){
            continueStation3 = station3;
        }
        /**
         * 如果“原来执行任务的三级工位实体”的“是否双桁架”为true 并且入参“是否存在桁架双抓”为false，
         * 从该三级工位实体中取得“双桁架使用的单桁架工位编号”属性值（两个单桁架工位编号用逗号分隔）：
         * 遍历“双桁架使用的单桁架工位编号”属性值中每一个“单桁架工位编号”，如果当前“单桁架工位编号”在“目标托盘关联的三级工位编号列表”中，
         * 则通过“返回一个工位配盘参数”方法取得该单桁架工位实体，如果该工位实体不为空赋给变量“继续执行任务的三级工位实体”，退出当前遍历。
         */
        if(continueStation3 == null){
            if (isDoubleTruss && existSingleGrab){
                String singleTrussStationNos = station3.getSingleTrussStationNos();
                String[] split = singleTrussStationNos.split(",");
                for (String station : split) {
                    if (stationNo3s.contains(station) && freeStation3Map.containsKey(station)){
                        Station stationByNo3 = getStationByNo(station);
                        if (stationByNo3!=null){
                            continueStation3 = stationByNo3;
                            break;
                        }
                    }
                }
            }
        }

        /**
         * 如果“原来执行任务的三级工位实体”的“是否单桁架”为true 并且入参“是否存在单抓”为false，
         * 从该三级工位实体中取得“单桁架对应的双桁架工位编号”属性值（两个双桁架工位编号用逗号分隔），
         * 如果该属性值不为空：遍历“单桁架对应的双桁架工位编号”属性值中每一个“双桁架工位编号”，
         * 如果当前“双桁架工位编号”在“目标托盘关联的三级工位编号列表”中，
         * 则通过“返回一个工位配盘参数”方法取得该双桁架工位实体，如果该工位实体不为空赋给变量“继续执行任务的三级工位实体”，
         * 退出当前遍历。
         */
        if(continueStation3 == null){
            if (isSingleTruss && existDoubleGrab){
                String doubleTrussStationNos = station3.getDoubleTrussStationNos();
                if (StringUtils.isNotEmpty(doubleTrussStationNos)){
                    String[] split = doubleTrussStationNos.split(",");
                    for (String station : split) {
                        if (stationNo3s.contains(station) && freeStation3Map.containsKey(station)){
                            Station stationByNo3 = getStationByNo(station);
                            if (stationByNo3!=null){
                                continueStation3 = stationByNo3;
                                break;
                            }
                        }
                    }
                }
            }
        }

        /**
         * 如果变量“继续执行任务的三级工位实体”为空，返回false，结束处理。
         */
        if (continueStation3==null){
            return false;
        }

        /**
         * (2)调用方法“设置实时表分拣工件的三级工位”，入参传“生产任务实体”、“继续执行任务的三级工位实体”。
         * 如果方法返回值为“false设置失败”，返回true，结束处理。
         */
        if (!assignStation3ToParts(tasks, continueStation3)){
            return false;
        }
        /**
         * (3)准备目标托盘：
         * 将入参“生产任务目标托盘实体”中“三级工位编号”设置为“继续执行任务的三级工位实体”的“工位编号”属性值、
         * “目标托盘执行状态”设置为“0未执行（已就绪）”。
         * 根据入参“生产任务目标托盘实体”的ID，更新“生产任务目标托盘表”中“三级工位编号”为“继续执行任务的三级工位实体”的“工位编号”属性值、
         * “目标托盘执行状态”为“0未执行（已就绪）”。
         */
        taskTargetPallets.setStation_no3(continueStation3.getStationNo());
        taskTargetPallets.setTarget_pallet_status(0);
        taskTargetPalletsService.update(taskTargetPallets);
        //(5)	调用方法“准备目标托盘”，入参传“生产任务实体”、“三级工位实体”、变量“生产任务目标托盘实体”（null）。将方法返回值赋给变量“生产任务目标托盘实体”。
        log.debug(logService.formatMap("继续任务处理方法中调用准备目标托盘方法", continueStation3.getStationNoL1(),"", null));
        taskTargetPallets = schedueTaskService.prepareTargetPallet(tasks, continueStation3, taskTargetPallets);
        /**
         * (4)准备来料托盘：
         */
        //生产任务来料托盘实体
        TaskSourcePallets taskSourcePallet = null;
        /**
         * 调用方法“准备来料托盘”，入参传“生产任务实体”、“继续执行任务的三级工位实体”、“生产任务来料托盘实体”（null）。
         * 将方法返回值赋给变量“生产任务来料托盘实体”。
         */
        log.debug(logService.formatMap("继续任务处理方法中调用准备来料托盘方法", continueStation3.getStationNoL1(),"", null));
        taskSourcePallet = prepareSourcePallet(tasks,continueStation3,taskSourcePallet,null);
        /**
         * (5)开始分拣工件。
         * 如果入参“生产任务目标托盘实体”、变量“生产任务来料托盘实体”都不为空，
         * 调用方法“开始分拣工件”，入参传“生产任务实体”、“继续执行任务的三级工位实体”、
         * 入参“生产任务目标托盘实体”、变量“生产任务来料托盘实体”。
         */
        if (taskSourcePallet!=null&&taskTargetPallets!=null){
            log.debug(logService.formatMap("继续任务处理方法中调用启动开始分拣工件方法", continueStation3.getStationNoL1(),"", null));
            startSortingParts(tasks,continueStation3,taskTargetPallets,taskSourcePallet);
        }else if(taskSourcePallet!=null || taskTargetPallets!=null) {
            Tasks task = receiveTaskService.findByID(tasks.getId());
            task.setTask_status(0);
            receiveTaskService.save(task);
        }
        //为需要启动新任务的三级工位分配新任务
        if(isDoubleTruss && continueStation3.getIsSingleTruss()){
            launchNextTaskService.launchNextTask(continueStation3.getParentId(),new ArrayList<>());
        }

        /**
         * (6)新启一个线程异步调用“规划出空托盘位置”方法，该方法入参传“生产任务实体”、“继续执行任务的三级工位实体”。
         */
        final Tasks tasksFinal = tasks;
        final Station stationFinal = continueStation3;
        Thread thread = new Thread(()->{
            String msg = "【继续任务处理】调用【规划出空托盘位置】，pallet_type_id 为【"+null+"】";
            planEmptyPalletPosition(tasksFinal,stationFinal,null,msg);
        });
        thread.start();
        /**
         * (7)返回true。
         */
        return true;
        //return false;
    }

    /**
     * 6.4.2.1.	启动转运到当前工位任务
     * @param taskTargetPallets 	转运后生产任务目标托盘实体（必须）
     */
    public void processForTransportTask(TaskTargetPallets taskTargetPallets){

    }

    public long getLong(String str){
        long result = 0;
        char[] strChar = str.toCharArray();
        for(char c : strChar){
            result = result << 1;
            if(c == '1'){
                result |=1;
            }
        }
        return result;
    }
}
