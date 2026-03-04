package com.tjpd.matching.matchingpartrealtimes.dao;

import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartTemp;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class MatchingPartTempDao  extends BaseDao<MatchingPartTemp> {
    public void deleteByTaskNo(String taskNo){
        String sql = "DELETE FROM matching_part_temp WHERE task_no='" + taskNo + "'";
        execteSql(sql, null);
    }
    public List<Map<String, Object>> findByTPNAndMatchStatus(String pallet_no, int status) {
        String sql = "select part_model,graph_code_content,plain_code_content,source_ccs_pallet_no" +
                " from matching_part_temp where target_pallet_no =" + "'" + pallet_no + "'" + " and status =" + "'" + status + "'";
        return super.findBySql(sql);
    }

    public List<MatchingPartTemp> queryListByTaskNoAndStationNoAndStatus(String task_no, String station_no3, String source_pallet_no,Integer status) {
        String jpql = "from MatchingPartTemp where is_used != '2' and task_no=:task_no and station_no3 =:station_no3 and source_pallet_no=:source_pallet_no";
        if(status != null){
            jpql += " and status = 5";
        }
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        map.put("station_no3",station_no3);
        map.put("source_pallet_no",source_pallet_no);
        List<MatchingPartTemp> mapList = super.findAll(jpql, map);
        return mapList;
    }

    public void updateIsUsedByTaskNoAndSourcePalletNo(String task_no, String sourcePalletNo, String oldUsedStatus, String newUsedStatus) {
        String sql = "update matching_part_temp set is_used = '" + newUsedStatus + "' "+
                " where status = 5 and task_no = "+"'"+task_no+"'"+" and source_pallet_no = '" +sourcePalletNo+ "' ";
        if(StringUtils.isNotEmpty(oldUsedStatus)){
            sql += " and is_used = '"+oldUsedStatus+"'";
        }
        execteSql(sql,null);
    }
}
