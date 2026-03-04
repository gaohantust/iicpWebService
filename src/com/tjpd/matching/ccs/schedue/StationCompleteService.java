package com.tjpd.matching.ccs.schedue;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.ReportSourcePalletUsageService;
import com.tjpd.matching.ccs.pallet.RequestTakeAwayPalletService;
import com.tjpd.matching.ccs.pallettransport.service.RequestPalletTransportService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.sourcepalletpreplan.service.SourcePalletPreplanService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class StationCompleteService extends CommonMethod {


    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StationCompleteService.class);
    private final LogService logService = new LogService();

    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private SourcePalletPreplanService sourcePalletPreplanService;
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private RequestTakeAwayPalletService requestTakeAwayPalletService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private LaunchNextTaskService launchNextTaskService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private ReportSourcePalletUsageService reportSourcePalletUsageService;
    @Autowired
    private RequestPalletTransportService requestPalletTransportService;

    /**
     * 6.4.	配盘合盘工位完成后处理
     * @param taskTargetPallets	生产任务目标托盘实体（必须）
     */
    public void processAfterStationComplete(TaskTargetPallets taskTargetPallets){
        String message = "";
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        /**
         * 一、验证入参
         * 如果入参“生产任务目标托盘实体”为空，记录错误日志：“配盘合盘工位完成后处理”调度失败，入参“生产任务目标托盘实体”不能为空。结束处理。
         */
        if (taskTargetPallets==null){
            message = "【配盘合盘工位完成后处理】调度失败，生产任务目标托盘实体不能为空。";
            log.error(logService.format(message,"","",keyFieldsMap));
            return;
        }
        /**
         * 二、解绑任务不再使用的来料托盘
         */
        /**
         * (1)获取可申请状态的生产任务来料托盘实体taskSourcePallet，通过“生产任务来料托盘表”查询，
         * 查询条件：任务编号”为“生产任务目标托盘实体”的“任务编号”属性值，
         * “三级工位编号”为“生产任务目标托盘实体”的“三级工位编号”属性值，执行状态为-3可申请。
         */
        List<TaskSourcePallets> taskSourcePallets = taskSourcePalletsService.queryByTaskNoAndStationNoAndStatus(taskTargetPallets.getTask_no(), taskTargetPallets.getStation_no3(), -3);

        /**
         * 如果可申请状态的生产任务来料托盘实体不为空：
         * 根据“可申请状态的生产任务来料托盘实体”的“托盘编号”删除“托盘基础信息表”对应数据。
         * 根据“可申请状态的生产任务来料托盘实体”的“任务编号”删除“来料托盘预规划表”对应数据。
         * 根据“可申请状态的生产任务来料托盘实体”的“id”删除“生产任务来料托盘表”对应数据。
         */
        for (TaskSourcePallets taskSourcePallet : taskSourcePallets) {
            palletBasicService.delete(taskSourcePallet.getSource_pallet_no());
            sourcePalletPreplanService.deleteByTaskNo(taskSourcePallet.getTask_no());
            taskSourcePalletsService.delete(taskSourcePallet.getId());
        }
        /**
         * (2)更新“生产任务来料托盘表”的“任务编号”和“目标托盘编号”为空，更新条件：
         * 任务编号”为“生产任务目标托盘实体”的“任务编号”属性值，
         * “三级工位编号”为“生产任务目标托盘实体”的“三级工位编号”属性值，
         * 执行状态为-2已呼叫或者0已就绪。
         */
        taskSourcePalletsService.updateTaskNoAndTargetPalletEmpty(taskTargetPallets.getTask_no(),taskTargetPallets.getStation_no3());

        //(3)更新来料托盘工件型号详情表。
        TaskSourcePallets completedSourcePallet = taskSourcePalletsService.queryByStationAndStatus(taskTargetPallets.getStation_no3(),1);
        if(completedSourcePallet != null){
            //①　取得“来料托盘工件型号上一次工件总数量列表” List<Map<String, Object>。
            List<Map<String, Object>> lastListCount = sourcePalletPartModelDetailService.getPartModelAndTotal(completedSourcePallet.getSource_pallet_no());
            //②　取得当前任务、当前工位、当前来料托盘“码盘成功的工件型号数量集合”Map<String//工件型号,  Integer//工件数量>。
            Map<String, Integer> succMatchingCountMap = new HashMap<>();
            List<Map<String, Object>> succCountListMap = matchingPartRealtimesService.getMarchSuccCount(completedSourcePallet.getTask_no(),
                    completedSourcePallet.getStation_no3(), completedSourcePallet.getSource_pallet_no(), 5,"0");
            if (succCountListMap != null && succCountListMap.size() > 0) {
                for (Map<String, Object> map : succCountListMap) {
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    if (partModel.contains("$$")){
                        partModel = partModel.split("\\$\\$")[0];
                    }
                    if (succMatchingCountMap.get(partModel)==null){
                        succMatchingCountMap.put(partModel, StringUtils.getIntegerValue(map.get("successqty")));
                    }else{
                        Integer integer = succMatchingCountMap.get(partModel);
                        succMatchingCountMap.put(partModel, StringUtils.getIntegerValue(map.get("successqty"))+integer);
                    }
                }
            }
            //③更新“来料托盘工件型号详情表”的“上一次工件总数量”
            if (null != lastListCount && null != succMatchingCountMap) {
                for (Map<String, Object> map : lastListCount) {
                    String part_model = StringUtils.getStringValue(map.get("part_model"));
                    int last_palletized_qty = StringUtils.getIntegerValue(map.get("last_palletized_qty"));
                    //C.从“码盘成功的工件型号数量集合”中根据“当前工件型号”，取得相应的“工件型号码盘成功数量”value值。
                    Integer succQty = StringUtils.getIntegerValue(succMatchingCountMap.get(part_model));//工件型号码盘成功数量 value
                    //D.“新的上一次工件总数量” = “上一次工件总数量” - “工件型号码盘成功数量”。
                    int newLastCount = last_palletized_qty - succQty;
                    //更新“来料托盘工件型号详情表”的“上一次工件总数量”为“新的上一次工件总数量”
                    sourcePalletPartModelDetailService.updateLastPalletizedQty(completedSourcePallet.getSource_pallet_no(), part_model,newLastCount);
                }
            }
            matchingPartRealtimesService.updateIsUsedByTaskNoAndSourcePalletNo(completedSourcePallet.getTask_no(),completedSourcePallet.getSource_pallet_no(),"0","1");
            /**
             * 20240205
             * 向LES上报来料托盘使用情况。根据入参“已分拣完成的生产任务来料托盘实体”，新启一个线程异步调用接口方法“ATS向LES上报来料托盘使用情况”。
             */
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        reportSourcePalletUsageService.reportSourcePalletUsage(completedSourcePallet);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
            }).start();
        }

        /**
         * (3)更新“生产任务来料托盘表”的“任务编号”和“目标托盘编号”为空，执行状态为0已就绪，
         * 更新条件：任务编号”为“生产任务目标托盘实体”的“任务编号”属性值，
         * “三级工位编号”为“生产任务目标托盘实体”的“三级工位编号”属性值，
         * 执行状态为1执行中。
         */
        taskSourcePalletsService.updateTaskNoAndTargetPalletEmptyAndStatusInitial(taskTargetPallets.getTask_no(),taskTargetPallets.getStation_no3());
        //强制结束的任务，没有执行“任务完成更新数据”方法，目标托盘状态仍为执行中，影响后续分配可继续任务，将任务状态修改为已完成
        taskTargetPalletsService.updTasks(taskTargetPallets.getTask_no(), "1");
        /**
         * 三、继续任务处理。
         * 1.判断是否能继续任务。
         */
        //原来执行任务的三级工位实体
        Station station3 = getStationByNo(taskTargetPallets.getStation_no3());;
        //是否能继续任务
        Boolean canContinueTask = isCanContinueTask(taskTargetPallets);
        if(canContinueTask == null){//不能有false false只是不能继续任务了，还要执行下一个任务
            return;
        }

        if(canContinueTask == false){
            List<TaskTargetPallets> taskTargetPalletsList = taskTargetPalletsService.findListByField("station_no2",taskTargetPallets.getStation_no2());
            if(taskTargetPalletsList != null && taskTargetPalletsList.size() > 0){
                for(TaskTargetPallets ttp : taskTargetPalletsList){
                    if (ttp.getTarget_pallet_status()==1 || ttp.getId().equals(taskTargetPallets.getId())) {
                        //如果二级工位获取的目标托盘不在完成工位对应的单桁架或者双桁架内，不需要这里继续任务
                        //如果目标托盘的状态为执行中，不需要这里继续任务
                        //如果目标托盘为当前完成的目标托盘，已经在上面判断是否能够继续任务，不需要这里再判断是否继续任务
                        continue;
                    }
                    canContinueTask = isCanContinueTask(ttp);
                    if(canContinueTask == true){
                        break;
                    }
                }
            }
        }
        if(canContinueTask == null){
            return;
        }

        /**
         * 四、前二级工位不能继续任务，启动下一个任务处理。
         * (9)如果不能继续任务（变量“是否能继续任务”为“false”）：
         * 定义变量“三级工位编号列表” List<String> station3Nos = null；
         * 如果变量“原来执行任务的三级工位实体”的“是否机器人”属性值为true，将该实体的“工位编号”属性值添加到变量“三级工位编号列表”中。
         * 调用“启动下一个任务”方法，入参传变量“原来执行任务的三级工位实体”的“上级工位ID”、变量“三级工位编号列表”。
         */
        if (!canContinueTask){
            String singleTrussStationNos = station3.getSingleTrussStationNos();
            List<String> station3Nos = new ArrayList<>();
            if(station3.getIsDoubleTruss()){
                if(StringUtils.isNotEmpty(singleTrussStationNos)){
                    String[] singleTrussStationNosArray = singleTrussStationNos.split(",");
                    for(String s : singleTrussStationNosArray){
                        log.debug(logService.formatMap("配盘合盘工位完成后处理方法中调用启动下一个任务方法",station3.getStationNoL1(),null,null));
                        launchNextTaskService.launchNextTask(station3.getParentId(),station3Nos);
                    }
                }else{
                    log.debug(logService.formatMap("配盘合盘工位完成后处理方法中调用启动下一个任务方法",station3.getStationNoL1(),null,null));
                    launchNextTaskService.launchNextTask(station3.getParentId(),station3Nos);
                }
            }else{
                if (station3.getIsRobot()){
                    station3Nos.add(station3.getId());
                }
                log.debug(logService.formatMap("配盘合盘工位完成后处理方法中调用启动下一个任务方法",station3.getStationNoL1(),null,null));
                launchNextTaskService.launchNextTask(station3.getParentId(),station3Nos);
            }
        }
    }

    public Boolean isCanContinueTask(TaskTargetPallets taskTargetPallets){
        String message = "";
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        /**
         * 三、继续任务处理。
         * 1.判断是否能继续任务。
         */
        //生产任务实体
        Tasks task = null;
        //原来执行任务的三级工位实体
        Station station3 = null;
        //是否存在单抓
        boolean existSingleGrab = false;
        //是否存在桁架双抓
        boolean existDoubleGrab = false;
        //是否能继续任务
        boolean canContinueTask = false;
        /**
         * (2)取得“生产任务实体”：
         * 根据入参“生产任务目标托盘实体”的“任务编号”属性，从“生产任务表”查询数据。
         * 如果查询结果为空，记录错误日志：“配盘合盘工位完成后处理”调度失败，生产任务不存在。结束处理。
         * 如果查询结果不为空，将查询结果中记录赋给变量“生产任务实体”。
         */
        task = taskService.findByID(taskTargetPallets.getTask_no());
        if (task==null){
            message = "【配盘合盘工位完成后处理】调度失败，生产任务不存在。";
            log.error(logService.format(message,"","",keyFieldsMap));
            return null;
        }
        /**
         * (3)取得“原来执行任务的三级工位实体”：
         * 根据入参“生产任务目标托盘实体”的“三级工位编号”属性，调用云缓存数据接口“返回一个工位的配置参数”方法查询“三级工位实体”。
         * 如果查询结果不为空，将查询结果中记录赋给变量“原来执行任务的三级工位实体”。
         * 如果查询结果为空，记录错误日志：“配盘合盘工位完成后处理”调度失败，原来执行任务的三级工位不存在。结束处理。
         */
        station3 = getStationByNo(taskTargetPallets.getStation_no3());
        if (station3==null){
            message = "【配盘合盘工位完成后处理】调度失败，原来执行任务的三级工位不存在。";
            log.error(logService.format(message,"","",keyFieldsMap));
            return null;
        }
        /**
         * (4)如果变量“生产任务实体”的“状态”属性值≥3（已完成任务）：
         * 任务已完成，不能继续任务，拉走目标托盘处理。
         * 根据入参“生产任务目标托盘实体”的“目标托盘编号”属性值和变量“生产任务实体”，新启一个线程调用“ATS向LES申请拉走托盘”接口方法。
         */
        PalletBasic palletBasic = palletBasicService.findByID(taskTargetPallets.getTarget_pallet_no());
        final Tasks tasks = task;
        String stationNoL1 = station3.getStationNoL1();
        Integer status = palletBasic.getStatus();
        if (task.getTask_status()>=3){
            if (status !=8){
                Thread thread = new Thread(()->{
                    log.debug(logService.formatMap("配盘合盘工位完成后处理方法中调用ATS向LES申请拉走托盘方法", stationNoL1,"", null));
                    requestTakeAwayPalletService.requestTakeAwayPallet(taskTargetPallets.getTarget_pallet_no(), tasks);
                });
                thread.start();
            }
            return false;
        }else {
            /**
             * (5)如果变量“生产任务实体”的“状态”属性值＜3（未完成任务）：
             * ①　取得任务在当前一级工位需分拣工件“抓取工件类型列表”。
             * 从“配盘合盘工件实时表”中按“层号”（配盘任务都为0）、“抓取工件类型”分组查询“层号”、“抓取工件类型”。
             * 查询条件：“任务编号”为变量“生产任务实体”的“任务编号”属性值，
             * “工件尺寸类型编号”在变量“原来执行任务的三级工位实体”的“可配盘合盘工件尺寸类型”属性值范围内，
             * “码盘状态”不为“5分拣（码盘）成功”。having条件：层号 = min（层号）。排序规则：按“抓取工件类型”倒序排序。
             */
            List<Map<String, Object>> partsSizeListMap = matchingPartRealtimesService.getPartsSizeListMap(task.getTask_no(), station3.getPartSizeTypeNos(), 5);
            /**
             * ②　如果“抓取工件类型列表”中存在数据：
             * 遍历“抓取工件类型列表”，如果当前“抓取工件类型”为“1单抓”，将变量“是否存在单抓”设为true；
             * 如果当前“抓取工件类型”为“2桁架双抓”，将变量“是否存在桁架双抓”设为true。
             * 将变量“是否能继续任务”设为“true”。
             */
            if (partsSizeListMap!=null&&partsSizeListMap.size()>0){
                for(Map<String, Object> map : partsSizeListMap){
                    Integer grab_type = StringUtils.getIntegerValue(map.get("grab_type"));
                    if (grab_type==1){
                        existSingleGrab = true;
                    }else if (grab_type==2){
                        existDoubleGrab = true;
                    }
                }
                canContinueTask = true;
            }
            /**
             * ③　如果变量“是否能继续任务”为“true”：
             * 表明任务未完成，能在当前工位继续任务，继续任务处理，调用方法“继续任务处理”。将方法返回值赋给变量“是否能继续任务”。
             */
            if (canContinueTask){
                log.debug(logService.formatMap("配盘合盘工位完成后处理方法中调用继续任务处理方法", stationNoL1,"", null));
                return schedueTaskService.processForContinueTask(taskTargetPallets, task, station3, existSingleGrab, existDoubleGrab);
//                if (!boo&&station3.getIsDoubleTruss()){
//                    //查询双桁架工位下的单桁架工位，循环判断单桁架是否能执行
//                    String[] singleTrussStationNos = station3.getSingleTrussStationNos().split(",");
//                    for (String singleTrussStationNo : singleTrussStationNos) {
//                        Station stationByNo = getStationByNo(singleTrussStationNo);
//                        boo = schedueTaskService.processForContinueTask(taskTargetPallets, task, stationByNo, existSingleGrab, existDoubleGrab);
//                        if (boo==true){
//                            return true;
//                        }
//                    }
//                    return false;
//                }
//                 canContinueTask;
            }
            /**
             * ④　如果变量“是否能继续任务”为“false”：
             *  表明任务未完成，不能在当前工位继续任务，转运目标托盘，新启一个线程异步调用“托盘转运”公共方法。
             */
            if (!canContinueTask){
                //表明任务未完成，不能在当前工位继续任务，需要转运目标托盘：新启一个线程异步调用“目标托盘转运”公共方法“ATS向LES申请托盘转运”接口方法，接口方法入参：
                //转运类型：1目标托盘从当前配盘合盘区转运到下一个配盘合盘区
                //生产任务实体：前面取得的“生产任务实体”
                //目标托盘中控编号：入参“生产任务目标托盘实体”的“目标托盘中控编号”属性值
                //托盘转运记录实体：null。
                Tasks finalTask = task;
                Thread thread = new Thread(()->{
                    log.debug(logService.formatMap("配盘合盘工位完成后处理方法中调用ATS向LES申请托盘转运", stationNoL1,"", null));
                    requestPalletTransportService.reqPalletTransport(1, finalTask,taskTargetPallets.getTarget_ccs_pallet_no(),null);
                });
                thread.start();
            }
        }
        return null;
    }
}
