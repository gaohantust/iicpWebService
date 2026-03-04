package com.tjpd.sortingMatching.sortingResults.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SortingResultPartsDao extends BaseDao<SortingResultParts> {
    @Autowired
    private StationService stationService;
    @Autowired
    private DictionaryService dictionaryService;

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if("part_model".equals(property)){//工件型号
                    filter.setProperty("srp.part_model");
                }
                if("station_no".equals(property)){//工位号
                    filter.setProperty("srp.station_no");
                }
                if("process_name".equals(property)){//工序名称
                    filter.setProperty("srp.process_name");
                }
                if("start_time".equals(property)){
                    filter.setProperty("srp.start_time");
                }
                if("end_time".equals(property)){
                    filter.setProperty("srp.end_time");
                }
            }
        }
        String sql ="SELECT" +
                " srp.station_no," +
                " srp.part_model," +
                " srp.process_name," +
                " s.station_name," +
                " DATE_FORMAT(MIN(srp.start_time),'%Y-%m-%d') AS start_time," +
//                " DATE_FORMAT(MAX(srp.end_time),'%Y-%m-%d %H:%i:%s') AS end_time," +
                " count( srp.id ) AS qty, "+
                " SUM( CASE WHEN srp.sorted_state = 81 THEN 1 ELSE 0 END ) AS successful, "+
                " SUM( CASE WHEN srp.sorted_state = 82 THEN 1 ELSE 0 END ) AS lose "+
                " FROM" +
                " sorting_result_parts srp" +
                " LEFT JOIN stations s ON srp.station_no = s.station_no " +
                " WHERE" +
                " srp.sorting_result_station_id = 'OTHER' " +
                " GROUP BY DATE(srp.end_time),srp.station_no,srp.part_model" +
                " ORDER BY start_time DESC,srp.part_model ASC, srp.end_time DESC";
        condition.setSQL(sql);
        List<Map<String, Object>> listByCondition = findListByCondition(condition);
        String sql2 = "select srp.id from sorting_result_parts srp where srp.sorting_result_station_id = 'OTHER' GROUP BY srp.station_no,srp.part_model,DATE(srp.end_time)";
        List<Map<String, Object>> list = findBySql(sql2);

        QueryCondition queryCondition = new QueryCondition();
        queryCondition.setCurrentPage(1);
        queryCondition.setPageSize(list.size());
        queryCondition.setOrderProperty(condition.getOrderProperty());
        queryCondition.setOrderDirection(condition.getOrderDirection());
        queryCondition.setFilters(condition.getFilters());
        queryCondition.setOrders(condition.getOrders());
        queryCondition.setReplaceList(condition.getReplaceList());
        queryCondition.setSQL(sql2);
        List<Map<String, Object>> listBy = findListByCondition(queryCondition);

        Page<Map<String, Object>> page = new Page<>(listByCondition,listBy.size(),condition);
        return page;
    }

    /**
     * 根据分拣结果工位记录表id删除 工件记录表
     *
     * @param sorting_result_station_id
     */
    public void deleteSortingResultStationId(String sorting_result_station_id) {
        String sql = "delete from SORTING_RESULT_PARTS where sorting_result_station_id = '" + sorting_result_station_id + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findSortingResultStationIdState(String sorting_result_station_id) {
        String sql = "select * from SORTING_RESULT_PARTS where sorting_result_station_id = '" + sorting_result_station_id + "' and sorted_state in ('98','99') ";
        return findBySql(sql, null);
    }

    public void updateSortingResultStationIdState(String sorting_result_station_id) {
        String sql = "update SORTING_RESULT_PARTS set sorted_state = -1  where sorting_result_station_id = '" + sorting_result_station_id + "' and sorted_state in ('98','99') ";
        execteSql(sql, null);
    }

    public List<SortingResultParts> findByPartSizeTypeId(String partSizeTypeId) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("size_type_id", partSizeTypeId);
        String hql = "from SortingResultParts where size_type_id=:size_type_id";
        return findAll(hql, paramMap);
    }

    public List<Map<String, Object>> findSortingSuccessNum(String taskNo, String station_no, String thirdStationStationNo, Integer sorted_state) {
        String sql = "select srp.* from sorting_result_parts srp inner join sorting_result_stations srs " +
                " on srp.sorting_result_station_id = srs.id  " +
                " inner join sorting_results sr on sr.id = srs.sorting_results_id " +
                " where sr.task_no = '" + taskNo + "' and srp.station_no2 = '" + station_no + "' " +
                " and srp.station_no3 = '" + thirdStationStationNo + "' and sorted_state =" + sorted_state;
        return findBySql(sql, null);
    }

    public void updateSortedState(String stationNo2, String partModel, int sortNumber, int sortedState) {
        String sql = "UPDATE sorting_result_parts SET sorted_state = " + sortedState +
                " WHERE station_no2 = '" + stationNo2 + "'" +
                " AND part_model = '" + partModel + "'" +
                " AND sort_number = " + sortNumber;
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getSortingResultParts(String taskNo, String virtualPalletPositionNo, String stationNo2, int sortedState) {
        String sql = "SELECT" +
                " srp.*, srs.id as result_station_id" +
                " FROM" +
                " sorting_result_parts srp" +
                " LEFT JOIN sorting_result_stations srs ON srp.sorting_result_station_id = srs.id" +
                " LEFT JOIN sorting_results sr ON srs.sorting_results_id = sr.id " +
                " WHERE" +
                " sr.task_no = '" + taskNo + "' " +
                " AND srs.station_no2 = '" + stationNo2 + "' " +
                " AND srp.sorted_state = " + sortedState;
        if (StringUtils.isNotEmpty(virtualPalletPositionNo)) {
            sql += " AND srp.pallet_position_no = '" + virtualPalletPositionNo + "'";
        }
        return findBySql(sql, null);
    }


    /**
     * 根据“分拣结果工位记录ID”从“分拣/码盘结果工件记录表”查询状态不为“分拣（码盘）成功（5）”的工件数量
     *
     * @param resultId
     * @return
     */
    public List<Map<String, Object>> findByResultId(String resultId) {
        String sql = "select COUNT(*) as cou from sorting_result_parts where sorting_result_station_id = '" + resultId + "' and sorted_state != 5";
        return findBySql(sql, null);
    }

    /**
     * 根据“分拣结果工位记录ID”从“分拣/码盘结果工件记录表”删除“分拣状态”不为5的工件。
     *
     * @param resultId
     */
    public void deleteByResultId(String resultId,String statusStr) {
        String sql = "delete from sorting_result_parts where sorting_result_station_id  = '" + resultId + "' and sorted_state in "+statusStr;
        execteSql(sql, null);
    }

    /**
     * 根据分拣结果工位记录ID和工件序号修改“分拣/码盘结果工件记录表”的开始时间为当前时间
     *
     * @param sorting_result_station_id
     * @param sort_number
     */
    public void updateByResultStationIdAndSortNumber(String sorting_result_station_id, int sort_number) {
        String sql = "update sorting_result_parts set start_time = now() where sorting_result_station_id = '" + sorting_result_station_id + "' and sort_number = '" + sort_number + "' ";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByTaskAndStation(String task_no, String station2) {
        String sql = "select srp.sorted_state from sorting_result_parts srp inner join sorting_result_stations srs " +
                " on srs.id = srp.sorting_result_station_id inner join sorting_results sr " +
                " on sr.id = srs.sorting_results_id where sr.task_no = '" + task_no + "' " +
                " and srs.station_no2 = '" + station2 + "' and srp.sorted_state in(98,99)";
        return findBySql(sql, null);
    }

    public void updateStatusByTaskNoAndSortNo(String task_no, Integer sort_number, Integer sortStatus,String station_no2) {
        String sql = "update sorting_result_parts set start_time = NOW(), end_time = NOW(), sorted_state = " + sortStatus +
                " where sorting_result_station_id in (select id from sorting_result_stations where sorting_results_id in " +
                " (select id from sorting_results where task_no = '" + task_no + "') and station_no2 = '"+station_no2+"') and sort_number = " + sort_number;
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findDataByTaskAndStation(String task_no, String station_no) {
        String sql = "SELECT\n" +
                " srp.id as srpid, "+
                "\tsrp.part_model,\n" +
                "\tsrp.part_no,\n" +
                "\tsrp.sort_number,\n" +
                "\tsrp.size_type_no,\n" +
                "\ttp.graph_code_content,\n" +
                "\ttp.plain_code_content,\n" +
                "\tcp.id AS cpid,\n" +
                "\tcp.grab_type,\n" +
                "\tcp.part_flow \n" +
                "FROM\n" +
                "\tsorting_result_parts srp\n" +
                "\tINNER JOIN sorting_result_stations srs ON srs.id = srp.sorting_result_station_id\n" +
                "\tINNER JOIN sorting_results sr ON sr.id = srs.sorting_results_id\n" +
                "\tLEFT JOIN task_parts tp ON tp.task_id = sr.task_no \n" +
                "\tAND tp.sort_number = srp.sort_number\n" +
                "\tLEFT JOIN casing_parts cp ON cp.sort_number = srp.sort_number \n" +
                "\tAND sr.casing_model = cp.casing_id \n" +
                "WHERE\n" +
                "\tsr.task_no = '"+task_no+"' \n" +
                "\tAND srs.station_no2 = '"+station_no+"' \n" +
                "\tAND srp.sorted_state IN ( 98, 99 )";
        return findBySql(sql,null);
    }


    public List<Map<String, Object>> findStatusByTaskAndStation(String task_no, String station_no) {
        String sql = "SELECT " +
                " srp.sorted_state, " +
                " srs.id AS srsid, " +
                " sr.id AS srid  " +
                "FROM " +
                " sorting_results sr " +
                " LEFT JOIN sorting_result_stations srs ON sr.id = srs.sorting_results_id " +
                " LEFT JOIN sorting_result_parts srp ON srp.sorting_result_station_id = srs.id  " +
                "WHERE " +
                " sr.task_no = '"+task_no+"'  " +
                " AND srs.station_no2 = '"+station_no+"'";
        return findBySql(sql, null);
    }

    public List<SortingResultParts> findDataByTaskAndStation2(String sorting_result_station_id,  Integer sorted_state) {
        String sql = "from SortingResultParts where sorting_result_station_id = '"+sorting_result_station_id+"' ";
        if (sorted_state!=null){
            sql = sql+" and sorted_state = "+sorted_state;
        }
        return findAll(sql,null);
    }

    public void updateStatus(String task_no, String stationNo2, int status, int newStatus) {
        String sql = "UPDATE sorting_result_parts SET sorted_state = "+newStatus+",start_time = NOW(),end_time = NOW()  " +
                " WHERE task_no = '"+task_no+"'  AND  station_no2 = '"+stationNo2+"' AND sorted_state = "+status;
        execteSql(sql,null);
    }
    public void updateSortedStatus(String task_no, String stationNo2, int status, int newStatus) {
        String sql = "UPDATE sorting_result_parts SET sorted_state = "+newStatus+",start_time = NOW(),end_time = NOW()  " +
                " WHERE task_no = '"+task_no+"'  AND  station_no2 = '"+stationNo2+"' AND sorted_state = "+status + " and sort_number not in (select sort_number from pallet_pre_allocate_part_realtimes where task_no = '"+task_no+"' and station_no = '"+stationNo2+"' and status =2)";
        execteSql(sql,null);
    }

    public String getPartMatchList(QueryCondition condition, boolean needPage) {
        String sql = "SELECT a.*,b.size_type_name,s.station_name " +
                " from sorting_result_parts a " +
                " LEFT JOIN part_size_types b ON a.size_type_no=b.size_type_no" +
                " LEFT JOIN stations s ON s.station_no= a.station_no" +
                " where a.sorting_result_station_id = 'STOCK'";
        List<Filter> filters = condition.getFilters();
        if (null != filters && filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = StringUtils.getStringValue(filter.getProperty());
                Object value = filter.getValue();
                if ("start_time".equals(property)) {
                    sql += " and a.start_time >='" + value + "'";
                }
                if ("end_time".equals(property)) {
                    sql += " and a.end_time <='" + value + "'";
                }
                if ("station_no".equals(property)) {
                    filters.remove(i);
                    i--;
                    String stationNoStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(stationNoStr)) {
                        Station stationByNo = stationService.getStationByNo(stationNoStr);
                        int stationLevel = stationByNo.getStationLevel();
                        if (stationLevel == 1) {
                            sql += " and a.station_no = '" + stationNoStr + "'";
                        } else if (stationLevel == 2) {
                            sql += " and a.station_no2 = '" + stationNoStr + "'";
                        } else if (stationLevel == 3) {
                            sql += " and a.station_no3 = '" + stationNoStr + "'";
                        }

                    }
                }
                if (property.equals("part_model") && StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    sql += " and a.part_model like '%" + StringUtils.getStringValue(value) + "%'";
                    filters.remove(i);
                    i--;
                }
                if (property.equals("part_no") && StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    sql += " and a.part_no like '%" + StringUtils.getStringValue(value) + "%'";
                }
                /*if (property.equals("station_no") && StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    sql += " and a.station_no = '" + StringUtils.getStringValue(value) + "'";
                }*/
                if (property.equals("sorted_state") && StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    //if (StringUtils.getIntegerValue(value) == 0) {
                        sql += " and a.sorted_state in ("+value+")";
                        if (i < filters.size()) {
                            filters.remove(i);
                            i--;
                        }
                    /* else if (StringUtils.getIntegerValue(value) == 1) {
                        sql += " and a.sorted_state in (3,9,1,2,4,6,7)";
                        if (i < filters.size()) {
                            filters.remove(i);
                            i--;
                        }
                    }*/
                }
            }
        }
        condition.setSQL(sql);
        condition.addDicReplace("sorted_state","sorted_state","sortedStr");
       /* List<Map<String, Object>> listByCondition = findListByCondition(condition);
        long total = listByCondition.size();
        int totalPages;
        totalPages = (int) (total + condition.getPageSize() - 1) / condition.getPageSize();
        if (totalPages < condition.getCurrentPage()) {
            condition.setCurrentPage(totalPages);
        }
        condition.setCurrentPage(totalPages);
        Page<Map<String, Object>> mapPage = new Page<>(listByCondition, total, condition);*/
        if (!needPage) {
            //不分页
            condition.setPageSize(-1);
        }
        Page<Map<String, Object>> mapPage = super.findPage(condition);
        List<Map<String, Object>> data = mapPage.getData();
        for (int i = 0; i < data.size(); i++) {
            Map<String, Object> stringObjectMap = data.get(i);
            String sorted_state_str = StringUtils.getStringValue(stringObjectMap.get("sortedStr"));
            String replace = sorted_state_str.replace("分拣（码盘）", "码盘");
            stringObjectMap.put("sortedStr", replace);
        }
        return mapPage.toJson();
    }

    public void updateSortedStatus(String ids, Integer sorted_state) {
        String sql = "update sorting_result_parts set sorted_state = "+sorted_state+" ,end_time = NOW() where id in ("+ids+")";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> partCodingDiskStatistics(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        String start_time = "";
        String end_time = "";
        String stationNoSql1 = "";
        String stationNoSql2 = "";
        String partModelSql1 = "";
        String partModelSql2 = "";
        String timeSql = "";
        String unionSql = "left outer join";
        for (int i = 0; i <filters.size(); i++) {
            Filter filter = filters.get(i);
            String property = filter.getProperty();
            Object value = filter.getValue();
            String stringValue = StringUtils.getStringValue(value);
            if ("start_time".equals(property)){
                start_time = stringValue;
            }else if ("end_time".equals(property)){
                end_time = stringValue;
            }else if ("station_no".equals(property)||"stack_station_no".equals(property)){
                if (StringUtils.isNotEmpty(stringValue)){
                    Station station = stationService.getStationByNo(stringValue);
                    int stationLevel = station.getStationLevel();
                    if (stationLevel == 1){
                        stationNoSql1=" and c.station_no = '"+stringValue+"'";
                        // stationNoSql2=" and a.station_no = '"+stringValue+"'";
                    } else if (stationLevel == 2) {
                        stationNoSql1=" and c.station_no2 = '"+stringValue+"'";
                        // stationNoSql2=" and a.station_no2 = '"+stringValue+"'";
                    } else{
                        stationNoSql1=" and c.station_no3 = '"+stringValue+"'";
                        // stationNoSql2=" and a.station_no3 = '"+stringValue+"'";
                    }
                    if("stack_station_no".equals(property)){
                        unionSql = " inner join";
                    }

                }
            }else if ("sort_station_no".equals(property)) {
                if (("1").equals(stringValue) || ("2").equals(stringValue)){
                    List<Station> stations = stationService.cloudStations(-3, null, null, 1);
                    if (!stations.isEmpty()){
                        String stationNos = "(";
                        for (Station station : stations) {
                            String stationNo = station.getStationNo();
                            boolean isSortingType = station.getIsSortingType();
                            boolean isRobotLineType = station.getIsRobotLineType();
                            boolean isTrussLineType = station.getIsTrussLineType();
                            boolean hasRealPallets = station.getHasRealPallets();
                            if (("1").equals(value) && isSortingType && isRobotLineType && !hasRealPallets){
                                stationNos += "'"+stationNo+"',";
                            }else if (("2").equals(value) && isSortingType && isTrussLineType && !hasRealPallets){
                                stationNos += "'"+stationNo+"',";
                            }
                        }
                        if (!stationNos.equals("(")){
                            stationNos = stationNos.substring(0,stationNos.length()-1)+")";
                        }else {
                            stationNos = "('')";
                        }
                        stationNoSql2 = " and a.station_no in "+stationNos+" ";
                    }
                }else {
                    if (StringUtils.isNotEmpty(stringValue)){
                        Station station = stationService.getStationByNo(stringValue);
                        int stationLevel = station.getStationLevel();
                        if (stationLevel == 1){
                            // stationNoSql1=" and c.station_no = '"+stringValue+"'";
                            stationNoSql2=" and a.station_no = '"+stringValue+"'";
                        } else if (stationLevel == 2) {
                            // stationNoSql1=" and c.station_no2 = '"+stringValue+"'";
                            stationNoSql2=" and a.station_no2 = '"+stringValue+"'";
                        } else{
                            // stationNoSql1=" and c.station_no3 = '"+stringValue+"'";
                            stationNoSql2=" and a.station_no3 = '"+stringValue+"'";
                        }
                    }
                }

            }else if ("part_model".equals(property)){
                if (StringUtils.isNotEmpty(stringValue)){
                    partModelSql1 = " and c.part_model like '%"+stringValue+"%'";
                    partModelSql2 = " and a.part_model like '%"+stringValue+"%'";
                }
            }else if ("viewType".equals(property)){
                if ("0".equals(stringValue)){
                    timeSql = "work_hour";
                }else if ("1".equals(stringValue)){
                    timeSql = "work_date";
                }else if ("2".equals(stringValue)){
                    timeSql = "work_week";
                }else if ("3".equals(stringValue)){
                    timeSql = "work_month";
                }
            }
        }

        String sql = "select x.work_date as work_date,x.work_week as work_week,x.work_hour as work_hour,x.work_month as work_month,\n" +
                "    ifnull(x.sorting_nums,0) as sorting_part_num,\n" +
                "    ifnull(x.configured_failed_nums,0) as configured_failed_nums,\n" +
                "    ifnull(x.noneed_sorting_nums,0) as noneed_sorting_nums,\n" +
                "    ifnull(x.succeed_nums,0) as sorting_succeed_nums,\n" +
                "    ifnull(x.failed_nums,0) as sorting_failed_nums,\n" +
                "    ifnull(x.force_finished_nums,0) as force_finished_nums,\n" +
                "    ifnull(x.not_sorting_nums,0) as not_sorting_nums,\n" +

                "    ifnull(x.robot_succeed_nums1,0) as robot_succeed_nums1,\n" +
                "    ifnull(x.robot_succeed_nums2,0) as robot_succeed_nums2,\n" +
                "    ifnull(x.robot_failed_nums1,0) as robot_failed_nums1,\n" +
                "    ifnull(x.robot_failed_nums2,0) as robot_failed_nums2,\n" +

               "    ifnull(x.truss_succeed_nums1,0) as truss_succeed_nums1,\n" +
                "    ifnull(x.truss_succeed_nums2,0) as truss_succeed_nums2,\n" +
                "    ifnull(x.truss_failed_nums1,0) as truss_failed_nums1,\n" +
                "    ifnull(x.truss_failed_nums2,0) as truss_failed_nums2,\n" +

                "    ifnull(y.stocking_nums,0) as disk_part_num,\n" +
                "    ifnull(y.succeed_nums,0) as disk_succeed_nums,\n" +
                "    ifnull(y.failed_nums,0) as disk_failed_nums,\n" +
                "    ifnull(y.no_part_nums,0) as no_part_nums,\n" +
                "    ifnull(y.unidentified_nums,0) as unidentified_nums,\n" +
                "    ifnull(y.over_pallet_nums,0) as over_pallet_nums,\n" +
                "    ifnull(y.can_not_put_nums,0) as can_not_put_nums,\n" +
                "    ifnull(y.route_limited_nums,0) as route_limited_nums,\n" +
                "    ifnull(y.auto_failed_nums,0) as auto_failed_nums,\n" +
                "    ifnull(y.laminated_nums,0) as laminated_nums,\n" +
                "    ifnull(y.stock_failed_nums,0) as stock_failed_nums,\n" +
                "    ifnull(y.lost_nums,0) as lost_nums,\n" +
                "    ifnull(y.manual_failed_nums,0) as manual_failed_nums\n" +
                "from (\n" +
                "    select a.work_date as work_date,a.work_week as work_week,a.work_hour as work_hour,a.work_month as work_month,a.task_no,\n" +
                /*"        sum(a.configured_failed_nums) + sum(a.noneed_sorting_nums) + sum(a.succeed_nums) + sum(a.failed_nums) + sum(a.force_finished_nums) + sum(a.not_sorting_nums) as sorting_nums,\n" +*/

                "           count(1) as sorting_nums," +
                "        sum(a.configured_failed_nums) as configured_failed_nums,\n" +
                "        sum(a.noneed_sorting_nums) as noneed_sorting_nums,\n" +
                "        sum(a.succeed_nums) as succeed_nums,\n" +
                "        sum(a.failed_nums) as failed_nums,\n" +
                "        sum(a.force_finished_nums) as force_finished_nums,\n" +

                "        sum(a.robot_succeed_nums1) as robot_succeed_nums1,\n" +
                "        sum(a.robot_succeed_nums2) as robot_succeed_nums2,\n" +
                "        sum(a.robot_failed_nums1) as robot_failed_nums1,\n" +
                "        sum(a.robot_failed_nums2) as robot_failed_nums2,\n" +

                "        sum(a.truss_succeed_nums1) as truss_succeed_nums1,\n" +
                "        sum(a.truss_succeed_nums2) as truss_succeed_nums2,\n" +
                "        sum(a.truss_failed_nums1) as truss_failed_nums1,\n" +
                "        sum(a.truss_failed_nums2) as truss_failed_nums2,\n" +

                "        sum(a.not_sorting_nums) as not_sorting_nums\n" +
                "    from temp_sorting_details as a\n" +
                "    where 1=1 \n" +stationNoSql2+partModelSql2+
                "    group by a."+timeSql+"\n" +
                ") as x\n" +
                unionSql +" (\n" +
                "    select b.work_date as work_date,b.work_week as work_week,b.work_hour as work_hour,b.work_month as work_month,b.task_no, \n" +
                "        sum(b.succeed_nums) + sum(b.failed_nums) as stocking_nums,\n" +
                "        sum(b.succeed_nums) as succeed_nums,\n" +
                "        sum(b.failed_nums) as failed_nums,\n" +
                "        sum(b.no_part_nums) as no_part_nums,\n" +
                "        sum(b.unidentified_nums) as unidentified_nums,\n" +
                "        sum(b.over_pallet_nums) as over_pallet_nums,\n" +
                "        sum(b.can_not_put_nums) as can_not_put_nums,\n" +
                "        sum(b.route_limited_nums) as route_limited_nums,\n" +
                "        sum(b.auto_failed_nums) as auto_failed_nums,\n" +
                "        sum(b.laminated_nums) as laminated_nums,\n" +
                "        sum(b.stock_failed_nums) as stock_failed_nums,\n" +
                "        sum(b.lost_nums) as lost_nums,\n" +
                "        sum(b.manual_failed_nums) as manual_failed_nums\n" +
                "    from (\n" +
                "        select date_format(c.start_time, '%Y-%m-%d %H') as work_hour,\n" +
                "            date_format(c.start_time, '%Y-%m-%d') as work_date,\n" +
                "            week(c.start_time) as work_week,\n" +
                "            date_format(c.start_time, '%Y-%m') as work_month,\n" +
                "            c.task_no,\n" +
                "            (case when c.sorted_state in (5,8) then 1 else 0 end) as succeed_nums, -- 码盘成功 5_自动码盘成功 8_人工码盘成功\n" +
                "            (case when c.sorted_state in (1,2,4,6,7,3,20,12,30,9) then 1 else 0 end) as failed_nums, -- 1_无工件 2_未识别 4_无法码盘（超出托盘） 6_托盘无法放置该工件（虚拟托盘剩余空间不足） 7_行程受限无法抓取 3_抓取失败 20叠件无法抓取 12码盘失败 30流件 9_人工码盘失败\n" +
                "            (case when c.sorted_state=1 then 1 else 0 end) as no_part_nums, -- 1_无工件\n" +
                "            (case when c.sorted_state=2 then 1 else 0 end) as unidentified_nums, -- 2_未识别\n" +
                "            (case when c.sorted_state=4 then 1 else 0 end) as over_pallet_nums, -- 4_无法码盘（超出托盘）\n" +
                "            (case when c.sorted_state=6 then 1 else 0 end) as can_not_put_nums, -- 6_托盘无法放置该工件（虚拟托盘剩余空间不足）\n" +
                "            (case when c.sorted_state=7 then 1 else 0 end) as route_limited_nums, -- 7_行程受限无法抓取\n" +
                "            (case when c.sorted_state=3 then 1 else 0 end) as auto_failed_nums, -- 3_抓取失败\n" +
                "            (case when c.sorted_state=20 then 1 else 0 end) as laminated_nums, -- 20_叠件无法抓取\n" +
                "            (case when c.sorted_state=12 then 1 else 0 end) as stock_failed_nums, -- 12_码盘失败\n" +
                "            (case when c.sorted_state=30 then 1 else 0 end) as lost_nums, -- 30_流件\n" +
                "            (case when c.sorted_state=9 then 1 else 0 end) as manual_failed_nums -- 9_人工码盘失败\n" +
                "        from sorting_result_parts as c\n" +
                "        where c.sorting_result_station_id='STOCK'\n" +
                "        and c.start_time>='"+start_time+"' and c.start_time<='"+end_time+"'\n" +stationNoSql1+partModelSql1+
                "    ) as b\n" +
                "    group by b."+timeSql+"\n" +
                ") as y on y.task_no=x.task_no and x.work_hour=y.work_hour \n" +
                "order by y."+timeSql+";";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public List<SortingResultParts> findAllByStation() {
        String jpql = "from SortingResultParts group by station_no,station_no2,station_no3";
        HashMap<String, Object> map = new HashMap<>();
        //map.put("sorting_result_station_id","STOCK");
        List<SortingResultParts> partsList = super.findAll(jpql, map);
        return partsList;
    }
/*
    public void updateByResultStationIdAndSortedState(String sortingResultStationsId,String station , int sorted_state, int new_sorted_state) {
        String sql = "update sorting_result_parts set sorted_state = "+new_sorted_state+" where sorting_result_station_id = '"+sortingResultStationsId+"' and station_no3 = '"+station+"' and sorted_state = "+sorted_state;
        execteSql(sql,null);
    }*/

    public List<SortingResultParts> getByParams(Integer dataType, Date startTime, Integer isProcessed, String sortingStationNo, String stationNo,String sortedStatus ){
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("data_type", dataType);
        paramMap.put("start_time", startTime);
        paramMap.put("is_processed", isProcessed);
        String hql = "from SortingResultParts where data_type=:data_type and start_time >=:start_time";
        if(isProcessed == 0){
            hql += " and (is_processed=:is_processed or is_processed is null)";
        }else{
            hql += " and is_processed=:is_processed";
        }
        if(StringUtils.isNotEmpty(sortingStationNo)){
            paramMap.put("station_no", sortingStationNo);
            hql += " and station_no=:station_no";
        }
        if(StringUtils.isNotEmpty(stationNo)){
            paramMap.put("station_no2", stationNo);
            hql += " and station_no2=:station_no2";
        }
        if(StringUtils.isNotEmpty(sortedStatus)){
            paramMap.put("sorted_state", Integer.parseInt(sortedStatus));
            hql += " and sorted_state=:sorted_state";
        }
        hql += " order by start_time";
        return findAll(hql, paramMap);
    }

    public void updateIsProcessedByID(String id,Integer isProcessed){
        String sql = "update SORTING_RESULT_PARTS set is_processed = "+isProcessed+"  where id = '" + id + "'";
        execteSql(sql, null);
    }

    public SortingResultParts findByResultStationIdAndSortNumber(String sortResultId, int palletPre_sort_number1) {
        String sql = "from SortingResultParts " +
                "where sorting_result_station_id = '"+sortResultId+"' and sort_number = '"+palletPre_sort_number1+"'";
        return find(sql);

    }

    public List<Map<String, Object>> queryByTaskNoAndSortNumber(String task_no, int sort_number) {
        /*String sql = "from SortingResultParts " +
                "where task_no =:task_no and sort_number =:sort_number";*/
        String sql = "select srp.* from sorting_results sr left join sorting_result_stations srt on sr.id = srt.sorting_results_id left join sorting_result_parts srp on srt.id = srp.sorting_result_station_id " +
                "where sr.task_no = '"+task_no+"' and srp.sort_number = "+sort_number;
       /* HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("task_no",task_no);
        hashMap.put("sort_number",sort_number);
        SortingResultParts sortingResultParts = find(sql,hashMap);*/
        List<Map<String, Object>> mapList = null;
        try {
            mapList = super.findBySql(sql);
        }catch (Exception e){
            e.printStackTrace();
        }

        return mapList;
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        String sql ="select srp.id from sorting_results sr left join sorting_result_stations srs on sr.id = srs.sorting_results_id left join sorting_result_parts srp on srs.id = srp.sorting_result_station_id" +
                " where sr.task_no = '"+taskNo+"' and srp.sort_number = "+sortNumber;
        List<Map<String, Object>> mapList = super.findBySql(sql);
        if (mapList.size() > 0){
            Map<String, Object> map = mapList.get(0);
            String id = StringUtils.getStringValue(map.get("id"));
            String delSql = "delete from sorting_result_parts where id = '"+id+"'";
            execteSql(delSql,null);
        }
    }

    public void updateStatusById(String sortPartId, int status) {
        String sql ="update sorting_result_parts set sorted_state = "+status+" where id = '"+sortPartId+"'";
        execteSql(sql,null);
    }

    public void delByTaskNoAndSortNo(String taskNo, Integer sortNumber,String sorting_result_station_id){
        String sql = "delete from sorting_result_parts where sorting_result_station_id= '"+sorting_result_station_id+"' and task_no = '" + taskNo +"' and sort_number = " + sortNumber;
        execteSql(sql,null);
    }

    public SortingResultParts findByTaskAndSortNo(String taskNo, Integer resultSortNo,Station stationByNoL3) {
        String sql = "from SortingResultParts " +
                "where task_no = '"+taskNo+"' and sort_number = '"+resultSortNo+"'";
        if (stationByNoL3.getIsStackType()){
            sql += " and sorting_result_station_id = 'STOCK'";
        }
        return find(sql);
    }

    public SortingResultParts findByResultStationIdAndTaskNoAndSortNumber(String sortResultId, int sort_number, String task_no) {
        String sql = "from SortingResultParts " +
                "where sorting_result_station_id = '"+sortResultId+"' and sort_number = '"+sort_number+"' and task_no = '"+task_no+"'";
        return find(sql);
    }

    public void updateData(String stationNo, String taskNo, String sortNo) {
        String sql = "update sorting_result_parts set sorted_state = 7,data_type = 2,end_time=NOW() where station_no3 = '"+stationNo+"' " +
                "  and sorted_state = -1 and task_no = '"+taskNo+"' and sort_number = "+sortNo;
        execteSql(sql,null);
    }
}
