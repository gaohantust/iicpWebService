package com.tjpd.sortingMatching.sortingResults.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class SortingResultStationsDao extends BaseDao<SortingResultStations> {

    public List<Map<String, Object>> findSortingResultsId(String sorting_results_id) {
        String sql = "select id from SORTING_RESULT_STATIONS where sorting_results_id = '" + sorting_results_id + "'";
        return findBySql(sql, null);
    }

    /**
     * 根据“分拣结果工位记录ID”修改需抓取数量=需抓取数量-【获取不为“分拣（码盘）成功（5）”的工件数量】。
     *
     * @param resultId
     * @param num
     */
    public void updateByResultId(String resultId, int num) {
        String sql = "update sorting_result_stations set need_grab_qty = '" + num + "' where sorting_results_id = '" + resultId + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByTaskAndStation(String taskNo, String station_no) {
        String sql = "SELECT srs.id as result_station_id FROM  sorting_result_stations srs  " +
                " LEFT JOIN sorting_results sr ON srs.sorting_results_id = sr.id  " +
                " WHERE sr.task_no = '" + taskNo + "'  AND srs.station_no2 = '" + station_no + "'";
        return findBySql(sql);
    }

    public SortingResultStations findByStationAndSortingId(String station_no2, String sortingResultsId) {
        String sql = "from SortingResultStations " +
                "where sorting_results_id = '"+sortingResultsId+"' and station_no2 = '"+station_no2+"'";
        return find(sql);
    }

    public List<Map<String, Object>> findSortingResultsIdAndStartion(String sorting_results_id, String stationNo) {
        String sql = "select id from SORTING_RESULT_STATIONS where sorting_results_id = '" + sorting_results_id + "' and station_no2 = '"+stationNo+"'";
        return findBySql(sql, null);
    }
    public List<Map<String, Object>> findSortingResultsIdAndStartion(String sorting_results_id) {
        String sql = "select id from SORTING_RESULT_STATIONS where sorting_results_id = '" + sorting_results_id + "'";
        return findBySql(sql, null);
    }
    public void updateEndTime(String task_no, String station_id) {
        String sql = "update sorting_result_stations set end_time = NOW() where sorting_results_id = " +
                "(select id from sorting_results where task_no = '"+task_no+"') and station_no2 = '"+station_id+"'";
        execteSql(sql,null);
    }
    public void updateEndTime2(String task_no, String station_id) {
        String sql = "update sorting_result_stations set end_time = NOW() where sorting_results_id = " +
                "(select id from tasks where task_no = '"+task_no+"') and station_no2 = '"+station_id+"'";
        execteSql(sql,null);
    }
    public void  deleteSortingResultsId(String sorting_results_id) {
        execteSql("delete from SORTING_RESULT_STATIONS where sorting_results_id = '"+sorting_results_id+"'",null);
    }
}
