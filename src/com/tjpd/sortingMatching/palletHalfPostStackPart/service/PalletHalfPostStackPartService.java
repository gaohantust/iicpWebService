package com.tjpd.sortingMatching.palletHalfPostStackPart.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletHalfPostStackPart.dao.PalletHalfPostStackPartDao;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PalletHalfPostStackPartService extends BaseService<PalletHalfPostStackPart> {
    @Autowired
    private PalletHalfPostStackPartDao palletHalfPostStackPartDao;
    @Override
    public BaseDao<PalletHalfPostStackPart> getDao() {
        return palletHalfPostStackPartDao;
    }

    public void deleteByPalletBasicId(String pallet_basic_id) {
        palletHalfPostStackPartDao.deleteByPalletBasicId(pallet_basic_id);
    }
}
