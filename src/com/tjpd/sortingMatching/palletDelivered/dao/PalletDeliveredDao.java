package com.tjpd.sortingMatching.palletDelivered.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.palletDelivered.domain.PalletDelivered;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class PalletDeliveredDao extends BaseDao<PalletDelivered> {

    public List<Map<String, Object>> findLikePalletDelivered(String position_group){
        String sql = "select * from pallet_delivered where flexible_position_group like '"+position_group+"%'";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findPalletByPositionGroup(String flexiblePositionGroup) {
        String sql = "SELECT\n" +
                "\tpallet_position_no,\n" +
                "\tpallet_type_id,\n" +
                "\tflexible_position_group \n" +
                "FROM\n" +
                "\tpallet_delivered \n" +
                "WHERE\n" +
                "\tflexible_position_group LIKE '"+flexiblePositionGroup+"%'";
        return findBySql(sql,null);
    }

    public void deleteByBackPallet(String palletPositionId) {
        String sql = "delete from pallet_delivered where id = '"+palletPositionId+"'";
        execteSql(sql,null);
    }
}
