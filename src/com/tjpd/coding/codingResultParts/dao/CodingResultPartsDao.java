package com.tjpd.coding.codingResultParts.dao;

import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.service.StationService;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CodingResultPartsDao extends BaseDao<CodingResultParts> {
    public CodingResultParts findByParams(String codingResultsId, String part_model, String sort_no) {
        String jpql = "from CodingResultParts  where coding_result_id=:coding_result_id " +
                " and part_model =:part_model and sort_number =:sort_number";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("coding_result_id", codingResultsId);
        param.put("part_model", part_model);
        param.put("sort_number", Integer.valueOf(sort_no));
        return find(jpql, param);
    }

    public List<CodingResultParts> findByParams(String codingResultsId, String part_model, String sort_no, Integer coding_result) {
        String jpql = "from CodingResultParts  where coding_result_id=:coding_result_id " +
                " and part_model =:part_model and sort_number =:sort_number and coding_result=:coding_result";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("coding_result_id", codingResultsId);
        param.put("part_model", part_model);
        param.put("sort_number", Integer.valueOf(sort_no));
        param.put("coding_result", coding_result);
        return findAll(jpql, param);
    }

    public List<CodingResultParts> findByParams(String codingResultsId, Integer coding_result) {
        String jpql = "from CodingResultParts  where coding_result_id=:coding_result_id " +
                "  and coding_result=:coding_result";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("coding_result_id", codingResultsId);
        param.put("coding_result", coding_result);
        return findAll(jpql, param);
    }

    public CodingResultParts findBySortNumber(String code, String part_model, Integer sort_no, String part_no, Integer coding_result, Integer codingForm) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from CodingResultParts  where 1 = 1 ";
        StationService stationService = BeanUtil.getBean(StationService.class);
//        String codingForm = stationService.getParam("coding_form");
        if (!StringUtils.isEmpty(code)) {
            if (1 == codingForm) {
                jpql = jpql + " and graph_code_content=:code ";
            } else if (codingForm == 2) {
                jpql = jpql + " and plain_code_content=:code ";

            } else {
                jpql = jpql + " and graph_code_content=:code ";
            }
            param.put("code", code);
        }

        if (!StringUtils.isEmpty(part_model)) {
            jpql = jpql + " and part_model =:part_model ";
            param.put("part_model", part_model);
        }

        if (sort_no != null) {
            jpql = jpql + "and sort_number =:sort_number ";
            param.put("sort_number", sort_no);
        }

        if (!StringUtils.isEmpty(part_no)) {
            jpql = jpql + "and part_no =:part_no ";
            param.put("part_no", part_no);
        }
        if (coding_result != null) {
            jpql = jpql + " and coding_result = " + coding_result + "" +
                    " order by start_time ASC";
        } else {
            jpql = jpql + " order by start_time ASC";
        }

        return find(jpql, param);
    }

    public List<Map<String, Object>> findByCodingResultId(String codingResultId) {
        String sql = "SELECT " +
                " c.*,( " +
                " CASE " +
                "   c.coding_result  " +
                "   WHEN 0 THEN " +
                "   2  " +
                "   WHEN 3 THEN " +
                "   2  " +
                "   WHEN 4 THEN " +
                "   2 ELSE c.coding_result  " +
                "  END  " +
                "   ) AS coding_result_status,( " +
                "  SELECT " +
                "   count(*)  " +
                "  FROM " +
                "   coding_result_parts  " +
                "  WHERE " +
                "   coding_result_id = '" + codingResultId + "'  " +
                "   AND coding_result = 1  " +
                "  ) AS counts" +
                "   ,DATE_FORMAT(c.start_time,'%Y-%m-%d %H:%i:%s') start_time_str" +
                "   ,DATE_FORMAT(c.end_time,'%Y-%m-%d %H:%i:%s') end_time_str  " +
                " ,tp.others,tp.part_weight as weight, " +
                " tp.pallet_type_no, " +
                " tp.pallet_position_no, " +
                " tp.ccs_pallet_no " +
                " FROM " +
                "  coding_result_parts c left join CODING_RESULTS a on c.coding_result_id = a.id  " +
                " left join tasks t on a.task_no = t.id" +
                " left join task_parts tp on tp.task_id = t.task_no " +
                " AND tp.sort_number = c.sort_number " +
                " WHERE " +
                "  c.coding_result_id = '" + codingResultId + "'  " +
                "ORDER BY " +
                " c.code_sort_number";
        return findBySql(sql, null);
    }


    public void updateEndTimeById(String id, String endTime) {
        String sql = "update coding_result_parts set end_time = '" + endTime + "' where id = '" + id + "' and ISNULL(end_time)";
        execteSql(sql, null);
    }

    public CodingResultParts findByCodingResultIdAndSortNumber(String codingResultsId, int sort_number, int coding_result) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from CodingResultParts  where coding_result_id=:coding_result_id and sort_number =:sort_number and coding_result =:coding_result order by start_time ASC";
        param.put("coding_result_id", codingResultsId);
        param.put("sort_number", sort_number);
        param.put("coding_result", coding_result);
        return find(jpql, param);
    }

    public void deleteByTaskNoAndSortNumber(String task_no, Integer sort_number) {
        String sql = "delete from coding_result_parts where coding_result_id = (select id from coding_results where task_no = '"+task_no+"') and sort_number = '"+sort_number+"'";
        execteSql(sql,null);

    }
}
