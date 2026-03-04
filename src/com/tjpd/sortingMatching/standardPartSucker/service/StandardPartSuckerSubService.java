package com.tjpd.sortingMatching.standardPartSucker.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.standardPartSucker.dao.StandardPartSuckerSubDao;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSuckerSub;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StandardPartSuckerSubService extends BaseService<StandardPartSuckerSub> {
    @Autowired
    private StandardPartSuckerSubDao standardPartSuckerSubDao;
    @Override
    public BaseDao<StandardPartSuckerSub> getDao() {
        return standardPartSuckerSubDao;
    }

    public boolean deleteBySuckerIds(List<String> sckerIdList){
        List<StandardPartSuckerSub> suckerSubList = standardPartSuckerSubDao.selectByStandardPartIds(sckerIdList);
        if(suckerSubList != null && suckerSubList.size() > 0){
            return standardPartSuckerSubDao.deleteBySuckerIds(sckerIdList);
        }
        return true;
    }
}
