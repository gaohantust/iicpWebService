package com.tjpd.matching.ccs.schedue;

import com.sun.org.apache.bcel.internal.generic.IF_ACMPEQ;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.persistence.Transient;
import java.util.HashMap;

/**
 * @author hanyubao
 */
@Service
public class ReceiveNewTaskService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveNewTaskService.class);
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private SchedueTaskService schedueTaskService;

    /**
     * 6.1.	收到新任务后处理
     * @param task
     */
    public void processAfterReceiveNewTask(Tasks task){
        String logStationNo = "XTJK";
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        //(1)	验证入参。
        if (task == null){
            log.error(logService.formatMap("收到任务后处理”调度失败，入参“生产任务实体”不能为空。",logStationNo,null,keyFieldsMap));
            return;
        }
        String station_no3 = task.getStation_no3();
        Station station3 = stationService.getStationByNo(station_no3);
        if (station3 !=null){
            logStationNo = station3.getStationNoL1();
        }else{
            String station_no2 = task.getStation_no();
            if(StringUtils.isNotEmpty(station_no2)){
                Station station2 = stationService.getStationByNo(station_no2);
                if(station2 != null){
                    logStationNo = station2.getStationNoL1();
                }
            }
        }
        int task_status = task.getTask_status();
        if (!(task_status == -1 || task_status == 0 || task_status == 2)){
            log.error(logService.formatMap("生产任务状态不是已下发，“收到新任务后处理”调度不能执行。",logStationNo,null,keyFieldsMap));
            return;
        }
        //(2)	定义变量:
        //“三级工位实体”Station station3ToExeTask = null;
        //“生产任务目标托盘实体”TaskTargetPallets taskTargetPallet = null;
        //“生产任务来料托盘实体”TaskSourcePallets taskSourcePallet = null;
        Station station3ToExeTask = null;
        TaskTargetPallets taskTargetPallet = null;
        TaskSourcePallets taskSourcePallet = null;
        //(3)	调用方法“分配执行任务的三级工位”，将方法返回值赋给变量“三级工位实体”，如果变量“三级工位实体”为空，结束处理。
        station3ToExeTask = schedueTaskService.assignStation3ToTask(task);
        if (station3ToExeTask == null){
            log.debug(logService.formatMap("执行分配执行任务方法后获取的三级工位实体为空",logStationNo,null,keyFieldsMap));
            return;
        }else{
            logStationNo = station3ToExeTask.getStationNoL1();
        }
        //(4)	调用方法“设置实时表分拣工件的三级工位”，入参传“生产任务实体”、“三级工位实体”。如果方法返回值为“false设置失败”，结束处理。
        boolean result = schedueTaskService.assignStation3ToParts(task, station3ToExeTask);
        if (!result){
            log.debug(logService.formatMap("执行设置实时表分拣工件的三级工位方法后获取为false",logStationNo,null,keyFieldsMap));
            return;
        }
        //(5)	调用方法“准备目标托盘”，入参传“生产任务实体”、“三级工位实体”、变量“生产任务目标托盘实体”（null）。将方法返回值赋给变量“生产任务目标托盘实体”。
        log.debug(logService.formatMap("收到新任务后处理方法中调用准备目标托盘方法", logStationNo,"", null));
        taskTargetPallet = schedueTaskService.prepareTargetPallet(task, station3ToExeTask, taskTargetPallet);
        //(6)	调用方法“准备来料托盘”，入参传“生产任务实体”、“三级工位实体”、变量“生产任务来料托盘实体”（null）。将方法返回值赋给变量“生产任务来料托盘实体”。
        log.debug(logService.formatMap("收到新任务后处理方法中调用准备来料托盘方法", logStationNo,"", null));
        taskSourcePallet = schedueTaskService.prepareSourcePallet(task,station3ToExeTask,taskSourcePallet,null);
        //(7)	开始分拣工件。如果变量“生产任务目标托盘实体”、变量“生产任务来料托盘实体”都不为空，
        // 调用方法“开始分拣工件”，入参传“生产任务实体”、“三级工位实体”、变量“生产任务目标托盘实体”、变量“生产任务来料托盘实体”。
        if (taskTargetPallet != null && taskSourcePallet != null){
            log.debug(logService.formatMap("收到新任务后处理方法中调用启动开始分拣工件方法", logStationNo,"", null));
            schedueTaskService.startSortingParts(task,station3ToExeTask,taskTargetPallet,taskSourcePallet);
        }
        //(8)	新启一个线程异步调用“规划出空托盘位置”方法，该方法入参传“生产任务实体”、“三级工位实体”。
        String finalLogStationNo = logStationNo;
        Station finalStation3ToExeTask = station3ToExeTask;
        TaskTargetPallets finalTaskTargetPallet = taskTargetPallet;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    String msg = "【收到新任务后处理】调用【规划出空托盘位置】，pallet_type_id 为【"+null+"】";
                    schedueTaskService.planEmptyPalletPosition(task, finalStation3ToExeTask,null,msg);
                }catch (Exception e){
                    log.debug(logService.formatMap("调用规划出空托盘位置方法时出错", finalLogStationNo,null,keyFieldsMap));
                    e.printStackTrace();
                }
            }
        }).start();
    }
}
