package com.tjpd.sortingMatching.ccs.tasks.controller;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.tasks.service.SortingTasksService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

/**
 * 分拣生产任务管理
 */
@Controller
@RequestMapping("/sortingTasks")
public class SortingTasksController extends BaseController<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SortingTasksController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private SortingTasksService sortingTasksService;

    @Override
    public BaseService<Tasks> getService() {
        return sortingTasksService;
    }

    @RequestMapping("/queryStationName.do")
    @ResponseBody
    public List<Map<String, Object>> queryStationName(){
        // return JSONUtil.getJson(trayTasksService.queryCountBy(id));
        List<Map<String, Object>> maps = sortingTasksService.queryStationName();
        return maps;
    }

    /**
     * @param taskNo 任务编号
     * @return
     */
    @RequestMapping("/queryCountBy.do")
    @ResponseBody
    public List<Map<String, Object>> queryCountBy(@RequestBody String taskNo){
        // return JSONUtil.getJson(trayTasksService.queryCountBy(id));
        List<Map<String, Object>> maps = sortingTasksService.queryCountBy(taskNo);
        return maps;
    }

    /**
     * 强制结束
     * @param taskNo 任务编号
     */
    @RequestMapping("/finish.do")
    @ResponseBody
    public void finish(@RequestBody String taskNo){
        sortingTasksService.finish(taskNo);
    }


}
