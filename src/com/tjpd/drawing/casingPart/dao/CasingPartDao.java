package com.tjpd.drawing.casingPart.dao;

import com.tjpd.drawing.casingPart.domain.CasingPart;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Repository
public class CasingPartDao extends BaseDao<CasingPart> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {

        String partModelStr = null;
        String sortNumberStr = null;
        List<Filter> filters = condition.getFilters();
        if (filters.size() != 0) {
            Iterator<Filter> iterator = filters.iterator();
            while(iterator.hasNext()){
                Filter filter = iterator.next();
                String property = filter.getProperty();
                Object value = filter.getValue();
                if("cp.part_model".equals(property) && value != null){
                    String valueStr = value.toString();
                    if(valueStr.indexOf(",") >= 0 || valueStr.indexOf("，") >= 0 ){
                        partModelStr = StringUtils.getModelStr(valueStr,true);
                        iterator.remove();
                    }
                }
                if("cp.sort_number".equals(property) && value != null){
                    String valueStr = value.toString();
                    if(valueStr.indexOf(",") >= 0 || valueStr.indexOf("，") >= 0 ){
                        sortNumberStr = StringUtils.getModelStr(valueStr,false);
                        iterator.remove();
                    }
                }
            }
        }


        String sql  = "SELECT " +
                "  cp.id, " +
                " cp.casing_id, " +
                " cp.sort_number, " +
                " cp.part_model, " +
                " cp.part_weight, " +
                " cp.part_width, " +
                " cp.part_length, " +
                " cp.part_thickness, " +
                " cp.part_model_qty, " +
                " cp.size_type_no, " +
                " cp.`status`, " +
                " cp.parse_status, " +
                " cp.sucker_status, " +
                " (select sucker_status from standard_parts s where s.part_model = cp.part_model limit 1) standard_sucker_status, " +
                " cp.feature_status, " +
                " cp.coding_status,  " +
                " cp.core_y,  " +
                " cp.core_x,  " +
                " cp.left_top_x,  " +
                " cp.left_top_y,  " +
                " cp.core_y_base_part,  " +
                " cp.core_x_base_part,  " +
                " cp.rotation_angle,  " +
                " cp.process_route,  " +
                " COALESCE(pst.size_type_name, '未配置') AS size_type_name,  " +
                " b.station_no," +
                " b.id as casing_part_sucker_id,"+
                " CONCAT(FORMAT(cp.part_length,2),'*',FORMAT(cp.part_width,2)) part_size   " +
                "FROM " +
                " (select DISTINCT * from casing_parts) cp " +
                " LEFT JOIN casing_part_sucker b ON cp.id = b.casing_part_id " +
                " LEFT JOIN part_size_types pst ON cp.size_type_no = pst.size_type_no where 1=1 ";
        if(StringUtils.isNotEmpty(partModelStr)){
            sql += " and cp.part_model in ("+partModelStr+")";
        }
        if(StringUtils.isNotEmpty(sortNumberStr)){
            sql += " and cp.sort_number in ("+sortNumberStr+")";
        }
                sql += " group by cp.id ORDER BY " +
                " sort_number ASC  ";

        condition.setSQL(sql);
        condition.addDicReplace("part_status", "status","status_str");
        condition.addDicReplace("parse_status", "parse_status","parse_status_str");
        condition.addDicReplace("part_sucker_status", "sucker_status","sucker_status_str");
        condition.addDicReplace("part_feature_status", "feature_status","feature_status_str");
        condition.addDicReplace("part_coding_status", "coding_status","coding_status_str");

