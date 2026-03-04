package com.tjpd.sortingMatching.palletPreStackPart.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletPreStackPart.dao.PalletPreStackPartDao;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletPreStackPartService extends BaseService<PalletPreStackPart> {
    @Autowired
    private PalletPreStackPartDao palletPreStackPartDao;

    @Override
    public BaseDao<PalletPreStackPart> getDao() {
        return palletPreStackPartDao;
    }

    public void deleteByPalletBasicId(String palletBasicId){
        palletPreStackPartDao.deleteByPalletBasicId(palletBasicId);
    }

    public List<Map<String, Object>> findMaxPartPositionNo(String palletBasicId,String tierNo) {
        return palletPreStackPartDao.findMaxPartPositionNo(palletBasicId,tierNo);
    }

    public List<PalletPreStackPart> findByPalletBasicId(String pallet_basic_id) {
        return palletPreStackPartDao.findByPalletBasicId(pallet_basic_id);
    }
    public PalletPreStackPart findByPalletBasicIdAndPartModel(String pallet_basic_id,String part_model) {
        return palletPreStackPartDao.findByPalletBasicIdAndPartModel(pallet_basic_id,part_model);
    }

    public List<PalletPreStackPart> getPalletPreStackPartList(String id) {

        return  palletPreStackPartDao.getPalletPreStackPartList(id);
    }

    public List<Map<String,Object>> getPartsByPalletNo(String palletNo){
        return  palletPreStackPartDao.getPartsByPalletNo(palletNo);
    }

    public void updatePutXYByid(Double put_x, Double put_y,Double put_rotation_angle,Double put_height,String id){
        palletPreStackPartDao.updatePutXYByid(put_x,put_y,put_rotation_angle,put_height,id);
    }

    public List<PalletPreStackPart> getPalletPostStackPartInfo(String palletNo, int partPositionNo) {
        return palletPreStackPartDao.getPalletPostStackPartInfo(palletNo,partPositionNo);
    }
}
