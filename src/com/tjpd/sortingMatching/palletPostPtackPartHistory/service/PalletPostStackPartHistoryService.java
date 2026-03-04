package com.tjpd.sortingMatching.palletPostPtackPartHistory.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.dao.PalletPostStackPartHistoryDao;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.domain.PalletPostStackPartHistory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PalletPostStackPartHistoryService extends BaseService<PalletPostStackPartHistory> {
    @Autowired
    private PalletPostStackPartHistoryDao palletPostStackPartHistoryDao;
    @Override
    public BaseDao<PalletPostStackPartHistory> getDao() {
        return palletPostStackPartHistoryDao;
    }
}
