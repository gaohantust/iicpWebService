package com.tjpd.sortingMatching.ccs.unSortPartsTemp.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.dao.UnSortPartsTempDao;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.domain.UnSortPartsTemp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author hanyubao
 */
@Service
public class UnSortPartsTempService extends BaseService<UnSortPartsTemp> {
    @Autowired
    private UnSortPartsTempDao unSortPartsTempDao;
    @Override
    public BaseDao<UnSortPartsTemp> getDao() {
        return unSortPartsTempDao;
    }

    public void deleteByTaskNo(String taskNo){
        unSortPartsTempDao.deleteByTaskNo(taskNo);
    }

    public UnSortPartsTemp queryTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        return unSortPartsTempDao.queryTaskNoAndSortNumber(taskNo, sortNumber);
    }

    public UnSortPartsTemp queryByVirtualIdAndSortNumber(String virtualPalletNo, Integer sortNumber) {
        return unSortPartsTempDao.queryByVirtualIdAndSortNumber(virtualPalletNo, sortNumber);
    }

    public UnSortPartsTemp findPartBySortNo(String sort_no, String model, String station_no2, String taskNo) {
        return unSortPartsTempDao.findPartBySortNo(sort_no, model, station_no2, taskNo);
    }
}
