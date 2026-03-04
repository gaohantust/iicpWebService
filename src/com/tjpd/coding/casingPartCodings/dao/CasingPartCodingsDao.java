package com.tjpd.coding.casingPartCodings.dao;

import com.tjpd.coding.casingPartCodings.domain.CasingPartCodings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class CasingPartCodingsDao extends BaseDao<CasingPartCodings> {
    public List<Map<String,Object>> getByCasingModelAndSortNumber(String task_no,String casingModel, int sortNumber) {
        String sql = "SELECT\n" +
                "\tcpc.*,\n" +
                "\tcp.part_thickness,\n" +
                "\tcp.coding_status,\n" +
                "\ttp.graph_code_content,\n" +
                "\ttp.plain_code_content \n" +
                "FROM\n" +
                "\tcasing_part_codings cpc\n" +
                "\tLEFT JOIN casing_parts cp ON cp.id = cpc.casing_part_id\n" +
                "\tLEFT JOIN casings c ON c.id = cp.casing_id\n" +
                "\tLEFT JOIN task_parts tp ON tp.part_model = cp.part_model \n" +
                "\tAND tp.sort_number = cp.sort_number\n" +
                "\tLEFT JOIN tasks t ON t.id = tp.task_id \n" +
                "\tAND t.casing_model = c.casing_model \n" +
                "WHERE\n" +
                "\tc.casing_model = '"+casingModel+"' \n" +
                "\tAND cp.sort_number = "+sortNumber;
            if (StringUtils.isNotEmpty(task_no)){
                sql += " and t.task_no = '"+task_no+"'";
            }
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getPartCodingList(String casingModel,String task_no) {

        String sql = "SELECT " +
                "  cpc.*, " +
                "  cp.sort_number, " +
                "  cp.part_no, " +
                "  cp.graph_code_content, " +
                "  cp.plain_code_content, " +
                "  cp.part_model, " +
                "  cp.casing_id, " +
                "  pst.coding_form " +
                "FROM " +
                "  casing_part_codings cpc " +
                "  INNER JOIN casing_parts cp ON cp.id = cpc.casing_part_id " +
                "  INNER JOIN casings c ON c.id = cp.casing_id " +
                "  INNER JOIN task_parts tp on tp.sort_number = cp.sort_number "+
                "  LEFT JOIN part_size_types pst ON pst.size_type_no = cp.size_type_no  " +
                "WHERE " +
                "  c.id = '"+casingModel+"' " +
                "  and cp.coding_status = 2 "+
                "  and tp.task_id = '"+task_no+"' ";

        return findBySql(sql,null);
    }
}
