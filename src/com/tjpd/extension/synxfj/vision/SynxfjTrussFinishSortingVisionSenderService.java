package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.sortingMatching.vision.FinishSortingVisionSenderService;
import org.springframework.stereotype.Service;

@Service("SynxfjTrussFinishSortingVisionSenderService")
public class SynxfjTrussFinishSortingVisionSenderService extends FinishSortingVisionSenderService {
    @Override
    protected JSONObject convertJsonContent(JSONObject jsonContent) {
        return jsonContent;
    }
}
