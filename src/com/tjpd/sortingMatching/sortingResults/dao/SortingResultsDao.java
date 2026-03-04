package com.tjpd.sortingMatching.sortingResults.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SortingResultsDao extends BaseDao<SortingResults> {

    /**
     * 通过任务编号查询分拣结果基础表信息
     * @param task_no
     */
    public List<Map<String, Object>> findTaskNo(String task_no){
        String sql = "select id from SORTING_RESULTS where task_no = '"+task_no+"'";
        return findBySql(sql, null);
    }

    /**
     * 通过任务编号和停靠位查找分拣结果信息
     * @param task_no    任务编号
     * @param station_no 停靠位
     */
    public List<Map<String, Object>> getSortResultByTaskNoAndStationNo(String task_no,String station_no){
        String sql = " SELECT" +
                " sr.casing_model," +
                " ( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.sorting_result_station_id = srs.id  ) qty," +
                " ( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.sorting_result_station_id = srs.id AND d.sorted_state not in (8,9,10,11,12,30) ) need_grab_qty," +
                " DATE_FORMAT(srs.start_time,'%Y-%m-%d %H:%i:%s') start_time," +
                " DATE_FORMAT(srs.end_time,'%Y-%m-%d %H:%i:%s') end_time " +
                " FROM" +
                " sorting_results sr" +
                " LEFT JOIN sorting_result_stations srs ON srs.sorting_results_id = sr.id" +
                " WHERE" +
                " sr.task_no = '" + task_no + "' " +
                " AND srs.station_no2 = '" + station_no + "'";
        return findBySql(sql, null);
    }

    /**
     * 通过任务编号和停靠位查找分拣工件信息
     * @param task_no    任务编号
     * @param station_no 停靠位
     */
    public List<Map<String, Object>> getSortPartsByTaskNoAndStationNo(String task_no,String station_no){
        String sql = "select" +
                " srp.part_model,srp.station_no3," +
                " DATE_FORMAT(srp.start_time,'%Y-%m-%d %H:%i:%s') start_time," +
                " DATE_FORMAT(srp.end_time,'%Y-%m-%d %H:%i:%s') end_time," +
                " tp.process_route," +
                " srp.sorted_state, " +
                " tp.graph_code_content, " +
                " tp.part_weight as weight, " +
                " tp.others, " +
                " tp.plain_code_content,tp.part_no,tp.sort_number,tp.code_x_part,tp.code_y_part, " +
                " tp.pallet_type_no, " +
                " tp.pallet_position_no, " +
                " tp.ccs_pallet_no " +
                " from" +
                " sorting_results sr" +
                " inner join sorting_result_stations srs on srs.sorting_results_id = sr.id" +
                " inner join sorting_result_parts srp on srp.sorting_result_station_id = srs.id" +
                " left join tasks t on t.task_no = sr.task_no" +
                " left join task_parts tp on tp.task_id = t.task_no " +
                " AND tp.sort_number = srp.sort_number " +
//                " and tp.part_model = srp.part_model " +
                " where" +
                " sr.task_no = '" + task_no + "' " +
                " and srs.station_no2 = '" + station_no + "'";
        return findBySql(sql, null);
    }

    /**
     *
     * @param steel_no
     * @param sort_no
     * @param stationNoL3
     * @return
     */
    public List<Map<String, Object>> getSortingResultInfo(String steel_no, Integer sort_no, String stationNoL3) {

        String sql = "SELECT " +
                " srp.part_model  " +
                "FROM " +
                " sorting_results sr " +
                " INNER JOIN sorting_result_stations srs ON sr.id = srs.sorting_results_id " +
                " INNER JOIN sorting_result_parts srp ON srs.id = srp.sorting_result_station_id  " +
                "WHERE " +
                " sr.task_no = '"+steel_no+"'  " +
                " AND srp.station_no3 = '"+stationNoL3+"'  " +
                " AND srp.sort_number = '"+sort_no+"'"+
                " AND srp.sorted_state <>-1";
        return findBySql(sql,null);
    }

    public void updateSortedState(String joint_grab_no){
        String sql = "UPDATE sorting_result_parts srp " +
                " INNER JOIN pallet_pre_allocate_part_realtimes p ON srp.task_no = p.task_no AND srp.sort_number = CAST( p.sort_number AS CHAR ) " +
                " SET srp.sorted_state = - 1 WHERE p.joint_grab_no = '"+joint_grab_no+"' AND srp.sorted_state IN ( 98, 99 )";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getSortingResultInfo(String steel_no,String part_model ,String stationNoL3, Integer sort_no) {

        String sql = "SELECT " +
                " sr.id as sorting_results_id,  " +
                " srs.id as sorting_result_station_id,  " +
                " srp.id as sorting_result_parts_id  " +
                "FROM " +
                " sorting_results sr " +
                " INNER JOIN sorting_result_stations srs ON sr.id = srs.sorting_results_id " +
                " INNER JOIN sorting_result_parts srp ON srs.id = srp.sorting_result_station_id  " +
                "WHERE " +
                " sr.task_no = '"+steel_no+"'  " +
                " AND srp.station_no3 = '"+stationNoL3+"'  " +
                " AND srp.sort_number = '"+sort_no+"'"+
                " AND srp.part_model = '"+part_model+"'";

        return findBySql(sql,null);
    }

    /**
     * 获取分拣结果工位记录ID。根据任务编号和工位号”为“previousStationNoL2”字段值从“分拣结果工位记录表”获取id。
     * @param task_no
     * @param previousStationNoL2
     * @return
     */
    public List<Map<String, Object>> findIdByTaskAndStation(String task_no, String previousStationNoL2) {
        String sql = "select b.id from sorting_results a \n" +
                "left join sorting_result_stations b on a.id = b.sorting_results_id\n" +
                "where a.task_no = '"+task_no+"' and b.station_no2 = '"+previousStationNoL2+"'";
        return findBySql(sql,null);
    }


    public List<Map<String, Object>> findTaskNo(String task_no, String stationNo) {
        String sql = "select a.id from sorting_results a \n" +
                "left join sorting_result_stations b on a.id = b.sorting_results_id\n" +
                "where a.task_no = '"+task_no+"' and b.station_no2 = '"+stationNo+"'";
        return findBySql(sql,null);
    }

    public Page<Map<String, Object>> queryAll(QueryCondition condition) {

        Page<Map<String, Object>> page = super.findPage(condition);
        List<Map<String, Object>> data = page.getData();
        for (int i = 0; i < data.size(); i++) {
            Map<String, Object> stringObjectMap = data.get(i);
            String sorted_state_str = StringUtils.getStringValue(stringObjectMap.get("sorted_state_str"));
            String replace = sorted_state_str.replace("（码盘）", "");
            stringObjectMap.put("sorted_state_str", replace);
        }
        return page;
    }

    public void deleteBySortingResultsIdAndStatus(String task_no, String trussSorting1StationNoL2) {
        String sql ="delete from sorting_result_parts where sorting_result_station_id = " +
                "(select a.id from sorting_result_stations a left join sorting_results b on b.id = a.sorting_results_id " +
                "where b.task_no = '"+task_no+"' and a.station_no2 = '"+trussSorting1StationNoL2+"') and sorted_state  in (-1,99,98)";
        execteSql(sql,null);

    }

    public Map<String, Object> findManualResultData(String stationNo, String task_no) {
        String sql = "SELECT\n" +
                "\t( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.sorting_result_station_id = srs.id  ) num1,\n" +
                "\t( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.sorting_result_station_id = srs.id AND sorted_state = 8 ) num8,\n" +
                "\t( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.sorting_result_station_id = srs.id AND sorted_state = 9 ) num9 \n" +
                "FROM\n" +
                "\tsorting_results sr\n" +
                "\tINNER JOIN sorting_result_stations srs ON sr.id = srs.sorting_results_id\n" +
                "\tINNER JOIN tasks t ON t.task_no = sr.task_no \n" +
                "WHERE\n" +
                "\tsr.task_no = '"+task_no+"' \n" +
                "\tAND srs.station_no2 = '"+stationNo+"' \n" +
                "\tAND t.task_status = 1";
        List<Map<String, Object>> bySql = findBySql(sql, null);
        if (bySql.size()>0){
            return bySql.get(0);
        }else {
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            return map;
        }
    }

    public List<Map<String, Object>> findPartList(String task_no) {
        String sql =
                "select sr.casing_model,stp.sort_number from sorting_results sr left join sorting_result_stations  srs ON sr.id = srs.sorting_results_id "+
                "left join sorting_result_parts stp on srs.id = stp.sorting_result_station_id " +
                "where sr.task_no = '"+task_no+"' and stp.sorted_state = 5";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public List<Map<String, Object>> findPartListNot9899(String task_no) {
        String sql =
                "select sr.casing_model,stp.sort_number from sorting_results sr left join sorting_result_stations  srs ON sr.id = srs.sorting_results_id "+
                        "left join sorting_result_parts stp on srs.id = stp.sorting_result_station_id " +
                        "where sr.task_no = '"+task_no+"' and stp.sorted_state not in (98,99,-1) ";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public List<Map<String, Object>> findTaskNoAndStationNo(String task_no,String station_no2){
        String sql = "select b.id from sorting_results a left join sorting_result_stations b on a.id = b.sorting_results_id where a.task_no = '"+task_no+"' and station_no2 = '"+station_no2+"'";
        return findBySql(sql,null);
    }
}
