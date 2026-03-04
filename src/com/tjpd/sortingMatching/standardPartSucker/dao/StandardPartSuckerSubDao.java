package com.tjpd.sortingMatching.standardPartSucker.dao;

import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSuckerSub;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StandardPartSuckerSubDao extends BaseDao<StandardPartSuckerSub> {

    public boolean deleteBySuckerIds(List<String> suckerIdList){
        if(suckerIdList != null && suckerIdList.size() > 0){
            String sql = "";
            if(suckerIdList.size() == 1 ){
                sql = "delete from standard_part_sucker_sub where standard_part_sucker_id = '" + suckerIdList.get(0) + "'";
            }else{
                String params = "";
                for(String s : suckerIdList){
                    params += "'" + s+"',";
                }
                if(params.endsWith(",")){
                    params = params.substring(0,params.length()-1);
                }
                sql = "delete from standard_part_sucker_sub where standard_part_sucker_id in (" + params + ")";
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

    public List<StandardPartSuckerSub> selectByStandardPartIds(List<String> suckerIdList){
        if(suckerIdList != null && suckerIdList.size() > 0){
            Map<String, Object> paramMap = new HashMap<String, Object>();
            String params = "";
            String hql = "";
            if(suckerIdList.size() == 1){
                paramMap.put("suckerIdIds", suckerIdList.get(0));
                hql = "from StandardPartSuckerSub where standard_part_sucker_id =:suckerIdIds";
            }else {
                paramMap.put("suckerIdIds", suckerIdList);
                hql = "from StandardPartSuckerSub where standard_part_sucker_id in (:suckerIdIds)";
            }
            return findAll(hql, paramMap);
        }
        return null;
    }
}
