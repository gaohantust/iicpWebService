package com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.dao.PalletPreAllocatePartHistoriesDao;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author hanyubao
 */
@Service
public class PalletPreAllocatePartHistoriesService extends BaseService<PalletPreAllocatePartHistories> {
    @Override
    public BaseDao<PalletPreAllocatePartHistories> getDao() {
        return palletPreAllocatePartHistoriesDao;
    }

    @Autowired
    private PalletPreAllocatePartHistoriesDao palletPreAllocatePartHistoriesDao;

    public void deleteByTime(String time) {
        //
        palletPreAllocatePartHistoriesDao.deleteByTime(time);
    }

    public PalletPreAllocatePartHistories findByTaskNoAndSortNumber(String task_no, int sort_number) {
        return palletPreAllocatePartHistoriesDao.findByTaskNoAndSortNumber(task_no, StringUtils.getStringValue(sort_number));
    }

    public List<PalletPreAllocatePartHistories> findListByPartModel(String part_model) {
        return palletPreAllocatePartHistoriesDao.findListByPartModel(part_model);
    }

    public void deleteByTaskNo(String task_no,int sort_number) {
        palletPreAllocatePartHistoriesDao.deleteByTaskNo(task_no,sort_number);
    }

    public void deleteTaskNo(String task_no) {
        palletPreAllocatePartHistoriesDao.deleteTaskNo(task_no);
    }

    public void deleteAllocateParts(String task_no, String stationNo) {
        palletPreAllocatePartHistoriesDao.deleteAllocateParts(task_no,stationNo);
    }

    public PalletPreAllocatePartRealtimes findByCodeContentAndStatus(String qr_code, String plain_code_content, int status, String part_model) {
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
        PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesDao.findByCodeContentAndStatus(qr_code,plain_code_content,status,part_model);
        if (palletPreAllocatePartHistories == null){
            return null;
        }
        BeanUtils.copyProperties(palletPreAllocatePartHistories, palletPreAllocatePartRealtimes);
        return palletPreAllocatePartRealtimes;
    }
}
