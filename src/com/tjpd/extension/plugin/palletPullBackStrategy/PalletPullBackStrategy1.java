package com.tjpd.extension.plugin.palletPullBackStrategy;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletPullBackStrategy1 {

    @Autowired
    private PalletPullBackStrategy palletPullBackStrategy;

    /*
     *  1.1.1.拉回相同规格空托盘
     *  入参：palletBasic  拉回托盘基础信息
     *  返回值：Map<String 拉回托盘位置ID/拉回中控托盘编号/拉回托盘类型ID,String 对应拉回托盘位置ID/拉回中控托盘编号/拉回托盘类型ID信息>
     * */
    public List<Map<String, Object>> getBackPallets(PalletBasic palletBasic, StandardParts standardParts) {
        //①　声明List<PalletBasic >变量
        List<PalletBasic> palletBasicList = new ArrayList<>();

        //②　将入参的拉回托盘基础信息放到List中，调用公共子方法中的“拉回托盘子方法”(是否空托盘为0)，并返回。
        palletBasicList.add(palletBasic);
        Map<String, Object> back_palletInfo = palletPullBackStrategy.palletBack(palletBasicList, 0);

        List<Map<String, Object>> maps = new ArrayList<>();
        maps.add(back_palletInfo);
        return maps;
    }
}
