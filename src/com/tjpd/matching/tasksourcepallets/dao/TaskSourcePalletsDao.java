package com.tjpd.matching.tasksourcepallets.dao;

import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author zhangyong
 * @date 2023/9/26 14:18
 */
@Repository
public class TaskSourcePalletsDao  extends BaseDao<TaskSourcePallets> {

    public List<Map<String, Object>> getByStationNo3AndStatus(String stationNo3, Integer status) {
        String sql = "select * from task_source_pallets where 1=1 ";
        if(StringUtils.isNotEmpty(stationNo3)){
            sql += " and station_no3 = '" + stationNo3 + "'";
        }
        if(status != null){
            sql += " and status = " + status;
        }
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> queryInfo(String task_no) {
        String sql = "select source_pallet_no,source_pallet_position_no,source_pallet_status from task_source_pallets where source_pallet_status != -1 and task_no = "+task_no;
        return super.findBySql(sql);
    }

    public void updByPalletNo(String sourcePalletNo) {
        String sql = "update task_source_pallets set source_pallet_status = 0 where source_pallet_no ="+"'"+sourcePalletNo+"'";
        execteSql(sql,null);
    }

    public void updTargetByPalletNo(String sourcePalletNo) {
        String sql = "update task_source_pallets set target_pallet_no =null where source_pallet_no ="+"'"+sourcePalletNo+"'";
        execteSql(sql,null);
    }

    public void updSourcePallets(String task_no,String task_source_pallets) {
        String sql = "update task_source_pallets set source_pallet_status =0,target_pallet_no = '',task_no='' where task_no = "+"'"+task_no+"'"
                +" and source_pallet_status ="+"'"+task_source_pallets+"'";
        execteSql(sql,null);
    }

    public void updateByPositionNo(String pallet_position_no, TaskSourcePallets taskSourcePallets) {
        String sql = "update task_source_pallets set source_pallet_no ="+taskSourcePallets.getSource_pallet_no()+"," +
                "source_ccs_pallet_no = "+taskSourcePallets.getSource_ccs_pallet_no()+"," +
                "source_pallet_status= -2 " +
                "where source_pallet_position_no = "+"'"+pallet_position_no+"'"
                +" and source_ccs_pallet_no = -3 ";
        execteSql(sql,null);

    }

    public TaskSourcePallets findIsOrNot(String task_no, String station_no3, String pallet_position_no, int status) {
        String jpql = "from TaskSourcePallets where task_no=:task_no and station_no3=:station_no3 and source_pallet_position_no=:pallet_position_no and source_pallet_status=:status";
        Map<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("station_no3",station_no3);
        map.put("pallet_position_no",pallet_position_no);
        map.put("status",status);
        TaskSourcePallets taskSourcePallets = super.find(jpql, map);
        return taskSourcePallets;

    }

    public void deletByPalletPositionNoAndStatus(String pallet_position_no, int status) {
        String sql = "delete from task_source_pallets where pallet_position_no = '" + pallet_position_no + "'"+" and status ="+"'"+status+"'";
        execteSql(sql,null);
    }

    public List<TaskSourcePallets> queryByPalletPositionNoAndStatus(String station_no3, int status) {
        String jpql = "from TaskSourcePallets where station_no3=:station_no3 and source_pallet_status=:status";
        Map<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("status",status);
        List<TaskSourcePallets> taskSourcePallets = super.findAll(jpql, map);
        return taskSourcePallets;
    }

    public void deletByStationNoAndStatus(String station_no3, int status, String pallet_position_no) {
        String sql = "delete from task_source_pallets where station_no3 = '" + station_no3 + "'"+" and source_pallet_status ="+"'"+status+"'"+" and source_pallet_position_no!="+"'"+pallet_position_no+"'";
        execteSql(sql,null);
    }

    public void updBySourcePalletPositionNo(String pallet_position_id, int status,String ccs_pallet_no) {
        String sql = "update task_source_pallets set source_pallet_status ="+"'"+status+"',source_ccs_pallet_no = '"+ccs_pallet_no+"' where source_pallet_position_no = "+"'"+pallet_position_id+"'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> queryByTaskNoAndStationNo3(String task_no, String station_no3) {
        String sql = "select a.* from task_source_pallets a left join PALLET_POSITIONS b on b.id = a.source_pallet_position_no where task_no=:task_no and station_no3=:station_no3 and b.pallet_state = 1";
//        String jpql = "from TaskSourcePallets a left join PALLET_POSITIONS b on b.id = a.source_pallet_position_no where task_no=:task_no and station_no3=:station_no3 and b.pallet_state = 1";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("station_no3",station_no3);
        return findBySql(sql, map);
    }

    public void updateById(String id) {
        //更新“生产任务来料托盘表”中“任务编号”为空 、“执行状态”为0未执行、“目标托盘编号”为空   (2)更新条件：ID为“已分拣完成的生产任务来料托盘实体”的“ID”。
        String sql = "update task_source_pallets set task_no = '', source_pallet_status = 0, target_pallet_no = ''  where id = " + "'" + id + "'";
        execteSql(sql,null);
    }

    public List<TaskSourcePallets> findSourcePalletNo(String task_no,Integer source_pallet_status){
        String jpql = "from TaskSourcePallets where task_no=:task_no and source_pallet_status=:source_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("source_pallet_status",source_pallet_status);
        return super.findAll(jpql,map);
    }

    public void updateStatus(String sourcePalletNo, String task_no, String stationNo) {
        //更新更新 生产任务来料托盘表 状态为0未执行、生产任务编号为空、目标托盘编号为空
        String sql = "update task_source_pallets set task_no = null, source_pallet_status = 0, target_pallet_no = null  where source_pallet_no != " + "'" + sourcePalletNo + "'"+" and task_no = "+"'"+task_no+"'"+" and station_no3 = "+"'"+stationNo+"'";
        execteSql(sql,null);
    }

    public List<TaskSourcePallets> queryByTaskNoAndStationNoAndStatus(String task_no,String station_no3,int source_pallet_status) {
        String jpql = "from TaskSourcePallets where task_no=:task_no and station_no3=:station_no3 and source_pallet_status=:source_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("station_no3",station_no3);
        map.put("source_pallet_status",source_pallet_status);
        return super.findAll(jpql,map);
    }
    public void updateTaskNoAndTargetPalletEmpty(String task_no,String station_no3){
        String sql = "update task_source_pallets set task_no = '' ,target_pallet_no = '' where task_no = '"+task_no+"' and station_no3 = '"+station_no3+"' and source_pallet_status in (-2,0)";
        execteSql(sql,null);
    }
    public void updateTaskNoAndTargetPalletEmptyAndStatusInitial(String task_no,String station_no3){
        String sql = "update task_source_pallets set task_no = '' ,target_pallet_no = '',source_pallet_status=0 where task_no = '"+task_no+"' and station_no3 = '"+station_no3+"' and source_pallet_status =1";
        execteSql(sql,null);
    }

    public void updateSourcePalletStatusById(String id,String target_pallet_no) {
        String sql ="update task_source_pallets set source_pallet_status = 1,target_pallet_no = '"+target_pallet_no+"' where id = '"+id+"'";
        execteSql(sql,null);
    }

    public List<TaskSourcePallets> queryByTaskNoAndStationNo(String task_no, String station_no3) {
        String jpql = "from TaskSourcePallets where task_no=:task_no and station_no3=:station_no3";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("station_no3",station_no3);
        return super.findAll(jpql,map);
    }

    public void updateByTaskNoAndStationNo3(String task_no, String station_no3) {
        String sql = "update task_source_pallets set preplan_status = 1 where task_no = '"+task_no+"' and station_no3 = '"+station_no3+"'";
        execteSql(sql,null);
    }

    public void updateByPalletNo(String unPlanedSourcePalletNo) {
        String sql = "update task_source_pallets set preplan_status = 1 where source_pallet_no = '"+unPlanedSourcePalletNo+"'";
        execteSql(sql,null);
    }

    public void updateByParamPalletNo(String palletNoParam, String pallet_no, String css_pallet_no, String pallet_position_no, String taskNo) {
        String sql = "UPDATE task_source_pallets " +
                "SET source_pallet_no = '" + pallet_no + "'," +
                "    source_ccs_pallet_no = '" + css_pallet_no + "'," +
                "    source_pallet_position_no = '" + pallet_position_no + "'," +
                "    source_pallet_status = -2" +
                " WHERE source_pallet_no ='" + palletNoParam + "'" +
                "  AND source_pallet_status = -3 and task_no='" + taskNo + "'";
        execteSql(sql, null);
    }

    public void deletePallet(String source_pallet_no){
        String sql = "delete from task_source_pallets where source_pallet_no = '"+source_pallet_no+"'";
        execteSql(sql,null);
    }

    public TaskSourcePallets findSourcePalletByPalletNo(String target_pallet_no, int source_pallet_status) {
        String jpql = "from TaskSourcePallets where target_pallet_no=:target_pallet_no and source_pallet_status=:source_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("target_pallet_no",target_pallet_no);
        map.put("source_pallet_status",source_pallet_status);
        return super.find(jpql,map);
    }

    public TaskSourcePallets getBySourceStatusAndTaskNo(String task_no, int source_pallet_status) {
        String jpql = "from TaskSourcePallets where task_no=:task_no and source_pallet_status=:source_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("source_pallet_status",source_pallet_status);
        TaskSourcePallets taskSourcePallets = super.find(jpql, map);
        return taskSourcePallets;
    }

    public void updateByUnPlanNo(String unPlanedSourcePalletNo) {
        String sql = "update task_source_pallets set preplan_status=1 where source_pallet_no='" + unPlanedSourcePalletNo + "'";
        execteSql(sql, null);
    }

    public TaskSourcePallets queryByStationAndStatus(String station_no3, int source_pallet_status) {
        String jpql = "from TaskSourcePallets where station_no3=:station_no3 and source_pallet_status=:source_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("source_pallet_status",source_pallet_status);
        return super.find(jpql,map);
    }

    public List<TaskSourcePallets> findSourceCcsPallet(String source_ccs_pallet_no){
        String jpql = "from TaskSourcePallets where source_ccs_pallet_no=:source_ccs_pallet_no";
        HashMap<String, Object> map = new HashMap<>();
        map.put("source_ccs_pallet_no",source_ccs_pallet_no);
        return super.findAll(jpql,map);
    }
}
