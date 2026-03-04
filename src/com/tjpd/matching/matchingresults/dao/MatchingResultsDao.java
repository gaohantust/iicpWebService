package com.tjpd.matching.matchingresults.dao;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializeFilter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.matching.matchingresults.domain.MatchingResults;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.dao.DictionaryDao;
import com.tjpd.platform.system.domain.Dictionary;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author hanyubao
 */
@Repository
public class MatchingResultsDao extends BaseDao<MatchingResults> {
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private DictionaryDao dictionaryDao;

    public Page<Map<String, Object>> findPage2(QueryCondition condition, List<Map<String, Object>> stationList) {
        String sql = "select task_no,station_no2,station_no3,target_pallet_no,source_pallet_no,source_pallet_position_no,target_pallet_position_no,target_ccs_pallet_no from matching_results";
        condition.setSQL(sql);
        List<Map<String, Object>> resultList = findListByCondition(condition);
        for (Map<String, Object> map : stationList) {
            String stationShortNameL1 = map.get("stationNameL1").toString();//获取1级工位名称
            String parentId = map.get("parentId").toString();//获取上级id
            for (Map<String, Object> result : resultList) {
                if (result.get("station_no2")!=null){//首先必须含有
                    if (result.get("station_no2").equals(parentId)){
                        result.put("stationNameL1",stationShortNameL1);
                    }
                }
            }
        }
        long total = resultList.size();
        int totalPages;
        totalPages = (int) (total + condition.getPageSize() - 1) / condition.getPageSize();
        if (totalPages < condition.getCurrentPage()) {
            condition.setCurrentPage(totalPages);
        }
        condition.setCurrentPage(totalPages);
        Page<Map<String, Object>> mapPage = new Page<>(resultList, total, condition);
        return mapPage;
    }
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        /*List<Filter> filters = condition.getFilters();
        String sql = "select m.*,pt.size_type_name,sp.station_name  " +
                "from matching_results m  " +
                " left join part_size_types pt on pt.size_type_no=m.size_type_no " +
                " LEFT JOIN stations s ON s.station_no = m.station_no2 " +
                " LEFT JOIN stations sp on s.parent_id=sp.station_no " +
                " where 1=1";

        if (filters.size() != 0) {
            Iterator<Filter> iterator = filters.iterator();
            while(iterator.hasNext()){
                Filter filter = iterator.next();
                String property = filter.getProperty();
                Object value = filter.getValue();
                if("task_no".equals(property)){
                    filter.setProperty("m.task_no");
                }
                if("station_no3".equals(property)){
                    filter.setProperty("m.station_no3");
                }
                if("part_model".equals(property)){
                    filter.setProperty("m.part_model");
                }
                if("status".equals(property)){
                    filter.setProperty("m.status");
                }
                if("target_pallet_no".equals(property)){
                    filter.setProperty("m.target_pallet_no");
                }
                if("target_ccs_pallet_no".equals(property)){
                    filter.setProperty("m.target_ccs_pallet_no");
                }
                if("source_pallet_no".equals(property)){
                    filter.setProperty("m.source_pallet_no");
                }
                if("source_ccs_pallet_no".equals(property)){
                    filter.setProperty("m.source_ccs_pallet_no");
                }
            }
        }
        sql += "  order by m.matching_time desc";
        condition.setSQL(sql);
        condition.addDicReplace("sorted_state", "status", "statusStr");
        return super.findPage(condition);*/
        List<Filter> filters = condition.getFilters();
        String sql1 =
                "select mr.*,(select size_type_name from part_size_types where id = mr.size_type_id) as size_type_name from matching_results mr " +
                        "where mr.task_type=1 ";
        String sql2 =
                "select mpr.*,(select size_type_name from part_size_types where id = mpr.size_type_id) as size_type_name from matching_part_realtimes mpr " +
                        "where mpr.task_type=1 ";
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if (StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    switch (property) {
                        case "task_no":
                            sql1 += "and mr.task_no like '%"+value+"%' ";
                            sql2 += "and mpr.task_no like '%"+value+"%' ";
                            break;
                        case "station_no3":
                            sql1 += "and mr.station_no3 like '%"+value+"%' ";
                            sql2 += "and mpr.station_no3 like '%"+value+"%' ";
                            break;
                        case "structure_model":
                            sql1 += "and mr.structure_model like '%"+value+"%' ";
                            sql2 += "and mpr.structure_model like '%"+value+"%' ";
                            break;
                        case "part_model":
                            sql1 += "and mr.part_model like '%"+value+"%' ";
                            sql2 += "and mpr.part_model like '%"+value+"%' ";
                            break;
                        case "target_pallet_no":
                            sql1 += "and mr.target_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.target_pallet_no like '%"+value+"%' ";
                            break;
                        case "source_pallet_no":
                            sql1 += "and mr.source_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.source_pallet_no like '%"+value+"%' ";
                            break;
                        case "source_ccs_pallet_no":
                            sql1 += "and mr.source_ccs_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.source_ccs_pallet_no like '%"+value+"%' ";
                            break;
                        case "target_ccs_pallet_no":
                            sql1 += "and mr.target_ccs_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.target_ccs_pallet_no like '%"+value+"%' ";
                            break;
                        case "status":
                            sql1 += "and mr.status = "+value+" ";
                            sql2 += "and mpr.status = "+value+" ";
                            break;
                        case "start_time":
                            sql1 += "and mr.matching_time >= '"+value+"' ";
                            sql2 += "and mpr.matching_time >= '"+value+"' ";
                            break;
                        case "end_time":
                            sql1 += "and mr.matching_time <= '"+value+"' ";
                            sql2 += "and mpr.matching_time <= '"+value+"' ";
                            break;
                    }
                }
                filters.remove(i);
                i--;
            }
        }
        String sql = "select * from (("+sql1+") " + " union " + "("+sql2+") ) result where 1=1 order by matching_time desc";
        condition.setSQL(sql);
        condition.addDicReplace("sorted_state", "status", "statusStr");
        return super.findPage(condition);
    }

    public Page<Map<String, Object>> combiningPalletResult(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        String sql1 =
                "select mr.*,(select size_type_name from part_size_types where id = mr.size_type_id) as size_type_name from matching_results mr " +
                "where mr.task_type=2 ";
        String sql2 =
                "select mpr.*,(select size_type_name from part_size_types where id = mpr.size_type_id) as size_type_name from matching_part_realtimes mpr " +
                "where mpr.task_type=2 ";
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if (StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    switch (property) {
                        case "task_no":
                            sql1 += "and mr.task_no like '%"+value+"%' ";
                            sql2 += "and mpr.task_no like '%"+value+"%' ";
                            break;
                        case "station_no3":
                            sql1 += "and mr.station_no3 like '%"+value+"%' ";
                            sql2 += "and mpr.station_no3 like '%"+value+"%' ";
                            break;
                        case "structure_model":
                            sql1 += "and mr.structure_model like '%"+value+"%' ";
                            sql2 += "and mpr.structure_model like '%"+value+"%' ";
                            break;
                        case "part_model":
                            sql1 += "and mr.part_model like '%"+value+"%' ";
                            sql2 += "and mpr.part_model like '%"+value+"%' ";
                            break;
                        case "target_pallet_no":
                            sql1 += "and mr.target_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.target_pallet_no like '%"+value+"%' ";
                            break;
                        case "source_pallet_no":
                            sql1 += "and mr.source_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.source_pallet_no like '%"+value+"%' ";
                            break;
                        case "source_ccs_pallet_no":
                            sql1 += "and mr.source_ccs_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.source_ccs_pallet_no like '%"+value+"%' ";
                            break;
                        case "target_ccs_pallet_no":
                            sql1 += "and mr.target_ccs_pallet_no like '%"+value+"%' ";
                            sql2 += "and mpr.target_ccs_pallet_no like '%"+value+"%' ";
                            break;
                        case "status":
                            sql1 += "and mr.status = "+value+" ";
                            sql2 += "and mpr.status = "+value+" ";
                            break;
                        case "start_time":
                            sql1 += "and mr.matching_time >= '"+value+"' ";
                            sql2 += "and mpr.matching_time >= '"+value+"' ";
                            break;
                        case "end_time":
                            sql1 += "and mr.matching_time <= '"+value+"' ";
                            sql2 += "and mpr.matching_time <= '"+value+"' ";
                            break;
                    }
                }
                filters.remove(i);
                i--;
            }
        }
        String sql = "select * from (("+sql1+") " + " union " + "("+sql2+") ) result where 1=1 order by matching_time desc";
        condition.setSQL(sql);
        condition.addDicReplace("sorted_state", "status", "statusStr");
        return super.findPage(condition);
    }
}
