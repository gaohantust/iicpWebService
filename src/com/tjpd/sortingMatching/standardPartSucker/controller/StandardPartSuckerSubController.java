package com.tjpd.sortingMatching.standardPartSucker.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSuckerSub;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerSubService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/standardPartSuckerSub")
public class StandardPartSuckerSubController extends BaseController<StandardPartSuckerSub> {
    @Autowired
    private StandardPartSuckerSubService standardPartSuckerSubService;
    @Override
    public BaseService<StandardPartSuckerSub> getService() {
        return standardPartSuckerSubService;
    }
}
