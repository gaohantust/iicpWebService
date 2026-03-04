package com.tjpd.sortingMatching.ccs.receiveTask.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class ReceiveTaskDao extends BaseDao<Tasks> {

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        condition.setSQL("select t.*,s.station_type from tasks t left join stations s on t.station_no = s.id where casing_model !='DUMMY' order by entity_createdate desc");
        condition.addDicReplace("casings_status", "status", "status_str");//解析状态
        condition.addDicReplace("task_status", "task_status", "task_status_str");//任务状态
        return super.findPage(condition);
    }

    /**
     * 根据时间段查询任务信息
     *
     * @param beginDate
     * @param EndDate
     * @return
     */
    public List<Map<String, Object>> findByDateBatch(String beginDate, String EndDate) {
        String sql = "select * from tasks where entity_createdate >= '" + beginDate + "' ";
        if (!"".equals(EndDate) && EndDate != null) {
            sql += " and entity_createdate <= '" + EndDate + "'";
        }
        return findBySql(sql);
    }

    /**
     * 通过任务组编号获取任务  最多两条吧
     *
     * @param task_no 任务组编号
     * @return
     */
    public List<Map<String, Object>> findTaskNo(String task_no) {
        String sql = "select * from tasks where task_no = '" + task_no + "'";
        return findBySql(sql);
    }

    public void updateTaskStatus(String task_no, int task_status) {
        String sql = "update tasks set task_status = " + task_status + " where task_no = '" + task_no + "'";
        execteSql(sql, null);
    }

    public void updateStartSortingFilenameByTaskNo(String taskNo,String fileName) {
        String sql = "update tasks set start_soring_filename = " + fileName + " where task_no = '" + taskNo + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getTaskByStationNoAndTaskStatus(String station_no, int task_status) {
        String sql = "select * from tasks where station_no = '" + station_no + "' and task_status = " + task_status;
        return findBySql(sql);
    }

    public Tasks findByStationNoAndStatus(String station_no, Integer task_status) {
        String jpql = "from Tasks where station_no=:station_no and task_status =:task_status";
        Map<String, Object> params = new HashMap<>();
        params.put("station_no", station_no);
        params.put("task_status", task_status);
        return find(jpql, params);
    }

    public List<Tasks> findByStationNoAndStatusAndType(String station_no, Integer task_status, Integer task_type) {
        String jpql = "from Tasks where station_no=:station_no and task_status =:task_status and task_type=:task_type ";
        Map<String, Object> params = new HashMap<>();
        params.put("station_no", station_no);
        params.put("task_status", task_status);
        params.put("task_type", task_type);
        return findAll(jpql, params);
    }

    public Tasks findByStationNo3AndStatus(String station_no3, Integer task_status) {
        String jpql = "from Tasks where station_no3=:station_no3 and task_status =:task_status";
        Map<String, Object> params = new HashMap<>();
        params.put("station_no3", station_no3);
        params.put("task_status", task_status);
        return find(jpql, params);
    }

    public Tasks findByStationNo3AndStatus(String station_no3, List<Integer> taskStatusList) {
        String jpql = "from Tasks where station_no3=:station_no3 and task_status in(:taskStatusList)";
        Map<String, Object> params = new HashMap<>();
        params.put("station_no3", station_no3);
        params.put("taskStatusList", taskStatusList);
        return find(jpql, params);
    }

    public List<Tasks> getByStationNoAndStatus(String station_no, Integer task_status) {
        String jpql = "from Tasks where station_no=:station_no and task_status =:task_status  order by start_time desc";
        Map<String, Object> params = new HashMap<>();
        params.put("station_no", station_no);
        params.put("task_status", task_status);
        return findAll(jpql, params);
    }

    public Tasks selectByTaskNoAndCasingModel(String task_no, String casingModel) {
        String jpql = "from Tasks where task_no=:task_no and casing_model =:casing_model";
        Map<String, Object> params = new HashMap<>();
        params.put("task_no", task_no);
        params.put("casing_model", casingModel);
        return find(jpql, params);
    }

    public List<Map<String, Object>> findUseCodeContent(String task_no,String partType) {
        // String sql = "select tp.graph_code_content,tp.plain_code_content from tasks t " +
        //         " inner join task_parts tp on t.id = tp.task_id " +
        //         " where t.task_no ='" + task_no + "' ";
        String sql = "select tp.graph_code_content,tp.plain_code_content from tasks t " +
                " inner join task_parts tp on t.id = tp.task_id " +
                " where t.task_no ='" + task_no + "' and tp.sent_content = 1";
        if (partType != null){
            sql += " and tp.size_type_no not in "+partType;
        }
        return findBySql(sql);
    }

    public List<Tasks> getStationL1Tasks(String sortingStationNoL2s, int task_status) {
        String str = "";
        String[] splits = sortingStationNoL2s.split(",");
        if(splits.length>0){
            for(String s : splits){
                str += "'"+s+"',";
            }
            str = str.substring(0,str.length()-1);
            String jpql = "from Tasks where station_no in(" + str + ") and task_status =:task_status and force_finish_status = 0 and report_status = 0 and  pause_status = 0";
            Map<String, Object> params = new HashMap<>();
            params.put("task_status", task_status);
            return findAll(jpql, params);
        }
        return new ArrayList<Tasks>();
    }

    /**
     * 根据工位号从“生产任务表”中查询“任务状态”为“执行中（1）”的任务
     *
     * @param secondLayerStationNo
     * @return
     */
    public List<Map<String, Object>> findTaskByStation(String secondLayerStationNo) {
        String sql = "SELECT * FROM tasks where station_no = '" + secondLayerStationNo + "' and task_status = 1";
        return findBySql(sql, null);
    }

    /**
     * 根据任务组编号查询生产任务表
     *
     * @param task_group_no
     * @return
     */
    public List<Map<String, Object>> findTaskByTaskGroupNo(String task_group_no) {
        String sql = "SELECT * FROM tasks where task_no = '" + task_group_no + "'";
        return findBySql(sql, null);
    }

    /**
     * 根据套料图型号与任务状态查询任务
     *
     * @param casing_model
     * @return
     */
    public List<Map<String, Object>> findByCasingModelAndStatus(String casing_model, Integer status) {
        String sql = "SELECT * FROM tasks where casing_model = '" + casing_model + "' and task_status =" + status;
        return findBySql(sql, null);
    }

    public Tasks findBySubTaskNo(String task_no) {
        String jpql = "from Tasks where task_no=:task_no ";
        Map<String, Object> params = new HashMap<>();
        params.put("task_no", task_no);
        return find(jpql, params);
    }

    public List<Tasks> findByCasingAndFeedback(String casing_model, Integer task_status, Integer feedback_successful) {
        String jpql = "from Tasks where feedback_successful=:feedback_successful " +
                " and casing_model =:casing_model and task_status=:task_status";
        Map<String, Object> params = new HashMap<>();
        params.put("feedback_successful", feedback_successful);
        params.put("casing_model", casing_model);
        params.put("task_status",task_status);
        return findAll(jpql, params);
    }


    /**
     * 查找当前任务下是否为双板任务
     *
     * @param task_no
     * @return
     */
    public List<Map<String, Object>> findIsDoubleSteel(String task_no) {
        String sql = "select * from tasks where task_no = '" + task_no + "'";
        return findBySql(sql, null);
    }


    public void deleteById(String id) {
        String sql = "delete from tasks where task_no = '" + id + "'";
        execteSql(sql, null);
    }

    public List<Tasks> findByCasingModelAndTaskStatus(String casing_model, Integer task_status) {
        String jpql = "from Tasks where casing_model=:casing_model " +
                " and task_status=:task_status";
        Map<String, Object> params = new HashMap<>();
        params.put("casing_model", casing_model);
        params.put("task_status",task_status);
        return findAll(jpql, params);
    }

    public List<Tasks> findBySubTaskNoOne(String task_no1, String task_no2) {
        String jpql = "from Tasks where task_no=:task_no1 " +
                " or task_no=:task_no2";
        Map<String, Object> params = new HashMap<>();
        params.put("task_no1", task_no1);
        params.put("task_no2",task_no2);
        return findAll(jpql, params);
    }

    /**
     *
     * @param task_status 数据字典：-1：已下发（未开始），1：执行中，2：已完成，98：自动强制结束，99：手动强制结束
     * @param station_no 停靠位
     * @return
     */
    public List<Tasks> findTaskStatus(int task_status,String station_no){
        String jpql = "from Tasks where task_status=:task_status " +
                " and station_no=:station_no";
        Map<String, Object> params = new HashMap<>();
        params.put("task_status", task_status);
        params.put("station_no",station_no);
        return findAll(jpql, params);
    }

    public Tasks getByTaskNoAndStationNo2(String taskNo,String stationNo2){
        String jpql = "from Tasks where task_no=:task_no " +
                " and station_no=:station_no";
        Map<String, Object> params = new HashMap<>();
        params.put("task_no", taskNo);
        params.put("station_no",stationNo2);
        return find(jpql, params);
    }

    public void updateStatusByTaskNo(String taskNo, int status) {
        String sql = "update tasks set task_status = "+status+" where task_no = '"+taskNo+"'";
        execteSql(sql,null);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/23
     */
    public List<Map<String, Object>> getTasksByCondition(String ccs_pallet_no, String[] taskTypeAll, String[] taskStatusAll) {
        String sql = "SELECT * FROM tasks WHERE target_ccs_pallet_no = '"+ccs_pallet_no+"'";
        if (taskTypeAll != null && 0 != taskTypeAll.length) {
            if (taskTypeAll.length == 1){
                sql += " AND task_type = " + taskTypeAll[0];
            }else {
                String s = Arrays.toString(taskTypeAll);
                String substring = s.substring(1, s.length() - 1);
                sql += " AND task_type in (" + substring + ")";
            }
        }
        if (null != taskStatusAll && 0 != taskStatusAll.length) {
            if (taskStatusAll.length == 1) {
                sql += " AND task_status !=  " + taskStatusAll;
            }else {
                String s = Arrays.toString(taskStatusAll);
                String substring = s.substring(1, s.length() - 1);
                sql += " AND task_status NOT IN (" + substring + ")";
            }
        }

        return findBySql(sql);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public void deleteByTaskNo(String taskNo) {
        String sql = "DELETE FROM tasks WHERE task_no ='" + taskNo + "'";
        execteSql(sql, null);
    }


    public Page<Map<String, Object>>  queryDistributeTasks(QueryCondition condition) {
        String task_no = "";
        String casing_model = "";
        String sql;
        List<Filter> filters = condition.getFilters();
        if (filters.size()>0){
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                if ("task_no".equals(property)){
                    String value= (String) filter.getValue();
                    if (value!=null){
                        task_no = value;
                    }
                }else {
                    String value= (String) filter.getValue();
                    if (value!=null){
                        casing_model = value;
                    }
                }
                filters.remove(filter);
                i--;
            }
            StringBuilder sqlBuild = new StringBuilder("select task_no,casing_model,entity_createdate from tasks where task_status = -1");
            if (!task_no.isEmpty()){
                sqlBuild.append(" and task_no like concat('%','").append(task_no).append("','%')");
            }
            if (!casing_model.isEmpty()){//like concat('%',#{roleName},'%')
                sqlBuild.append(" and casing_model like concat('%','").append(casing_model).append("','%')");
            }
            if (task_no.isEmpty()&&casing_model.isEmpty()){
//                sql = "select task_no,casing_model,entity_createdate from tasks where task_status = -1 and entity_createdate >= NOW() - INTERVAL 7 DAY order by entity_createdate";
                sql = "select task_no,casing_model,entity_createdate from tasks where task_status = -1 order by entity_createdate";
                condition.setSQL(sql);
                Page<Map<String, Object>> page = super.findPage(condition);
                return page;
            }
            sqlBuild.append(" order by entity_createdate");
            condition.setSQL(String.valueOf(sqlBuild));
            Page<Map<String, Object>> page = super.findPage(condition);
            return page;
        }
        sql = "select task_no,casing_model,entity_createdate from tasks where task_status = -1 order by entity_createdate";
        condition.setSQL(sql);
        Page<Map<String, Object>> page = super.findPage(condition);
        return page;
    }

    public Tasks findBySto2AndStatus(String station_no, int task_status) {
        String jpql = "from Tasks where station_no=:station_no and task_status=:task_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no",station_no);
        map.put("task_status",task_status);
        return super.find(jpql,map);
    }

    public Tasks queryByStatusAndStationNo2AndNo3(List<Integer> taskStatusList, String station_no2, List<String> station_no3s) {
        String jpql = "from Tasks where task_status in (:taskStatusList)";

        HashMap<String, Object> paramMap = new HashMap<>();
        paramMap.put("taskStatusList",taskStatusList);

        if(StringUtils.isNotEmpty(station_no2)){
            jpql += " and station_no=:station_no2 ";
            paramMap.put("station_no2",station_no2);
        }
        if(station_no3s != null && station_no3s.size() > 0){
            if(station_no3s.size() == 1){
                jpql += "  AND ( station_no3=:station_no3 OR station_no3 IS NULL OR station_no3 ='' )";
                paramMap.put("station_no3",station_no3s.get(0));
            }else{
                jpql += "  AND ( station_no3 in (:station_no3s) OR station_no3 IS NULL OR station_no3 ='' )";
            }
        }
        jpql += " ORDER BY task_status desc, entity_createdate";

        return find(jpql,paramMap);
    }

    public void updateStatus(Tasks tasks) {
        String sql = "update tasks set task_status =" + tasks.getTask_status() + ",station_no=null,station_no3=null where task_no = '" + tasks.getTask_no() + "'";
        execteSql(sql,null);
    }

    public void updateStatusById(String id, int task_status, String parentId, String station_no3,String ccs_pallet_no) {
        String sql = "update tasks set task_status = "+task_status+",station_no = '"+parentId+"',station_no3 = '"+station_no3+"',target_ccs_pallet_no='"+ccs_pallet_no+"'  where id = '"+id+"'";
        execteSql(sql,null);
    }

    public void updateCcsNoById(String id) {
        String sql = "update tasks set target_ccs_pallet_no = null where id = '"+id+"'";
        execteSql(sql,null);
    }

    public Map<String,Object> findByStationNo3AndNoStatus(String station_no3, int i) {
        String sql = "select * from tasks where station_no3 = '" + station_no3 + "' and status != -1 order by entity_createdate desc limit 1";
        List<Map<String, Object>> bySql = super.findBySql(sql);
        if (null != bySql && bySql.size() > 0) {
            return bySql.get(0);
        }
        return null;
    }

    public List<Map<String, Object>> getTaskByStationNo3AndStatus(String station_no3, int i) {
        //获取三级工位下正在执行的任务。
        String sql = "select * from tasks where station_no3 = '" + station_no3 + "' and task_status ='" + i + "'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> queryByStructureAndStatus(String structure_model) {
        String sql = "select * from tasks where structure_model = '"+structure_model+"' and task_status <= 1";
        return super.findBySql(sql);
    }

    public void updateForceFinishStatusByTaskNo(String taskNo,int forceFinishStatus){
        String sql = "update tasks set force_finish_status = " + forceFinishStatus + " where task_no = '" + taskNo + "'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findByStationNoAndStatusAndPartModel(String parentStation, String part_model, int status) {
        String sql = "select b.part_flow from tasks a INNER JOIN task_parts b on a.id = b.task_id " +
                "where a.station_no = '"+parentStation+"' and a.task_status = '"+status+"' and b.part_model = '"+part_model+"'";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findTaskNoAndSortNumber(String task_no,int sort_number){
        String sql = "select a.task_no,a.casing_model,b.sort_number,b.part_group_name,b.part_flow,b.graph_code_content,b.plain_code_content,b.coding_result from tasks a left join task_parts b on a.id = b.task_id where a.task_no = '"+task_no+"' and b.sort_number = '"+sort_number+"'";
        return findBySql(sql);
    }

    public List<Map<String, Object>> findTaskNoAndSortNumber(String part_model,String part_no){
        String sql = "select a.task_no,a.casing_model,b.sort_number,b.part_group_name,b.part_flow,b.graph_code_content,b.plain_code_content,b.coding_result from tasks a left join task_parts b on a.id = b.task_id where a.task_status in (1,3) and b.part_model = '"+part_model+"' and b.part_no = '"+part_no+"' order by a.task_status asc limit 1";
        return findBySql(sql);
    }

    public Tasks getFirstTaskBeforeDate(Date entity_createdate){
        String jpql = "from Tasks where entity_createdate < :entity_createdate order by entity_createdate asc";

        HashMap<String, Object> paramMap = new HashMap<>();
        paramMap.put("entity_createdate",entity_createdate);
        return find(jpql,paramMap);
    }

    public List<Tasks> findTaskList(String task_group_no){
        String jpql = "from Tasks where task_group_no=:task_group_no";
        HashMap<String, Object> paramMap = new HashMap<>();
        paramMap.put("task_group_no",task_group_no);
        return findAll(jpql,paramMap);
    }
    public Tasks findTask(){
        String sql = "from Tasks where task_status='-1' ORDER BY entity_createdate";
        return find(sql,null);
    }
}
