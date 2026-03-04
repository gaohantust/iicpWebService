package com.tjpd.sortingMatching.casingPartSucker.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.casingPartSucker.dao.CasingPartSuckerSubDao;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSuckerSub;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CasingPartSuckerSubService extends BaseService<CasingPartSuckerSub> {
    @Autowired
    private CasingPartSuckerSubDao casingPartSuckerSubDao;
    @Override
    public BaseDao<CasingPartSuckerSub> getDao() {
        return casingPartSuckerSubDao;
    }
}
