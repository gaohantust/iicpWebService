package com.tjpd.sortingMatching.sortingResults.service;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.sortingResults.dao.SortingResultsDao;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SortingResultsService extends BaseService<SortingResults> {

    @Autowired
    private SortingResultsDao sortingResultsDao;//分拣结果基础表
    @Autowired
    private SortingResultStationsService sortingResultStationsService;//分拣结果工位记录表
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private CasingPartService casingPartService;

    @Override
    public BaseDao<SortingResults> getDao() {
        return sortingResultsDao;
    }

    /**
     * 根据任务id 删除分拣结果基础表数据
     * @param task_no
     */
    public void deleteTaskNo(String task_no){
        //1.查询分拣结果基础表的id
        List<Map<String, Object>> sortingResultsList = sortingResultsDao.findTaskNo(task_no);
        for (Map<String, Object> map : sortingResultsList) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.调用分拣结果工位记录表的删除方法
            sortingResultStationsService.deleteSortingResultsId(id);
            //3.删除分拣结果基础表
            delete(id);
        }
    }

    /**
     * 查询任务工件分拣状态为98-99的工件
     * @param task_no
     */
    public List<Map<String, Object>> findTaskNoState(String task_no){
        List<Map<String, Object>> list = new ArrayList<>();
        List<Map<String, Object>> sortingResultsList = sortingResultsDao.findTaskNo(task_no);
        for (Map<String, Object> map : sortingResultsList) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.调用分拣结果工位记录表的查询方法
            List<Map<String, Object>> sortingResultsIdState = sortingResultStationsService.findSortingResultsIdState(id);
            list.addAll(sortingResultsIdState);
        }
        return list;
    }

    /**
     * 将任务工件分拣状态为98-99的工件修改为-1
     * @param task_no
     * @return
     */
    public void updateTaskNoState(String task_no){
        List<Map<String, Object>> sortingResultsList = sortingResultsDao.findTaskNo(task_no);
        for (Map<String, Object> map : sortingResultsList) {
            String id = StringUtils.getStringValue(map.get("id"));
            sortingResultStationsService.updateSortingResultsIdState(id);
        }
        //分拣结果基础表应该不用更新
    }

    /**
     * 在分拣结果相关表中插入对应数据
     *
     * @param list
     */
    public void saveSortingResults(Tasks tasks, List<Object> list){
        SortingResults sortingResults = new SortingResults();
        String uuid = UUID.randomUUID().toString();
        sortingResults.setTask_group_no(tasks.getTask_no());
        sortingResults.setTask_no(tasks.getTask_no());
        sortingResults.setCasing_model(tasks.getCasing_model());
        sortingResults.setId(uuid);
        sortingResultsDao.create(sortingResults);
    }

    /**
     * 通过任务编号和停靠位查找分拣结果信息
     * @param task_no    任务编号
     * @param station_no 停靠位
     */
    public List<Map<String, Object>> getSortResultByTaskNoAndStationNo(String task_no,String station_no){
        return sortingResultsDao.getSortResultByTaskNoAndStationNo(task_no,station_no);
    }

    /**
     * 通过任务编号和停靠位查找分拣工件信息
     * @param task_no    任务编号
     * @param station_no 停靠位
     */
    public List<Map<String, Object>> getSortPartsByTaskNoAndStationNo(String task_no,String station_no){
        return sortingResultsDao.getSortPartsByTaskNoAndStationNo(task_no,station_no);
    }

    /**
     * 通过任务号 和 工件序号 获取 已经分拣的工件信息(分拣状态不为-1)
     * @param steel_no 任务号
     * @param sort_no 工件序号
     * @param stationNoL3 工位号(3级)
     * @return
     */
    public List<Map<String, Object>> getSortingResultInfo(String steel_no, Integer sort_no, String stationNoL3) {
        return sortingResultsDao.getSortingResultInfo(steel_no,sort_no,stationNoL3);
    }

    public List<Map<String, Object>> getSortingResultInfo(String steel_no,String part_model ,String stationNoL3, Integer sort_no) {
        return sortingResultsDao.getSortingResultInfo(steel_no,part_model,stationNoL3,sort_no);
    }

    /**
     * 获取分拣结果工位记录ID。根据任务编号和工位号”为“previousStationNoL2”字段值从“分拣结果工位记录表”获取id。
     * @param task_no
     * @param previousStationNoL2
     * @return
     */
    public List<Map<String, Object>> findIdByTaskAndStation(String task_no, String previousStationNoL2) {
        return sortingResultsDao.findIdByTaskAndStation(task_no,previousStationNoL2);
    }


    public void deleteTaskNo1(String task_no, String stationNo) {
        //1.查询分拣结果基础表的id
        List<Map<String, Object>> sortingResultsList = sortingResultsDao.findTaskNo(task_no,stationNo);
        for (Map<String, Object> map : sortingResultsList) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.调用分拣结果工位记录表的删除方法
            sortingResultStationsService.deleteSortingResultsId(id,stationNo);
        }
    }

    public Page<Map<String, Object>> queryAll(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        String end_time = "";
        String start_time = "";
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("end_time".equals(property) && value != null) {
                    end_time = value.toString();
                    filters.remove(i);
                    i--;
                }
                if ("start_time".equals(property) && value!= null) {
                    start_time = value.toString();
                    filters.remove(i);
                    i--;
                }

            }
        }
        StringBuilder sql = new StringBuilder("SELECT a. * from(SELECT " +
                " sr.casing_model, " +
                " sr.entity_createdate, " +
                " sr.task_no, " +
                " srp.id, " +
                " srs.id AS srsid, " +
                " srp.start_time, " +
                " srp.end_time, " +
                " srp.sorted_state, " +
                " srp.station_no, " +
                " srp.station_no2, " +
                " srp.station_no3, " +
                " srp.part_model, " +
                " srp.sort_number, " +
          /*      " srs.qty, " +*/
                " srp.part_no, " +
                " srs.sorting_results_id, " +
                " srp.size_type_no, " +
                " b.station_name, " +
                " c.size_type_name, " +
                " COALESCE ( d.qty_new, 0 ) AS qty_new, " +
                " COALESCE ( e.need_grab_qty, 0 ) AS need_grab_qty  " +
                "FROM " +
                " sorting_result_stations srs  " +
                " INNER JOIN sorting_results sr ON sr.id = srs.sorting_results_id " +
                " INNER JOIN sorting_result_parts srp ON srp.task_no = sr.task_no " +
                " INNER JOIN stations b ON srp.station_no = b.station_no " +
                " LEFT JOIN part_size_types c ON srp.size_type_no = c.size_type_no " +
                " LEFT JOIN ( " +
                " SELECT " +
                "  task_no, " +
                "  COUNT( DISTINCT sort_number ) AS qty_new  " +
                " FROM " +
                "  sorting_result_parts  " +
                " WHERE (data_type in (1,2) or data_type is null ) and  " +
                "  start_time >= '"+start_time+"'  " +
                "  AND ( end_time IS NULL OR end_time <= '"+end_time+"' ) station_condition " +
                " GROUP BY task_no " +
                "    " +
                " ) d ON srp.task_no = d.task_no " +
                " LEFT JOIN ( " +
                " SELECT " +
                "  task_no, " +
                "  COUNT( DISTINCT sort_number ) AS need_grab_qty  " +
                " FROM " +
                "  sorting_result_parts  " +
                " WHERE sorting_result_station_id !='STOCK' and " +
                "  start_time >= '"+start_time+"'   " +
                "  AND ( end_time IS NULL OR end_time <= '"+end_time+"' ) station_condition " +
                //-1未分拣、1无工件、2未识别、3抓取失败分拣（码盘）失败、4无法分拣（超出托盘）、
                // 5分拣（码盘）成功、6托盘无法放置该工件（虚拟托盘剩余空间不足）、7行程受限无法抓取、8人工分拣（码盘）成功、9人工分拣失败、10配置端拾器失败、
                // 11无需分拣、12码盘失败、20叠件无法抓取、30流件、98自动强制结束、99手动强制结束
                "  AND sorted_state NOT IN (   10, 11, 30 )  " +
                "  GROUP BY task_no " +
                "    " +
                " ) e ON srp.task_no = e.task_no  " +
                "WHERE srp.sorting_result_station_id !='STOCK' and " +
                " srp.start_time >= '"+start_time+"'  " +
                " AND ( srp.start_time IS NULL OR srp.start_time <= '"+end_time+"' )  ");
        String station_condition = "";
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("task_no".equals(property)&&value!= null) {
                    sql.append(" AND sr.task_no like '%").append(value).append("%' ");
                    filters.remove(i);
                    i--;
                }
                if ("station_no".equals(property)&&value!= null) {
                    Station stationByNo = getStationByNo(value + "");
                    if (stationByNo != null){
                        if (stationByNo.getStationLevel()==1){
                            sql.append(" AND srp.station_no = '").append(value).append("' ");
                            station_condition = " AND station_no = '"+value.toString()+"'";
                        }
                        if (stationByNo.getStationLevel()==2){
                            sql.append(" AND srp.station_no2 = '").append(value).append("' ");
                            station_condition = " AND station_no2 = '"+value.toString()+"'";
                        }
                        if (stationByNo.getStationLevel()==3){
                            sql.append(" AND srp.station_no3 = '").append(value).append("' ");
                            station_condition = " AND station_no3 = '"+value.toString()+"'";
                        }
                        filters.remove(i);
                        i--;
                    }
                }
                if ("sortingState".equals(property) && value!= null) {
                    sql.append(" AND srp.sorted_state IN (").append(value).append(") ");
                    filters.remove(i);
                    i--;
                }
                if ("casingModel".equals(property) && value!= null) {
                    sql.append(" AND sr.casing_model LIKE  '%").append(value).append("%' ");
                    filters.remove(i);
                    i--;
                }
            }
        }


        sql.append(" ) a where 1 = 1  GROUP BY id order by a.task_no,a.sort_number ");
        String string = sql.toString().replaceAll("station_condition",station_condition);
        condition.setSQL(string);

        condition.addDicReplace("sorted_state", "sorted_state", "sorted_state_str");
        return sortingResultsDao.queryAll(condition);
    }

    public void deleteBySortingResultsIdAndStatus(String task_no, String trussSorting1StationNoL2) {
        sortingResultsDao.deleteBySortingResultsIdAndStatus(task_no,trussSorting1StationNoL2);
    }

    public Map<String, Object> findManualResultData(String stationNo, String task_no) {
        if (StringUtils.isNotEmpty(task_no)){
            Tasks tasks = receiveTaskService.findByID(task_no);
            List<CasingPart> casingPartList = casingPartService.findByCasingId(tasks.getCasing_model());
            Map<String, Object> manualResultData = sortingResultsDao.findManualResultData(stationNo, task_no);
            manualResultData.put("num",casingPartList.size());
            return manualResultData;
        }else {
            Map<String, Object> manualResultData = sortingResultsDao.findManualResultData(stationNo, task_no);
            manualResultData.put("num",0);
            return manualResultData;
        }
    }

    public List<Map<String, Object>> findPartList(String task_no) {
        return sortingResultsDao.findPartList(task_no);
    }
    public List<Map<String, Object>> findPartListNot9899(String task_no) {
        return sortingResultsDao.findPartListNot9899(task_no);
    }

    public List<Map<String, Object>> findTaskNoAndStationNo(String task_no,String station_no2){
        return sortingResultsDao.findTaskNoAndStationNo(task_no,station_no2);
    }

    public void updateSortedState(String joint_grab_no) {
        sortingResultsDao.updateSortedState(joint_grab_no);
    }
}
