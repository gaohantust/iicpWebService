package com.tjpd.matching.tasktargetpallets.dao;

import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Repository
public class TaskTargetPalletsDao extends BaseDao<TaskTargetPallets> {

    public List findProductTasks(String station_no3) {
        String sql = "select t.task_no from tasks t left join task_target_pallets ttp on t.station_no3 = ttp.station_no3 where ttp.station_no3= "+station_no3
                +" and t.task_status = 1 and (t.task_type = 1 or 2)";
        return super.findAll(sql);
    }

    public List<Map<String, Object>> getByStationNo3AndStatus(String stationNo3, Integer status) {
        String sql = "select * from task_target_pallets where 1=1 ";
        if(StringUtils.isNotEmpty(stationNo3)){
            sql += " and station_no3 = '" + stationNo3 + "'";
        }
        if(status != null){
            sql += " and status = " + status;
        }
        return findBySql(sql, null);
    }

    public void updatePalletStatus(String target_pallet_no,int status){
        String sql = "update task_target_pallets set target_pallet_status = '"+status+"' where target_pallet_no = '"+target_pallet_no+"' ";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> queryInfo(String task_no) {
        String sql = "select ttp.target_pallet_no,ttp.target_pallet_position_no,ttp.target_pallet_status,ttp.target_ccs_pallet_no," +
                "pp.pallet_state,pb.status " +
                "from task_target_pallets ttp " +
                "left join pallet_positions pp on ttp.target_pallet_position_no = pp.pallet_position_no " +
                "right join pallet_basic pb on pb.pallet_no = ttp.target_pallet_no " +
                "where target_pallet_status != -1 and pb.pallet_usage = 2 and task_no = '"+task_no+"'";
        List<Map<String, Object>> bySql = super.findBySql(sql);
        return bySql;
        /**
         * "select tsp.task_no,tsp.source_pallet_position_no,tsp.source_pallet_no,tsp.target_pallet_no,tsp.source_pallet_status," +
         *                         "pb.status,pb.ccs_pallet_no,pp.pallet_state " +
         *                         "from pallet_basic pb " +
         *                         "left join station_pallet_relations spr on pb.pallet_position_id = spr.pallet_position_id " +
         *                         "left join task_source_pallets tsp on spr.pallet_position_id = tsp.source_pallet_position_no " +
         *                         "left join pallet_positions pp on pb.pallet_position_id = pp.pallet_position_no " +
         *                         "where spr.station_id = '" + stationNo3 + "' and pb.status in (-3,-2,1,8)  and pb.pallet_usage = 1";
         */
    }

    public void updByPalletNo(String targetPalletNo) {
        String sql = "update task_target_pallets set target_pallet_status = 2 where target_pallet_no = "+"'"+targetPalletNo+"'";
        execteSql(sql,null);
    }

    public void updTasks(String task_no,String status) {
        String sql = "update task_target_pallets set target_pallet_status = 2 where task_no = "+"'"+task_no+"'"+" and target_pallet_status = "+status;
        execteSql(sql,null);
    }

    public TaskTargetPallets queryByTaskNo(String task_no) {
        String jpql = "from TaskTargetPallets where target_pallet_status=:target_pallet_status and task_no=:task_no";
        HashMap<String, Object> map = new HashMap<>();
        map.put("target_pallet_status",1);
        map.put("task_no",task_no);
        TaskTargetPallets taskTargetPallets = super.find(jpql,map);
        return taskTargetPallets;
    }

    /**
     * @author maohaiyang
     * @date 2023/10/27
     */
    public TaskTargetPallets getByStationNo3AndTarPalletStatus(String station_no3, Integer target_pallet_status) {
        String jpql = "from TaskTargetPallets ";
        if(StringUtils.isNotEmpty(station_no3)){
            jpql += " where station_no3=:station_no3";
        }
        if(target_pallet_status != null){
            jpql += " and target_pallet_status=:target_pallet_status";
        }
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("target_pallet_status",target_pallet_status);
        return find(jpql, map);
    }

    public void updBySourcePalletPositionNo(String pallet_position_id, int status,String ccs_pallet_no,int is_first_use) {
        String sql = "update task_target_pallets set is_first_use = " + is_first_use + ", target_pallet_status ="+"'"+status+
                "',target_ccs_pallet_no = '"+ccs_pallet_no+"' where target_pallet_position_no = "+"'"+pallet_position_id+"'";
        execteSql(sql,null);
    }

    public List<TaskTargetPallets> queryByStation3AndTaskNoAndStatus(String task_no, String station_no3, int target_pallet_status) {
        String jpql = "from TaskTargetPallets where task_no=:task_no and station_no3=:station_no3 and target_pallet_status=:target_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("station_no3",station_no3);
        map.put("target_pallet_status",target_pallet_status);
        return super.findAll(jpql,map);
    }

    public List<TaskTargetPallets> queryByStationNo3AndStatus(String station_no3, int target_pallet_status) {
        String jpql = "from TaskTargetPallets where station_no3=:station_no3 and target_pallet_status!=:target_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("target_pallet_status",target_pallet_status);
        return super.findAll(jpql,map);
    }

    public List<TaskTargetPallets> queryByTaskNoAndStation3No(String task_no, String station_no3) {
        String jpql = "from TaskTargetPallets where station_no3=:station_no3 and task_no=:task_no order by target_pallet_status";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("task_no",task_no);
        return super.findAll(jpql,map);
    }

    public List<TaskTargetPallets> queryByTaskNoAndStation3NoAndStatusNotTo2(String task_no, String station_no3) {
        String jpql = "from TaskTargetPallets where station_no3=:station_no3 and task_no=:task_no and target_pallet_status != 2";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("task_no",task_no);
        return super.findAll(jpql,map);
    }

    public void updateTargetPalletStatusById(String id) {
        String sql = "update task_target_pallets set target_pallet_status = 1 where id = '"+id+"'";
        execteSql(sql,null);
    }

    public String findTargetPalletNo(String task_no, String pallet_position_no) {
        String sql = "select target_pallet_no from task_target_pallets where task_no = '"+task_no+"' and pallet_position_no = '"+pallet_position_no+"'";
        List<Map<String, Object>> result = super.findBySql(sql);
        String target_pallet_no = StringUtils.getStringValue(result.get(0).get("target_pallet_no"));
        return target_pallet_no;
    }

    public List<Map<String, Object>> queryTaskNoByPalletNo(String pallet_no) {
        String sql = "select task_no from task_target_pallets where target_pallet_no = '"+pallet_no+"'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> findByTaskNoAndTargetPalletStatus(String taskNo, int target_pallet_status) {
        String sql = "select * from task_target_pallets where task_no='" + taskNo + "' and target_pallet_status ='" + target_pallet_status + "'";
        return super.findBySql(sql);
    }
    public List<Map<String, Object>> findTargetPalletNo(String target_ccs_pallet_no) {
        String sql = "select * from task_target_pallets where target_ccs_pallet_no ='" + target_ccs_pallet_no + "' ";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> findTaskTargetPallets(String taskNo) {
        String sql = "select id from task_target_pallets where task_no ='" + taskNo + "' and target_pallet_status!=2 ";
        return super.findBySql(sql);
    }

    public TaskTargetPallets findTargetCcsPalletNoAndTaskNo(String target_ccs_pallet_no,String task_no){
        String jpql = "from TaskTargetPallets where target_ccs_pallet_no=:target_ccs_pallet_no and task_no=:task_no";
        HashMap<String, Object> map = new HashMap<>();
        map.put("target_ccs_pallet_no",target_ccs_pallet_no);
        map.put("task_no",task_no);
        return find(jpql, map);
    }
    public List<TaskTargetPallets> findStationNo2(String station_no2){
        String jpql = "from TaskTargetPallets where station_no2=:station_no2 and target_pallet_status!=2";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no2",station_no2);
        return super.findAll(jpql,map);
    }
}
