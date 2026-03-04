package com.tjpd.sortingMatching.ccs.plc.plcConfig.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigDetails;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PLCConfigDetailsDao extends BaseDao<PLCConfigDetails> {

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select * from plc_config_details order by entity_createdate ";
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public List<PLCConfigDetails> findByConfigId(String plcId) {
        String jpql = "from PLCConfigDetails where config_main_id = :config_main_id order by id";
        Map<String, Object> params = new HashMap<>();
        params.put("config_main_id", plcId);
        return findAll(jpql, params);
    }

    public void plcConfigDetailsDao(String plcId) {
        String sql = "delete from plc_config_details where config_main_id = '" + plcId + "'";
        execteSql(sql,null);
    }
}
