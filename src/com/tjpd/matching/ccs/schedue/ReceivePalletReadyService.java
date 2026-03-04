package com.tjpd.matching.ccs.schedue;


import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ReceivePalletReadyService extends CommonMethod {


    protected final static org.slf4j.Logger log= LoggerFactory.getLogger(ReceivePalletReadyService.class);
    private final LogService logService = new LogService();


    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private LaunchNextTaskService launchNextTaskService;
    @Autowired
    private StationCompleteService stationCompleteService;


    /**
     * 收到托盘已就绪信号后处理
     * @param palletPositionNo 就绪托盘位置编号
     * @param palletUsage 就绪托盘用途
     */
    public synchronized void processAfterReceivePalletReady(String palletPositionNo,Integer palletUsage){
        String message = "";
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        /**
         * 一、验证入参
         * 如果入参“就绪托盘位置编号”为空，记录错误日志：“收到托盘已就绪信号后处理”调度失败，入参“就绪托盘位置编号”不能为空。结束处理。
         */
        if (StringUtils.isEmpty(palletPositionNo)){
            message = "【收到托盘已就绪信号后处理】调度失败，就绪托盘位置编号不能为空。";
            log.error(logService.format(message,"","",keyFieldsMap));
            return;
        }
        /**
         * 如果入参“就绪托盘用途”为空，记录错误日志：“收到托盘已就绪信号后处理”调度失败，入参“就绪托盘用途”不能为空。结束处理。
         */
        if (palletUsage==null){
            message = "【收到托盘已就绪信号后处理】调度失败，就绪托盘用途不能为空。";
            log.error(logService.format(message,"","",keyFieldsMap));
            return;
        }
        /**
         * 二、获取“托盘所属三级工位编号”和“生产任务目标/来料托盘实体”
         */
        //托盘所属三级工位编号
        String stationNo3OfReadyPallet = null;
        //托盘所属任务编号
        String taskNoOfReadyPallet = null;
        //生产任务目标托盘实体
        TaskTargetPallets taskTargetPallets = null;
        //生产任务来料托盘实体
        TaskSourcePallets taskSourcePallets = null;

        /**
         * 如果入参“就绪托盘用途”为“1来料托盘”，从“生产任务来料托盘表”查询数据，查询条件：“来料托盘位置编号”为入参“就绪托盘位置编号”。
         * 如果查询结果中有数据，将第一条记录的“三级工位编号”属性值赋给变量“托盘所属三级工位编号”，
         * 将第一条记录的“任务编号”属性值赋给变量“托盘所属任务编号”，将第一条记录赋给变量“生产任务来料托盘实体”。
         */
        if (palletUsage==1){
            taskSourcePallets = taskSourcePalletsService.findByField("source_pallet_position_no", palletPositionNo);
            stationNo3OfReadyPallet = taskSourcePallets.getStation_no3();
            taskNoOfReadyPallet = taskSourcePallets.getTask_no();
        }else if(palletUsage==2){
            taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_position_no",palletPositionNo);
            stationNo3OfReadyPallet = taskTargetPallets.getStation_no3();
            taskNoOfReadyPallet = taskTargetPallets.getTask_no();
        }
        /**
         * 三、获取“托盘所属三级工位实体”
         */
        Station station3OfReadyPallet = null;
        /**
         * 根据变量“托盘所属三级工位编号”，调用云缓存数据接口“返回一个工位配置参数”方法，取得“托盘所属三级工位实体”。
         */
        station3OfReadyPallet = getStationByNo(stationNo3OfReadyPallet);
        /**
         * 如果“托盘所属三级工位实体”为空，结束处理。
         */
        if (station3OfReadyPallet==null){
            return;
        }
        /**
         * 四、获取“三级工位执行中的生产任务实体”
         */
        Tasks taskOfStation3 = null;
        /**
         * 从“生产任务表”查询数据，查询条件：“三级工位编号”为“托盘所属三级工位编号”、“任务状态”为“1执行中”。
         * 如果查询结果中有数据，将第一条记录赋给变量“三级工位执行中的生产任务实体”。
         */
        taskOfStation3 = receiveTaskService.findByStationNo3AndStatus(stationNo3OfReadyPallet,1);
        if (taskOfStation3==null){
            taskOfStation3 = receiveTaskService.findByStationNo3AndStatus(stationNo3OfReadyPallet,0);
            if (taskOfStation3==null){
                taskOfStation3 = receiveTaskService.findByStationNo3AndStatus(stationNo3OfReadyPallet,2);
            }
        }
        /**
         * 五、启动被中断的托盘所在的当前任务
         */
        /**
         * 1.如果就绪托盘属于执行中的任务，并且该任务被中断（就绪的是来料托盘，并且当前没有执行中的来料托盘；就绪的是目标托盘），则启动该任务。
         */
        /**
         * 如果当前三级工位有执行中的任务（即变量“三级工位执行中的生产任务实体”不为空）
         * 并且变量“托盘所属任务编号”为变量“三级工位执行中的生产任务实体”的“任务编号”：
         */
        if (taskOfStation3!=null&&taskNoOfReadyPallet.equals(taskOfStation3.getTask_no())&&taskOfStation3.getTask_status()!=2){
            //执行中的生产任务来料或目标托盘实体ID
            String taskPalletID = null;
            /**
             * (2)如果入参“就绪托盘用途”为“1来料托盘”，从“生产任务来料托盘表”查询ID，
             * 查询条件：“任务编号”为“三级工位执行中的生产任务实体”的“任务编号”属性值，“三级工位编号”为“托盘所属三级工位编号”
             * ，“执行状态”为1执行中。如果查询结果中有数据，赋给变量“执行中的生产任务来料或目标托盘实体ID”。
             */
            if (palletUsage==1){
                TaskSourcePallets sourcePalletNo = taskSourcePalletsService.findSourcePalletNo(taskOfStation3.getTask_no(), 1);
                if (sourcePalletNo!=null){
                    taskPalletID = sourcePalletNo.getId();
                }
            }else if(palletUsage==2){}
            /**
             * (4)如果变量“执行中的生产任务来料或目标托盘实体ID”为空，说明就绪托盘属于执行中的任务，且该执行中的任务被中断，启动该执行中任务：
             */
            if (taskPalletID==null){
                /**
                 * ①　调用方法“准备目标托盘”，入参传变量“三级工位执行中的生产任务实体”、变量“托盘所属三级工位实体”、
                 * 变量“生产任务目标托盘实体”。将方法返回值赋给变量“生产任务目标托盘实体”。
                 */
                log.debug(logService.formatMap("收到托盘已就绪信号后处理方法中调用准备目标托盘方法", station3OfReadyPallet.getStationNoL1(),"", null));
                taskTargetPallets = schedueTaskService.prepareTargetPallet(taskOfStation3, station3OfReadyPallet, taskTargetPallets);
                /**
                 * ②　调用方法“准备来料托盘”，入参传变量“三级工位执行中的生产任务实体”、变量“托盘所属三级工位实体”、
                 * 变量“生产任务来料托盘实体”。将方法返回值赋给变量“生产任务来料托盘实体”。
                 */
                log.debug(logService.formatMap("收到托盘已就绪信号后处理方法中调用准备来料托盘方法", station3OfReadyPallet.getStationNoL1(),"", null));
                taskSourcePallets = schedueTaskService.prepareSourcePallet(taskOfStation3, station3OfReadyPallet, taskSourcePallets,null);
                /**
                 * ③　开始分拣工件。如果变量“生产任务目标托盘实体”、变量“生产任务来料托盘实体”都不为空，
                 * 调用方法“开始分拣工件”，入参传变量“三级工位执行中的生产任务实体”、变量“托盘所属三级工位实体”、
                 * 变量“生产任务目标托盘实体”、变量“生产任务来料托盘实体”。
                 */
                if (taskTargetPallets!=null&&taskSourcePallets!=null){
                    log.debug(logService.formatMap("收到托盘已就绪信号后处理方法中调用启动开始分拣工件方法", station3OfReadyPallet.getStationNoL1(),"", null));
                    schedueTaskService.startSortingParts(taskOfStation3,station3OfReadyPallet,taskTargetPallets,taskSourcePallets);
                }
                /**
                 * ④　新启一个线程异步调用“规划出空托盘位置”方法，该方法入参传变量“三级工位执行中的生产任务实体”、变量“托盘所属三级工位实体”。
                 */
                final Tasks tasksFinal = taskOfStation3;
                final Station stationFinal = station3OfReadyPallet;
                Thread thread = new Thread(()->{
                    try {
                        Thread.sleep(1000);
                        String msg = "【收到托盘已就绪信号后处理】调用【规划出空托盘位置】，pallet_type_id 为【"+null+"】";
                        schedueTaskService.planEmptyPalletPosition(tasksFinal,stationFinal,null,msg);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                });
                thread.start();
                /**
                 * ⑤　结束处理。
                 */
                return;

            }else{
                /**
                 * 2.如果变量“执行中的生产任务来料或目标托盘实体ID”不为空，说明就绪托盘不属于执行中的任务，结束处理。
                 */
                return;
            }

        }
        /**
         * 六、启动下一个任务。如果当前三级工位没有执行中的任务，优先考虑启动转运后的任务，其次考虑启动新任务。
         */
        /**
         * 获取任务状态 如果任务状态为2，调用继续任务方法，结束处理
         */

        if (taskOfStation3.getTask_status()==2){
            stationCompleteService.processAfterStationComplete(taskTargetPallets);
            return;
        }
        /**
         * 定义变量“三级工位编号列表” List<String> station3Nos = null；如果变量“托盘所属三级工位实体”的“是否机器人”属性值为true
         * ，将变量“托盘所属三级工位编号”添加到变量“三级工位编号列表”中。如果变量“托盘所属三级工位实体”的“是否机器人”
         * 属性值为false（桁架），不指定三级工位编号列表。
         */
        //三级工位编号列表
        List<String> station3Nos = new ArrayList<>();
        if (station3OfReadyPallet.getIsRobot()){
            station3Nos.add(station3OfReadyPallet.getId());
        }
        /**
         * 调用“启动下一个任务”方法，入参传变量“托盘所属三级工位实体”的“上级工位ID”、变量“三级工位编号列表”。
         */
        log.debug(logService.formatMap("收到托盘已就绪信号后处理方法中调用启动下一个任务方法",station3OfReadyPallet.getStationNoL1(),null,null));
        launchNextTaskService.launchNextTask(station3OfReadyPallet.getParentId(),station3Nos);
    }
}
