package com.tjpd.sortingMatching.palletBasicHistory.dao;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PalletBasicHistoryDao extends BaseDao<PalletBasicHistory> {

    public List<Map<String, Object>> findInfoByPartModel(String part_model) {
        String sql = "select pbh.* from pallet_basic_history pbh inner join pallet_post_stack_part_history ps " +
                " on pbh.id = ps.pallet_basic_id where part_model = '" + part_model + "' " +
                " and is_full = 0  order by pd.palletized_qty desc, pd.palletized_height desc limit 1";
        return findBySql(sql);
    }

    /**
     * @author maohaiyang
     * @date 2023/11/07
     */
    public Page<Map<String, Object>> queryAllNx(QueryCondition condition) {
           /*   String sql = "SELECT * from  " +
                       "(SELECT a.pallet_no, a.ccs_pallet_no, a.pallet_position_id, a.pallet_type_id, b.size_type_name, a.end_time  " +
                       "FROM pallet_half_basic a  " +
                       "LEFT JOIN pallet_types b ON b.size_type_no = a.pallet_type_id WHERE a.id = a.pallet_no  " +
                       "UNION  " +
                       "SELECT a.pallet_no, a.ccs_pallet_no, a.pallet_position_id, a.pallet_type_id, b.size_type_name, a.end_time  " +
                       "FROM pallet_basic_history a  " +
                       "LEFT JOIN pallet_types b ON b.size_type_no = a.pallet_type_id  " +
                       "WHERE a.id = a.pallet_no) AS myTable  where 1=1" +
                       "ORDER BY end_time DESC ";*/
        String sql = "SELECT * FROM " +
                "(SELECT a.pallet_no, a.ccs_pallet_no, a.pallet_position_id, a.pallet_type_id, b.size_type_name, a.end_time " +
                "FROM pallet_half_basic a " +
                "LEFT JOIN pallet_types b ON b.size_type_no = a.pallet_type_id WHERE a.id = a.pallet_no " +
                "UNION " +
                "SELECT a.pallet_no, a.ccs_pallet_no, a.pallet_position_id, a.pallet_type_id, b.size_type_name, a.end_time " +
                "FROM pallet_basic_history a " +
                "LEFT JOIN pallet_types b ON b.size_type_no = a.pallet_type_id " +
                "WHERE a.id = a.pallet_no) AS myTable WHERE 1=1 AND pallet_position_id LIKE '%PAL%' " +
                "ORDER BY end_time DESC";
        condition.setSQL(sql);
        return super.findPage(condition);
    }


    /**
     * @author maohaiyang
     * @date 2023/11/3
     */
    public List<Map<String, Object>> getHistoryPalletByPalletId(String palletNo) {
        String sql = "select * from pallet_basic_history where pallet_no = '" + palletNo + "'";
        return findBySql(sql);
    }

    /**
     * @author maohaiyang
     * @date 2023/11/07
     */
    public HashMap<String, List<Map<String, Object>>> getRelativedData(String palletNo) {
        //内部托盘编号、中控托盘编号，托盘位置编号：先根据托盘编号从“托盘半托基础信息表”获取，如果未获取到从“托盘基础信息历史表”。
        Map<String, Object> map = new HashMap<>();
        Map<String, Object> map1 = new HashMap<>();

        /*String sql = "select pallet_no,ccs_pallet_no,pallet_position_id from pallet_half_basic where pallet_no= '" + palletNo + "'";*/
        String sql = "SELECT pallet_no, ccs_pallet_no, pallet_position_id " +
                "FROM pallet_half_basic " +
                "WHERE pallet_no = '" + palletNo + "' AND pallet_position_id LIKE '%PAL%'";
        List<Map<String, Object>> list = findBySql(sql);
        if (list == null || list.size() == 0) {
            /*sql = "select pallet_no,ccs_pallet_no,pallet_position_id from pallet_basic_history where pallet_no= '" + palletNo + "'";*/
            sql = "SELECT pallet_no, ccs_pallet_no, pallet_position_id " +
                    "FROM pallet_basic_history " +
                    "WHERE pallet_no = '" + palletNo + "' AND pallet_position_id LIKE '%PAL%'";
            list = findBySql(sql);
        }

        if (list != null && list.size() > 0) {
            map = list.get(0);
        }
        //todo 工件图、工件型号、工艺路线、工件型号数量，
        // 需要首先根据托盘编号从“---托盘半托基础信息表”--、“--托盘半托已码放工件信息表”--、“--生产任务子表--”和“--标准工件表”--中获取托盘数据。
        // 如果未获取到需要从“托盘基础信息历史表”、“托盘已码放工件信息历史表”、“生产任务子表”和“标准工件表”中获取托盘数据。
//todo 这两个四表联查可能会存在问题，不清楚具体的关联条件
        /* PALLET_HALF_BASIC(托盘编号《-------)
        PALLET_HALF_POST_STACK_PART(托盘基础信息表id，----------放置工件型号《------)
        TASK_PARTS（part_model------part_model_qty   工艺路线）
        STANDARD_PARTS（part_model）*/
        String sql1 = "SELECT DISTINCT d.image_path, d.part_model, c.process_route,c.others, b.palletized_qty  " +
                "FROM pallet_half_basic a  " +
                "LEFT JOIN pallet_half_post_stack_part b ON a.pallet_no = b.pallet_basic_id  " +
                "LEFT JOIN (" +
                "    SELECT t.part_model, t.process_route,t.others " +
                "    FROM task_parts t " +
                "    INNER JOIN ( " +
                "        SELECT part_model, MAX(entity_createdate) AS max_date " +
                "        FROM task_parts " +
                "        GROUP BY part_model " +
                "    ) t2  " +
                "    ON t.part_model = t2.part_model AND t.entity_createdate = t2.max_date " +
                ") AS c ON b.part_model = c.part_model  " +
                "LEFT JOIN standard_parts d ON c.part_model = d.part_model   " +
                "WHERE a.pallet_no = " + "'" + palletNo + "'";
        List<Map<String, Object>> list1 = findBySql(sql1);
        if (null == list1 || list1.size() <= 0) {
            sql1 = "SELECT DISTINCT d.image_path, d.part_model, c.process_route,c.others, b.palletized_qty " +
                    "FROM pallet_basic_history a  " +
                    "LEFT JOIN pallet_post_stack_part_history b ON a.pallet_no = b.pallet_basic_id  " +
                    "LEFT JOIN (" +
                    "    SELECT t.part_model, t.process_route,t.others" +
                    "    FROM task_parts t" +
                    "    INNER JOIN (" +
                    "        SELECT part_model, MAX(entity_createdate) AS max_date" +
                    "        FROM task_parts " +
                    "        GROUP BY part_model " +
                    "    ) t2 " +
                    "    ON t.part_model = t2.part_model AND t.entity_createdate = t2.max_date " +
                    ") AS c ON b.part_model = c.part_model " +
                    "LEFT JOIN standard_parts d ON c.part_model = d.part_model  " +
                    "WHERE a.pallet_no = " + "'" + palletNo + "'";
            list1 = findBySql(sql1);
        }
        if (null != list1 && list1.size() > 0) {
            map1 = list1.get(0);
        }
        HashMap<String, List<Map<String, Object>>> mapData = new HashMap<>();
        mapData.put("number", list);
        mapData.put("data", list1);
        list1.forEach(item -> {
            Object o = item.get("others");
            if (o != null) {
                item.put("others", JSON.parse(o.toString()));
            }
        });
        list.forEach(item -> {
            Object o = item.get("others");
            if (o != null) {
                item.put("others", JSON.parse(o.toString()));
            }
        });
        return mapData;
    }

    /**
     * 已更换托盘查询核心
     * @param condition
     * @return
     */
    public Page<Map<String, Object>> queryAll(QueryCondition condition) {
        List<Station> stations = cloudStations(-3, null, null, 3);
        List<Filter> filters = condition.getFilters();
        String end_time = "";
        String start_time = "";
        String station_no = "";
        String pallet_no = "";
        String ccs_pallet_no = "";
        String pallet_position_id = "";
        int level = 3;
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("end_time".equals(property) && value != null) {
                    end_time = value.toString();
                    filters.remove(i);
                    i--;
                }
                if ("start_time".equals(property) && value != null) {
                    start_time = value.toString();
                    filters.remove(i);
                    i--;
                }
                if ("station_no".equals(property) && value != null && !"".equals(value)) {
                    station_no = value.toString();
                    Station stationByNo = getStationByNo(station_no);
                    level = stationByNo.getStationLevel();
                    filters.remove(i);
                    i--;
                }
                if ("pallet_no".equals(property) && value != null && !"".equals(value)) {
                    pallet_no = value.toString();
                }
                if ("ccs_pallet_no".equals(property) && value != null && !"".equals(value)) {
                    ccs_pallet_no = value.toString();
                }
                if ("pallet_position_id".equals(property) && value != null && !"".equals(value)) {
                    pallet_position_id = value.toString();
                }
            }
        }

        if (StringUtils.isNotEmpty(station_no)) {
            if (level == 1) {
                stations = cloudStations(-3, null, station_no, 3);
            } else if (level == 2) {
                stations = cloudStations(-3, station_no, null, 3);
            } else {
                stations = new ArrayList<Station>();
                stations.add(getStationByNo(station_no));
            }
            station_no = "";
            for (Station station : stations) {
                String stationNo = station.getStationNo();
                station_no = "'" + stationNo + "',";
            }
            station_no = station_no.substring(0, station_no.length() - 1);
        }


        String sql = "SELECT\n" +
                "\ts.station_no,\n" +
                "\tmyTable.pallet_no,\n" +
                "\tmyTable.ccs_pallet_no,\n" +
                "\tmyTable.ppi as palletPositionId,\n" +
                "\tmyTable.pallet_type_id,\n" +
                "\tmyTable.size_type_name,\n" +
                "\tmyTable.entity_modifydate \n" +
                "FROM\n" +
                "\t(\n" +
                "\tSELECT\n" +
                "\t\tphb.pallet_no,\n" +
                "\t\tphb.ccs_pallet_no,\n" +
                "\t\tphb.pallet_position_id as ppi,\n" +
                "\t\tphb.pallet_type_id,\n" +
                "\t\tb1.size_type_name,\n" +
                "\t\tphb.entity_modifydate \n" +
                "\tFROM\n" +
                "\t\tpallet_half_basic phb\n" +
                "\t\tLEFT JOIN pallet_types b1 ON b1.id = phb.pallet_type_id \n";

        if (!StringUtils.isEmpty(start_time) && !StringUtils.isEmpty(end_time)) {
            sql += "\t\t WHERE phb.entity_modifydate >= '" + start_time + "' \n" +
                    "\t\tAND phb.entity_modifydate <= '" + end_time + "' ";

        }
        sql += "UNION\n" +
                "\tSELECT\n" +
                "\t\tpbh.pallet_no,\n" +
                "\t\tpbh.ccs_pallet_no,\n" +
                "\t\tpbh.pallet_position_id as ppi,\n" +
                "\t\tpbh.pallet_type_id,\n" +
                "\t\tb2.size_type_name,\n" +
                "\t\tpbh.entity_modifydate \n" +
                "\tFROM\n" +
                "\t\tpallet_basic_history pbh\n" +
                "\t\tLEFT JOIN pallet_types b2 ON b2.id = pbh.pallet_type_id \n";
        if (!StringUtils.isEmpty(start_time) && !StringUtils.isEmpty(end_time)) {
            sql += "\t\t WHERE pbh.entity_modifydate >= '" + start_time + "' \n" +
                    "\t\tAND pbh.entity_modifydate <= '" + end_time + "' \n";
        }
        sql += "\t) AS myTable\n" +
                "\tLEFT JOIN station_pallet_relations spr ON myTable.ppi = spr.pallet_position_id\n" +
                "\tLEFT JOIN stations s ON s.station_no = spr.station_id \n" +
                "WHERE\n" +
                "\t1 = 1 \n";
        if (StringUtils.isNotEmpty(pallet_position_id)) {
            sql += "\tAND myTable.ppi = '" + pallet_position_id + "' \n";
        }
        if (StringUtils.isNotEmpty(station_no)) {
            sql += "\tAND s.station_no in (" + station_no + ") \n";
        }
        if (StringUtils.isNotEmpty(ccs_pallet_no)) {
            sql += "\tAND myTable.ccs_pallet_no = '" + ccs_pallet_no + "' \n";
        }
        if (StringUtils.isNotEmpty(pallet_no)) {
            sql += "\tAND myTable.pallet_no = '" + pallet_no + "' \n";
        }
        sql += "ORDER BY\n" +
                "\tmyTable.entity_modifydate DESC";
        condition.setSQL(sql);
        Page<Map<String, Object>> page = super.findPage(condition);
        List<Map<String, Object>> data = page.getData();
        for (int i = 0; i < data.size(); i++) {
            Map<String, Object> stringObjectMap = data.get(i);
            String stationNo = StringUtils.getStringValue(stringObjectMap.get("station_no"));
            for (Station station : stations) {
                String stationNo3 = station.getStationNo();
                String stationNameL1 = station.getStationNameL1();
                if (stationNo3.equals(stationNo)) {
                    stringObjectMap.put("stationNoL1", stationNameL1);
                    break;
                }
            }

        }
        return page;
    }

}

