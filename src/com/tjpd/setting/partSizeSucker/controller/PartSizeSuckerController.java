package com.tjpd.setting.partSizeSucker.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/partSizeSucker")
public class PartSizeSuckerController extends BaseController<PartSizeSucker> {
    private PartSizeSuckerService partSizeSuckerService;
    @Override
    public BaseService<PartSizeSucker> getService() {
        return partSizeSuckerService;
    }
}
