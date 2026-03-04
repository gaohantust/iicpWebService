package com.tjpd.SynxCallPalletTemp.service;

import com.tjpd.SynxCallPalletTemp.dao.SynxCallPalletTempDao;
import com.tjpd.SynxCallPalletTemp.domain.SynxCallPalletTemp;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SynxCallPalletTempService extends BaseService<SynxCallPalletTemp> {

    @Autowired
    private SynxCallPalletTempDao syanxCallPalletTempDao;
    @Override
    public BaseDao<SynxCallPalletTemp> getDao() {
        return syanxCallPalletTempDao;
    }
}
