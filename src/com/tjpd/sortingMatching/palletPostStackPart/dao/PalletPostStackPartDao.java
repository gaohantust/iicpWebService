package com.tjpd.sortingMatching.palletPostStackPart.dao;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PalletPostStackPartDao extends BaseDao<PalletPostStackPart> {
    public void deleteByPalletBasicId(String palletBasicId) {
        String sql = "delete from pallet_post_stack_part where pallet_basic_id = '" + palletBasicId + "'";
        execteSql(sql, null);
    }

    public PalletPostStackPart getPalletPostStackPartInfo(String pallet_basic_id, String part_model, int first_grid_row, int first_grid_column) {
        String jpql = "from PalletPostStackPart where  pallet_basic_id=:pallet_basic_id and part_model =:part_model  and first_grid_row=:first_grid_row and first_grid_column=:first_grid_column ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_model", part_model);
        params.put("first_grid_row", first_grid_row);
        params.put("first_grid_column", first_grid_column);
        return find(jpql, params);
    }

    public List<PalletPostStackPart> getPalletPostStackPartInfos(String pallet_basic_id, String part_model) {
        //                                                                                              按照预码放高度倒序、工件位置号升序排序。
        String jpql = "from PalletPostStackPart where  pallet_basic_id=:pallet_basic_id and part_model =:part_model and is_pre_full = 0 order by  pre_palletized_height DESC,part_position_no ASC ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_model", part_model);
        List<PalletPostStackPart> all = findAll(jpql, params);
        return all;
    }

    public List<PalletPostStackPart> getPalletPostStackPartInfo2(String pallet_basic_id, String part_model) {
        //
        String jpql = "from PalletPostStackPart where  pallet_basic_id=:pallet_basic_id and part_model =:part_model and is_pre_full = 0 order by  pre_palletized_qty ASC,part_position_no ASC ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_model", part_model);


        return findAll(jpql, params);
    }

    public List<PalletPostStackPart> getPalletPostStackPartInfos(String pallet_basic_id, Integer partPositionNo) {
        //                                                                                              按照预码放高度倒序、工件位置号升序排序。
        String jpql = "from PalletPostStackPart where  pallet_basic_id=:pallet_basic_id and part_position_no =:part_position_no and is_pre_full = 0 order by  pre_palletized_height DESC,part_position_no ASC ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_position_no", partPositionNo);
        return findAll(jpql, params);
    }

    public List<PalletPostStackPart> getPalletPostStackPartInfo(String pallet_basic_id, Integer partPositionNo) {
        //                                                                                              按照预码放高度倒序、工件位置号升序排序。
        String jpql = "from PalletPostStackPart where  pallet_basic_id=:pallet_basic_id and part_position_no =:part_position_no order by  pre_palletized_height DESC,part_position_no ASC ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_position_no", partPositionNo);
        return findAll(jpql, params);
    }


    public List<PalletPostStackPart> findByPalletBasicId(String pallet_basic_id) {
        String jpql = "from PalletPostStackPart where  pallet_basic_id=:pallet_basic_id ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        return findAll(jpql, params);
    }

    public List<Map<String, Object>> findByPalletNo(String pallet_no) {
        String sql = "select pt.* from pallet_basic pb inner join pallet_post_stack_part pt " +
                " on pb.id = pt.pallet_basic_id where pb.pallet_no = '" + pallet_no + "'";
        return findBySql(sql, null);
    }

    public PalletPostStackPart findByPartPositionNo(int part_position_no, String pallet_basic_id) {
        String jpql = "from PalletPostStackPart where  part_position_no=:part_position_no and pallet_basic_id =:pallet_basic_id ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("part_position_no", part_position_no);
        params.put("pallet_basic_id", pallet_basic_id);
        return find(jpql, params);
    }

    public List<Map<String, Object>> selectByPalletPositionIds(JSONArray palletPositionIdSet) {
        StringBuilder param = new StringBuilder();
        if (palletPositionIdSet != null && palletPositionIdSet.size() > 0) {
            for (int i = 0; i < palletPositionIdSet.size(); i++) {

                JSONObject jsonObject = palletPositionIdSet.getJSONObject(i);
                String palletPositionNo = jsonObject.getString("palletPositionNo");
                param.append("'").append(palletPositionNo).append("',");
            }

//            for (String s : palletPositionIdSet) {
//                param = "'" + s + "',";
//            }
            if (param.toString().endsWith(",")) {
                param = new StringBuilder(param.substring(0, param.length() - 1));
            }
        }
        if (StringUtils.isNotEmpty(param.toString())) {
            String sql = "SELECT" +
                    " ppsp.part_model AS part_model," +
                    " pb.part_flow ," +
                    " SUM( ppsp.pre_palletized_qty ) AS pre_palletized_qty " +
                    " FROM" +
                    " pallet_post_stack_part ppsp" +
                    " LEFT JOIN pallet_basic pb ON ppsp.pallet_basic_id = pb.id " +
                    " WHERE";
            if (palletPositionIdSet.size() == 1) {
                sql += " pb.pallet_position_id = " + param;
            } else {
                sql += " pb.pallet_position_id IN ( " + param + ") ";
            }
            sql += " AND pb.`status` = 1 " +
                    " AND pb.is_full = 0 " +
                    " GROUP BY" +
                    " part_model " +
                    " ORDER BY" +
                    " pre_palletized_qty DESC,part_model ASC";
            return findBySql(sql, null);
        }
        return null;
    }

    public List<Map<String, Object>> selectPartFlowAndSizeTypesByPalletPositionIds(JSONArray palletPositionIdSet) {
        String param = "";
        if (palletPositionIdSet != null && palletPositionIdSet.size() > 0) {
//            for (String s : palletPositionIdSet) {
//                param = "'" + s + "',";
//            }
            for (int i = 0; i < palletPositionIdSet.size(); i++) {

                JSONObject jsonObject = palletPositionIdSet.getJSONObject(i);
                String palletPositionNo = jsonObject.getString("palletPositionNo");
                param = "'" + palletPositionNo + "',";
            }
            if (param.endsWith(",")) {
                param = param.substring(0, param.length() - 1);
            }
        }
        if (StringUtils.isNotEmpty(param)) {
            String sql = "SELECT" +
                    " pb.part_flow," +
                    " pb.part_types" +
                    " FROM" +
                    " pallet_basic pb " +
                    " WHERE";
            if (palletPositionIdSet.size() == 1) {
                sql += " pb.pallet_position_id = " + param;
            } else {
                sql += " pb.pallet_position_id IN ( " + param + ") ";
            }
            sql += " AND pb.`status` = 1 " +
                    " AND pb.is_full = 0 " +
                    " ORDER BY pb.part_types DESC,pb.part_flow ASC";
            return findBySql(sql, null);
        }
        return null;
    }

    public List<Map<String, Object>> findDataForMes(String palletBasicId) {
        String sql = "SELECT\n" +
                "\tp.graph_code_content,\n" +
                "\tp.plain_code_content,\n" +
                "\tp.part_model,\n" +
                "\tp.stack_station,\n" +
                "\ts.part_weight AS weight,\n" +
                "\ts.others,\n" +
                "\ttp.process_route,\n" +
                "\ttp.task_id as task_no,\n" +
                "\ttp.sort_number,\n" +
                "\ttp.part_no,\n" +
                "\tDATE_FORMAT( tp.palletize_time, '%Y-%m-%d %H:%i:%s' ) palletize_time \n" +
                "FROM\n" +
                "\tpallet_pre_allocate_part_realtimes p\n" +
                "\tINNER JOIN task_parts tp ON tp.task_id = p.task_no \n" +
                "\tAND p.part_model = tp.part_model \n" +
                "\tAND p.sort_number = tp.sort_number\n" +
                "\tLEFT JOIN standard_parts s ON p.part_model = s.part_model \n" +
                "WHERE\n" +
                "\tp.pallet_no = '"+palletBasicId+"' \n" +
                "\tAND p.stack_status = 1";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findDataFormHistoriesForMes(String palletBasicId) {
        String sql = "SELECT p.graph_code_content,p.plain_code_content,p.part_model,p.stack_station,s.part_weight as weight," +
                "s.others,tp.part_no,tp.process_route,t.task_no,tp.sort_number,DATE_FORMAT(tp.palletize_time,'%Y-%m-%d %H:%i:%s') palletize_time " +
                " FROM pallet_pre_allocate_part_histories p " +
                " inner join tasks  t on p.task_no = t.task_no" +
                " inner join task_parts tp on tp.task_id = t.id and p.part_model = tp.part_model and p.sort_number = tp.sort_number " +
                " left join standard_parts s on p.part_model = s.part_model " +
                " WHERE p.pallet_no = '" + palletBasicId + "' and p.stack_status = 1";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findByPalletPositionNo(String pallet_position_no) {
        String sql = "select ps.* from pallet_post_stack_part ps inner join pallet_basic pb " +
                " on pb.id = ps.pallet_basic_id where pb.pallet_position_id =' " + pallet_position_no + "'";
        return findBySql(sql, null);
    }

    public double getSumHeightByPalletNoAndSubPalletNo(String palletNo, String subPalletNo) {
        String sql = "select SUM(pre_palletized_height) as pre_palletized_height_sum FROM pallet_post_stack_part WHERE 1=1 ";
        if (StringUtils.isNotEmpty(palletNo)) {
            sql += " AND pallet_basic_id = '" + palletNo + "'";
        }
        if (StringUtils.isNotEmpty(subPalletNo)) {
            sql += " AND area_no = '" + subPalletNo + "'";
        }
        List<Map<String, Object>> resultList = findBySql(sql, null);
        if (resultList != null && resultList.size() > 0) {
            Object palletized_height_sumObj = resultList.get(0).get("pre_palletized_height_sum");
            if (palletized_height_sumObj == null) {
                return 0;
            } else {
                return StringUtils.getDoubleValue(palletized_height_sumObj);
            }
        } else {
            return 0;
        }
    }

    public double getSumPreHeightByPalletNoAndSubPalletNo(String palletNo, String subPalletNo) {
        String sql = "select IFNULL(SUM( pre_palletized_height ),0) AS pre_palletized_height_sum  FROM pallet_post_stack_part WHERE 1=1 ";
        if (StringUtils.isNotEmpty(palletNo)) {
            sql += " AND pallet_basic_id = '" + palletNo + "'";
        }
        if (StringUtils.isNotEmpty(subPalletNo)) {
            sql += " AND area_no = '" + subPalletNo + "'";
        } else {
            sql += " and (area_no is null or area_no = '')";
        }
        List<Map<String, Object>> resultList = findBySql(sql, null);
        if (resultList != null && resultList.size() > 0) {
            Object palletized_height_sumObj = resultList.get(0).get("pre_palletized_height_sum");
            if (palletized_height_sumObj != null) {
                return StringUtils.getDoubleValue(palletized_height_sumObj);
            }
        }
        return 0;
    }

    public void updatePreIsFullByPalletNoAndSubPalletNo(String palletNo, String subPalletNo, int isPreFull) {
        String sql = "update pallet_post_stack_part set is_pre_full = " + isPreFull + " WHERE 1=1 ";
        if (StringUtils.isNotEmpty(palletNo)) {
            sql += " AND pallet_basic_id = '" + palletNo + "'";
        }
        if (StringUtils.isNotEmpty(subPalletNo)) {
            sql += " AND area_no = '" + subPalletNo + "'";
        }
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getByPalletBasicIdAndPartModelAndSubPalletNo(String palletBasicId, String partModel, String subPalletNo) {
        String sql = "select * FROM pallet_post_stack_part WHERE 1=1 ";
        if (StringUtils.isNotEmpty(palletBasicId)) {
            sql += " AND pallet_basic_id = '" + palletBasicId + "'";
        }
        if (StringUtils.isNotEmpty(subPalletNo)) {
            sql += " AND area_no = '" + subPalletNo + "'";
        }
        if (StringUtils.isNotEmpty(partModel)) {
            sql += " AND part_model = '" + partModel + "'";
        }
        return findBySql(sql, null);
    }

    public double getSumHeightByPalletNo(String palletNo, String palletPositionNo) {
        String sql = "select SUM(pre_palletized_height) as pre_palletized_height_sum FROM pallet_post_stack_part WHERE 1=1 ";
        if (StringUtils.isNotEmpty(palletNo)) {
            sql += " AND pallet_basic_id = '" + palletNo + "'";
        }
        if (StringUtils.isNotEmpty(palletPositionNo)) {
            sql += " AND area_no = '" + palletPositionNo + "' ";
        } else {
            sql += " AND (area_no IS NULL or area_no = '') ";
        }
        List<Map<String, Object>> resultList = findBySql(sql, null);
        if (resultList != null && resultList.size() > 0) {
            Object palletized_height_sumObj = resultList.get(0).get("pre_palletized_height_sum");
            if (palletized_height_sumObj == null) {
                return 0;
            } else {
                return StringUtils.getDoubleValue(palletized_height_sumObj);
            }
        } else {
            return 0;
        }
    }

    public List<Map<String, Object>> getSumHeightByPalletNoAndAreaNo(String pallet_no, String area_no) {
        String sql = "SELECT\n" +
                "\tSUM( palletized_height )  as sumHeight \n" +
                "FROM\n" +
                "\tpallet_post_stack_part \n" +
                "WHERE\n" +
                "\tpallet_basic_id = '" + pallet_no + "' \n";
        if (StringUtils.isNotEmpty(area_no)) {
            sql += " AND area_no = '" + area_no + "'";
        } else {
            sql += " and (area_no IS NULL or area_no = '')";
        }

        return findBySql(sql, null);
    }

    public void updateIsFullByPalletNoAndSubPalletNo(String pallet_no, String subPalletPositionId) {
        String sql = "update pallet_post_stack_part set is_full = 1 WHERE 1=1 ";
        if (StringUtils.isNotEmpty(pallet_no)) {
            sql += " AND pallet_basic_id = '" + pallet_no + "'";
        }
        if (StringUtils.isNotEmpty(subPalletPositionId)) {
            sql += " AND area_no = '" + subPalletPositionId + "'";
        }
        execteSql(sql, null);
    }

    public List<Map<String, Object>> getAllParts(String palletNo) {
        String sql = "select * from pallet_post_stack_part where pallet_basic_id='" + palletNo + "'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> findMaxHeight(String palletBasicId) {
        String sql = "SELECT\n" +
                "\tSUM( palletized_height ) AS palletized_height,\n" +
                "\tSUM( pre_palletized_height ) AS pre_palletized_height \n" +
                "FROM\n" +
                "\tpallet_post_stack_part \n" +
                "WHERE\n" +
                "\tpallet_basic_id = '" + palletBasicId + "' \n" +
                "GROUP BY\n" +
                "\tNULLIF(area_no, '')";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getPreStackPartQty(String palletBasicId, String partModel) {
        String sql = "SELECT" +
                " pre_palletized_qty,part_position_no " +
                " FROM" +
                " pallet_post_stack_part " +
                " WHERE" +
                " pallet_basic_id = '" + palletBasicId + "' " +
                " AND part_model = '" + partModel + "' " +
                " AND is_pre_full = 0 " +
                " ORDER BY" +
                " pre_palletized_qty," +
                " part_position_no";
        return findBySql(sql, null);
    }

    public void updateByPallteNoAndPalletPositionNo(String pallet_no, Integer type) {//type 1将该托盘的已码放数量设置为预码放数量  2将该托盘的预码放数量设置为已码放数量
        String whereSql = "palletized_qty = pre_palletized_qty,palletized_height = pre_palletized_height";
        if (type == 2) {
            whereSql = "pre_palletized_qty = palletized_qty,pre_palletized_height = palletized_height";
        }
        String sql = "update pallet_post_stack_part set " + whereSql + " where pallet_basic_id = '" + pallet_no + "'";
        execteSql(sql, null);
    }

    // public void updatePreIsFullByPalletNoAndSubPalletNo1(String pallet_no, String subPalletPositionNo, int is_pre_full) {
    //     String sql = "UPDATE pallet_post_stack_part \n" +
    //             "SET is_pre_full = '"+is_pre_full+"' \n" +
    //             "WHERE\n" +
    //             "\tpallet_basic_id = '"+pallet_no+"' \n" +
    //             "\tAND area_no = '"+subPalletPositionNo+"'";
    //     execteSql(sql,null);
    // }

    public List<Map<String, Object>> getPalletPart(String pallet_basic_id, String part_position_no) {
        String sql = "select b.area_no,b.part_position_no,b.first_grid_row,b.first_grid_column,b.place_angle,a.pre_palletized_height," +
                " a.pre_palletized_qty,a.palletized_height,a.palletized_qty,a.is_pre_full,a.is_full,a.thickness,b.left_top_x,b.left_top_y,b.put_x,b.put_y,b.put_x2,b.put_y2 " +
                " from pallet_post_stack_part a left join pallet_pre_stack_part b on b.id = a.id " +
                " where a.pallet_basic_id = '" + pallet_basic_id + "' ";
        if (StringUtils.isNotEmpty(part_position_no)) {
            sql += " and a.part_position_no = '" + part_position_no + "' ";
        }
        sql += " order by b.entity_createdate desc ";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getByPalletBasicId(String pallet_basic_id) {
        String sql = "select id from pallet_post_stack_part " +
                " where pallet_basic_id = '" + pallet_basic_id + "' and palletized_qty != pre_palletized_qty";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> geMaxAreaNoByPalletBasicId(String pallet_basic_id) {
        String sql = "select max(area_no) as max_area_no from pallet_post_stack_part " +
                " where pallet_basic_id = '" + pallet_basic_id + "'";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findByPalletPositionids(String palletPositionIds) {
        String sql = "SELECT\n" +
                "\tb.part_model,\n" +
                "\tb.size_type_no,\n" +
                "\tb.grab_type, \n" +
                "\tc.part_flow \n" +
                "FROM\n" +
                "\tpallet_post_stack_part a\n" +
                "\tRIGHT JOIN standard_parts b ON a.part_model = b.part_model \n" +
                "\tRIGHT JOIN pallet_basic c ON a.pallet_basic_id = c.id \n" +
                "WHERE\n" +
                "\ta.pallet_basic_id IN (" + palletPositionIds + ")";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findPartModels(String partModels, String pallets) {
        String sql = "select pp.part_model,SUM(pp.pre_palletized_height)+SUM(pp.thickness) as pt from pallet_basic pb \n" +
                "left join pallet_post_stack_part pp on pb.id = pp.pallet_basic_id\n" +
                "where  pp.is_pre_full = 0 and pb.status = 1 ";
        if (StringUtils.isNotEmpty(partModels)) {
            sql += " and  pb.pallet_position_id in "+pallets;
        }
        if (StringUtils.isNotEmpty(pallets)) {
            sql += " and pp.part_model in  " + partModels;
        }
        sql += " GROUP BY pp.part_position_no ORDER BY pt ,pp.part_model";
        return findBySql(sql, null);
    }

    public Integer getPalletPalletizedQty(String palletNo, String subPalletNo) {
        String sql = "select IFNULL(SUM( palletized_qty ),0) AS palletized_qty_sum  FROM pallet_post_stack_part WHERE 1=1 ";
        if (StringUtils.isNotEmpty(palletNo)) {
            sql += " AND pallet_basic_id = '" + palletNo + "'";
        }
        if (StringUtils.isNotEmpty(subPalletNo)) {
            sql += " AND area_no = '" + subPalletNo + "'";
        } else {
            sql += " and (area_no is null or area_no = '')";
        }
        List<Map<String, Object>> resultList = findBySql(sql, null);
        if (resultList != null && resultList.size() > 0) {
            Object palletized_qty_sum = resultList.get(0).get("palletized_qty_sum");
            if (palletized_qty_sum != null) {
                return StringUtils.getIntegerValue(palletized_qty_sum);
            }
        }
        return 0;
    }
}
