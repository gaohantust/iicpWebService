package com.tjpd.matching.ccs.schedue;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.service.PalletService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * @author hanyubao
 */
@Service
public class LaunchNextTaskService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(LaunchNextTaskService.class);
    private final LogService logService = new LogService();
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private ReceiveNewTaskService receiveNewTaskService;
    @Autowired
    private StationService stationService;

    @Autowired
    private PalletService palletService;

    /**
     * 6.4.2.	启动下一个任务
     * @param stationNo2 	二级工位编号
     * @param stationNo3s 	三级工位编号列表
     */
    public void launchNextTask(String stationNo2, List<String> stationNo3s){
        /**
         * (1)定义变量：
         */
        //可启动的转运后生产任务目标托盘实体
        TaskTargetPallets transportTaskTargetPallets = null;
        //可启动的新生产任务实体
        Tasks newTask = null;

        /**
         * (3)启动当前工位新任务。
         * 调用“获取可启动的新任务”方法。该方法入参传：该方法入参传：入参“二级工位编号”、入参“三级工位编号列表”。
         * 方法返回值赋给变量“可启动的新生产任务实体”newTask 。
         * 如果变量“可启动的新生产任务实体”不为空，调用“收到新任务后处理”方法，结束处理。
         */
        newTask = getLaunchableNewTask(stationNo2, stationNo3s);
        /**
         * 如果变量“可启动的新生产任务实体”不为空，调用“收到新任务后处理”方法，结束处理。
         */
        if(newTask != null){
            Station station2 = stationService.getStationByNo(stationNo2);
            log.debug(logService.formatMap("启动下一个任务方法中调用收到新任务后处理方法",station2.getStationNoL1(),null,null));
            receiveNewTaskService.processAfterReceiveNewTask(newTask);
        }
    }
    /**
     * 7.6.	获取可启动的新任务
     *
     * @param stationNo2  	二级工位编号（可空）
     * @param stationNo3s 	三级工位编号列表（可空）
     * @return 	生产任务实体
     */
    public Tasks getLaunchableNewTask(String stationNo2, List<String> stationNo3s) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //(1)	验证入参。
        if (StringUtils.isEmpty(stationNo2) && stationNo3s.size() == 0) {
            log.error(logService.formatMap("获取可启动的新任务失败，入参不能都为空", "XTJK", null, keyFieldsMap));
        }
        //(2)	定义变量“要启动的生产任务实体”Task newTask = null。
        Tasks newTask = null;
        // (3)取得“要启动的生产任务实体”。
        //从“生产任务表”查询数据。查询条件：“任务状态”in （“-1已下发”,“0已分配” ）”；
        // 如果入参“二级工位编号”不为空，“二级工位编号”为入参“二级工位编号”；如果入参“三级工位编号列表”有数据，“初始三级工位编号”在入参“三级工位编号列表”范围内。
        // 排序规则：按“创建时间”正序排序。如果查询结果不为空，从查询结果中取得第一条生产任务实体，赋给变量“要启动的生产任务实体”。
        Integer[] taskStatusArray = {-1,2};
        newTask = receiveTaskService.queryByStatusAndStationNo2AndNo3(Arrays.asList(taskStatusArray), stationNo2, stationNo3s);
        //(4)	返回变量“要启动的生产任务实体”。
        return newTask;
    }
}
