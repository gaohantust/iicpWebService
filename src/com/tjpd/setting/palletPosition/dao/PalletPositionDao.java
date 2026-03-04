package com.tjpd.setting.palletPosition.dao;


import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class PalletPositionDao extends BaseDao<PalletPosition> {

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {

        StringBuffer sql = new StringBuffer();
        sql.append("");
        condition.setSQL(sql.toString());
        return super.findPage(condition);
    }

    /**
     * 工件流向列表
     *
     * @return
     */
    public List<Map<String, Object>> workpieceFlowInfo() {
        String sql = "SELECT " +
                " pp.id AS pallet_positions_id, " +
                " pp.pallet_position_no, " +
                " pb.part_flow, " +
                " pb.id as pallet_basic_id,  " +
                " pb.pre_qty,  " +
                " pb.pallet_no " +
                "FROM " +
                " pallet_positions pp " +
                " INNER JOIN pallet_basic pb ON pp.id = pb.pallet_position_id " +
                "WHERE " +
                " pb.STATUS = 1  " +
                " AND pp.pallet_state = 1 " +
                // " AND pp.pallet_strategy <> (2 and 3) ";
                " AND pp.pallet_strategy = 4 ";
        return findBySql(sql, null);
    }

    /**
     * 工件列表
     *
     * @return
     */
    public List<Map<String, Object>> workpieceInfo() {
        String sql = "SELECT " +
                " pp.id AS pallet_positions_id, " +
                " pp.pallet_position_no, " +
                " pb.id as pallet_basic_id,  " +
                " pb.pallet_no, " +
                " pps.part_model  " +
                "FROM " +
                " pallet_positions pp " +
                " INNER JOIN pallet_basic pb ON pp.id = pb.pallet_position_id " +
                " INNER JOIN pallet_post_stack_part pps ON pb.id = pps.pallet_basic_id  " +
                "WHERE " +
                " pb.STATUS = 1  " +
                " AND pp.pallet_state = 1 " +
                " AND pp.pallet_strategy in (1,2,3) ";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findByThirdStation(String thirdStationNo) {
        String sql = "select ps.* from  pallet_positions ps inner join station_pallet_relations spr " +
                " on spr.pallet_position_id = ps.id " +
                " inner join stations s on s.id = spr.station_id " +
                " inner join pallet_types pt on pt.id = ps.pallet_type_id " +
                " where pt.is_virtual = 1 s.station_no = '" + thirdStationNo + "' and spr.is_sub_pallet = 0";

        return findBySql(sql);
    }

    public List<Map<String, Object>> getInitPalletInfo(String pallet_id) {
        String sql = "SELECT  " +
                "pb.status, " +
                "pp.pallet_position_no,pp.pallet_short_name, " +
                "pb.pallet_no, " +
                "ppst.palletized_qty, " +
                "ppst.pre_palletized_qty " +
                "FROM " +
                " pallet_positions pp " +
                " LEFT JOIN pallet_basic pb ON pp.id = pb.pallet_position_id " +
                " LEFT JOIN pallet_post_stack_part ppst ON ppst.pallet_basic_id = pb.id  " +
                "WHERE " +
                " pp.id = '"+pallet_id+"'";
        return findBySql(sql);
    }

    public List<Map<String, Object>> getInitPalletInfo2(String pallet_id) {
        String sql = "SELECT  " +
                "pb.status, " +
                "pp.pallet_position_no,pp.pallet_short_name, " +
                "pb.pallet_no, " +
                "pb.palletized_qty, " +
                "pb.pre_qty " +
                "FROM " +
                " pallet_positions pp " +
                " LEFT JOIN pallet_basic pb ON pp.id = pb.pallet_position_id " +
                "WHERE " +
                " pp.id = '"+pallet_id+"'";
        return findBySql(sql);
    }


    /**
     * 获取托盘长宽
     * @param id
     * @return
     */
    public List<Map<String, Object>> findPalletById(String id) {
        String sql = "select b.* from pallet_positions a \n" +
                "left join pallet_types b on a.pallet_type_id = b.id\n" +
                "where a.id = '"+id+"'";
        return findBySql(sql,null);
    }

    /**
     * 根据入参三级工位实体中的ID从“托盘位置配置表”、“工位托盘关系表”中获取“父托盘位置ID”为入参托盘基础信息实体中托盘位置ID的数据
     * @param stationId
     * @param pallet_position_id
     * @return
     */
    public List<Map<String, Object>> findSonPalletByParentPalletAndStation(String stationId, String pallet_position_id) {
        String sql = "select a.* from pallet_positions a \n" +
                "left join station_pallet_relations b on a.id = b.pallet_position_id\n" +
                "where b.station_id = '"+stationId+"' and a.parent_position_id = '"+pallet_position_id+"'";
        return findBySql(sql,null);
    }
    public List<Map<String, Object>> findSonPalletByStation(String stationId,String parentPalletPositionId) {
        String sql = "select a.*,b.sort_number from pallet_positions a " +
                " left join station_pallet_relations b on a.id = b.pallet_position_id " +
                " where b.station_id = '"+stationId+"' and a.parent_position_id = '"+parentPalletPositionId+"' and b.is_sub_pallet = 1 order by b.sort_number";
        return findBySql(sql,null);
    }


    public List<Map<String, Object>> findParentPalletByStation(String stationId,String palletPositionId) {
        String sql = "select a.*,b.sort_number from pallet_positions a " +
                " left join station_pallet_relations b on a.id = b.pallet_position_id " +
                " where b.station_id = '"+stationId+"' and b.is_sub_pallet = 0 and a.id = '"+palletPositionId+"' order by b.sort_number";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getPalletTypeByPalletPositionNos(List<String> palletPositionNoList){
        String sql = "select pallet_type_id from pallet_positions where 1 = 1 ";
        if(palletPositionNoList == null || palletPositionNoList.size() == 0){
            return new ArrayList<>();
        }else if(palletPositionNoList.size() == 1){
            sql += " and id = '" + palletPositionNoList.get(0) + "'";
        }else{
            String param = "";
            for(String s : palletPositionNoList){
                param += "'" + s + "',";
            }
            if(param.endsWith(",")){
                param = param.substring(0,param.length()-1);
            }
            sql += " and id in (" + param + ")";
        }
        return findBySql(sql,null);
    }

    public void updatePalletStrategy(String palletPositionNo, Integer palletStrategy) {
        String sql = "update pallet_positions set pallet_strategy = "+palletStrategy + " where pallet_position_no = '"+palletPositionNo+"'";
        execteSql(sql,null);
    }

    public void updatePalletStatuById(String palletPositionId, int statu) {
        String sql = "update pallet_positions set pallet_state = '"+statu+"' where id = '"+palletPositionId+"' ";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> getCallingBoxInfo( String palletSizeTypeNo, String stationL3s) {
        String sql = "SELECT " +
                " pb.`status`, " +
                " pp.*  " +
                "FROM " +
                " pallet_positions pp " +
                " INNER JOIN station_pallet_relations spr ON pp.id = spr.pallet_position_id  " +
                " left JOIN pallet_basic pb ON pb.pallet_position_id = pp.id " +
                "WHERE " +
                " pp.pallet_type_id = '"+palletSizeTypeNo+"'"+
                " AND pp.pallet_state = 1 " +
                " AND pb.status is null " +
                " AND spr.station_id in ("+stationL3s+")";
        return findBySql(sql);
    }

    public List<Map<String, Object>> findPalletByPalletGroupAndPalletPositionNo(String flexiblePositionGroup, String pallet_position_id) {
        String sql = "SELECT\n" +
                "\ta.pallet_position_no,\n" +
                "\ta.pallet_type_id,\n" +
                "\ta.flexible_position_group \n" +
                "FROM\n" +
                "\tpallet_positions a\n" +
                "\tINNER JOIN pallet_basic b ON a.pallet_position_no = b.pallet_position_id \n" +
                "WHERE\n" +
                "\ta.flexible_position_group LIKE '"+flexiblePositionGroup+"%' \n" +
                // "\tAND a.pallet_state = 1 \n" +
                // "\tAND a.parent_position_id IS NULL \n" +
                "\tAND b.pallet_position_id != '"+pallet_position_id+"'";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findPalletPositionByPalletGroup(String flexiblePositionGroup, String partSzieType, String pallet_order) {
        String sql = "SELECT\n" +
                "\ta.pallet_position_no as pallet_position_id,\n" +
                "\ta.pallet_type_id,\n" +
                "\ta.flexible_position_group \n" +
                "FROM\n" +
                "\tpallet_positions a\n" +
                "\tLEFT JOIN pallet_types b ON a.pallet_type_id = b.id \n" +
                "WHERE\n" +
                "\t a.pallet_state = 1 \n" +
                "\tand a.flexible_position_group LIKE '"+flexiblePositionGroup+"%' \n" +
                "\tAND b.part_types LIKE '%"+partSzieType+"%' \n" +
                "ORDER BY\n" +
                "\ta.pallet_type_id "+pallet_order+",\n" +
                "\ta.pallet_position_no";
        return findBySql(sql,null);
    }

    public List<Map<String,Object>> getTargetPalletPositionBySationNo3(String stationNo3){
        String sql =  "SELECT" +
                " pp.* " +
                " FROM" +
                " pallet_positions pp" +
                " LEFT JOIN station_pallet_relations spr ON spr.pallet_position_id = pp.id " +
                " WHERE" +
                " spr.is_sub_pallet = 0 " +
                " AND spr.pallet_state = 1 " +
                " AND spr.is_standby_station = 0 " +
                " AND pp.pallet_usage = 2 " +
                " AND pp.pallet_state = 1" +
                " AND spr.station_id = '" + stationNo3 + "' " +
                " GROUP BY pp.id";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findPalletStrategy(String sortingStationNo3) {
        String sql = "SELECT\n" +
                "\ta.pallet_strategy \n" +
                "FROM\n" +
                "\tpallet_positions a\n" +
                "\tLEFT JOIN station_pallet_relations b ON a.id = b.pallet_position_id \n" +
                "WHERE\n" +
                "\tb.station_id = '"+sortingStationNo3+"' and a.pallet_state = 1 ORDER BY a.id";
        return findBySql(sql,null);
    }

    public List<PalletPosition> getPalletPositionListByStationNo(String stationNo) {
        String sql = "SELECT" +
                " pp.* " +
                "FROM" +
                " station_pallet_relations spr" +
                " INNER JOIN pallet_positions pp ON spr.pallet_position_id = pp.id " +
                "WHERE" +
                " spr.pallet_state = 1 " +
                " AND spr.is_standby_station = 0 " +
                " AND spr.station_id = '"+stationNo+"'";
        return findBeanListBySql(PalletPosition.class,sql);
    }

    public List<Map<String, Object>> findByStationNo(String stationNo) {
        String sql ="select pp.pallet_type_id from station_pallet_relations spr\n" +
                "LEFT JOIN pallet_positions pp on spr.pallet_position_id = pp.id\n" +
                "LEFT JOIN pallet_basic pb on pp.id = pb.pallet_position_id\n" +
                "where spr.station_id = '"+stationNo+"' and spr.pallet_state = 1 and spr.is_sub_pallet = 0 and spr.is_standby_station = 0 and (ISNULL(pb.id) or pb.status != 1)\n";
        return findBySql(sql,null);
    }
}
