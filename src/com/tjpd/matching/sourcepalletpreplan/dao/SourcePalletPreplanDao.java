package com.tjpd.matching.sourcepalletpreplan.dao;

import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.platform.core.BaseDao;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Repository
public class SourcePalletPreplanDao extends BaseDao<SourcePalletPreplan> {

    public List<SourcePalletPreplan> queryListByTaskNo(String task_no) {
        String jpql = "from SourcePalletPreplan where task_no=:task_no order by palletized_qty desc";
        Map<String, Object> map = new HashMap<>();
        map.put("task_no",task_no);
        List<SourcePalletPreplan> sourcePalletPreplanList = super.findAll(jpql, map);
        return sourcePalletPreplanList;
    }

    public void deleteByTaskNo(String task_no) {
        String sql = "delete from source_pallet_preplan where task_no = '" + task_no + "'";
        execteSql(sql,null);
    }

    public List<Map<String,Object>> getPartTypeByTaskNo(String taskNo){
        String sql = "select size_type_no from source_pallet_preplan where task_no ='" + taskNo + "' group by size_type_no";
        return super.findBySql(sql);
    }
}
