package com.tjpd.sortingMatching.palletHalfPreStackPart.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletHalfPreStackPart.dao.PalletHalfPreStackPartDao;
import com.tjpd.sortingMatching.palletHalfPreStackPart.domain.PalletHalfPreStackPart;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PalletHalfPreStackPartService extends BaseService<PalletHalfPreStackPart>{
    @Autowired
    private PalletHalfPreStackPartDao palletHalfPreStackPartDao;
    @Override
    public BaseDao<PalletHalfPreStackPart> getDao() {
        return palletHalfPreStackPartDao;
    }

    public void deleteByPalletBasicId(String pallet_position_no) {
        palletHalfPreStackPartDao.deleteByPalletBasicId(pallet_position_no);
    }
}
