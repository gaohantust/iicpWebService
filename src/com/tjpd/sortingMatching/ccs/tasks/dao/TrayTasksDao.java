package com.tjpd.sortingMatching.ccs.tasks.dao;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;


@Repository
public class TrayTasksDao extends BaseDao<Tasks> {
    @Autowired
    private ReceiveTaskDao receiveTaskDao;
    @Autowired
    private DictionaryService dictionaryService;
    public List<Map<String, Object>> queryCountBy(JSONObject data) {
        String task_no = data.getString("task_no");
        String layer_number = data.getString("layerNum");
        //Integer task_status = data.getInteger("task_status");
        Tasks task = receiveTaskDao.findByField("task_no", task_no);
        StringBuilder sql = new StringBuilder();
        if (task == null){
            return null;
        }
        Integer task_type = task.getTask_type();
        if (task_type == 1){
            layer_number = "0";
        }
        sql.append("select mpr.sort_number,mpr.part_model,mpr.size_type_no,pst.size_type_name,sp.part_length,sp.part_width,sp.part_thickness,count(1) as partCount,CONCAT('(',spc.code_x_part,',',spc.code_y_part,')') AS xyLocation from ");
        int task_status = task.getTask_status();
        if (task_status < 3){
            sql.append("matching_part_realtimes ");
        }else {
            sql.append("matching_results ");
        }
        layer_number = "and mpr.layer_number = " + layer_number;
        String condition = "mpr inner join standard_parts sp on mpr.part_model = sp.part_model " +
                "left join part_size_types pst on mpr.size_type_no = pst.size_type_no " +
                "left join standard_part_codings spc on sp.id = spc.standard_part_id " +
                "where mpr.task_no = '" + task_no + "' " +layer_number + " group by mpr.part_model,mpr.size_type_no,sp.part_length,sp.part_width,sp.part_thickness,spc.code_x_part,spc.code_y_part "+
                "order by mpr.size_type_no desc,mpr.part_model asc";
        sql.append(condition);
        return super.findBySql(String.valueOf(sql));
    }

    public Page<Map<String, Object>> queryList(JSONObject jsonObject) {
        QueryCondition condition = jsonObject.getObject("condition", QueryCondition.class);
        String start_time =null;
        String end_time =null;
        String task_no = null;
        String station_no3 = null;
        String task_status = null;
        List<Filter> filters = condition.getFilters();
        for (int i = 0; i < filters.size(); i++) {
            Filter filter = filters.get(i);
            String property = filter.getProperty();
            Object value = filter.getValue();
            if ("start_time".equals(property)){
                start_time = StringUtils.getStringValue(value);
            }
            if ("end_time".equals(property)){
                end_time = StringUtils.getStringValue(value);
            }
            if ("task_no".equals(property)){
                task_no = StringUtils.getStringValue(value);
            }
            if ("station_no3".equals(property)){
                station_no3 = StringUtils.getStringValue(value);
            }
            if ("task_status".equals(property)){
                task_status = StringUtils.getStringValue(value);
            }
            filters.remove(i);
            i--;
        }
        String whereSql = "";
        if (StringUtils.isNotEmpty(start_time)){
            whereSql += " and t.entity_createdate >= '"+start_time+"'";
        }
        if (StringUtils.isNotEmpty(end_time)){
            whereSql += " and t.entity_createdate <= '"+end_time+"'";
        }
        if (StringUtils.isNotEmpty(task_no)){
            whereSql += " and t.task_no = '"+task_no+"'";
        }
        if (StringUtils.isNotEmpty(station_no3)){
            whereSql += " and t.station_no3 = '"+station_no3+"'";
        }
        if (StringUtils.isNotEmpty(task_status)){
            whereSql += " and t.task_status = '"+task_status+"'";
        }
        String taskType = jsonObject.getString("taskType");
        String sql = "select t.id,t.task_no,t.entity_createdate,t.task_status,t.station_no3,t.structure_model,t.target_ccs_pallet_no,pt.size_type_name from tasks t" +
                " left join pallet_types pt on t.target_pallet_type_id = pt.id " +
                " where 1=1 " +whereSql+
                " and t.task_type=" + taskType + " order by t.entity_createdate DESC";
        condition.setSQL(sql);
        condition.addDicReplace("task_status", "task_status", "task_status_str");//任务状态
        return super.findPage(condition);
    }

    public void finish(String taskNo) {
        String sql = "update tasks set task_status=99,force_finish_status=1 where task_no=" + "'" + taskNo + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> queryStationName() {
        String sql = "SELECT station_name,station_no FROM stations GROUP BY station_name;";
        return super.findBySql(sql);
    }

    public void updateStatusByTaskNo(String taskNo,int status) {
        String sql ="update tasks set force_finish_status = "+status;
        execteSql(sql,null);
    }

    public List<Map<String, Object>> getTaskNoAndTaskStatusByStationno3(String stationNo3) {
        String sql = "select task_no,status from tasks where station_no3='" + stationNo3 + "'";
        return super.findBySql(sql);
    }

    public JSONObject queryCombiningLayerInfo(JSONObject data) {
        JSONObject jsonResult = new JSONObject();
        String structureModel = data.getString("structure_model");
        String taskNo = data.getString("task_no");
        String sql1 = "select * from structure_parts where structure_model = '"+structureModel+"'";
        List<Map<String, Object>> mapList1 = super.findBySql(sql1);
        String sql2 = "select * from task_layers where task_no = '"+taskNo+"' order by layer_number asc";
        List<Map<String, Object>> mapList2 = super.findBySql(sql2);
        for (Map<String, Object> map : mapList2) {
            String status = StringUtils.getStringValue(map.get("status"));
            String casingStatus = dictionaryService.replace("casing_status", status);
            map.put("casing_status",casingStatus);
        }
        jsonResult.put("layerBasicInfo",mapList1);
        jsonResult.put("layerDetailInfo",mapList2);
        return jsonResult;
    }
}
