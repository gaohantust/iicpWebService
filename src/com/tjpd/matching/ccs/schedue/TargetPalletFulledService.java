package com.tjpd.matching.ccs.schedue;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.RequestTakeAwayPalletService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;

/**
 * @author hanyubao
 */
@Service
public class TargetPalletFulledService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TargetPalletFulledService.class);
    private final LogService logService = new LogService();
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private RequestTakeAwayPalletService requestTakeAwayPalletService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    /**
     * 6.3.	配盘任务未完成目标托盘已满后处理
     * @param taskTargetPallets 	生产任务目标托盘实体（必须）
     */
    public void processAfterTargetPalletFulled(TaskTargetPallets taskTargetPallets){
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        //(1)	验证入参：
        //①　如果入参“生产任务目标托盘实体”为空，记录错误日志：“配盘任务未完成目标托盘已满后处理”调度失败，入参“生产任务目标托盘实体”不能为空。结束处理。
        if (taskTargetPallets == null) {
            log.error(logService.formatMap("配盘任务未完成目标托盘已满后处理”调度失败，入参“生产任务目标托盘实体”不能为空", "XTJK", "", null));
            return;
        }
        //②　取得“生产任务实体”：
        //根据入参“生产任务目标托盘实体”的“任务编号”属性，从“生产任务表”查询数据。
        //如果查询结果为空，记录错误日志：配盘任务未完成目标托盘已满后处理失败，生产任务不存在。结束处理。
        String task_no = taskTargetPallets.getTask_no();
        Tasks tasks = taskService.findByID(task_no);
        if (tasks == null) {
            log.error(logService.formatMap("配盘任务未完成目标托盘已满后处理失败，生产任务不存在", "XTJK", "", null));
            return;
        }
        //③　取得“三级工位实体”：
        //根据入参“生产任务目标托盘实体”的“三级工位编号”属性，调用云缓存数据接口“返回一个工位的配置参数”方法查询“三级工位实体”。
        //如果查询结果为空或状态不为“1已启用”，记录错误日志：配盘任务未完成目标托盘已满后处理失败，三级工位不存在或已禁用。结束处理。
        String station_no3 = taskTargetPallets.getStation_no3();
        Station station3 = taskService.getStationByNo(station_no3);
        if (station3 == null || station3.getStatus()!= 1) {
            log.error(logService.formatMap("配盘任务未完成目标托盘已满后处理失败，三级工位不存在或已禁用", "XTJK", "", null));
            return;
        }
        //更新“生产任务目标托盘实体”的“执行状态”为“2已完成”
        taskTargetPallets.setTarget_pallet_status(2);
        //(3)更新“生产任务目标托盘表”的“执行状态”为“2已完成”，更新条件：ID为“生产任务目标托盘实体”的“ID”。
//        taskTargetPalletsService.updatePalletStatus(taskTargetPallets.getId(), 2);
        taskTargetPalletsService.save(taskTargetPallets);
        //(4)	更新“生产任务表”的“目标托盘中控编号”为空，更新条件：ID为生产任务实体的ID。
        tasks.setTarget_ccs_pallet_no(null);
        receiveTaskService.save(tasks);
        //②　更新“配盘合盘工件实时表”的目标托盘编号、目标托盘位置编号、目标托盘中控编号都为空，码盘状态为-1未分拣，更新条件：目标托盘编号等于当前目标托盘编号，码盘状态不等于5。
        matchingPartRealtimesService.updByPalletNo(taskTargetPallets.getTarget_pallet_no(), "目标托盘");
        //拉走已满的目标托盘
        String target_pallet_no = taskTargetPallets.getTarget_pallet_no();
        // 新启一个线程异步调用“ATS向LES申请拉走托盘”接口方法。
        String stationNoL1 = station3.getStationNoL1();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    log.debug(logService.formatMap("配盘任务未完成目标托盘已满后处理方法中调用ATS向LES申请拉走托盘方法", stationNoL1,"", null));
                    requestTakeAwayPalletService.requestTakeAwayPallet(target_pallet_no, tasks);
                }catch (Exception e){
                    e.printStackTrace();
                }
            }
        }).start();
        //调用方法“准备目标托盘”
        log.debug(logService.formatMap("配盘任务未完成目标托盘已满后处理方法中调用准备目标托盘方法", station3.getStationNoL1(),"", null));
        schedueTaskService.prepareTargetPallet(tasks, station3, taskTargetPallets);
        //(6) 新启一个线程异步调用“规划出空托盘位置”方法，该方法入参传“生产任务实体”、“三级工位实体”。
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    String msg = "【配盘任务未完成目标托盘已满后处理】调用【规划出空托盘位置】，pallet_type_id 为【"+null+"】";
                    schedueTaskService.planEmptyPalletPosition(tasks, station3,null,msg);
                }catch (Exception e){
                    e.printStackTrace();
                }
            }
        }).start();

    }
}
