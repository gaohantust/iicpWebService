package com.tjpd.sortingMatching.palletPreStackPart.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PalletPreStackPartDao extends BaseDao<PalletPreStackPart> {

    public void deleteByPalletBasicId(String palletBasicId) {
        String sql = "delete from pallet_pre_stack_part where pallet_basic_id = '" + palletBasicId + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findMaxPartPositionNo(String palletBasicId,String tierNo) {
        String sql = "select id,max(part_position_no) as max_part_position_no from pallet_pre_stack_part " +
                "where pallet_basic_id ='" + palletBasicId + "'";
        if(StringUtils.isNotEmpty(tierNo)){
            sql += " and area_no = '" + tierNo +"'";
        }
        return findBySql(sql, null);
    }

    public List<PalletPreStackPart> findByPalletBasicId(String pallet_basic_id) {
        String jpql = "from PalletPreStackPart where  pallet_basic_id=:pallet_basic_id";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        return findAll(jpql,params);
    }
    public PalletPreStackPart findByPalletBasicIdAndPartModel(String pallet_basic_id,String part_model) {
        String jpql = "from PalletPreStackPart where  pallet_basic_id=:pallet_basic_id and part_model=:part_model";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_model", part_model);
        return find(jpql,params);
    }

    public List<PalletPreStackPart> getPalletPreStackPartList(String id) {
        String jpql = "from PalletPreStackPart where  pallet_basic_id=:pallet_basic_id and put_rotation_angle2 is not null";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", id);
        return findAll(jpql,params);
    }

    public List<Map<String,Object>> getPartsByPalletNo(String palletNo){
        String sql = "SELECT" +
                " ppsp.id AS part_position_mark," +
                " ppsp.part_model," +
                " ppsp.left_top_x," +
                " ppsp.left_top_y," +
                " ppsp.place_angle," +
                " sp.grab_type," +
                " sp.core_x_base_part," +
                " sp.core_y_base_part," +
                " sp.part_width," +
                " sp.part_length " +
                " FROM" +
                " pallet_pre_stack_part ppsp" +
                " LEFT JOIN standard_parts sp ON ppsp.part_model = sp.part_model " +
                " WHERE" +
                " ppsp.pallet_basic_id = '" + palletNo + "'";
        return findBySql(sql, null);
    }
    public void updatePutXYByid(Double put_x, Double put_y,Double put_rotation_angle,Double put_height,String id){
        String sql = "update pallet_pre_stack_part set put_x = '" + put_x + "',put_y = '" + put_y +
                "',put_rotation_angle = '" + put_rotation_angle + "',put_height = '" + put_height +
                "' where id = '" + id + "'";
        execteSql(sql, null);
    }

    public List<PalletPreStackPart> getPalletPostStackPartInfo(String pallet_basic_id, int partPositionNo) {
        String jpql = "from PalletPreStackPart where  pallet_basic_id=:pallet_basic_id and part_position_no =:part_position_no ";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pallet_basic_id", pallet_basic_id);
        params.put("part_position_no", partPositionNo);
        return findAll(jpql, params);
    }
}
