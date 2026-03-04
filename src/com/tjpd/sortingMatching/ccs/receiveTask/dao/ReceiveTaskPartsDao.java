package com.tjpd.sortingMatching.ccs.receiveTask.dao;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ReceiveTaskPartsDao extends BaseDao<TaskParts> {

    /**
     * 查询任务字表id
     *
     * @param task_id 生产任务表id
     * @return
     */
    public List<Map<String, Object>> findTaskId(String task_id) {
        String sql = "select id from task_parts where task_id = '" + task_id + "'";
        return findBySql(sql, null);
    }

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        condition.setSQL("select * from task_parts order by sort_number");
        return super.findPage(condition);
    }

    public List<TaskParts> findByTaskId(String taskId) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_id", taskId);
        String jpql = "from TaskParts where task_id =:task_id ORDER BY sort_number";
        return findAll(jpql, param);
    }

    public void deleteByTaskId(String task_id) {
        String sql = "delete from task_parts where task_id ='" + task_id + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getByTaskNoAndPartModelAndSortNum(String taskNo, String partModel, String sortNum) {
        String sql = "SELECT" +
                " tp.* " +
                " FROM" +
                " tasks t" +
                " LEFT JOIN task_parts tp ON tp.task_id = t.id " +
                " WHERE" +
                " t.task_no = '" + taskNo + "' " +
                " AND tp.part_model = '" + partModel + "' " +
                " AND tp.sort_number = " + sortNum;
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findDetails(Map<String, Object> params) {
        String part_model = StringUtils.getStringValue(params.get("part_model"));
        String part_no = StringUtils.getStringValue(params.get("part_no"));
        String tasks_id = StringUtils.getStringValue(params.get("tasks_id"));
        String graph_code_content = StringUtils.getStringValue(params.get("graph_code_content"));
        String plain_code_content = StringUtils.getStringValue(params.get("plain_code_content"));

        StringBuilder sql = new StringBuilder();
        sql.append("select t.*,p.size_type_name from task_parts t left join part_size_types p on t.size_type_id = p.id where 1 = 1");
        if (StringUtils.isNotEmpty(tasks_id)) {
            sql.append(" and task_id = '").append(tasks_id).append("'");
        }
        if (StringUtils.isNotEmpty(part_no)) {
            sql.append(" and part_no = '").append(part_no).append("'");
        }
        if (StringUtils.isNotEmpty(part_model)) {
            sql.append(" and part_model = '").append(part_model).append("'");
        }
        if (StringUtils.isNotEmpty(graph_code_content)) {
            sql.append(" and graph_code_content = '").append(graph_code_content).append("'");
        }
        if (StringUtils.isNotEmpty(plain_code_content)) {
            sql.append(" and plain_code_content = '").append(plain_code_content).append("'");
        }
        sql.append(" order by t.sort_number");
        return findBySql(new String(sql), null);
    }

    public TaskParts findByTaskIdAndSortNum(String task_no, int sort_number) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_id", task_no);
        param.put("sort_number", sort_number);
        String jpql = "from TaskParts where task_id =:task_id and sort_number=:sort_number";
        return find(jpql, param);
    }

    public void updateByTaskNoAndPartModel(String taskNo, int sort_number,String coding_result) {
        Integer value;
        if ("0".equals(coding_result) || "2".equals(coding_result)){
            value = 0;
        }else {
            value = 1;
        }
        String sql = "update task_parts set coding_result = "+value+" where coding_result = -1 and task_id = '"+taskNo+"' and sort_number = '"+sort_number+"'";
        execteSql(sql,null);
    }

    public TaskParts findByTaskIdAndPartModel(String taskNo, String partModel) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_id", taskNo);
        param.put("part_model", partModel);
        String jpql = "from TaskParts where task_id =:task_id and part_model=:part_model";
        return find(jpql, param);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        String sql = "delete from task_parts where task_id = '"+taskNo+"' and sort_number = "+sortNumber;
        execteSql(sql,null);
    }


    public void updateByTaskNoAndSortNumber(String steel_no, int sort_no, String coding_result) {
        String sql = "update TASK_PARTS set coding_result = '"+coding_result+"' where task_id = '"+steel_no+"' and sort_number = '"+sort_no+"' ";
        execteSql(sql,null);
    }

    public List<TaskParts> findByTaskIdAndSortNumAndPartModel(String copyBeforeCasing, String partModel, int copyBeforeSortNo) {
        String sql = "select b.* from tasks a left join task_parts b on a.id = b.task_id where b.part_model = '"+partModel+"' " +
                "and b.sort_number = '"+copyBeforeSortNo+"' and a.casing_model = '"+copyBeforeCasing+"' ORDER BY start_time desc";
        List<TaskParts> taskParts = findBeanListBySql(TaskParts.class, sql);
        return taskParts;
    }

    public void updateJointGrabNo(String station,String task_no,String station2){
        flush();
        String sql = "update task_parts as c join(select a.sort_number,b.joint_grab_no from pallet_pre_allocate_part_realtimes as a " +
                "inner join casing_part_sucker as b on a.casing_part_id = b.casing_part_id and b.station_no = '"+station+"' " +
                "where a.task_no = '"+task_no+"' and a.station_no = '"+station2+"' and a.status != -1) as d on c.sort_number = d.sort_number" +
                " set c.joint_grab_no = d.joint_grab_no where c.task_id = '"+task_no+"'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findSortNoByTaskIdAndSortNo(String steel_no, String steel_station, String joint_grab_no, Integer sort_no) {
        String sql = "select tp.sort_number from task_parts tp \n" +
                "left join pallet_pre_allocate_part_realtimes pp on tp.task_id = pp.task_no and tp.sort_number = pp.sort_number \n" +
                "where tp.task_id = '"+steel_no+"' and pp.station_no = '"+steel_station+"' and tp.joint_grab_no = '"+joint_grab_no+"' and pp.sort_number !='"+sort_no+"' and pp.status in (0,4)\n" +
                "order by tp.sort_number";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findSortNoByTaskIdAndSortNo1(String steel_no, String steel_station, String joint_grab_no, Integer sort_no) {
        String sql = "select tp.sort_number,tp.part_model from task_parts tp \n" +
                "left join pallet_pre_allocate_part_realtimes pp on tp.task_id = pp.task_no and tp.sort_number = pp.sort_number \n" +
                "where tp.task_id = '"+steel_no+"' and pp.station_no = '"+steel_station+"' and tp.joint_grab_no = '"+joint_grab_no+"' and pp.sort_number !='"+sort_no+"' and pp.status =2\n" +
                "order by tp.sort_number";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findSortNumberAndPartModel(String taskNo,String stationNo,String joint_grab_no,String id,Integer sort_no){
        String sql = "SELECT sort_number,part_model,task_no FROM pallet_pre_allocate_part_realtimes WHERE task_no = '"+taskNo+"' AND station_no = '"+stationNo+"'  " +
                " AND joint_grab_no = '"+joint_grab_no+"' AND id != '"+id+"' AND status in (0,2,4) ORDER BY sort_number asc";
        return findBySql(sql,null);
    }
}
