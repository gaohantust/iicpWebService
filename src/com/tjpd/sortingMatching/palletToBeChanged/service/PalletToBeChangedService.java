package com.tjpd.sortingMatching.palletToBeChanged.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import com.tjpd.sortingMatching.palletToBeChanged.domain.PalletToBeChanged;
import com.tjpd.sortingMatching.palletToBeChanged.dao.PalletToBeChangedDao;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PalletToBeChangedService extends BaseService<PalletToBeChanged> {
    @Autowired
    private PalletToBeChangedDao palletToBeChangedDao;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private DetectionResultService detectionResultService;

    @Override
    public BaseDao<PalletToBeChanged> getDao() {
        return palletToBeChangedDao;
    }

    /*
     * 插入托盘待更换表的公共方法
     *
     * 入参： ke_away_pallet_position_id 拉走托盘位置ID,
     *       part_model 需拉回托盘的工件型号（页面按钮调用时此参数为空）,
     *       take_away_pallet_destination 拉走托盘目的地。
     * */
    public void changePallet(String take_away_pallet_position_id, String part_model,
                             Integer take_away_pallet_destination) {
        //获取需初始化托盘的信息
        Map<String, Object> palletInfo = palletBasicService.findByPalletPositionId(take_away_pallet_position_id);
        //判断待更换表中是否存在当前需更换托盘
        PalletToBeChanged palletToBeChanged = findByField("take_away_pallet_position_id", take_away_pallet_position_id);
        if (palletToBeChanged == null) {
            //是否为虚拟托盘   0否，1是。
            int is_virtual = StringUtils.getIntegerValue(palletInfo.get("is_virtual"));
            if (is_virtual == 0) {//实际托盘
                //获取拉回托盘的信息
                String back_pallet_position_id = "";     //拉回托盘位置ID
                String back_pallet_type_id = "";         //拉回托盘类型ID
                if (StringUtils.isNotEmpty(part_model)) {//如果为空拉回同规格空托盘
                    /*
                     *根据工件型号，查询“托盘已码放工件信息历史表”、“托盘基础信息历史表”联表查询中“是否已满”字段为否，
                     *按托盘基础信息表id分组（求和），已码放工件数量降序，已码放高度降序的第一个托盘
                     * */
                    Map<String, Object> palletBasicHistoryInfo = palletBasicHistoryService.findInfoByPartModel(part_model);
                    back_pallet_position_id = StringUtils.getStringValue(palletBasicHistoryInfo.get("pallet_position_id"));
                    back_pallet_type_id = StringUtils.getStringValue(palletBasicHistoryInfo.get("pallet_type_id"));
                }
                //获取拉走托盘目的地。
                if (take_away_pallet_destination == null) {
                    //调用“托盘是否已满"公共方法
                    boolean isFull = detectionResultService.palletIsFull(take_away_pallet_position_id, null);
                    if (isFull) {
                        take_away_pallet_destination = 1;
                    } else {
                        take_away_pallet_destination = 2;
                    }
                }
                //插入托盘待更换表
                PalletToBeChanged palletToBeChangedNew = new PalletToBeChanged();
                palletToBeChangedNew.setId(UUIDGenerator.getUUID());
                //拉走托盘位置ID
                palletToBeChangedNew.setTake_away_pallet_position_id(take_away_pallet_position_id);
                //拉走托盘类型ID
                palletToBeChangedNew.setTake_away_pallet_type_id(StringUtils.getStringValue(palletInfo.get("pallet_type_id")));
                //拉走托盘基础信息表ID
                palletToBeChangedNew.setTake_away_pallet_basic_id(StringUtils.getStringValue(palletInfo.get("id")));

                //拉回托盘位置ID
                palletToBeChangedNew.setBack_pallet_position_id(back_pallet_position_id);
                //拉回托盘类型ID
                palletToBeChangedNew.setBack_pallet_type_id(back_pallet_type_id);

                save(palletToBeChangedNew);

                //修改【托盘基础信息表】中状态等于待更换（2）。
                palletBasicService.updateStatus(take_away_pallet_position_id,2);



            } else {//虚拟托盘
                //插入托盘待更换表
                PalletToBeChanged palletToBeChangedNew = new PalletToBeChanged();
                palletToBeChangedNew.setId(UUIDGenerator.getUUID());
                //拉走托盘位置ID
                palletToBeChangedNew.setTake_away_pallet_position_id(take_away_pallet_position_id);
                //拉走托盘类型ID
                palletToBeChangedNew.setTake_away_pallet_type_id(StringUtils.getStringValue(palletInfo.get("pallet_type_id")));
                //拉走托盘基础信息表ID
                palletToBeChangedNew.setTake_away_pallet_basic_id(StringUtils.getStringValue(palletInfo.get("id")));


                save(palletToBeChangedNew);
                //修改【托盘基础信息表】中状态等于待更换（2）。
                palletBasicService.updateStatus(take_away_pallet_position_id,2);
            }
        }
    }

    public List<Map<String, Object>> findNeedChangePallet() {
        return palletToBeChangedDao.findNeedChangePallet();
    }

    public void deleteByTakeAwayPalletBasicId(String take_away_pallet_position_id) {
        palletToBeChangedDao.deleteByTakeAwayPalletBasicId(take_away_pallet_position_id);
    }

    public List<Map<String, Object>> findNeedChangePalletByPalletPositionNo(String palletPositionNo) {
        return palletToBeChangedDao.findNeedChangePalletByPalletPositionNo(palletPositionNo);
    }

    public void deleteByTakeAwayPalletPositionId(String pallet_position_no) {
        palletToBeChangedDao.deleteByTakeAwayPalletPositionId(pallet_position_no);

    }
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void addPallet(PalletToBeChanged PalletToBeChanged){
        save(PalletToBeChanged);
    }
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public List<Map<String,Object>> getPallet(String sql){
        return  palletToBeChangedDao.findBySql(sql,null);
    }


}
