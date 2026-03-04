package com.tjpd.coding.standardPartCodings.dao;

import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StandardPartCodingsDao extends BaseDao<StandardPartCodings> {

    public boolean deleteByStandardPartIds(List<String> standardPartIdList){
        if(standardPartIdList != null && standardPartIdList.size() > 0){
            String sql = "";
            if(standardPartIdList.size() == 1 ){
                sql = "delete from standard_part_codings where standard_part_id = '" + standardPartIdList.get(0) + "'";
            }else{
                String params = "";
                for(String s : standardPartIdList){
                    params += "'" + s+"',";
                }
                if(params.endsWith(",")){
                    params = params.substring(0,params.length()-1);
                }
                sql = "delete from standard_part_codings where standard_part_id in (" + params + ")";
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

    public List<StandardPartCodings> selectByStandardPartIds(List<String> standardPartIdList){
        if(standardPartIdList != null && standardPartIdList.size() > 0){
            Map<String, Object> paramMap = new HashMap<String, Object>();
            String hql = "";
            if(standardPartIdList.size() == 1){
                paramMap.put("standardPartIds", standardPartIdList.get(0));
                hql = "from StandardPartCodings where standard_part_id =:standardPartIds";
            }else {
                paramMap.put("standardPartIds", standardPartIdList);
                hql = "from StandardPartCodings where standard_part_id in (:standardPartIds)";
            }
            return findAll(hql, paramMap);
        }
        return null;
    }

    public List<StandardPartCodings> getStandardPartCodingTemplateInfo(String standardPartsId) {
        String jpql = "from StandardPartCodings where standard_part_id = '"+standardPartsId+"' order by code_x_part ASC";
        return findAll(jpql);
    }
    public List<Map<String,Object>> getByVirtualPalletIdAndSortNumber(String virtualPalletId, int sortNumber) {
        String sql = "SELECT" +
                " DISTINCT spc.*," +
                " vpp.left_top_x," +
                " vpp.left_top_y," +
                " sp.part_thickness," +
                " tp.graph_code_content," +
                " tp.plain_code_content " +
                " FROM" +
                " standard_part_codings spc" +
                " LEFT JOIN standard_parts sp ON sp.id = spc.standard_part_id" +
                " LEFT JOIN virtual_pallet_parts vpp ON vpp.part_model = sp.part_model" +
                " LEFT JOIN virtual_pallets vp ON vp.id = vpp.virtual_pallet_id" +
                " LEFT JOIN task_parts tp ON tp.part_model = sp.part_model   and tp.sort_number = vpp.sort_number " +
                " LEFT JOIN tasks t ON t.id = tp.task_id AND t.task_no = vp.task_no" +
                " WHERE " +
                " vp.id = '" + virtualPalletId + "' " +
                " AND vpp.new_sort_number = " + sortNumber;

        return findBySql(sql,null);
    }
    public List<Map<String,Object>> getByCasingModelAndSortNumber(String partModel, int sortNumber,String task_no) {
        String sql = "SELECT  a.*,  b.part_thickness,  b.coding_status,  tp.graph_code_content,  tp.plain_code_content  FROM " +
                " STANDARD_PART_CODINGS a " +//标准工件打码位置配置表
                " LEFT JOIN STANDARD_PARTS b ON b.id = a.standard_part_id " +//标准工件表
                " LEFT JOIN task_parts tp ON tp.part_model = b.part_model  " +//生产任务子表
                "WHERE  b.part_model = '"+partModel+"' and tp.task_id = '"+task_no+"' and tp.sort_number = "+sortNumber;
        return findBySql(sql,null);
    }
}
