package com.tjpd.sortingMatching.palletToBeChanged.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.palletToBeChanged.domain.PalletToBeChanged;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class PalletToBeChangedDao extends BaseDao<PalletToBeChanged> {

    public List<Map<String, Object>> findNeedChangePallet() {
        String sql = "select pt.is_virtual,pp.pallet_position_no,pb.pallet_no,pb.ccs_pallet_no,pc.back_pallet_position_id,pc.back_pallet_type_id,pc.back_ccs_pallet_no," +
                " pb.is_full,pb.status pallet_status,pb.palletized_qty,pc.trigger_opportunity " +
                "  FROM  pallet_to_be_changed pc  " +
                "  INNER JOIN pallet_positions pp ON pc.take_away_pallet_position_id = pp.id  " +
                "  INNER JOIN pallet_types pt ON pp.pallet_type_id = pt.id  " +
                "  INNER JOIN pallet_basic pb ON pp.id = pb.pallet_position_id  ORDER BY pp.pallet_position_no";
        return findBySql(sql, null);
    }

    public void deleteByTakeAwayPalletBasicId(String take_away_pallet_position_id) {
        String sql = "delete from pallet_to_be_changed where take_away_pallet_basic_id = '" + take_away_pallet_position_id + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findNeedChangePalletByPalletPositionNo(String palletPositionNo) {
        String sql = "select pt.is_virtual,pp.pallet_position_no,pb.pallet_no,pb.ccs_pallet_no,pc.back_pallet_position_id,pc.back_pallet_type_id,pc.back_ccs_pallet_no," +
//                "pc.take_away_pallet_destination,pb.is_full,pb.status pallet_status,pb.palletized_qty " +
                " pb.is_full,pb.status pallet_status,pb.palletized_qty,pc.destination  " +
                " from pallet_to_be_changed pc " +
                " inner join pallet_positions pp " +
                " on pc.take_away_pallet_position_id = pp.id " +
                " inner join pallet_types pt on pc.take_away_pallet_type_id = pt.id " +
                " inner join pallet_basic pb on pc.take_away_pallet_basic_id = pb.id where pp.id = '"+palletPositionNo+"' ORDER BY pp.pallet_position_no";
        return findBySql(sql, null);
    }

    public void deleteByTakeAwayPalletPositionId(String pallet_position_no) {
        String sql = "delete from pallet_to_be_changed where take_away_pallet_position_id = '" + pallet_position_no + "'";
        execteSql(sql, null);
    }
}
