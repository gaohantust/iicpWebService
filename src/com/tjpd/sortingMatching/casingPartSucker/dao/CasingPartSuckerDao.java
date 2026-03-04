package com.tjpd.sortingMatching.casingPartSucker.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSucker;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;


@Repository
public class CasingPartSuckerDao extends BaseDao<CasingPartSucker> {
    public List<Map<String, Object>> getCasingPartSucker(String casing_part_id) {

        String sql = "SELECT  " +
                "  cps.*,  " +
                "  s.sucker_name,  " +
                "  s.sucker_type,  " +
                "  s.screw_direction,  " +
                "  s.min_screw_length,  " +
                "  s.max_screw_length,  " +
                // "  s.max_screw_ratio,  " +
                "  s.clearance,  " +
                "  s.min_rotation,  " +
                "  s.max_rotation,  " +
                "  st.station_type,CONCAT('【',st.station_name,'】',s.sucker_name)	show_name FROM  " +
                "  casing_part_sucker cps  " +
                "  LEFT JOIN suckers s ON cps.sucker_id = s.id  " +
                "  LEFT JOIN stations st ON cps.station_no = st.station_no   " +
                "WHERE  " +
                "  cps.casing_part_id = '"+casing_part_id+"'";
        return findBySql(sql,null);

    }

    public List<Map<String,Object>> getByCasingModelAndSortNumber(String casingModel,int sortNumber,String station_no) {
        String sql = "SELECT" +
                " cps.*, " +
                " cp.left_top_x, " +
                " cp.left_top_y, " +
                " cp.part_thickness, " +
                " cp.sucker_status," +
                " cp.part_model," +
                " s.sucker_type " +
                " FROM" +
                " casing_part_sucker cps" +
                " LEFT JOIN suckers s ON cps.sucker_id = s.id" +
                " LEFT JOIN casing_parts cp ON cps.casing_part_id = cp.id" +
                " LEFT JOIN casings c ON cp.casing_id = c.id " +
                " WHERE" +
                " cp.sort_number = " + sortNumber +
                " AND c.casing_model = '" + casingModel + "' " +
                " AND cps.station_no = '" + station_no + "' " +
                " ORDER BY" +
                " cps.sub_sucker_sort_number";

        return findBySql(sql,null);
    }

    public List<Map<String,Object>> getByCasingPartIdAndStationNo(String casingPartId,String stationNo) {
        String sql = "SELECT" +
                " * " +
                " FROM" +
                " casing_part_sucker" +
                " WHERE" +
                " casing_part_id = " + casingPartId +
                " AND station_no = '" + stationNo + "' ";

        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findByCasingModel(String casing_model) {

        String sql  = "SELECT " +
                " cps.*  " +
                "FROM " +
                " `casing_part_sucker` cps " +
                " INNER JOIN casing_parts cp ON cps.casing_part_id = cp.id " +
                " INNER JOIN casings c ON c.id = cp.casing_id  " +
                "WHERE " +
                " c.casing_model = '"+casing_model+"' ORDER BY cps.grab_x_steel ";

        return findBySql(sql);

    }

    public List<Map<String, Object>> getSuckerType(String sucker_id) {
        String sql = "select sucker_type from suckers where id = "+"'"+sucker_id+"'";
        return findBySql(sql);
    }

    public List<Map<String, Object>> getCasingPartSuckerTemplateInfo(String id, String stationNoL1) {
        String sql = "SELECT\n" +
                "\tcps.sucker_id,\n" +
                "\tcps.id,\n" +
                "\tcps.sub_sucker_id,\n" +
                "\tcps.grab_x_steel as grab_x,\n" +
                "\tcps.grab_y_steel as grab_y,\n" +
                "\tcps.grab_rotation_angle,\n" +
                "\tcps.screw_distance,\n" +
                "\tcps.magnetic_grade,\n" +
                "\tcps.cylinder_hex_values,\n" +
                "\tcpss.slice_sort_number,\n" +
                "\tcpss.grab_rotation_angle AS sub_grab_rotation_angle,\n" +
                "\tcpss.electrified0,\n" +
                "\tcpss.electrified1,\n" +
                "\tcpss.electrified2,\n" +
                "\tcpss.electrified3,\n" +
                "\tcpss.slice_id,\n" +
                "\tcps.sub_sucker_sort_number,\n" +
                "\ts.sucker_type \n" +
                "FROM\n" +
                "\tcasing_part_sucker cps\n" +
                "\tINNER JOIN casing_part_sucker_sub cpss ON cps.id = cpss.casing_part_sucker_id\n" +
                "\tINNER JOIN suckers s ON cps.sucker_id = s.id \n" +
                "WHERE\n" +
                "\tcps.casing_part_id = '"+id+"' \n" +
                "\tAND cps.station_no = '"+stationNoL1+"' " +
                " order by cps.sub_sucker_sort_number asc";
        return findBySql(sql,null);
    }
}
