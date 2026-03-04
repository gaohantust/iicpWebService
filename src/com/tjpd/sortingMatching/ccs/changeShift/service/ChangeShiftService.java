package com.tjpd.sortingMatching.ccs.changeShift.service;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import com.tjpd.sortingMatching.palletHalfPostStackPart.service.PalletHalfPostStackPartService;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletHalfPreStackPart.domain.PalletHalfPreStackPart;
import com.tjpd.sortingMatching.palletHalfPreStackPart.service.PalletHalfPreStackPartService;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.domain.PalletPostStackPartHistory;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.service.PalletPostStackPartHistoryService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Service
public class ChangeShiftService {
    @Autowired
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private PalletHalfPostStackPartService palletHalfPostStackPartService;
    @Autowired
    private PalletPostStackPartHistoryService palletPostStackPartHistoryService;
    @Autowired
    private PalletHalfPreStackPartService palletHalfPreStackPartService;


    public IicpResponseBody dataProcessing(JSONObject jsonObject) {
        //(1)获取所有半托数据。从查询“托盘半托基础信息”获取所有半托列表数据。
        List<PalletHalfBasic> palletHalfBasicList = palletHalfBasicService.findAll();

        //遍历所有半托数据，将所有半托料框数据迁移到历史表中。
        String palletHalfBasicId;
        List<PalletHalfPostStackPart> palletHalfPostStackPartList;
        PalletPostStackPartHistory palletPostStackPartHistory;//托盘已码放工件信息历史表
        PalletBasicHistory palletBasicHistory;//托盘基础信息历史表

        for (PalletHalfBasic palletHalfBasic : palletHalfBasicList) {
            //①　首先从“托盘半托已码放工件信息表”将当前托盘数据，拷贝到“托盘已码放工件信息历史表”，
            // 并且从“托盘半托已码放工件信息表”删除该托盘数据。
            palletHalfBasicId = palletHalfBasic.getId();
            palletHalfPostStackPartList = palletHalfPostStackPartService.findListByField("pallet_basic_id", palletHalfBasicId);

            for (PalletHalfPostStackPart palletHalfPostStackPart : palletHalfPostStackPartList) {
                palletPostStackPartHistory = new PalletPostStackPartHistory();
                BeanUtils.copyProperties(palletHalfPostStackPart, palletPostStackPartHistory);

                palletPostStackPartHistoryService.save(palletPostStackPartHistory);
                palletHalfPostStackPartService.delete(palletHalfPostStackPart.getId());
            }

            //删除托盘半托预码放工件信息表
            List<PalletHalfPreStackPart> palletHalfPreStackPartList = palletHalfPreStackPartService.findListByField("pallet_basic_id", palletHalfBasicId);
            for (PalletHalfPreStackPart palletHalfPreStackPart : palletHalfPreStackPartList) {
                palletHalfPreStackPartService.delete(palletHalfPreStackPart.getId());
            }

            //②　首先从“托盘半托基础信息”将当前托盘数据，拷贝到“托盘基础信息历史表”，
            // 并且从“托盘半托基础信息”删除该托盘信息。
            palletBasicHistory = new PalletBasicHistory();
            BeanUtils.copyProperties(palletHalfBasic, palletBasicHistory);

            palletBasicHistoryService.save(palletBasicHistory);
            palletHalfBasicService.delete(palletHalfBasicId);

        }
        //调用“清理模板公共方法”
        templateService.cleanTemplateInfo();
        //组织响应数据
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setResponse_data("从中控子系统接收【接收更换班次信号】接收成功");

        return iicpResponseBody;
    }
}
