package com.tjpd.sortingMatching.palletHalfPreStackPart.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.palletHalfPreStackPart.domain.PalletHalfPreStackPart;
import org.springframework.stereotype.Repository;

@Repository
public class PalletHalfPreStackPartDao extends BaseDao<PalletHalfPreStackPart> {

    public void deleteByPalletBasicId(String pallet_position_no) {
        String sql = "delete from pallet_half_pre_stack_part where pallet_basic_id = '" + pallet_position_no + "'";
        execteSql(sql,null);
    }
}
