package com.tjpd.sortingMatching.ccs.tasks.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.taskLayers.service.TaskLayersService;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.finishmatching.ForceFinishMatchingService;
import com.tjpd.matching.vision.pallet.MatchingResultService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.tasks.service.TrayTasksService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 分拣生产任务管理
 */
@Controller
@RequestMapping("/trayTasks")
public class TrayTasksController extends BaseController<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(TrayTasksController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private TrayTasksService trayTasksService;
    @Autowired
    private StationService stationService;
    @Autowired
    private MatchingResultService matchingResultService;
    @Autowired
    private ForceFinishMatchingService forceFinishMatchingService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TaskLayersService taskLayersService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;

    @Override
    public BaseService<Tasks> getService() {
        return trayTasksService;
    }

    @RequestMapping("/queryStationName.do")
    @ResponseBody
    public List<Map<String, Object>> queryStationName(){
        // return JSONUtil.getJson(trayTasksService.queryCountBy(id));
        List<Map<String, Object>> maps = trayTasksService.queryStationName();
        return maps;
    }

    /**
     * @param id 任务id
     * @return
     */
    @RequestMapping("/queryCountBy.do")
    @ResponseBody
    public List<Map<String, Object>> queryCountBy(@RequestBody JSONObject data){
        List<Map<String, Object>> maps = trayTasksService.queryCountBy(data);
        return maps;
    }

    @RequestMapping("/layerInfo.do")
    @ResponseBody
    public JSONObject layerInfo(@RequestBody JSONObject data){
        JSONObject jsonObject = trayTasksService.queryCombiningLayerInfo(data);
        return jsonObject;
    }

    /**
     * @return
     */
    @RequestMapping("/queryList.do")
    @ResponseBody
    public String queryList(@RequestBody JSONObject jsonObject){
        Page<Map<String, Object>> mapPage = trayTasksService.queryList(jsonObject);
        List<Map<String, Object>> mapList = mapPage.getData();
        for (Map<String, Object> map : mapList) {
            String station_no3 = StringUtils.getStringValue(map.get("station_no3"));
            if (station_no3!=null && !("".equals(station_no3))){
                Station station = stationService.getStationByNo(station_no3);
                String stationNameL1 = "";
                if (null != station) {
                    stationNameL1 = station.getStationNameL1();
                    map.put("stationNameL1",stationNameL1);
                }
            }
        }
        return mapPage.toJson();
    }

    @RequestMapping("/deleteInfo.do")
    @ResponseBody
    public String delete(@RequestBody String taskNo) {
        return JSONUtil.getJson(trayTasksService.deleteTask(taskNo));
    }

    /**
     * 强制结束
     * @param taskNo 任务编号
     */
    @RequestMapping("/finish.do")
    @ResponseBody
    public void finish(@RequestBody String taskNo){
        //需要增加修改逻辑:没有执行中的目标托盘，提示“任务不是正在执行，不能强制结束“
        Tasks task = trayTasksService.findByField("task_no", taskNo);
        int target_pallet_status = 1;
        //List<Map<String, Object>> taskSourcePalletList = taskSourcePalletsService.findByTaskNoAndSourcePalletStatus(taskNo, source_pallet_status);
        List<Map<String, Object>> taskTargetPalletList = taskTargetPalletsService.findByTaskNoAndTargetPalletStatus(taskNo, target_pallet_status);
        if (null != taskTargetPalletList && 0 != taskTargetPalletList.size()) {
            task.setTask_status(99);
//            receiveTaskService.update(task);//先把这个更新到数据库中  因为调用finishTask方法时候重新查了。
            boolean isFinishTask = matchingResultService.finishTask(task);
            if(!isFinishTask){
                throw new BusinessException("task_no", "托盘已码放数量不等于预码放数量，无法强制结束钢板分拣。请耐心等待，工件码放完成后，自动发送结束信号。<br />若长时间未结束钢板分拣，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
            }
        } else {
            /*修改描述为：没有执行中的目标托盘，不能强制结束任务。*/
            //throw new BusinessException("task_no", "任务不是正在执行，不能强制结束");
            throw new BusinessException("task_no", "没有执行中的目标托盘，不能强制结束任务。");
        }
    }
}