        return super.findPage(condition);
    }
    public List<CasingPart> findByPartSizeTypeId(String partSizeTypeId) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("size_type_id", partSizeTypeId);
        String hql = "from CasingPart where size_type_id=:size_type_id";
        return findAll(hql,paramMap);
    }

    public List<CasingPart> findByCasingId(String casingId) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("casing_id", casingId);
        String hql = "from CasingPart where casing_id=:casing_id";
        return findAll(hql,paramMap);
    }

    public List<Map<String,Object>> findByCasingsMap(String casingId) {
        String sql = "select a.*,b.joint_grab_no from casing_parts a left join casing_part_sucker b on b.casing_part_id = a.id where a.casing_id = '"+casingId+"'";
        return findBySql(sql,null);
    }

    public CasingPart getByCasingIdAndSortNumber(String casingId,int sortNumber){
        String jpql = "from CasingPart where casing_id=:casing_id and sort_number=:sort_number";
        Map<String, Object> params = new HashMap<>();
        params.put("casing_id", casingId);
        params.put("sort_number", sortNumber);
        return find(jpql, params);
    }

    public List<Map<String,Object>> getByCasintModelAndSortNumber(String casingModel,Integer sortNumber){
        String sql = " SELECT" +
                " sp.status  as standard_parts_status ," +
                " cp.* " +
                " FROM" +
                " casing_parts cp" +
                " LEFT JOIN casings c ON cp.casing_id = c.id" +
                " INNER JOIN standard_parts sp ON sp.part_model = cp.part_model" +
                " WHERE" +
                " c.casing_model = '" + casingModel + "' " +
                " AND cp.sort_number = " + sortNumber;
        return findBySql(sql,null);
    }

    public List<CasingPart> getByCasingIDAndPartSizeTypeNos(String casing_model, String partSizeTypeNos) {
        String sql = "FROM " +
                " CasingPart cp " +
                " INNER JOIN Casings c ON cp.casing_id = c.id " +
                " INNER JOIN partSizeTypes pst ON cp.size_type_no = pst.size_type_no  " +
                "WHERE " +
                " pst.size_type_no IN ( "+partSizeTypeNos+" )  " +
                " AND c.casing_model = '"+casing_model+"'";
        return findAll(sql);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public List<Map<String, Object>> findByStructureModel(String structure_model) {
        String sql = "SELECT part_model,COUNT(part_model) as partModalCount" +
                " FROM casing_parts WHERE 1=1";
        if (StringUtils.isNotEmpty(structure_model)) {
            sql += " AND casing_id LIKE " + "'" + structure_model + "$$%" + "'"+" GROUP BY part_model ";
        }
        return findBySql(sql);
    }

    public List<Map<String, Object>> getCasingPartInfo(String casingModel, String stationL1) {
        String sql = "SELECT\n" +
                "\tpss.coding_failed_demand,\n" +
                "\tcp.* \n" +
                "FROM\n" +
                "\tcasing_parts cp\n" +
                "\tLEFT JOIN part_size_sucker pss ON pss.size_type_no = cp.size_type_no \n" +
                "WHERE\n" +
                "\tcp.casing_id = '"+casingModel+"'\n" +
                "\tAND station_no = '"+stationL1+"'";
        return findBySql(sql, null);
    }
    public List<Map<String, Object>> getCasingPartInfo2(String casingModel,String task_no) {
        String sql = "SELECT\n" +
                "\tcp.*,tp.coding_status coding_status_task_sub,\n" +
                "\ttp.part_no AS part_sn, \n" +
                "\ttp.graph_code_content AS gr_code, \n" +
                "\ttp.plain_code_content AS pl_code, \n" +
                "  sp.core_y_base_part as cybp,sp.core_x_base_part as cxbp "+
                "FROM\n" +
                "\tcasing_parts cp\n" +
                " INNER JOIN standard_parts sp on cp.part_model = sp.part_model "+
                "\tINNER JOIN tasks t ON t.casing_model = cp.casing_id\n" +
                "\tINNER JOIN task_parts tp ON tp.part_model = cp.part_model and tp.sort_number = cp.sort_number AND t.id = tp.task_id\n" +
                "\tWHERE\n" +
                "\t tp.sort_number != -1 and cp.casing_id = '"+casingModel+"'\n  and t.task_no= '"+task_no+"'" +
                "\tORDER BY\n" +
                "\tsort_number";

        return findBySql(sql, null);
    }

    public List<CasingPart> getByCasingIDAndGarbType(String casingModel, int grabType) {

        String sql = " FROM CasingPart  where casing_id = '"+casingModel+"' AND grab_type = "+grabType;
        return findAll(sql);
    }

    public List<CasingPart> findByCasingIdAndPartModel(String casingsId, String part_model) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("casing_id", casingsId);
        paramMap.put("part_model", part_model);
        String hql = "from CasingPart where casing_id=:casing_id and part_model=:part_model";
        return findAll(hql,paramMap);
    }
}
