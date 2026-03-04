package com.tjpd.matching.tasktargetpallets.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Repository
public class ReceiveTravelLimitDao extends BaseDao<PalletPosition> {
    public List<PalletPosition> findPalletPosition(String pallet_position_no) {
        String sql = "select * from pallet_positions where pallet_position_no="+pallet_position_no;
        return super.findAll(sql);
    }

    public List<Map<String, Object>> findPalletBasic(String pallet_position_no) {
        String sql = "select * from pallet_basic where pallet_position_no="+pallet_position_no;
        return super.findBySql(sql);
    }




}
