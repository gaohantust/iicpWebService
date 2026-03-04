package com.tjpd.coding.codingResultParts.service;

import com.tjpd.coding.codingResultParts.dao.CodingResultPartsDao;
import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CodingResultPartsService extends BaseService<CodingResultParts> {
    @Autowired
    private CodingResultPartsDao codingResultPartsDao;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Override
    public BaseDao<CodingResultParts> getDao() {
        return codingResultPartsDao;
    }

    /*
     *@param  codingResultsId :打码结果基础表id
     *        part_model : 工件型号
     *        sort_no:工件序号
     * */
    public CodingResultParts findByParams(String codingResultsId, String part_model, String sort_no) {
        return codingResultPartsDao.findByParams(codingResultsId, part_model, sort_no);
    }

    /*
     *@param  codingResultsId :打码结果基础表id
     *        part_model : 工件型号
     *        sort_no:工件序号
     *        coding_result:打码结果
     *
     * */
    public List<CodingResultParts> findByParams(String codingResultsId, String part_model, String sort_no, Integer coding_result) {
        return codingResultPartsDao.findByParams(codingResultsId, part_model, sort_no, coding_result);
    }

    public List<CodingResultParts> findByParams(String codingResultsId, Integer coding_result) {
        return codingResultPartsDao.findByParams(codingResultsId, coding_result);
    }

    public CodingResultParts findBySortNumber(String plain_code_content,String part_model,Integer sort_no,String part_no,Integer coding_result,Integer codingForm){
        return codingResultPartsDao.findBySortNumber(plain_code_content,part_model,sort_no,part_no,coding_result,codingForm);
    }

    public List<Map<String, Object>> findByCodingResultId(String codingResultId) {
        return codingResultPartsDao.findByCodingResultId(codingResultId);
    }

    public Map<String, Object> getIndexData(String stationNo) {
        //根据工位号获取当前工位正在进行的打码任务
        Map<String, Object> map = new LinkedHashMap<>();
        Tasks tasks = receiveTaskService.findByStationNoAndStatus(stationNo, 1);
        if (tasks==null){
            return map;
        }
        String task_no = tasks.getTask_no();
        CodingResults codingResults = codingResultsService.findByField("task_no", task_no);
        if (codingResults==null){
            return map;
        }
        map.put("task_status",tasks.getTask_status());
        map.put("pause_status,",tasks.getPause_status());
        String codingResultsId = codingResults.getId();

        String sql = "SELECT  " +
                "    SUM(CASE WHEN coding_result != 3 and coding_result != 4  THEN 1 ELSE 0 END) AS num, " + // 需打码数量
                "    SUM(CASE WHEN coding_result = -1 THEN 1 ELSE 0 END) AS num00, " +
                "    SUM(CASE WHEN coding_result = 0 THEN 1 ELSE 0 END) AS num0, " +
                "    SUM(CASE WHEN coding_result = 1 THEN 1 ELSE 0 END) AS num1, " +
                "    SUM(CASE WHEN coding_result = 2 THEN 1 ELSE 0 END) AS num2, " +
                "    SUM(CASE WHEN coding_result = 3 THEN 1 ELSE 0 END) AS num3, " +
                "    SUM(CASE WHEN coding_result = 4 THEN 1 ELSE 0 END) AS num4, " +
                "    SUM(CASE WHEN coding_result = 98 THEN 1 ELSE 0 END) AS num98, " +
                "    SUM(CASE WHEN coding_result = 99 THEN 1 ELSE 0 END) AS num99, " +
                "    COUNT(*) AS total_count   " +
                "FROM  " +
                "    coding_result_parts " +
                "WHERE  " +
                "    coding_result_id = '"+codingResultsId+"'";
        List<Map<String, Object>> bySql = codingResultPartsDao.findBySql(sql, null);
        String codeMachineType = getParam("coding_machine_type");
        map.put("codeMachineType",codeMachineType);
        if (bySql!=null && bySql.size()>0){
            map.putAll(bySql.get(0));
           return map;
        }

        return map;
    }

    public void updateCodingResultParts(String taskNo, String stationId, int status) {
        String sql = "UPDATE coding_result_parts SET coding_result = "+status+",end_time = NOW()  WHERE " +
                " coding_result_id = (SELECT id FROM coding_results WHERE task_no = '"+taskNo+"' AND station_no2 = '"+stationId+"') " +
                " and coding_result = -1";
        codingResultPartsDao.execteSql(sql, null);
    }


    public void updateEndTimeById(String id,String endTime) {
        codingResultPartsDao.updateEndTimeById(id,endTime);
    }

    public CodingResultParts findByCodingResultIdAndSortNumber(String codingResultsId, int sort_number, int coding_result) {
        return codingResultPartsDao.findByCodingResultIdAndSortNumber(codingResultsId,sort_number,coding_result);
    }

    public void deleteByTaskNoAndSortNumber(String task_no, Integer sort_number) {
        codingResultPartsDao.deleteByTaskNoAndSortNumber(task_no,sort_number);
    }
}
