package com.tjpd.matching.ccs.schedue;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.ReportSourcePalletUsageService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class SourcePalletSortCompletedService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(SourcePalletSortCompletedService.class);
    private final LogService logService = new LogService();
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private ReportSourcePalletUsageService reportSourcePalletUsageService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;

    /**
     * @author maohaiyang
     * 触发时机：保存工件配盘合盘结果，发现来料托盘最后一个可抓取工件分拣完成时；识别来料托盘没有可抓取工件时。
     * @desc 来料托盘分拣完成后处理
     * @param completedSourcePallet 已分拣完成的生产任务来料托盘实体（必须）
     */
    public void processAfterSourcePalletSortCompleted(TaskSourcePallets completedSourcePallet) {
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        if (null == completedSourcePallet) {
            log.error(logService.formatMap("来料托盘分拣完成后处理”调度失败，入参“已分拣完成的生产任务来料托盘实体”不能为空", logStationNo, "", keyFieldsMap));
            return;
        }
        //取得“生产任务实体”
        String task_no = completedSourcePallet.getTask_no();
        Tasks tasks = taskService.findByID(task_no);
        if (null == tasks) {
            log.error(logService.formatMap("来料托盘分拣完成后处理”调度失败，生产任务不存在", logStationNo, "", keyFieldsMap));
            return;
        }
        //取得“三级工位实体” 调用云缓存数据接口“ 返回一个工位的配置参数”方法查询“三级工位实体”。
        String station_no3 = completedSourcePallet.getStation_no3();
        Station stationByNo = taskService.getStationByNo(station_no3);
        if (null == stationByNo || stationByNo.getStatus() != 1) {
            log.error(logService.formatMap("来料托盘分拣完成后处理”调度失败，三级工位不存在或已禁用", logStationNo, "", keyFieldsMap));
            return;
        }
        //(2)更新生产任务来料托盘表
        taskSourcePalletsService.updateById(completedSourcePallet.getId());
        //(3)更新来料托盘工件型号详情表。
        //①　取得“来料托盘工件型号上一次工件总数量列表” List<Map<String, Object>。
        List<Map<String, Object>> lastListCount = sourcePalletPartModelDetailService.getPartModelAndTotal(completedSourcePallet.getSource_pallet_no());
        //②　取得当前任务、当前工位、当前来料托盘“码盘成功的工件型号数量集合”Map<String//工件型号,  Integer//工件数量>。
        Map<String, Integer> succMatchingCountMap = new HashMap<>();
        List<Map<String, Object>> succCountListMap = matchingPartRealtimesService.getMarchSuccCount(tasks.getTask_no(),
                stationByNo.getStationNo(), completedSourcePallet.getSource_pallet_no(), 5,"0");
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
            matchingPartRealtimesService.updateIsUsedByTaskNoAndSourcePalletNo(tasks.getTask_no(),completedSourcePallet.getSource_pallet_no(),"0","1");
        }
        //更新配盘合盘工件实时表数据
        matchingPartRealtimesService.updateByTaskNoAndSourcePalletNo(tasks.getTask_no(),completedSourcePallet.getSource_pallet_no());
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
        //(4)定义变量:
        //“生产任务目标托盘实体”
        TaskTargetPallets taskTargetPallet = null;
        //“生产任务来料托盘实体”
        TaskSourcePallets taskSourcePallet = null;
        //调用方法  “准备目标托盘”
        // taskSourcePallet=xxxxx(tasks, stationByNo, taskSourcePallet );
//        log.debug(logService.formatMap("来料托盘分拣完成后处理方法中调用准备目标托盘方法", stationByNo.getStationNoL1(),"", null));
//        taskTargetPallet = schedueTaskService.prepareTargetPallet(tasks,stationByNo,taskTargetPallet);
        List<TaskTargetPallets> taskTargetPalletsList = taskTargetPalletsService.queryByTaskNoAndStation3No(tasks.getTask_no(), stationByNo.getStationNo());
        if (taskTargetPalletsList.size() > 0){
            taskTargetPallet = taskTargetPalletsList.get(0);
        }
        if (taskTargetPallet.getTarget_pallet_status()==2) {
            taskTargetPallet = null;
        }
        // 入参传“生产任务实体”、“三级工位实体”、变量“生产任务来料托盘实体”（null）。将方法返回值赋给变量“生产任务来料托盘实体”
        log.debug(logService.formatMap("来料托盘分拣完成后处理方法中调用准备来料托盘方法", stationByNo.getStationNoL1(),"", null));
        taskSourcePallet = schedueTaskService.prepareSourcePallet(tasks,stationByNo,taskSourcePallet,completedSourcePallet.getSource_pallet_no());
        //开始分拣工件
        if (null != taskTargetPallet && null != taskSourcePallet) {
            //调用方法  “开始分拣工件”
            // xxx(tasks, stationByNo, taskTargetPallet, taskSourcePallet);
            log.debug(logService.formatMap("来料托盘分拣完成后处理方法中调用启动开始分拣工件方法", stationByNo.getStationNoL1(),"", null));
            schedueTaskService.startSortingParts(tasks,stationByNo,taskTargetPallet,taskSourcePallet);
        }
        // (8)新启一个线程异步调用“规划出空托盘位置”方法，该方法入参传“生产任务实体”、“三级工位实体”。
        final Tasks tasksFinal = tasks;
        final Station stationFinal = stationByNo;
        Thread thread = new Thread(()->{
            String msg = "【来料托盘分拣完成后处理】调用【规划出空托盘位置】，pallet_type_id 为【"+null+"】";
            schedueTaskService.planEmptyPalletPosition(tasksFinal,stationFinal,null,msg);
        });
        thread.start();
    }
}
