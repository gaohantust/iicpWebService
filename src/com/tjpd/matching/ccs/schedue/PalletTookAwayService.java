package com.tjpd.matching.ccs.schedue;

import com.alibaba.fastjson.JSON;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallettransport.service.RequestPalletTransportService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.matching.pallettransportrecording.service.PalletTransportRecordingService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PalletTookAwayService extends CommonMethod {

    protected final static org.slf4j.Logger log= LoggerFactory.getLogger(PalletTookAwayService.class);
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private LaunchNextTaskService launchNextTaskService;
    @Autowired
    private RequestPalletTransportService requestPalletTransportService;
    @Autowired
    private PalletTransportRecordingService palletTransportRecordingService;

    /**
     * 收到已拉走托盘信号后处理
     * @param stationNo3Set
     */
    public void processAfterPalletTookAway(Set<String> stationNo3Set){
        String message = "";
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        String stationNo2 = null;
        /**
         * 如果入参“三级工位编号”为空，记录错误日志：“收到已拉走托盘信号后处理”调度失败，入参“三级工位编号”不能为空。结束处理。
         */
        if (stationNo3Set.isEmpty()){
            message = "【收到已拉走托盘信号后处理】调度失败，三级工位编号不能为空。";
            log.error(logService.format(message,"","",keyFieldsMap));
            return;
        }
        Station stationByNo = new Station();
        for(String stationNo3 : stationNo3Set){
            stationByNo = getStationByNo(stationNo3);
            stationNo2 = stationByNo.getParentId();
            String singleTrussStationNos = stationByNo.getSingleTrussStationNos();
            if (StringUtils.isNotEmpty(singleTrussStationNos)){
                String[] split = singleTrussStationNos.split(",");
                for (int i = 0; i < split.length; i++) {
                    stationNo3Set.add(split[i]);
                }
            }else{
                String doubleTrussStationNos = stationByNo.getDoubleTrussStationNos();
                if (StringUtils.isNotEmpty(doubleTrussStationNos)){
                    stationNo3Set.add(doubleTrussStationNos);
                }
            }
        }
        //尝试从缓存区或人工区转运目标托盘到当前工位
        tryTransportPallet(stationNo2);
        Tasks tasks = null;
        //“三级工位是否需要启动下一个任务”     是否需要启动下一个任务，true需要，false不需要。
        boolean station3IsNeedNextTask = false;
        boolean flag = true;

        for (String station3 : stationNo3Set) {
            stationByNo = getStationByNo(station3);
            String stationNo3 = stationByNo.getId();
            /**
             * (1)定义并实例化变量“三级工位任务执行情况Bean”Station3TaskExeStatusBean station3TaskExeStatusBean。
             */
            ArrayList<Station3TaskExeStatusBean> station3TaskExeStatusBeans = new ArrayList<>();
            Station3TaskExeStatusBean station3TaskExeStatusBean = new Station3TaskExeStatusBean();
            /**
             * (2)取得“三级工位实体”并赋给Bean对象。根据入参“三级工位编号”属性值，通过云缓存数据接口“返回一个工位的配置参数”方法取得“三级工位实体”，
             * 赋给变量“三级工位任务执行情况Bean”的“三级工位实体”属性。如果“三级工位实体”的“是否机器人”属性值为“true”并且“状态”不是“1已启用”，
             * 结束处理。如果“三级工位实体”的“是否单桁架”属性值为“true”并且“状态”不是“1已启用”，结束处理。
             */
            station3TaskExeStatusBean.setStation3(stationByNo);
            if (stationByNo.getIsRobot()&&stationByNo.getStatus()!=1){
                return;
            }
            if (stationByNo.getIsSingleTruss()&&stationByNo.getStatus()!=1){
                return;
            }
            /**
             * (3)如果“三级工位实体”的“双桁架使用的单桁架工位编号”属性值不为空，将该属性值赋给变量“三级工位任务执行情况Bean”
             * 的“桁架对应的三级工位编号”属性。如果“三级工位实体”的“单桁架对应的双桁架工位编号”属性值不为空，将该属性值赋
             * 给变量“三级工位任务执行情况Bean”的“桁架对应的三级工位编号”属性。
             */
            String singleTrussStationNo = stationByNo.getSingleTrussStationNos();
            if (StringUtils.isNotEmpty(singleTrussStationNo)){
                station3TaskExeStatusBean.setStation3NoRelatedToTruss(singleTrussStationNo);
            }
            String doubleTrussStationNo = stationByNo.getDoubleTrussStationNos();
            if (StringUtils.isNotEmpty(doubleTrussStationNo)){
                station3TaskExeStatusBean.setStation3NoRelatedToTruss(doubleTrussStationNo);
            }
            /**
             * (4)取得执行中“生产任务实体”并赋给Bean对象。
             */
            /**
             * ①　取得执行中的“生产任务实体”：从“生产任务表”中查询“生产任务实体”，查询条件：三级工位编号为入参“三级工位编号”，“任务状态”为“1执行中”。
             */
            tasks = receiveTaskService.findByStationNo3AndStatus(stationNo3, 1);
            if (tasks==null){
                tasks = receiveTaskService.findByStationNo3AndStatus(stationNo3, 0);
            }
            if (tasks==null){
                continue;
            }
            /**
             * ②　将变量“三级工位任务执行情况Bean”的“生产任务实体”属性值设置为该“生产任务实体”。
             */
            station3TaskExeStatusBean.setTask(tasks);
            /**
             * (5)取得“生产任务目标托盘实体列表”并赋给Bean对象。如果执行中的“生产任务实体”不为空：
             */
            if (tasks!=null){
                /**
                 * ①　取得“生产任务目标托盘实体列表”。从“生产任务目标托盘表”中查询数据，
                 * 查询条件：“任务编号”为“生产任务实体”的“任务编号”属性值，“三级工位编号”为入参“三级工位编号”，“执行状态”不等于2已完成。
                 */
                List<TaskTargetPallets> taskTargetPallets = taskTargetPalletsService.queryByTaskNoAndStation3NoAndStatusNotTo2(tasks.getTask_no(), stationNo3);
                /**
                 * ②　如果“生产任务目标托盘实体列表”中存在数据，将该列表赋给变量“三级工位任务执行情况Bean”的“生产任务目标托盘实体列表”属性。
                 */
                if (taskTargetPallets!=null&&taskTargetPallets.size()>0){
                    station3TaskExeStatusBean.setTaskTargetPalletsList(taskTargetPallets);
                }
            }
            /**
             * (6)取得“生产任务来料托盘实体列表”并赋给Bean对象。如果执行中的“生产任务实体”不为空：
             */
            if (tasks!=null){
                /**
                 * ①　取得“生产任务来料托盘实体列表”。从“生产任务来料托盘表”中查询数据，
                 * 查询条件：“任务编号”为“生产任务实体”的“任务编号”属性值，“三级工位编号”为入参“三级工位编号”。
                 */
                List<TaskSourcePallets> taskSourcePallets = taskSourcePalletsService.queryByTaskNoAndStationNo3(tasks.getTask_no(), stationNo3);
                /**
                 * ②　如果“生产任务来料托盘实体列表”中存在数据，将该列表赋给变量“三级工位任务执行情况Bean”的“生产任务来料托盘实体列表”属性。
                 */
                if (taskSourcePallets!=null&&taskSourcePallets.size()>0){
                    station3TaskExeStatusBean.setTaskSourcePalletsList(taskSourcePallets);
                }
            }
            //继续执行被中断的任务
            int continueToPerformInterruptedTasks = continueToPerformInterruptedTasks(station3TaskExeStatusBean, station3IsNeedNextTask);
            if (continueToPerformInterruptedTasks==2){
                continue;
            }else{
                flag = false;
            }
        }
        if (flag){
            return;
        }

        //TODO 准备启动下一个任务
        /**
         * 如果变量“当前三级工位是否需要启动下一个任务”为false，结束处理。
         */
        if (!station3IsNeedNextTask){
            return;
        }
        //尝试从缓存区或人工区转运目标托盘到当前工位
//        tryTransportPallet(stationNo2);
        //定义变量“三级工位编号列表”
        List<String> station3Nos = new ArrayList<>();
        /**
         * 如果变量“三级工位实体”的“是否机器人”属性值为true，将该实体的“工位编号”属性值添加到变量“三级工位编号列表”中。
         */
//        if (stationByNo.getIsRobot()){
//            station3Nos.add(stationByNo.getId());
//        }
        /**
         * 调用“启动下一个任务”方法，入参传变量“三级工位实体”的“上级工位ID”、变量“三级工位编号列表”。
         */
        log.debug(logService.formatMap("收到已拉走托盘信号后处理方法中调用启动下一个任务方法",stationByNo.getStationNoL1(),null,null));
        launchNextTaskService.launchNextTask(stationByNo.getParentId(),station3Nos);
    }

    /**
     * 6.6.4.继续执行被中断的任务   1启动下一个任务   2结束处理
     */
    public int continueToPerformInterruptedTasks(Station3TaskExeStatusBean station3TaskExeStatusBean,boolean station3IsNeedNextTask){

        //“是否需要准备目标托盘”
        boolean needPrepareTargetPallet = false;
        //“是否需要准备来料托盘”
        boolean needPrepareSourcePallet = false;
        //“生产任务目标托盘实体”
        TaskTargetPallets taskTargetPallets = null;
        //“生产任务来料托盘实体”
        TaskSourcePallets taskSourcePallets = null;
        /**
         * 2.初始化变量“三级工位是否需要启动下一个任务”为true。
         */
        station3IsNeedNextTask = true;
        /**
         * 3.如果“当前三级工位实体”的状态不为1已启用，结束“继续执行被中断的任务”的处理，继续执行“准备启动下一个任务”。
         */
        Station station3 = station3TaskExeStatusBean.getStation3();
        if (station3.getStatus()!=1){
            return 1;
        }
        /**
         * 4.没有执行中的任务，结束“继续执行被中断的任务”的处理，继续执行“准备启动下一个任务”。如果“当前生产任务实体”不为空，执行以下步骤：
         */
        Tasks task = station3TaskExeStatusBean.getTask();
        if (task==null){
            return 1;
        }
        /**
         *5.有执行中目标盘、有执行中来料盘，说明当前三级工位正在执行任务，
         * 如果存在-3可申请的来料托盘，调用“预规划下一个来料托盘”方法，结束处理。
         * 如果“当前生产任务目标托盘实体列表”和“当前生产任务来料托盘实体列表”中都存在“执行状态”为“1执行中”的记录，
         * 说明当前三级工位正在执行任务，结束整个调度处理。
         */
        boolean flagSourcePallets = false;
        boolean flagTargetPallets = false;
        List<TaskSourcePallets> taskSourcePalletsList = station3TaskExeStatusBean.getTaskSourcePalletsList();
        if(taskSourcePalletsList != null && taskSourcePalletsList.size() > 0){
            for (TaskSourcePallets sourcePallets : taskSourcePalletsList) {
                Integer source_pallet_status = sourcePallets.getSource_pallet_status();
                if (source_pallet_status==1){
                    flagSourcePallets=true;
                }else if (source_pallet_status==-3){
                    log.debug(logService.formatMap("继续执行被中断的任务方法中调用预规划下一个来料托盘方法",station3.getStationNoL1(),null,null));
                    schedueTaskService.planNextSourcePallet(task, station3,"");
                }
            }
        }

        List<TaskTargetPallets> taskTargetPalletsList = station3TaskExeStatusBean.getTaskTargetPalletsList();
        if(taskTargetPalletsList != null && taskTargetPalletsList.size() > 0){
            for (TaskTargetPallets targetPallets : taskTargetPalletsList) {
                Integer target_pallet_status = targetPallets.getTarget_pallet_status();
                if (target_pallet_status==1){
                    flagTargetPallets=true;
                }
            }
        }

        if (flagSourcePallets&&flagTargetPallets){
            return 2;
        }
        /**
         * 6.有执行中目标盘、没有任何状态的来料托盘，需要准备来料托盘。
         * 如果“当前生产任务目标托盘实体列表”存在“执行状态”为“1执行中”的记录，但“生产任务来料托盘实体列表”为空或没有记录，
         * 则说明任务中断，需要准备来料托盘继续执行任务：
         * ①　将变量“三级工位是否需要启动下一个任务”设为“false”；
         * ②　将变量“是否需要准备来料托盘”设为true；
         */
        if (flagTargetPallets&&(taskSourcePalletsList==null||taskSourcePalletsList.size()==0)){
            station3IsNeedNextTask = false;
            needPrepareSourcePallet = true;
        }
        /**
         * 7.有执行中来料盘、没有任何状态的目标托盘，需要准备目标托盘。
         * 如果“当前生产任务来料托盘实体列表”中存在“执行状态”为“1执行中”的记录，
         * 但“当前生产任务目标托盘实体列表”为空或没有记录，则说明任务中断，需要准备目标托盘继续执行任务：
         * ①　将变量“三级工位是否需要启动下一个任务”设为“false”；
         * ②　将变量“是否需要准备目标托盘”设为true；
         */
        if (flagSourcePallets&&(taskTargetPalletsList==null||taskTargetPalletsList.size()==0)){
            station3IsNeedNextTask = false;
            needPrepareTargetPallet = true;
        }
        /**
         * 8.没有任何状态的目标盘、没有任何状态的来料盘，都需要准备。
         * 如果“当前生产任务来料托盘实体列表”和“当前生产任务目标托盘实体列表”中都为空或都没有记录
         * ，则说明任务中断，需要准备来料盘和目标盘继续执行任务：
         * ①　将变量“三级工位是否需要启动下一个任务”设为“false”；
         * ②　将变量“是否需要准备目标托盘”设为true；
         * ③　将变量“是否需要准备来料托盘”设为true；
         */
        if (taskSourcePalletsList==null||taskSourcePalletsList.size()==0){
            station3IsNeedNextTask = false;
            needPrepareSourcePallet = true;
        }
        if (taskTargetPalletsList==null||taskTargetPalletsList.size()==0){
            station3IsNeedNextTask = false;
            needPrepareTargetPallet = true;
        }
        /**
         * 9.如果变量“是否需要准备目标托盘”为true，调用方法“准备目标托盘”，
         * 入参传：“当前生产任务实体”、“当前三级工位实体”、变量“生产任务目标托盘实体”。将方法返回值赋给变量“生产任务目标托盘实体”。
         */
        if (needPrepareTargetPallet){
            //准备目标托盘
            log.debug(logService.formatMap("继续执行被中断的任务方法中调用准备目标托盘方法", station3.getStationNoL1(),"", null));
            taskTargetPallets = schedueTaskService.prepareTargetPallet(task, station3, taskTargetPallets);
        }
        /**
         * 10.如果变量“是否需要准备来料托盘”为true，调用方法“准备来料托盘”，
         * 入参传：“当前生产任务实体”、“当前三级工位实体”、变量“生产任务来料托盘实体”。将方法返回值赋给变量“生产任务来料托盘实体”。
         */
        if (needPrepareSourcePallet){
            //准备来料托盘
            log.debug(logService.formatMap("继续执行被中断的任务方法中调用准备来料托盘方法方法", station3.getStationNoL1(),"", null));
            taskSourcePallets = schedueTaskService.prepareSourcePallet(task, station3, taskSourcePallets,null);
        }
        /**
         * 11.启动开始分拣工件。如果变量“生产任务目标托盘实体”和变量“生产任务来料托盘实体”都不为空，调用方法“启动开始分拣工件”，
         * 入参传：“当前生产任务实体”、“当前三级工位实体”、变量“生产任务目标托盘实体”、变量“生产任务来料托盘实体”。
         */
        if (!(taskSourcePalletsList==null||taskSourcePalletsList.size()==0)&&!(taskTargetPalletsList==null||taskTargetPalletsList.size()==0)){
            log.debug(logService.formatMap("继续执行被中断的任务方法中调用启动启动开始分拣工件方法", station3.getStationNoL1(),"", null));
            schedueTaskService.startSortingParts(task,station3,taskTargetPallets,taskSourcePallets);
        }
        /**
         * 12.新启一个线程异步调用“规划出空托盘位置”方法，该方法入参传：“当前生产任务实体”、“当前三级工位实体”。
         */
        final Tasks tasksFinal = task;
        final Station stationFinal = station3;
        Thread thread = new Thread(()->{
            String msg = "【继续执行被中断的任务】调用【规划出空托盘位置】，pallet_type_id 为【"+null+"】";
            schedueTaskService.planEmptyPalletPosition(tasksFinal,stationFinal,null,msg);
        });
        thread.start();
        return 2;
    }

    /**
     * 6.6.5.尝试从缓存区或人工区转运目标托盘到当前工位
     * */
    private int tryTransportPallet(String stationNo2){
        //1.如果变量“当前三级工位是否需要启动下一个任务”为false不需要 ，结束处理。//在方法外进行判断
        //2.声明变量“二级工位编号”并赋值为入参“三级工位实体”的“上级工位ID”属性值。//不需要再次声明，入参即为二级工位编号
        if(StringUtils.isEmpty(stationNo2)){
            return -1;
        }
        Station station2 = receiveTaskService.getStationByNo(stationNo2);
        //3.取得可以转运到当前工位的“托盘转运记录列表”。
        // 从“托盘转运记录表”查询数据，
        // 查询条件：“托盘用途”为“2目标托盘”、“托盘转运状态”在“1等待转运到缓存区 、2缓存区转运中 、7需人工工位转运到目标工位”范围内、“转入二级工位编号”为变量“二级工位编号”，
        // 排序规则：按“创建时间”正序排序。
        List<PalletTransportRecording> palletTransportRecordingList = palletTransportRecordingService.findByStationNo2(stationNo2);

        //4.如果“托盘转运记录列表”中没有数据，结束处理。
        if(palletTransportRecordingList == null || palletTransportRecordingList.size() == 0){
            return -2;
        }
        //5.对可以转运到当前二级工位的托盘转运记录申请托盘转运。
        // 遍历“托盘转运记录列表”，对于每一条“托盘转运记录”：
        Thread thread = new Thread(() -> {
            for (PalletTransportRecording ptr : palletTransportRecordingList) {
                //(1)取得“生产任务实体”。从“生产任务表”中查询数据，查询条件：主键ID为当前“托盘转运记录”的“任务编号”。
                Tasks tasks = receiveTaskService.findByField("task_no", ptr.getTask_no());
                //(2)定义变量“转运类型”int transportType = 0。
                int transportType = 0;
                //(3)给变量“转运类型”赋值。
                //如果当前“托盘转运记录”的“托盘转运状态”为“1等待转运到缓存区”，则“转运类型”赋值为“6目标托盘取消转运到缓存区尝试转运到目标工位”。
                //如果当前“托盘转运记录”的“托盘转运状态”为“2缓存区转运中”，则“转运类型”赋值为“4目标托盘从缓存区转运到配盘合盘区”。
                //如果当前“托盘转运记录”的“托盘转运状态”为“7需人工工位转运到目标工位”，“转运类型”为“5目标托盘从人工区转运到配盘合盘区”。
                switch (ptr.getStatus()) {
                    case 1:
                        transportType = 6;
                        break;
                    case 2:
                        transportType = 4;
                        break;
                    case 7:
                        transportType = 5;
                        break;
                }
                if (transportType == 0) {
                    continue;
                }
                //(4)根据变量“转运类型”、“生产任务实体”、当前“托盘转运记录”的“托盘中控编号”、当前“托盘转运记录”，调用“ATS向LES申请托盘转运”接口方法。
                int finalTransportType = transportType;
                log.debug(logService.formatMap("【收到托盘已拉走信号后处理】-【尝试从缓存区或人工区转运目标托盘到当前工位】-【调用ATS向LES申请托盘转运】", station2.getStationNoL1(), "", null));
                requestPalletTransportService.reqPalletTransport(finalTransportType, tasks, ptr.getCcs_pallet_no(), ptr);
            }
        });
        thread.start();
        return 0;
    }
}
