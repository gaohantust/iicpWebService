package com.tjpd.sortingMatching.palletHalfPostStackPart.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import org.springframework.stereotype.Repository;

@Repository
public class PalletHalfPostStackPartDao extends BaseDao<PalletHalfPostStackPart> {
    public void deleteByPalletBasicId(String pallet_basic_id) {
        String sql = "delete from pallet_half_post_stack_part where pallet_basic_id = '" + pallet_basic_id + "'";
        execteSql(sql,null);
    }
}
