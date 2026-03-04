package com.tjpd.sortingMatching.standardPartSucker.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StandardPartSuckerDao extends BaseDao<StandardPartSucker> {

    public boolean deleteByStandardPartIds(List<String> standardPartIdList){
        if(standardPartIdList != null && standardPartIdList.size() > 0){
            String sql = "";
            if(standardPartIdList.size() == 1 ){
                sql = "delete from standard_part_sucker where standard_part_id = '" + standardPartIdList.get(0) + "'";
            }else{
                String params = "";
                for(String s : standardPartIdList){
                    params += "'" + s+"',";
                }
                if(params.endsWith(",")){
                    params = params.substring(0,params.length()-1);
                }
                sql = "delete from standard_part_sucker where standard_part_id in (" + params + ")";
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

    public List<StandardPartSucker> selectByStandardPartIds(List<String> standardPartIdList){
        if(standardPartIdList != null && standardPartIdList.size() > 0){
            Map<String, Object> paramMap = new HashMap<String, Object>();
            String hql = "";
            if(standardPartIdList.size() == 1){
                paramMap.put("standardPartIds", standardPartIdList.get(0));
                hql = "from StandardPartSucker where standard_part_id =:standardPartIds";
            }else {
                paramMap.put("standardPartIds", standardPartIdList);
                hql = "from StandardPartSucker where standard_part_id in (:standardPartIds)";
            }
            paramMap.put("standardPartIds", standardPartIdList);
            return findAll(hql, paramMap);
        }
        return null;
    }

    public List<Map<String,Object>> selectByStandardPartId(String partId){
        String sql = "SELECT" +
                " sps.*, " +
                " s.sucker_name, " +
                " s.sucker_type, " +
                " s.min_screw_length, " +
                " s.max_screw_length, " +
                " s.min_rotation, " +
                " s.max_rotation, " +
                " st.station_type ,CONCAT('【',st.station_name,'】',s.sucker_name)	show_name ,sp.ts  " +
                " FROM" +
                " standard_part_sucker sps" +
                " LEFT JOIN suckers s ON sps.sucker_id = s.id " +
                " LEFT JOIN stations st ON sps.station_no = st.station_no " +
                " LEFT JOIN standard_parts sp ON sps.standard_part_id = sp.id " +
                " WHERE" +
                " sps.standard_part_id = '" + partId + "'" +
                " ORDER BY s.sucker_type";
        return findBySql(sql);
    }

    public List<Map<String, Object>> getStandardPartSuckerTemplateInfo(String standardPartId, String stationNoL1) {
        
        String sql = "SELECT " +
                " sps.sucker_id, " +
                " sps.id, " +
                " sps.sub_sucker_id, " +
                " sps.grab_x, " +
                " sps.grab_y, " +
                " sps.grab_rotation_angle, " +
                " sps.screw_distance, " +
                " sps.magnetic_grade, " +
                " sps.cylinder_hex_values, " +//吸柱通电情况HEX格式表示
                " spss.slice_sort_number, " +
                " spss.grab_rotation_angle AS sub_grab_rotation_angle," +
            /*    " spss.cylinder_sort_numbers, " +*/
                " spss.electrified0, " +
                " spss.electrified1, " +
                " spss.electrified2, " +
                " spss.electrified3, " +
                " spss.slice_id, " +
                " sps.sub_sucker_sort_number, " +
                " s.sucker_type  " +
                "FROM " +
                " standard_part_sucker sps " +
//                "INNER JOIN standard_part_sucker_sub spss ON sps.id = spss.standard_part_sucker_id " +
//                "INNER JOIN suckers s ON sps.sucker_id = s.id " +
                "LEFT JOIN standard_part_sucker_sub spss ON sps.id = spss.standard_part_sucker_id " +
                "LEFT JOIN suckers s ON sps.sucker_id = s.id " +
                "WHERE " +
                " sps.standard_part_id = '"+standardPartId+"'  " +
                " AND sps.station_no = '"+stationNoL1+"'  " +
                "ORDER BY " +
                " sub_sucker_sort_number ASC";
        
        return findBySql(sql,null);
    }

    public List<Map<String,Object>> getByVirtualPalletsIdAndSortNumber(String virtualPalletsId,int sortNumber,String station_no) {
        String sql = "SELECT" +
                " sps.*," +
                " s.sucker_type," +
                " sp.part_thickness," +
                " sp.sucker_status," +
                " sp.part_model," +
                " vpp.left_top_x," +
                " vpp.left_top_y" +
                " FROM" +
                " standard_part_sucker sps" +
                " LEFT JOIN suckers s ON s.id = sps.sucker_id" +
                " LEFT JOIN standard_parts sp ON sps.standard_part_id = sp.id" +
                " LEFT JOIN virtual_pallet_parts vpp ON vpp.part_model = sp.part_model" +
                " LEFT JOIN virtual_pallets vp ON vp.id = vpp.virtual_pallet_id " +
                " WHERE" +
                " vp.id = '" + virtualPalletsId + "' " +
                " AND vpp.new_sort_number = " + sortNumber +
                " AND sps.station_no = '" + station_no + "' " +
                " ORDER BY" +
                " sps.sub_sucker_sort_number";

        return findBySql(sql,null);
    }

    public List<StandardPartSucker> getByPartIdAndStationNo(String partId,String stationNo) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        String hql = "from StandardPartSucker where standard_part_id =:standardPartId and station_no =:stationNo";
        paramMap.put("standardPartId",partId);
        paramMap.put("stationNo",stationNo);
        return findAll(hql, paramMap);
    }

    public List<Map<String, Object>> getSuckList(String id, String stationNoL1) {
        String sql = "select * from standard_part_sucker where standard_part_id = '" + id + "' and station_no = '" + stationNoL1 + "'";
        return findBySql(sql);
    }
}
