package com.tjpd.sortingMatching.palletHalfBasic.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletHalfBasic.dao.PalletHalfBasicDao;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PalletHalfBasicService extends BaseService<PalletHalfBasic> {
    @Autowired
    private PalletHalfBasicDao palletHalfBasicDao;

    @Override
    public BaseDao<PalletHalfBasic> getDao() {
        return palletHalfBasicDao;
    }

    public List<Map<String, Object>> getHalfPalletInfo(String part_types,String pallet_type_id,String palletNos) {
        return palletHalfBasicDao.getHalfPalletInfo(part_types,pallet_type_id,palletNos);
    }

    public List<Map<String, Object>> findHalfPalletByPalletType(String palletTypeIds,String pallet_order,String part_flow,String palletDelivereds) {
        return palletHalfBasicDao.findHalfPalletByPalletType(palletTypeIds,pallet_order,part_flow,palletDelivereds);
    }

    public List<Map<String, Object>> findByPalletTypeAndPartFlow(String pallet_type_id, String part_flow,String palletNos) {
        return palletHalfBasicDao.findByPalletTypeAndPartFlow(pallet_type_id,part_flow,palletNos);
    }
}
