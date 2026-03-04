package com.tjpd.sortingMatching.sortingResults.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.sortingResults.dao.SortingResultStationsDao;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SortingResultStationsService extends BaseService<SortingResultStations> {

    @Autowired
    private SortingResultStationsDao sortingResultStationsDao;//分拣结果工位记录表
    @Autowired
    private SortingResultPartsService sortingResultPartsService;//分拣/码盘结果工位记录表

    @Override
    public BaseDao<SortingResultStations> getDao() {
        return sortingResultStationsDao;
    }

    /**
     * 根据分拣结果基础表id删除分拣结果工位记录表 分拣码盘结果工件记录表
     *
     * @param sorting_results_id
     */
    public void deleteSortingResultsId(String sorting_results_id,String stationNo) {
        //1.查询分拣结果工位记录表id
        List<Map<String, Object>> sortingResultsId = sortingResultStationsDao.findSortingResultsIdAndStartion(sorting_results_id,stationNo);
        for (Map<String, Object> map : sortingResultsId) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.调用删除分拣/码盘结果工件记录表
            sortingResultPartsService.deleteSortingResultStationId(id);
            //3.根据id删除分拣结果工位记录表
            delete(id);
        }
    }
    public void deleteSortingResultsId(String sorting_results_id) {
        //1.查询分拣结果工位记录表id
        List<Map<String, Object>> sortingResultsId = sortingResultStationsDao.findSortingResultsIdAndStartion(sorting_results_id);
        for (Map<String, Object> map : sortingResultsId) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.调用删除分拣/码盘结果工件记录表
            sortingResultPartsService.deleteSortingResultStationId(id);
            //3.根据id删除分拣结果工位记录表
            delete(id);
        }
    }

    /**
     * 根据分拣结果基础表的id查询强制结束的工件信息
     *
     * @param sorting_results_id
     */
    public List<Map<String, Object>> findSortingResultsIdState(String sorting_results_id) {
        //1.查询分拣结果工位记录表id
        List<Map<String, Object>> list = new ArrayList<>();
        List<Map<String, Object>> sortingResultsId = sortingResultStationsDao.findSortingResultsId(sorting_results_id);
        for (Map<String, Object> map : sortingResultsId) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.调用查询分拣/码盘结果工件记录表
            List<Map<String, Object>> sortingResultStationIdStation = sortingResultPartsService.findSortingResultStationIdState(id);
            list.addAll(sortingResultStationIdStation);
        }
        return list;
    }

    /**
     * 跟居分拣结果基础表id 修改工件记录表状态
     *
     * @param sorting_results_id
     * @return
     */
    public void updateSortingResultsIdState(String sorting_results_id) {
        List<Map<String, Object>> sortingResultsId = sortingResultStationsDao.findSortingResultsId(sorting_results_id);
        for (Map<String, Object> map : sortingResultsId) {
            String id = StringUtils.getStringValue(map.get("id"));
            sortingResultPartsService.updateSortingResultStationIdState(id);
        }
        //目标看不需要修改分拣结果工位记录表 但是结束时间存疑
    }

    /**
     * 根据“分拣结果工位记录ID”修改需抓取数量=需抓取数量-【获取不为“分拣（码盘）成功（5）”的工件数量】。
     *
     * @param resultId
     * @param num
     */
    public void updateByResultId(String resultId, int num) {
        sortingResultStationsDao.updateByResultId(resultId, num);
    }

    public List<Map<String, Object>> findByTaskAndStation(String taskNo, String station_no) {
        return sortingResultStationsDao.findByTaskAndStation(taskNo, station_no);
    }

    /**
     *
     * @param station_no2 二级工位
     * @param sortingResultsId
     * @return
     */
    public SortingResultStations findByStationAndSortingId(String station_no2, String sortingResultsId) {
        return sortingResultStationsDao.findByStationAndSortingId(station_no2,sortingResultsId);
    }

    public void updateEndTime(String task_no, String station_id) {
        sortingResultStationsDao.updateEndTime(task_no,station_id);
    }
    public void updateEndTime2(String task_no, String station_id) {
        sortingResultStationsDao.updateEndTime2(task_no,station_id);
    }
}
