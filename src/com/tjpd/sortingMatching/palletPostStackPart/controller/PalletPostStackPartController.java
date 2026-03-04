package com.tjpd.sortingMatching.palletPostStackPart.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/palletPostStackPartController")
public class PalletPostStackPartController extends BaseController<PalletPostStackPart> {

    @Autowired
    private PalletPostStackPartService palletPostStackPartService;

    @Override
    public BaseService<PalletPostStackPart> getService() {
        return palletPostStackPartService;
    }
}
