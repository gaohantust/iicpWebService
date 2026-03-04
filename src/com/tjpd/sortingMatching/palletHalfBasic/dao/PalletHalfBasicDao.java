package com.tjpd.sortingMatching.palletHalfBasic.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class PalletHalfBasicDao extends BaseDao<PalletHalfBasic> {
    public List<Map<String, Object>> getHalfPalletInfo(String part_types, String pallet_type_id, String palletNos) {
        String sql = "select pb.ccs_pallet_no,pb.pallet_no ,pb.part_types,pb.palletized_qty, ps.part_model," +
                " ps.palletized_qty as part_model_palletized_qty,pb.part_flow from pallet_half_basic pb " +
                " inner join pallet_half_post_stack_part ps on pb.id = ps.pallet_basic_id " +
                " where pb.part_types in(" + part_types + ") and pb.pallet_type_id = '" + pallet_type_id + "' ";
        if (StringUtils.isNotEmpty(palletNos)) {
            sql += " and pb.pallet_no not in (" + palletNos + ") ";
        }
        sql += " order by pb.palletized_weight desc,pb.palletized_qty desc ";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findHalfPalletByPalletType(String palletTypeIds, String pallet_order, String part_flow, String palletDelivereds) {
        String sql = "SELECT\n" +
                "\tccs_pallet_no,\n" +
                "\tpallet_position_id,\n" +
                "\tpallet_type_id,\n" +
                "\tCAST('0' AS SIGNED) AS is_already_use\n" +
                "FROM\n" +
                "\tpallet_half_basic \n" +
                "WHERE\n" +
                "\tpallet_type_id IN (" + palletTypeIds + ") \n";
        if (StringUtils.isNotEmpty(part_flow)) {
            sql += " and part_flow = '" + part_flow + "' ";
        }
        if (StringUtils.isNotEmpty(palletDelivereds)) {
            sql += " and ccs_pallet_no not in (" + palletDelivereds + ") ";
        }
        sql += " ORDER BY\n" +
                "\tpallet_type_id " + pallet_order + ",\n" +
                "\tpalletized_qty DESC,\n" +
                "\tpalletized_weight DESC";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findByPalletTypeAndPartFlow(String pallet_type_id, String part_flow, String palletNos) {
        String sql = "SELECT " +
                " ccs_pallet_no," +
                " pallet_position_id," +
                " pallet_type_id" +
                " FROM" +
                " pallet_half_basic " +
                " WHERE 1=1";
        if (StringUtils.isNotEmpty(pallet_type_id)) {
            sql += " pallet_type_id ='" + pallet_type_id + "' ";
        }
        if (StringUtils.isNotEmpty(part_flow)) {
            sql += " and part_flow = '" + part_flow + "' ";
        }
        if (StringUtils.isNotEmpty(palletNos)) {
            sql += " and pallet_no not in (" + palletNos + ") ";
        }
        sql += " ORDER BY " +
                "palletized_qty DESC," +
                "palletized_weight DESC";
        return findBySql(sql, null);
    }
}
