package com.tjpd.matching.pallettransportrecording.service;

import com.tjpd.matching.pallettransportrecording.dao.PalletTransportRecordingDao;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author hanyubao
 */
@Service
public class PalletTransportRecordingService extends BaseService<PalletTransportRecording> {

    @Autowired
    private PalletTransportRecordingDao palletTransportRecordingDao;

    @Override
    public BaseDao<PalletTransportRecording> getDao() {
        return palletTransportRecordingDao;
    }

    public PalletTransportRecording findCcsPalletNo(String ccs_pallet_no){
        return palletTransportRecordingDao.findCcsPalletNo(ccs_pallet_no);
    }

    public PalletTransportRecording findPalletNo(String pallet_no){
        return palletTransportRecordingDao.findPalletNo(pallet_no);
    }

    public List<PalletTransportRecording> findByStationNo2(String stationNo2){
        return palletTransportRecordingDao.findByStationNo2(stationNo2);
    }
}
