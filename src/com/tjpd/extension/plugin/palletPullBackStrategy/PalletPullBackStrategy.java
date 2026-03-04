package com.tjpd.extension.plugin.palletPullBackStrategy;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletPullBackStrategy {
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletPullBackStrategy1 palletPullBackStrategy1;
    @Autowired
    private PalletPullBackStrategy2 palletPullBackStrategy2;
    @Autowired
    private PalletPullBackStrategy3 palletPullBackStrategy3;
    @Autowired
    private PalletPullBackStrategy4 palletPullBackStrategy4;

    /*
     * 拉回托盘主类
     * @param  take_take_away_pallet_position_id 拉走托盘位置id
     * @return Map<String 拉回托盘位置ID/拉回中控托盘编号/拉回托盘类型ID,
     *         String 对应拉回托盘位置ID/拉回中控托盘编号/拉回托盘类型ID信息>
     * */
    public List<Map<String, Object>> getBackPallets(String take_away_pallet_position_id, StandardParts standardParts,List<String> backPallet) {

        //(1)获取拉走托盘对象。根据拉走托盘位置id，从“托盘基础信息表”查询获取拉走托盘相关信息。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", take_away_pallet_position_id);

        //(2)获取拉走托盘的拉回策略。根据拉走托盘位置id，从“托盘位置配置表”表获取拉走托盘拉回策略
        PalletPosition palletPosition = palletPositionService.findByID(take_away_pallet_position_id);
        //1：拉回相同规格空托盘
        //2：拉回相同规格半筐托盘或空托盘（高强钢暂定）
        //3：拉回柔性相关空托盘
        //4：拉回柔性相关半筐托盘或空托盘
        int back_strategy = palletPosition.getBack_strategy();

        //调用拉回托盘策略。根据第（2）步的托盘拉回策略，调用不同子策略方法（入参为第（1）拉走托盘对象）
        List<Map<String, Object>> returnMap = new ArrayList<>();
        if (back_strategy == 1) {
            returnMap = palletPullBackStrategy1.getBackPallets(palletBasic,null);
        } else if (back_strategy == 2) {
            returnMap = palletPullBackStrategy2.getBackPallets(palletBasic,standardParts);
        } else if (back_strategy == 3) {
            returnMap = palletPullBackStrategy3.getBackPallets(palletBasic,standardParts,backPallet);
        }  else if (back_strategy == 4) {
            returnMap = palletPullBackStrategy4.getBackPallets(palletBasic,standardParts,backPallet);
        }

        return returnMap;
    }

    /*
     *  2.1.拉回托盘子方法
     *  入参：palletBasicList拉回托盘基础信息列表,
     *       isEmptyPallet 是否空托盘（0：空托盘，1半托）
     *  返回值：Map<String 拉回托盘位置ID/拉回中控托盘编号/拉回托盘类型ID,String 对应拉回托盘位置ID/拉回中控托盘编号/拉回托盘类型ID信息>
     * */
    public Map<String, Object> palletBack(List<PalletBasic> palletBasicList, Integer isEmptyPallet) {
        Map<String, Object> map = new HashMap<>();
        //(1)创建变量拉回托盘位置ID，默认为空字符串。
        StringBuilder back_pallet_position_no = new StringBuilder();
        //(2)创建变量拉回中控托盘编号，默认为空字符串。
        StringBuilder back_pallet_no = new StringBuilder();
        //(3)创建变量拉回托盘类型ID，默认为空字符串。
        StringBuilder pallet_type = new StringBuilder();

        for (PalletBasic palletBasic : palletBasicList) {
            if (palletBasic == null) continue;
            //(4)遍历拉回托盘基础信息列表，将拉走托盘信息逗号拼接到拉回托盘位置ID变量、
            back_pallet_position_no.append(palletBasic.getPallet_position_id()).append(",");

            // 如果入参“是否空托盘”为是，则拉回中控托盘编号为空字符串，
            // 如果入参“是否空托盘”为否从拉走托盘信息逗号拼接中控托盘编号，从拉走托盘信息逗号拼接到拉回托盘类型ID。
            if (isEmptyPallet != 0) {
                back_pallet_no.append(palletBasic.getCcs_pallet_no()).append(",");
            }
        }

        //这个方法拉回托盘的类型都一样，取一条就够了
        if (!palletBasicList.isEmpty()) {
            pallet_type.append(palletBasicList.get(0).getPallet_type_id());
        }

        if (back_pallet_position_no.length() > 0) {
            back_pallet_position_no.deleteCharAt(back_pallet_position_no.length() - 1);
        }
        if (back_pallet_no.length() > 0) {
            back_pallet_no.deleteCharAt(back_pallet_no.length() - 1);
        }

        map.put("back_pallet_position_id", back_pallet_position_no);
        map.put("back_ccs_pallet_no", back_pallet_no);
        map.put("back_pallet_type_id", pallet_type);
        return map;
    }
}
