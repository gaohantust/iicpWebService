package com.tjpd.setting.stationPalletRelations.dao;


import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StationPalletRelationDao extends BaseDao<StationPalletRelation> {
    @Autowired
    private ReceiveTaskDao receiveTaskDao;

    /**
     * 托盘位置管理页面 获取码盘工位
     *
     * @return
     */
    public List<Map<String, Object>> findStation() {

        String sql = "select b.id,b.station_name,b.station_level from  stations b  where b.status = 1 order by b.id ";
        return findBySql(sql, null);
    }

    public void deleteByStationIdAndPalletPositionId(String stationId, List<String> palletPositionIdList) {
        if (StringUtils.isNotEmpty(stationId)) {
            String sql = "delete from station_pallet_relations where station_id = '" + stationId + "'";
            if (palletPositionIdList != null && palletPositionIdList.size() > 0) {
                if (palletPositionIdList.size() == 1) {
                    sql += " and pallet_position_id = '" + palletPositionIdList.get(0) + "'";
                } else {
                    String param = "";
                    for (String s : palletPositionIdList) {
                        param += "'" + s + "',";
                    }
                    if (param.endsWith(",")) {
                        param = param.substring(0, param.length() - 1);
                    }
                    sql += " and pallet_position_id in (" + param + ")";
                }
            }
            execteSql(sql, null);
        }
    }

    public List<StationPalletRelation> findByPallePositionId(String pallet_position_id) {
        Map<String, Object> map = new HashMap<>();
        map.put("pallet_position_id", pallet_position_id);
        String jpql = " from StationPalletRelation  where pallet_position_id = :pallet_position_id";
        return findAll(jpql, map);
    }

    public List<StationPalletRelation> findByPallePositionIdWithoutSub(String pallet_position_id) {
        Map<String, Object> map = new HashMap<>();
        map.put("pallet_position_id", pallet_position_id);
        String jpql = " from StationPalletRelation  where pallet_position_id = :pallet_position_id and is_sub_pallet = 0 ";
        return findAll(jpql, map);
    }

    public List<StationPalletRelation> findByPallePositionId(String pallet_position_id, int pallet_state) {
        Map<String, Object> map = new HashMap<>();
        map.put("pallet_position_id", pallet_position_id);
        map.put("pallet_state", pallet_state);
        String jpql = " from StationPalletRelation  where pallet_position_id = :pallet_position_id and pallet_state=:pallet_state order by sort_number ASC";
        return findAll(jpql, map);
    }

    public List<Map<String, Object>> getStationPalletCount() {
        String sql = "SELECT " +
                " station_id, " +
                " count( pallet_position_id ) AS number  " +
                "FROM " +
                " `station_pallet_relations`  " +
                "GROUP BY " +
                " station_id";
        return findBySql(sql);
    }

    public List<StationPalletRelation> findByStatusAndIsSubPallet(String pallet_position_id, int pallet_state, int is_sub_pallet) {
        Map<String, Object> map = new HashMap<>();
        map.put("is_sub_pallet", is_sub_pallet);
        map.put("pallet_state", pallet_state);
        map.put("pallet_position_id", pallet_position_id);
        String jpql = " from StationPalletRelation  where pallet_position_id = :pallet_position_id and is_sub_pallet = :is_sub_pallet and pallet_state=:pallet_state order by sort_number ASC";
        return findAll(jpql, map);
    }

    public List<StationPalletRelation> findByStatusAndIsSubPallet(int pallet_state, int is_sub_pallet) {
        Map<String, Object> map = new HashMap<>();
        map.put("is_sub_pallet", is_sub_pallet);
        map.put("pallet_state", pallet_state);
        String jpql = " from StationPalletRelation  where  is_sub_pallet = :is_sub_pallet and pallet_state=:pallet_state order by sort_number ASC";
        return findAll(jpql, map);
    }

    /**
     * 根据入参托盘位置编号从“工位托盘关系表”中获取“是否子托盘”为0否，“是否备用工位”为0否的三级工位ID
     *
     * @param pallet_position_no
     * @return
     */
    public List<Map<String, Object>> findStationByPallePositionId(String pallet_position_no) {
        String sql = "select * from station_pallet_relations where pallet_position_id = '" + pallet_position_no + "' and is_sub_pallet = 0 and is_standby_station = 0";
        return findBySql(sql, null);
    }

    /**
     * 从“工位托盘关系表”和“托盘基础信息表”联表查询
     *
     * @param stationNo3List     工位托盘关系表 的三级工位idList
     * @param pallet_state       工位托盘关系表  的托盘位置状态
     * @param is_sub_pallet      工位托盘关系表  的是否子托盘
     * @param is_standby_station 工位托盘关系表  的是否备用工位
     * @param ready_status       托盘基础信息表 的（就绪）状态
     * @param part_type          托盘基础信息表 的放置工件尺寸类型
     * @return List<Map   <   String   ,       Object>>
     */
    public List<Map<String, Object>> getFormStationPalletRelationAndPalletBasic(List<String> stationNo3List,
                                                                                String pallet_state, String is_sub_pallet, String is_standby_station, String ready_status, String part_type, Integer coding_failed_demand, int codingStatus) {
        String sql = "SELECT" +
                " spr.pallet_position_id, " +
                " pb.pallet_no, " +
                " pb.pre_qty, " +
                " pb.palletized_qty, " +
                " pb.palletized_weight " +
                " FROM" +
                " station_pallet_relations spr" +
                " LEFT JOIN pallet_basic pb ON spr.pallet_position_id = pb.pallet_position_id " +
                " WHERE 1=1 ";
        if (stationNo3List != null && stationNo3List.size() > 0) {
            if (stationNo3List.size() == 1) {
                sql += "AND spr.station_id = '" + stationNo3List.get(0) + "' ";
            } else {
                String param = "";
                for (String s : stationNo3List) {
                    param += "'" + s + "',";
                }
                if (param.endsWith(",")) {
                    param = param.substring(0, param.length() - 1);
                }
                sql += "AND spr.station_id in (" + param + ") ";
            }
        }
        if (StringUtils.isNotEmpty(pallet_state)) {
            sql += " AND spr.pallet_state = " + pallet_state;
        }
        if (StringUtils.isNotEmpty(is_sub_pallet)) {
            sql += " AND spr.is_sub_pallet = " + is_sub_pallet;
        }
        if (StringUtils.isNotEmpty(is_standby_station)) {
            sql += " AND spr.is_standby_station = " + is_standby_station;
        }
        if (StringUtils.isNotEmpty(ready_status)) {
            sql += " AND pb.`status` = " + ready_status;
        }
        if (StringUtils.isNotEmpty(part_type)) {
            sql += " AND  CONCAT ( ',', pb.`part_types`, ',' ) LIKE CONCAT ( '%,', "+part_type+", ',%' ) ";
        }
        //如果“打码失败分拣码盘要求”为3（分拣码放混码盘）那么是否混码为是，否则是否混码为否
        if (codingStatus != 1 && coding_failed_demand != null && coding_failed_demand == 3) {
            sql += " AND pb.`is_mixed` = 999 ";//太重打码失败更换混码盘在查找托盘新位置中已经更换了，此处条件为找不到数据，不再更换
//            if(coding_failed_demand == 3){
//                sql += " AND pb.`is_mixed` = 1";
//            }else {
//                sql += " AND pb.`is_mixed` = 0";
//            }
        }else {
            sql += " AND pb.`is_mixed` = 0 ";
//            if (coding_failed_demand == 3){
//                sql += " AND pb.`is_mixed` = 0";
//            }
        }
        sql += " ORDER BY pb.palletized_weight DESC,pb.palletized_qty DESC,pb.empty_grid_rate ASC";
        return findBySql(sql, null);
    }

    public void updatePalletStateByPalletStationId(String palletStationId, int palletState) {
        String sql = "update station_pallet_relations set pallet_state = " + palletState + " where pallet_position_id = '" + palletStationId + "'";
        execteSql(sql, null);
    }

    public List<StationPalletRelation> findByStationNo(String robotStationNo) {
        Map<String, Object> map = new HashMap<>();
        map.put("station_id", robotStationNo);
        String jpql = " from StationPalletRelation  where station_id = :station_id order by pallet_position_id";
        return findAll(jpql, map);

    }

    public StationPalletRelation findPalletByStationAndStatus(String station_no3) {
        Map<String, Object> map = new HashMap<>();
        map.put("station_id", station_no3);
        map.put("is_sub_pallet", 0);
        String jpql = " from StationPalletRelation  where  station_id = :station_id and is_sub_pallet=:is_sub_pallet ";
        return find(jpql, map);
    }


    public List<Map<String, Object>> findSortNum(String subPalletPositionNo, String stationNo3) {
        String sql = "SELECT * FROM station_pallet_relations where station_id = '" + stationNo3 + "' and pallet_position_id = '" + subPalletPositionNo + "' and is_sub_pallet = 1";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findPallet(String stationStr) {
        String sql = "select DISTINCT pallet_position_id from station_pallet_relations where station_id in " + stationStr + " and pallet_state = 1 and is_sub_pallet = 0";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findPalletByStation(String robotStationNo) {
        String sql = "SELECT\n" +
                "\tc.length,\n" +
                "\tc.width \n" +
                "FROM\n" +
                "\tstation_pallet_relations a\n" +
                "\tLEFT JOIN pallet_basic b ON a.pallet_position_id = b.pallet_position_id\n" +
                "\tLEFT JOIN pallet_types c ON b.pallet_type_id = c.id \n" +
                "WHERE\n" +
                "\ta.station_id = '" + robotStationNo + "' \n" +
                "\tAND a.is_sub_pallet = 0\n" +
                "\tand c.is_virtual = 1";
        return findBySql(sql, null);
    }

    public String getStation3sByPositionNo(String pallet_position_no) {
        String sql = "select station_id from station_pallet_relations where pallet_position_id = '" + pallet_position_no + "'";
        List<Map<String, Object>> bySql = super.findBySql(sql);
        return bySql.get(0).get("station_id").toString();
    }

    public List<Map<String, Object>> queryByCondition(String stationNo3, int is_sub_pallet) {
        String sql =
                "select p.status,p.pallet_no from station_pallet_relations s left join pallet_basic p on s.pallet_position_id = p.pallet_position_id " +
                        "where p.status = 1 and s.station_id = '" + stationNo3 + "' and s.is_sub_pallet = " + is_sub_pallet;
        List<Map<String, Object>> mapList = findBySql(sql, null);
        return mapList;
    }

    public List<String> queryList(String id, int pallet_state, int is_sub_pallet, int is_standby_station, String source_pallet_no, int source_pallet_status) {
        String sql =
                "select t.source_pallet_no from station_pallet_relations s left join task_source_pallets t on s.pallet_position_id = t.source_pallet_position_no " +
                        "where s.station_id = " + "'" + id + "'" + " and s.pallet_state = " + pallet_state + " and s.is_sub_pallet = " + is_sub_pallet + " and s.is_standby_station = " + is_standby_station + " " +
                        "and t.source_pallet_no = " + "'" + source_pallet_no + "'" + " and t.source_pallet_status = " + source_pallet_status;
        sql = "select source_pallet_no from station_pallet_relations a left join task_source_pallets b on b.source_pallet_position_no = a.pallet_position_id left join pallet_basic c on c.pallet_no = b.source_pallet_no where a.station_id = '" + id + "' and a.pallet_state = 1 and a.is_sub_pallet = 0 and a.is_standby_station = 0 and (b.task_no IS NULL or b.task_no = '') and b.source_pallet_status = 0 and c.status = 1 ";
        List<Map<String, Object>> bySql = super.findBySql(sql, null);
        List<String> sourcePalletNoList = new ArrayList<>();
        if (bySql.size() > 0) {
            for (Map<String, Object> map : bySql) {
                sourcePalletNoList.add(StringUtils.getStringValue(map.get("source_pallet_no")));
            }
        }
        return sourcePalletNoList;
    }

    public List<Map<String, Object>> getPalletPositionNosBy(String id, int status, int is_sub_pallet, int is_standby_station, int pallet_state) {
        String sql = "SELECT " +
                "    spr.`pallet_position_id`, " +
                "    pp.`flexible_position_group`, " +
                "    ptc.`size_type_no`, " +
                "    ptc.`part_types`, " +
                "    pb.`pallet_no`" +
                " FROM " +
                "    `station_pallet_relations` spr" +
                "    INNER JOIN `pallet_positions` pp ON spr.`pallet_position_id` = pp.`id`" +
                "    INNER JOIN `pallet_types` ptc ON pp.`pallet_type_id` = ptc.`id`" +
                "    LEFT JOIN `pallet_basic` pb ON spr.`pallet_position_id` = pb.`pallet_position_id`" +
                "WHERE " +
                "    spr.`station_id` = '" + id + "'" +
                "    AND spr.`pallet_state` = '" + status + "'" +
                "    AND spr.`is_sub_pallet` = '" + is_sub_pallet + "'" +
                "    AND spr.`is_standby_station` = '" + is_standby_station + "'" +
                "    AND pp.`pallet_state` = '" + pallet_state + "'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> findByCondition(String stationNo) {
        String sql =
                "select spr.station_id,spr.pallet_state,spr.pallet_position_id,pp.flexible_position_group,pp.pallet_type_id,pp.put_part_type,pt.part_types,pb.pallet_no " +
                        "from station_pallet_relations spr " +
                        "inner join pallet_positions pp on spr.pallet_position_id = pp.id " +
                        "inner join pallet_types pt on pp.pallet_type_id = pt.id " +
                        "left join pallet_basic pb on pp.id = pb.pallet_position_id " +
                        "where spr.station_id = '" + stationNo + "' " +
//                "and spr.pallet_state = 1 " +
                        "and spr.is_sub_pallet = 0 " +
                        "and spr.is_standby_station = 0 ";
//                "and pp.pallet_state = 1";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> getPalletByStationNo(String stationNo) {
        String sql = "SELECT" +
                " pt.size_type_no," +
                " pt.part_types," +
                " 1 AS is_exist_pallet " +
                " FROM" +
                " station_pallet_relations spr" +
                " INNER JOIN pallet_positions pp ON spr.pallet_position_id = pp.id" +
                " INNER JOIN pallet_types pt ON pp.pallet_type_id = pt.id " +
                " WHERE" +
                " spr.station_id = '" + stationNo + "' " +
                " AND spr.pallet_state = 1 " +
                " AND spr.is_sub_pallet = 0 " +
                " AND spr.is_standby_station = 0 " +
                " AND pp.pallet_state = 1 " +
                " GROUP BY" +
                " pt.size_type_no;";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> findStation3List(String pallet_position_id) {
        String sql = "select station_id from station_pallet_relations where pallet_position_id = '" + pallet_position_id + "' and pallet_state = 1 and is_sub_pallet = 0 and is_standby_station = 0 ";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> queryInfo(String stationNo3) {
        String sql =
                "select tsp.task_no,tsp.source_pallet_position_no,tsp.source_pallet_no,tsp.target_pallet_no,tsp.source_pallet_status," +
                        "pb.status,pb.ccs_pallet_no,pp.pallet_state " +
                        "from pallet_basic pb " +
                        "left join station_pallet_relations spr on pb.pallet_position_id = spr.pallet_position_id " +
                        "left join task_source_pallets tsp on spr.pallet_position_id = tsp.source_pallet_position_no " +
                        "left join pallet_positions pp on pb.pallet_position_id = pp.pallet_position_no " +
                        "where spr.station_id = '" + stationNo3 + "' and pb.status in (-3,-2,1,8)  and pb.pallet_usage = 1";
        List<Map<String, Object>> bySql = super.findBySql(sql);
        Tasks tasks = receiveTaskDao.findByStationNo3AndStatus(stationNo3,1);
        if (tasks != null) {
            for (Map<String, Object> map : bySql) {//可能有共用，因此需要将该三级工位对应的唯一任务对应的正在执行中的托盘显示在页面上
                String source_pallet_status = StringUtils.getStringValue(map.get("source_pallet_status"));
                String task_no = StringUtils.getStringValue(map.get("task_no"));
                if (task_no.equals(tasks.getTask_no()) && source_pallet_status.equals("1")){
                    map.put("isShowData",true);
                }else {
                    map.put("isShowData",false);
                }
            }
        }else {
            for (Map<String, Object> map : bySql) {//可能有共用，因此需要将该三级工位对应的唯一任务对应的正在执行中的托盘显示在页面上
                String source_pallet_status = StringUtils.getStringValue(map.get("source_pallet_status"));
                if ( source_pallet_status.equals("1")){
                    map.put("isShowData",true);
                }else {
                    map.put("isShowData",false);
                }
            }
        }
        return bySql;
    }

    public List<Map<String, Object>> getStation3List(String pallet_position_id) {
        String sql = "select * from station_pallet_relations where pallet_position_id ='" + pallet_position_id + "'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> getPalletTypeByStationNos(List<String> stationNoList) {
        String sql = "SELECT" +
                " spr.station_id," +
                " pp.pallet_type_id" +
                " FROM" +
                " station_pallet_relations spr" +
                " INNER JOIN pallet_positions pp ON spr.pallet_position_id = pp.id" +
                " WHERE" +
                " spr.pallet_state = 1 " +
                " AND spr.is_sub_pallet = 0 " +
                " AND spr.is_standby_station = 0 " +
                " AND pp.pallet_state = 1 ";
        if (stationNoList != null && stationNoList.size() > 0) {
            if (stationNoList.size() == 1) {
                sql += " AND spr.station_id = '" + stationNoList.get(0) + "' ";
            } else {
                String param = "";
                for (String s : stationNoList) {
                    param += "'" + s + "',";
                }
                if (param.endsWith(",")) {
                    param = param.substring(0, param.length() - 1);
                }
                sql += " AND spr.station_id in ( " + param + " ) ";
            }
            sql += " GROUP BY spr.station_id,pp.pallet_type_id ";
        } else {
            return null;
        }
        return super.findBySql(sql);
    }

    public String queryStrategyByStationNo(String stationNo) {
        String pallet_strategy = null;
        String sql = "select pp.pallet_strategy from station_pallet_relations spr left join pallet_positions pp " +
                "on spr.pallet_position_id= pp.pallet_position_no where spr.station_id = '" + stationNo + "'";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        if (mapList.size() > 0) {
            Map<String, Object> map = mapList.get(0);
            pallet_strategy = StringUtils.getStringValue(map.get("pallet_strategy"));
        }
        return pallet_strategy;
    }

    public List<Map<String, Object>> queryPalletMes(String stationNo) {
        String sql = "select pp.* from station_pallet_relations spr left join pallet_positions pp " +
                "on spr.pallet_position_id= pp.pallet_position_no where spr.station_id = '" + stationNo + "'";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public List<Map<String, Object>> findPalletStrategy(String stationNo2) {
        String sql = "select p.pallet_strategy from station_pallet_relations s left join pallet_positions p on s.pallet_position_id = p.id " +
                "where  s.station_id = '" + stationNo2 + "' and s.is_sub_pallet = 0" ;
        return findBySql(sql,null);
    }
}
