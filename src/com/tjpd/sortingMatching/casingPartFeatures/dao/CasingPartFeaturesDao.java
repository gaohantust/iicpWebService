package com.tjpd.sortingMatching.casingPartFeatures.dao;


import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.casingPartFeatures.domain.CasingPartFeatures;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CasingPartFeaturesDao extends BaseDao<CasingPartFeatures> {
    public List<CasingPartFeatures> initConfigFeatureData(String casing_part_id) {
        String jpql = "from CasingPartFeatures r where r.casing_part_id=:casing_part_id order by id ASC";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("casing_part_id", casing_part_id);
        return super.findAll(jpql, param);
    }
    public List<Map<String,Object>> getByCasingModelAndSortNumber(String casingModel,int sortNumber,String order) {
        String sql = "SELECT" +
                " cpf.*," +
                " cp.core_x," +
                " cp.core_y," +
                " cp.feature_status" +
                " FROM" +
                " casing_part_features cpf" +
                " LEFT JOIN casing_parts cp ON cp.id = cpf.casing_part_id" +
                " LEFT JOIN casings c ON c.id = cp.casing_id " +
                " WHERE" +
                " c.casing_model = '" + casingModel + "' " +
                " AND cp.sort_number = " + sortNumber +
                " ORDER BY" +
                " cpf.left_top_x_part "+order+",cpf.left_top_y_part ASC";

        return findBySql(sql,null);
    }

    public List<CasingPartFeatures> getFeatures(String casingPartId) {
        String jpql = " from CasingPartFeatures where casing_part_id = '"+casingPartId+"' order by left_top_x_part asc";
        return findAll(jpql,null);
    }
}
