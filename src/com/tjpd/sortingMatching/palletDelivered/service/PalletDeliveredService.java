package com.tjpd.sortingMatching.palletDelivered.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletDelivered.dao.PalletDeliveredDao;
import com.tjpd.sortingMatching.palletDelivered.domain.PalletDelivered;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PalletDeliveredService extends BaseService<PalletDelivered> {

    @Autowired
    private PalletDeliveredDao palletDeliveredDao;


    @Override
    public BaseDao<PalletDelivered> getDao() {
        return palletDeliveredDao;
    }

    public List<Map<String, Object>> findLikePalletDelivered(String position_group){
        return palletDeliveredDao.findLikePalletDelivered(position_group);
    }

    public List<Map<String, Object>> findPalletByPositionGroup(String flexiblePositionGroup) {
        return palletDeliveredDao.findPalletByPositionGroup(flexiblePositionGroup);
    }

    public void deleteByBackPallet(String palletPositionId) {
        palletDeliveredDao.deleteByBackPallet(palletPositionId);
    }
}
