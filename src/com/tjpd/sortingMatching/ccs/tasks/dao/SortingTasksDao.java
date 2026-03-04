package com.tjpd.sortingMatching.ccs.tasks.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.steelRealtimes.domain.SteelRealTimes;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;


@Repository
public class SortingTasksDao extends BaseDao<Tasks> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select t.id,t.task_no,t.start_time,t.task_status,t.station_no3,s.station_name from tasks t left join stations s on t.station_no3 = s.station_no where t.task_type=0 order by t.entity_createdate DESC";
        condition.setSQL(sql);
        condition.addDicReplace("task_status", "task_status", "task_status_str");//任务状态
        return super.findPage(condition);
    }

    public List<Map<String, Object>> queryCountBy(String taskNo) {
        String sql ="select tp.part_model,tp.size_type_no,tp.part_lenth,tp.part_width,tp.part_thickness,count(*) as partCount,CONCAT(tp.code_x_part,',',tp.code_y_part) AS xyLocation " +
                "from tasks t left join task_parts tp on t.task_no=tp.task_id " +
                "where t.task_no="+"'"+taskNo+"'"+" group by tp.part_model";
        return super.findBySql(sql);
    }

    public void finish(String taskNo) {
        String sql = "update tasks set task_status=99,force_finish_status=1 where task_no="+"'"+taskNo+"'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> queryStationName() {
        String sql ="SELECT station_name,station_no FROM stations GROUP BY station_name;";
        return super.findBySql(sql);
    }
}
