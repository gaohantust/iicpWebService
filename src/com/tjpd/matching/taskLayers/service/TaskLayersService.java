package com.tjpd.matching.taskLayers.service;

import com.tjpd.matching.taskLayers.dao.TaskLayersDao;
import com.tjpd.matching.taskLayers.domain.TaskLayers;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TaskLayersService  extends BaseService<TaskLayers> {

    @Autowired
    private TaskLayersDao taskLayersDao;

    @Override
    public BaseDao<TaskLayers> getDao() {
        return taskLayersDao;
    }

    public List<TaskLayers>  findTaskLayers(String task_no){
        String jpql = "from task_layes where task_no =:task_no and current_layer_status in (-1,1) GROUP BY layer_number asc";
        Map<String, Object> params = new HashMap<>();
        params.put("task_no", task_no);
        return super.findAll(jpql,params);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public void deleteByTaskNo(String taskNo) {
        taskLayersDao.deleteByTaskNo(taskNo);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/25
     */
    public void insert(TaskLayers layers) {
        taskLayersDao.create(layers);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/25
     * @desc 生产任务层数表”和“套料图工件表”通过“套料图型号”内连接查询
     */
    public List<Map<String, Object>> getAllStrPart(String task_no, String part_status) {
        return taskLayersDao.getAllStrPart(task_no, part_status);
    }

}
