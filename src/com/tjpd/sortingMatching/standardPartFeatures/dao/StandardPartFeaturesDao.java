package com.tjpd.sortingMatching.standardPartFeatures.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StandardPartFeaturesDao extends BaseDao<StandardPartFeatures> {

    public boolean deleteByStandardPartIds(List<String> standardPartIdList){
        if(standardPartIdList != null && standardPartIdList.size() > 0){
            String sql = "";
            if(standardPartIdList.size() == 1 ){
                sql = "delete from standard_part_features where standard_part_id = '" + standardPartIdList.get(0) + "'";
            }else{
                String params = "";
                for(String s : standardPartIdList){
                    params += "'" + s+"',";
                }
                if(params.endsWith(",")){
                    params = params.substring(0,params.length()-1);
                }
                sql = "delete from standard_part_features where standard_part_id in (" + params + ")";
            }
            int result = execteSql(sql,null);
            if(result > 0){
                return true;
            }else{
                return false;
            }
        }
        return false;
    }

    public List<StandardPartFeatures> selectByStandardPartIds(List<String> standardPartIdList){
        if(standardPartIdList != null && standardPartIdList.size() > 0){
            Map<String, Object> paramMap = new HashMap<String, Object>();
            String hql = "";
            if(standardPartIdList.size() == 1){
                paramMap.put("standardPartIds", standardPartIdList.get(0));
                hql = "from StandardPartFeatures where standard_part_id =:standardPartIds";
            }else {
                paramMap.put("standardPartIds", standardPartIdList);
                hql = "from StandardPartFeatures where standard_part_id in (:standardPartIds)";
            }
            return findAll(hql, paramMap);
        }
        return null;
    }

    public List<StandardPartFeatures> getFeatures(String standardPartsId) {
        String jpql = " from StandardPartFeatures where standard_part_id = '"+standardPartsId+"' order by left_top_x_part asc";
        return findAll(jpql,null);
    }

    public List<Map<String,Object>> getByVirtualPalletIdAndSortNumber(String virtualPalletId, int sortNumber,String order) {
        String sql = "SELECT" +
                " spf.* " +
                " FROM" +
                " standard_part_features spf" +
                " LEFT JOIN standard_parts sp ON sp.id = spf.standard_part_id" +
                " LEFT JOIN virtual_pallet_parts vpp ON vpp.part_model = sp.part_model" +
                " LEFT JOIN virtual_pallets vp ON vp.id = vpp.virtual_pallet_id " +
                " WHERE" +
                " vp.id = '" + virtualPalletId + "' " +
                " AND vpp.new_sort_number = " + sortNumber +
                " ORDER BY" +
                " spf.left_top_x_part "+order+",spf.left_top_y_part ASC";

        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getPartFeatures(String part_model) {
        String sql = "select * from standard_part_features where standard_part_id='" + part_model + "'";
        return findBySql(sql);
    }
}
