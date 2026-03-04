package com.tjpd.matching.taskLayers.dao;

import com.tjpd.matching.taskLayers.domain.TaskLayers;
import com.tjpd.platform.core.BaseDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class TaskLayersDao  extends BaseDao<TaskLayers> {
    @Autowired
    private TaskLayersDao taskLayersDao;
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public void deleteByTaskNo(String taskNo) {
        String sql = "DELETE FROM task_layers WHERE task_no='" + taskNo + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getAllStrPart(String task_no, String part_status) {
        String sql = "SELECT a.layer_number,b.* FROM task_layers a " +
                "INNER JOIN casing_parts b " +
                "ON a.casing_model=b.casing_id " +
                "WHERE a.task_no = '" + task_no + "' " +
                "AND  b.`status`=" + part_status + " " +
                "ORDER BY a.layer_number ASC";
        List<Map<String, Object>> bySql = taskLayersDao.findBySql(sql);
        return bySql;
    }
}
