package com.tjpd.sortingMatching.palletBasic.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PalletBasicDao extends BaseDao<PalletBasic> {

    /**
     * 托盘状态预览页面查询   sql语句在192.168.1.2 13306 查询中
     *
     * @param station_id 工位id  all或空时为查询全部
     * @return
     */
    public List<Map<String, Object>> findPalletInformation(String station_id, int stationLevel,String pallet_position_no) {
        String sql = "select sub.*,MAX(CASE WHEN gpnrr.id IS NOT NULL THEN 1 ELSE 0 END) AS is_not_return from (select DISTINCTROW IFNULL(SUM(e.palletized_qty),0) as palletized_qty, " +
                " IFNULL(SUM(e.pre_palletized_qty),0) as pre_qty, d.id,a.is_mixed," +
                " a.pallet_position_no," +
                " a.pallet_short_name," +
                " d.pallet_no," +
                " a.id AS pallet_parent_id," +
                " a.parent_position_id," +
                " b.station_id," +
                " b.sort_number," +
                " a.pallet_state,(SELECT p.name  FROM pl_dictionary p LEFT JOIN pl_dictionary s ON s.id = p.parent  WHERE s.code = 'standard_status'  AND p.code = a.pallet_state ) AS status_str," +
                " ifnull(d.STATUS,0) status,(SELECT p.name  FROM pl_dictionary p LEFT JOIN pl_dictionary s ON s.id = p.parent  WHERE s.code = 'pallet_state'  AND p.code = ifnull(d.STATUS,0) ) AS pallet_state_str," +
                " ifnull(c.max_height,0) max_height," +
                " ifnull(c.max_weight,0) max_weight," +
                " c.is_virtual," +
                " c.size_type_name," +
                " d.part_flow," +
                " ifnull(d.palletized_weight,0) palletized_weight," +
                // " ifnull(d.palletized_qty,0) palletized_qty," +
                // " ifnull(d.pre_qty,0) pre_qty," +
                " d.ccs_pallet_no," +
                " ifnull(MAX(e.palletized_height),0) as max_post_height," +
                " ifnull(MAX(e.pre_palletized_height),0) as max_pre_height" +
                " from PALLET_POSITIONS a " +
                " LEFT JOIN ( " +
                "    SELECT " +
                "        pallet_position_id, " +
                "        station_id, " +
                "        sort_number, " +
                "        is_sub_pallet " +
                "    FROM " +
                "        STATION_PALLET_RELATIONS " +
                "        WHERE is_sub_pallet = 0 " +
                " GROUP BY pallet_position_id " +
                ") b on a.id = b.pallet_position_id " +
                " left join PALLET_TYPES c on a.pallet_type_id = c.id " +
                " left join PALLET_BASIC d on a.id = d.pallet_position_id " +
                " left join PALLET_POST_STACK_PART e on d.id = e.pallet_basic_id  " ;
        if (!"all".equals(station_id) && !"".equals(station_id)) {
            if (stationLevel == 1) {
                sql += " left join stations s3 on b.station_id = s3.station_no left join stations s2 on s3.parent_id = s2.station_no left join stations s1 on s2.parent_id = s1.station_no where   b.is_sub_pallet = 0 and s1.station_no = '" + station_id + "' ";
            } else if (stationLevel == 2) {
                sql += " left join stations s3 on b.station_id = s3.station_no left join stations s2 on s3.parent_id = s2.station_no where   b.is_sub_pallet = 0 and s2.station_no = '" + station_id + "' ";
            } else {
                sql += " where  b.is_sub_pallet = 0 and b.station_id = '" + station_id + "' ";
            }
        } else {
            sql += " where  b.is_sub_pallet = 0   ";
        }
        if (!StringUtils.isEmpty(pallet_position_no)){
            sql += " and a.pallet_position_no like '%" + pallet_position_no + "%'";
        }
        sql += " GROUP BY  pallet_position_no ORDER BY  b.station_id,a.pallet_position_no) sub  " +
                "left join GOT_POSITION_NOT_RETURN_RESULT gpnrr on gpnrr.pallet_position_no = sub.pallet_position_no and sub.id = gpnrr.pallet_no " +
                "GROUP BY sub.pallet_position_no";

        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findByPalletPositionId(String palletPositionId) {
        String sql = "select pt.is_virtual,pb.* from pallet_positions pp   " +
                "  LEFT JOIN pallet_types pt ON pp.pallet_type_id = pt.size_type_no " +
                " LEFT JOIN pallet_basic pb ON pp.id = pb.pallet_position_id  " +
                " where pp.id =  '" + palletPositionId + "'";
        return findBySql(sql, null);
    }

    public void updateStatus(String pallet_position_id, int status) {
        String sql = "update  pallet_basic set status = " + status + " where pallet_position_id ='" + pallet_position_id + "'";
        execteSql(sql, null);
    }

    public void updateStatusByPalletNo(String pallet_no, int status, String ccs_pallet_no) {
        String sql = "update  pallet_basic set status = " + status + ",ccs_pallet_no = '" + ccs_pallet_no + "' where pallet_no ='" + pallet_no + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findStatus(String station_no3, Integer status) {
        String sql = "select pb.`status` from pallet_basic pb inner join " +
                " pallet_positions pp on pb.pallet_position_id = pp.id" +
                " inner join station_pallet_relations spr on spr.pallet_position_id = pp.id " +
                " where station_id = '" + station_no3 + "'";
        if (status != null) {
            sql += "and status =" + status;
        }
        return findBySql(sql, null);
    }

    public void updateIsFull(String pallet_no, int isFull) {
        String sql = "update pallet_basic set is_full = " + isFull + " where pallet_no = '" + pallet_no + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByPalletNo(String pallet_no) {
        String sql = "select pb.palletized_weight, pt.max_weight, pt.empty_grid_rate,pb.empty_grid_rate as new_empty_grid_rate " +
                " from pallet_basic pb inner join pallet_types pt on pb.pallet_type_id = pt.id " +
                " where pb.pallet_no = '" + pallet_no + "'";

        return findBySql(sql, null);
    }

    public PalletBasic findByPalletAndStatus(String pallet_no, int status) {
        String sql = "from PalletBasic where pallet_no = '" + pallet_no + "' and status = " + status;
        return find(sql);
    }

    public List<Map<String, Object>> getPartModelAndFourOrderedPalletListInfo(PalletBasic palletBasic, List<Station> enabledStackStation3, int isMixed) {
//        ArrayList<String> partModelList = new ArrayList<>();
//        partModels.forEach(item -> {
//            String partModel = item.getPartModel();
//            partModelList.add(partModel);
//        });
//        String part_models = String.join(",", partModelList);
        ArrayList<String> enabledStackStationList = new ArrayList<>();
        enabledStackStation3.forEach(item -> {
            String id = item.getId();
            enabledStackStationList.add(id);
        });
        String enabledStackStationIds = String.join("','", enabledStackStationList);
        //(3)组织查询SQL语句。
        String sql = "";
        //①　如果提供了入参“托盘基础信息实体”：
        //通过“托盘基础信息表ID”字段，“托盘基础信息表”左外连接“托盘已码放工件信息表”。
        //查询项包括（去重distinct）：
        // “托盘基础信息表”的“托盘编号”、“工件流向”、“可放置工件尺寸类型”、“是否已预码放”和“托盘已码放工件信息表”的“放置工件型号”、“是否预码满”、“预码放工件数量”字段。
        //查询条件为：“托盘基础信息表”的“id”为入参“托盘基础信息实体”的id属性值、
        // (TODO ??? 这里用了实体的id查询 如果该实体是未就绪不就查不出来了？？)“状态”为已就绪、“是否已满”为否，
        // “托盘已码放工件信息表”的“放置工件型号”在入参“停靠位需分拣工件型号列表”范围内。
        //排序规则为：按“托盘已码放工件信息表”的“放置工件型号”正序、“是否预码满”正序、“预码放工件数量”倒序。
        if (palletBasic != null) {
            sql = "SELECT distinct" +
                    " pb.*, " +
                    " ppsp.part_position_no, " +
                    " ppsp.first_grid_row, " +
                    " ppsp.first_grid_column, " +
                    " ppsp.part_model, " +
                    " ppsp.place_angle, " +
                    " ppsp.palletized_height, " +
                    " ppsp.pre_palletized_qty, " +
                    " ppsp.pre_palletized_height, " +
                    " ppsp.thickness, " +
                    " ppsp.weight, " +
                    " ppsp.is_pre_full " +
                    "FROM " +
                    " pallet_basic pb " +
                    " LEFT JOIN pallet_post_stack_part ppsp ON pb.id = ppsp.pallet_basic_id  " +
                    "WHERE " +
                    " pb.id = '" + palletBasic.getId() + "'" +
                    " and pb.status = 1" +
                    " and pb.is_full = 0" +
                    " and pb.is_mixed = " + isMixed +
                    " AND spr.is_sub_pallet = 0 " +
//                    " and ppsp.part_model in ('" + part_models + "')" +
//                    " AND (ppsp.part_model IN ( '"+part_models+"' ) OR ppsp.part_model is null)" +
                    " order by ppsp.part_model IS NULL ASC, ppsp.part_model asc,ppsp.is_pre_full IS NULL ASC,ppsp.is_pre_full asc,ppsp.pre_palletized_qty desc,pb.pallet_position_id asc";

        } else {
            //②　如果未提供入参“托盘基础信息实体”：
            //“工位托盘关系表”内连接“托盘基础信息表”（通过“托盘位置ID”），
            // 然后左连接“托盘已码放工件信息表”（通过“托盘基础信息表ID”） 。
            //查询项包括（去重distinct）：“托盘基础信息表”的“托盘编号”、“工件流向”、“可放置工件尺寸类型”、“是否已预码放”和“托盘已码放工件信息表”的“放置工件型号”、“是否预码满”、“预码放工件数量”字段。
            //查询条件为：
            // 工位托盘关系表的“三级工位ID”在入参“已启用的三级码盘工位列表”的工位编号范围内、
            // “状态”为已启用，
            // “托盘基础信息表”的“状态”为已就绪
            // 、“是否已满”为否，
            // “托盘已码放工件信息表”的“放置工件型号”在入参“停靠位需分拣工件型号列表”范围内。
            //排序规则为：按“托盘已码放工件信息表”的“放置工件型号”正序、“是否预码满”正序、“预码放工件数量”倒序。
            sql = "SELECT  " +
                    " DISTINCT  " +
                    " pb.*,  " +
                    " ppsp.part_position_no,  " +
                    " ppsp.first_grid_row,  " +
                    " ppsp.first_grid_column,  " +
                    " ppsp.part_model,  " +
                    " ppsp.place_angle,  " +
                    " ppsp.palletized_height,  " +
                    " ppsp.pre_palletized_height,  " +
                    " ppsp.thickness,  " +
                    " ppsp.weight,  " +
                    " ifnull(ppsp.is_pre_full,0)  is_pre_full " +
                    "FROM  " +
                    " station_pallet_relations spr  " +
                    " INNER JOIN pallet_basic pb ON spr.pallet_position_id = pb.pallet_position_id  " +
                    " LEFT JOIN pallet_post_stack_part ppsp ON pb.id = ppsp.pallet_basic_id   " +
                    "WHERE  " +
                    " spr.station_id IN ('" + enabledStackStationIds + "')  " +
                    " and spr.pallet_state = 1" +
//                    " and spr.is_sub_pallet = 0" +
                    " and pb.status = 1" +
                    " and pb.is_full = 0";
            // if (isMixed == 1) {
            //     sql += " and pb.is_mixed = " + isMixed;
            // }

            sql += " AND spr.is_sub_pallet = 0" +
//                    " AND (ppsp.part_model IN ( '"+part_models+"' ) OR ppsp.part_model is null)" +
                    " order by ppsp.part_model IS NULL ASC, ppsp.part_model asc ,ppsp.is_pre_full IS NULL ASC,ppsp.is_pre_full asc,ppsp.pre_palletized_qty desc,pb.pallet_position_id asc";
        }
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findStationId(String pallet_position_id) {
        String sql = "select spr.station_id from station_pallet_relations spr " +
                " inner join pallet_basic pb on pb.pallet_position_id = spr.pallet_position_id " +
                " where pb.pallet_position_id = '" + pallet_position_id + "'";
        return findBySql(sql, null);
    }

    /**
     * 根据托盘基础信息表ID更新“托盘基础信息表”中未占用网格占比为调用“在托盘中取消工件占用网格”方法的返回值未占用网格占比
     *
     * @param pallet_basic_id
     * @param emptyGridRate
     */
    public void updateEmptyGridRate(String pallet_basic_id, double emptyGridRate) {
        String sql = "update pallet_basic set empty_grid_rate = '" + emptyGridRate + "' where id = '" + pallet_basic_id + "'";
        execteSql(sql, null);
    }

    /**
     * 根据托盘编号删除托盘基础信息表
     *
     * @param pallet_no
     */
    public void deleteByPalletNo(String pallet_no) {
        String sql = "delete from pallet_basic where pallet_no = '" + pallet_no + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findSonPallet(String stationNo3) {
        String sql = "SELECT\n" +
                "\ta.* \n" +
                "FROM\n" +
                "\tpallet_basic a\n" +
                "\tLEFT JOIN pallet_positions b ON a.pallet_position_id = b.id\n" +
                "\tLEFT JOIN station_pallet_relations c ON c.pallet_position_id = b.id \n" +
                "WHERE\n" +
                "\tc.station_id = '" + stationNo3 + "' \n" +
                "\tAND c.is_sub_pallet = 1";
        return findBySql(sql, null);
    }

    public void updateSonPalletStatus(String palletBasicId, int status) {
        String sql = "update pallet_basic set status = '" + status + "' where id = '" + palletBasicId + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findSonPalletByPallet(String palletPositionNo, String lastSql) {
        String sql = "SELECT\n" +
                "\ta.* \n" +
                "FROM\n" +
                "\tpallet_basic a\n" +
                "\tLEFT JOIN pallet_positions b ON a.pallet_position_id = b.id \n" +
                "WHERE\n" +
                "\tb.parent_position_id = '" + palletPositionNo + "'";
        if (!lastSql.equals("")) {
            sql += " and b.id not in (" + lastSql + ")";
        }
        return findBySql(sql, null);
    }


    public void deletePallBasicByParentPositionId(String parent_position_id) {
        //   String sql = "delete from pallet_basic where pallet_position_id = '"+son_pallet_position_no+"'";
        String sql = "delete from pallet_basic where pallet_position_id in (SELECT pallet_position_no from pallet_positions where parent_position_id = '" + parent_position_id + "')";
        execteSql(sql, null);
    }

    public void updatePalletPositionId(String before_pallet_position_id, String pallet_position_id) {
        String sql = "update pallet_basic set pallet_position_id = '" + pallet_position_id + "' where pallet_position_id = '" + before_pallet_position_id + "' ";
        execteSql(sql, null);
    }

    public PalletBasic getByPalletPositionId(String palletPositionNo) {
        return super.findByField("pallet_position_id", palletPositionNo);
    }

    public List<Map<String, Object>> queryByLinkedTable(List<String> palletPositionNosList) {
        StringBuilder palletPositionNos = new StringBuilder("('");
        for (String palletPositionNo : palletPositionNosList) {
            palletPositionNos.append(palletPositionNo + "','");
        }
        String pallet_position_nos = palletPositionNos.substring(0, palletPositionNos.length() - 3) + "')";
        String sql =
                "select pb.pallet_position_id,pb.pallet_no,pb.pallet_usage,pb.status,tsp.task_no from pallet_basic pb left join task_source_pallets tsp on pb.pallet_no = tsp.source_pallet_no left join pallet_positions pp on pp.id = pb.pallet_position_id where pb.pallet_position_id in " + pallet_position_nos + " and pb.pallet_usage = 1 and pp.pallet_state = 1 ";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        for (Map<String, Object> map : mapList) {
            String status = StringUtils.getStringValue(map.get("status"));
            String task_no = StringUtils.getStringValue(map.get("task_no"));
            //“托盘用途”、是否空位置（如果“就绪状态”为8带拉走，是否空位置为true。否则，是否空位置为false）、
            // 是否在任务中（如果“生产任务来料托盘表”的“生产任务编号”为空，是否在任务中为false。否则，是否在任务中为true）
            if ("8".equals(status)) {
                map.put("isEmpty", true);//是否空位置
            } else {
                map.put("isEmpty", false);//是否空位置
            }
            if ("".equals(task_no) || task_no == null) {
                map.put("inTask", false);//是否在任务中
            } else {
                map.put("inTask", true);//是否在任务中
            }
            //托盘中工件数量为默认值9999
            map.put("partQty", "9999");
        }
        return mapList;
    }

    public List<Map<String, Object>> queryByStationNos(List<String> stationNoList, Integer palletUsage) {

        if (stationNoList != null && stationNoList.size() > 0) {
            String sql = "SELECT" +
                    " spr.station_id," +
                    " spr.pallet_position_id," +
                    " spr.pallet_state," +
                    " pp.pallet_type_id," +
                    " pp.flexible_position_group," +
                    " pb.pallet_no," +
                    " pb.pallet_usage," +
                    " pp.pallet_usage as pp_pallet_usage," +
                    " pb.STATUS," +
                    " tsp.task_no," +
                    " SUM( sppmd.last_palletized_qty ) as palletized_qty" +
                    " FROM" +
                    " station_pallet_relations spr" +
                    " LEFT JOIN pallet_positions pp ON spr.pallet_position_id = pp.pallet_position_no" +
                    " LEFT JOIN pallet_basic pb ON pp.pallet_position_no = pb.pallet_position_id" +
                    " LEFT JOIN task_source_pallets tsp ON pb.pallet_no = tsp.source_pallet_no" +
                    " LEFT JOIN source_pallet_part_model_detail sppmd ON sppmd.pallet_no = pb.pallet_no " +
                    " WHERE ";
            if (stationNoList.size() == 1) {
                sql += " spr.station_id =  '" + stationNoList.get(0) + "'";
            } else {
                String param = "";
                for (String s : stationNoList) {
                    param += "'" + s + "',";
                }
                if (param.endsWith(",")) {
                    param = param.substring(0, param.length() - 1);
                }
                sql += " spr.station_id IN ( " + param + " ) ";
            }
            if(palletUsage != null){
                sql += " and pp.pallet_usage in (-1," + palletUsage + ") ";
            }
            sql += " GROUP BY" +
                    " spr.station_id, spr.pallet_position_id, pb.pallet_no " +
                    " ORDER BY" +
                    " pp.pallet_type_id";
            return findBySql(sql, null);
        } else {
            return new ArrayList<>();
        }

    }

    public PalletBasic updateByPositionNo(String css_pallet_no, int statusParam, String pallet_position_no, int statusData, String pallet_no) {

        HashMap<String, Object> params = new HashMap<>();
        params.put("statusData", statusData);
        params.put("pallet_no", pallet_no);
        PalletBasic palletBasic = super.find("from PalletBasic where status =:statusData and pallet_no =:pallet_no", params);
        String sql = "update pallet_basic set status = '" + statusParam + "',ccs_pallet_no = '" + css_pallet_no + "'" +
                " where pallet_no = '" + pallet_no + "' and status ='" + statusData + "'";
        super.execteSql(sql, null);
        return palletBasic;

    }

    public void deleteByPalletPositionId(String palletPositionId) {
        String sql = "delete from pallet_basic where pallet_position_id = '" + palletPositionId + "'";
        execteSql(sql, null);

    }

    public void updatePtyByPalletNo(String pallet_no, Integer type) {//type 1将该托盘的已码放数量设置为预码放数量  2将该托盘的预码放数量设置为已码放数量
        String whereSql = "palletized_qty = pre_qty,palletized_weight = pre_weight";
        if (type == 2) {
            whereSql = "pre_qty = palletized_qty,pre_weight = palletized_weight";
        }
        String sql = "update pallet_basic set " + whereSql + " where pallet_no = '" + pallet_no + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findPalletListByStation(String stationNo) {
        String sql = "SELECT\n" +
                "\tb.* \n" +
                "FROM\n" +
                "\tstation_pallet_relations a\n" +
                "\tLEFT JOIN pallet_basic b ON a.pallet_position_id = b.pallet_position_id \n" +
                "WHERE\n" +
                "\ta.station_id = '" + stationNo + "' \n" +
                "\tAND a.is_sub_pallet = 0 \n" +
                "\tAND b.STATUS = 1 \n" +
                "\tAND b.palletized_qty > 0";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findAvailableStation(Integer pallet_strategy, String part_model, String part_flow, String montageStation) {
        String sql = "SELECT DISTINCT " +
                " spr.station_id  " +
                "FROM " +
                " pallet_basic pb " +
                " LEFT JOIN pallet_positions pp ON pb.pallet_position_id = pp.id " +
                " LEFT JOIN station_pallet_relations spr ON pb.pallet_position_id = spr.pallet_position_id " +
                " LEFT JOIN pallet_post_stack_part ppsp ON pb.id = ppsp.pallet_basic_id  " +
                "WHERE " +
                " spr.station_id IN " + montageStation + " " +
                " AND spr.is_sub_pallet = 0  " +
                " AND pp.pallet_state = 1  " +
                " AND pb.status = 1  " +
                " AND pb.pre_qty > 0  ";
        if (pallet_strategy == 1 || pallet_strategy == 2 || pallet_strategy == 3 || pallet_strategy == 6 || pallet_strategy == 7) {
            sql += " AND ppsp.part_model = '" + part_model + "'  AND pb.is_mixed = 0 ";
        } else if (pallet_strategy == 4) {
            sql += " AND pb.part_flow = '" + part_flow + "' AND pb.is_mixed = 0 ";
        } else if (pallet_strategy == 9 || pallet_strategy == 10) {
            sql += " AND pb.is_mixed = 1";
        } else if (pallet_strategy == 11 || pallet_strategy == 12) {
            sql += " AND pb.part_flow = '" + part_flow + "'  " +
                    " AND pb.is_mixed = 1";
        }
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findPartTypeByStation(String sortingStationNo3) {
        String sql = "SELECT\n" +
                "\ta.part_types,\n" +
                "\ta.pallet_position_id, \n" +
                "\ta.id \n" +
                "FROM\n" +
                "\tpallet_basic a\n" +
                "\tLEFT JOIN station_pallet_relations b ON a.pallet_position_id = b.pallet_position_id \n" +
                "WHERE\n" +
                "\tb.station_id = '"+sortingStationNo3+"' \n" +
                "\tAND b.is_sub_pallet = 0 \n" +
                "\tAND b.pallet_state = 1 \n" +
                "\tAND a.STATUS = 1";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getPalletBasicByStationNo3(String stationNo3) {
        String sql = "SELECT" +
                " pb.* " +
                " FROM" +
                " pallet_basic pb" +
                " LEFT JOIN station_pallet_relations spr ON spr.pallet_position_id = pb.pallet_position_id" +
                " WHERE" +
                " spr.is_sub_pallet = 0 " +
                " AND spr.pallet_state = 1 " +
                " AND spr.is_standby_station = 0 " +
                " AND pb.pallet_usage = 2 " +
                " AND pb.`status` in (-3,-2,1,2,5,6,7,8)" +
                " AND spr.station_id = '" + stationNo3 + "' " +
                " GROUP BY pb.id";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findPartFlow(String pallets) {
        String sql = "select * from pallet_basic where status = 1 and pallet_strategy in (4,11,12,14)" ;
        if (StringUtils.isNotEmpty(pallets)) {
            sql+= " and  pallet_position_id in   "+pallets ;
        }
        return findBySql(sql,null);
    }

    public List<PalletBasic> getByStationNo3(String stationNo3) {
        //通过“工位托盘关系表”和“托盘基础信息表”联表查询去重后的“托盘基础信息实体列表”，
        // 联表条件：“工位托盘关系表”的“托盘位置ID”为“托盘基础信息表”的“托盘位置ID”，
        // 查询条件：“工位托盘关系表”的“三级工位ID”为入参“三级工位实体”的ID、
        // “是否备用工位”为“0否”、“是否子托盘”为“0否”、
        // “托盘位置状态”为“1已启用”，
        // “托盘基础信息表”的“就绪状态”为“1已就绪”、
        // “是否已满”为“0否”。
        // 按照“工位托盘关系表”的“顺序号”正序排序。
        String sql = "SELECT DISTINCT pb.* " +
                "FROM station_pallet_relations spr " +
                "INNER JOIN pallet_basic pb ON spr.pallet_position_id = pb.pallet_position_id " +
                "WHERE spr.station_id = '" + stationNo3 + "' " +
                "  AND spr.is_standby_station = 0 " +
                "  AND spr.is_sub_pallet = 0 " +
                "  AND spr.pallet_state = 1 " +
                "  AND pb.status = 1 " +
                "  AND pb.is_full = 0 " +
                "ORDER BY spr.sort_number ASC";
        return findBeanListBySql(PalletBasic.class,sql);

    }

    public List<PalletBasic> getByStationNo2(String stationNo2) {
        String sql = "SELECT DISTINCT " +
                " pb.*  " +
                "FROM " +
                " station_pallet_relations spr " +
                " INNER JOIN stations s ON spr.station_id = s.id " +
                " INNER JOIN pallet_basic pb ON spr.pallet_position_id = pb.pallet_position_id " +
                "WHERE " +
                " s.parent_id = '" + stationNo2 + "'  " +
                " AND spr.is_standby_station = 0  " +
                " AND spr.is_sub_pallet = 0  " +
                " AND spr.pallet_state = 1  " +
                " AND pb.STATUS = 1  " +
                " AND pb.is_full = 0  " +
                "ORDER BY " +
                " spr.sort_number ASC;";
        return findBeanListBySql(PalletBasic.class,sql);

    }

    public List<PalletBasic> findPalletBasicBeanList(String stationNo) {
        String sql = "select pb.* from pallet_basic pb " +
                "INNER JOIN station_pallet_relations spr on spr.pallet_position_id = pb.pallet_position_id " +
                "where spr.station_id = '"+stationNo+"' and spr.pallet_state = 1 and spr.is_sub_pallet = 0 and spr.is_standby_station = 0 and pb.status = 1 ORDER BY pb.pallet_type_id ,spr.sort_number";
        return findBeanListBySql(PalletBasic.class,sql);
    }
}
