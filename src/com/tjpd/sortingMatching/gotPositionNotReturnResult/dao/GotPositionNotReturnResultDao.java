package com.tjpd.sortingMatching.gotPositionNotReturnResult.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class GotPositionNotReturnResultDao extends BaseDao<GotPositionNotReturnResult> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "SELECT *,DATE_FORMAT(request_time,'%Y-%m-%d %H:%i:%s') request_time_str  FROM got_position_not_return_result ORDER BY entity_createdate DESC";
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public void deleteByTaskNoAndModelAndSortNo(String task_no, String casing_model, Integer sort_no) {
        String sql = "delete from got_position_not_return_result where task_no = '" + task_no
                + "' and casing_model = '" + casing_model + "' and sort_number = " + sort_no;
        execteSql(sql, null);
    }

    public List<Map<String, Object>> selectByTaskNoAndModelAndSortNo(String task_no, String casing_model, Integer sort_no) {
        String sql = "select * from got_position_not_return_result where task_no = '" + task_no
                + "' and casing_model = '" + casing_model + "' and sort_number = " + sort_no;
        return findBySql(sql, null);
    }

    public void deleteByPartModelAndStationNo2(String part_model, String station_no2) {
        String sql = "delete from got_position_not_return_result where part_model = '" + part_model
                + "' and station_no2 = '" + station_no2 + "' and task_no is null " +
                " order by entity_createdate limit 1";
        execteSql(sql, null);
    }

    public void deleteByStationNo2(String station_no2) {
        String sql = "delete from got_position_not_return_result where station_no2 = '" + station_no2 + "'";
        execteSql(sql, null);
    }

    public void deleteByPartModelAndStationNo3(String part_model, String station_no3) {
        String sql = "delete from got_position_not_return_result where part_model = '" + part_model
                + "' and station_no3 = '" + station_no3 + "' and task_no is null " +
                " order by entity_createdate limit 1";
        execteSql(sql, null);
    }

    public void deleteByPalletAndSortNo(String pallet_position_no, Integer sort_number) {
        String sql = "delete from got_position_not_return_result where pallet_position_no = '" + pallet_position_no
                + "' and sort_number = '" + sort_number;
        execteSql(sql, null);
    }

    /**
     * 根据托盘位置编号查询“已请求托盘位置未返回码盘结果表”
     *
     * @param pallet_position_id
     * @return
     */
    public List<Map<String, Object>> findByPalletPositionNo(String pallet_position_id,String eliminateId) {
        String sql = "select * from got_position_not_return_result where pallet_position_no = '" + pallet_position_id + "'";
        if(StringUtils.isNotEmpty(eliminateId)){
            sql += " and id != '"+eliminateId+"' ";
        }
        return findBySql(sql);
    }

//    public GotPositionNotReturnResult findByTaskNumberAndStation2Or3(String taskNumber, String station_no2, String station_no3) {
//        String jpql = "from GotPositionNotReturnResult where taskNumber =:taskNumber " +
//                " and station_no2 =:station_no2 and station_no3 =:station_no3";
//        Map<String, Object> param = new HashMap<>();
//        param.put("taskNumber", taskNumber);
//        param.put("station_no2", station_no2);
//        param.put("station_no3", station_no3);
//        return find(jpql, param);
//    }

    public List<GotPositionNotReturnResult> findByTaskNumberAndStation2(String task_no, String station_no2) {
        String jpql = "from GotPositionNotReturnResult where task_no =:task_no " +
                " and station_no2 =:station_no2 ";
        Map<String, Object> param = new HashMap<>();
        param.put("task_no", task_no);
        param.put("station_no2", station_no2);
//        param.put("station_no3", station_no3);
        return findAll(jpql, param);
    }

    public List<GotPositionNotReturnResult> findByTaskNumberAndStation2(String task_no, String station_no2,String eliminateId) {
        String jpql = "from GotPositionNotReturnResult where task_no =:task_no " +
                " and station_no2 =:station_no2 ";
        if(StringUtils.isNotEmpty(eliminateId)){
            jpql += " and id != '"+eliminateId+"' ";
        }
        Map<String, Object> param = new HashMap<>();
        param.put("task_no", task_no);
        param.put("station_no2", station_no2);
//        param.put("station_no3", station_no3);
        return findAll(jpql, param);
    }

    public GotPositionNotReturnResult findByTaskNumberAndSortNo(String task_no, Integer sort_number) {
        String jpql = "from GotPositionNotReturnResult where task_no =:task_no " +
                " and sort_number =:sort_number ";
        Map<String, Object> param = new HashMap<>();
        param.put("task_no", task_no);
        param.put("sort_number", sort_number);
//        param.put("station_no3", station_no3);
        return find(jpql, param);
    }

    public GotPositionNotReturnResult getByPreStackPartIdAndSortNumber(String pallet_pre_stack_part_id, int sort_no) {
        String jpql = "from GotPositionNotReturnResult where pallet_pre_stack_part_id =:pallet_pre_stack_part_id " +
                " and sort_number =:sort_number ";
        Map<String, Object> param = new HashMap<>();
        param.put("pallet_pre_stack_part_id", pallet_pre_stack_part_id);
        param.put("sort_number", sort_no);
        return find(jpql, param);
    }

    public List<Map<String, Object>> findByTaskNoAndStation2(String task_no, String stationNo2) {
        String sql = "select * from got_position_not_return_result where task_no = '"+task_no+"' and station_no2 = '"+stationNo2+"' ";
        return findBySql(sql,null);
    }

    public GotPositionNotReturnResult findIdByCondition(String task_no, String sort_number, String station_no2) {
        String jpql = "from GotPositionNotReturnResult where task_no=:task_no and sort_number=:sort_number and station_no2=:station_no2";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("sort_number",Integer.valueOf(sort_number));
        map.put("station_no2",station_no2);
        GotPositionNotReturnResult gotPositionNotReturnResult = find(jpql, map);
        return gotPositionNotReturnResult;
    }

    public void deleteById(String id) {
        String sql = "delete from got_position_not_return_result where id = '"+id+"'";
        execteSql(sql,null);
    }
}
