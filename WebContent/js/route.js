angular.module('app')
    .run(['$rootScope', '$templateCache', '$location', "$state", "messageboxService",
        function ($rootScope, $templateCache, $location, $state, messageboxService) {
            $rootScope.queryCondition = {};
            var store2 = window.sessionStorage;
            var sys_code = store2.getItem("sys_code");
            $rootScope.sys_code = sys_code;

            var store = window.localStorage;
            var theme = store.getItem("theme");
            if (theme == null || theme.length == 0) {
                theme = "default";
            }
            $rootScope.theme = theme;
            $rootScope.$on('$stateChangeStart', function (evt, toState, toParams, fromState, fromParams) {
                if (toState.name != 'app.automaticSortingWorkpiece' && $rootScope.basicWebsocket != null) {
                    console.log("调用websocket关闭方法")
                    $rootScope.flagWebsocket = 1;
                    $rootScope.basicWebsocket.close();
                }
                var hasauth = true;
                $templateCache.removeAll();//不缓存模版
                if (!hasauth & toState.url != '/app') {
                    $location.path("/login");
                }
            });
            $rootScope.$on('$routeChangeStart', function (event, next, current) {
                if (typeof (current) !== 'undefined') {
                    $templateCache.remove(current.templateUrl);
                }
            });
            $rootScope.$on('$stateChangeError', function (event, toState, toParams, fromState, fromParams, error) {
                if (error.status == 462) {
                    $state.go("login");
                } else if (error.status == 461) {
                    messageboxService.showErrorMes("用户没有操作权限！");
                }
            });
        }])
    .config(['$stateProvider', '$urlRouterProvider', '$httpProvider', '$provide', function ($stateProvider, $urlRouterProvider, $httpProvider, $provide) {
        $httpProvider.interceptors.push('httpInterceptor');
        $httpProvider.interceptors.push('loadingInterceptor');
        $urlRouterProvider.otherwise('/login');
        $stateProvider
            .state('app', {
                url: '/app',
                views: {
                    '': {
                        templateUrl: 'app/main.html',
                        controller: 'menuController'
                    }
                }
            })
            .state('login', {
                url: '/login?user',
                templateUrl: 'app/login.html',
                controller: 'loginCtrl'
            }).state('retrievePassword', {
            url: '/retrievePassword',
            templateUrl: 'app/system/user/retrievePassword.html',
            controller: 'retrievePasswordCtrl'
        })
            .state('app.index', {
                url: '/index',
                templateUrl: 'app/work.html'
            })
            .state('app.sys_dept', {
                url: '/sys_dept',
                templateUrl: 'app/system/dept/index.html',
                controller: 'deptListCtrl'
            }).state('app.sys_user', {
            url: '/sys_user',
            templateUrl: 'app/system/user/index.html',
            controller: 'userListCtrl'
        }).state('app.sys_user_pwd', {
            url: '/sys_user_pwd',
            templateUrl: 'app/system/user/pwd.html',
            controller: 'userPwdCtrl'
        }).state('app.sys_user_info', {
            url: '/sys_user_info',
            templateUrl: 'app/system/user/info.html',
            controller: 'userInfoCtrl'
        }).state('app.sys_auth', {
            url: '/sys_auth',
            templateUrl: 'app/system/auth/index.html',
            controller: 'authListCtrl'
        }).state('app.sys_role', {
            url: '/sys_role',
            templateUrl: 'app/system/role/index.html',
            controller: 'roleListCtrl'
        }).state('app.sys_dic', {
            url: '/sys_dic',
            templateUrl: 'app/system/dic/index.html',
            controller: 'dicListCtrl'
        }).state('app.sys_quartz', {
            url: '/sys_quartz',
            templateUrl: 'app/system/quartz/index.html',
            controller: 'quartzListCtrl'
        }).state('app.ccsInterface', { //中控接口调试
            url: '/ccsInterface',
            templateUrl: 'app/ccsInterface/index.html',
            controller: 'ccsInterfaceCtrl'
        }).state('app.plcInterface', { //plc接口调试
            url: '/plcInterface',
            templateUrl: 'app/plcInterface/index.html',
            controller: 'plcInterfaceCtrl'
        }).state('app.support', { //视觉接口调试
            url: '/support',
            templateUrl: 'app/support/index.html',
            controller: 'supportListCtrl'
        }).state('app.systemParams', { //系统参数
            url: '/systemParams',
            templateUrl: 'app/setting/param/system/index.html',
            controller: 'systemParamsCtrl'
        }).state('app.drawingParams', { //图纸解析参数
            url: '/drawingParams',
            templateUrl: 'app/setting/param/drawing/index.html',
            controller: 'drawingParamsCtrl'
        }).state('app.suckerParams', { //端拾器配置参数
            url: '/suckerParams',
            templateUrl: 'app/setting/param/sucker/index.html',
            controller: 'suckerParamsCtrl'
        }).state('app.codeParams', { //打码参数
            url: '/codeParams',
            templateUrl: 'app/setting/param/code/index.html',
            controller: 'codeParamsCtrl'
        }).state('app.ccsParams', { //中控参数
            url: '/ccsParams',
            templateUrl: 'app/setting/param/ccs/index.html',
            controller: 'ccsParamsCtrl'
        }).state('app.interfaceParams', { //数据接口参数
            url: '/interfaceParams',
            templateUrl: 'app/setting/param/interface/index.html',
            controller: 'interfaceParamsCtrl'
        }).state('app.plcParams', { //plc参数
            url: '/plcParams',
            templateUrl: 'app/setting/param/plc/index.html',
            controller: 'plcCtrl'
        }).state('app.tasks', { //任务管理
            url: '/tasksParams',
            templateUrl: 'app/sorting/tasks/index.html',
            controller: 'tasksParamsCtrl'
        }).state('app.sortingTasks', { //分拣生产任务管理
            url: '/sortingTasks',
            templateUrl: 'app/matching/tasks/sortingTasks/index.html',
            controller: 'sortingTasksCtrl'
        }).state('app.conTrayTasks', { //配盘生产任务管理
            url: '/conTrayTasks',
            templateUrl: 'app/matching/tasks/trayTasks/index.html',
            controller: 'trayTasksCtrl',
            params: {'taskType':1}
        }).state('app.synTrayTasks', { //合盘生产任务管理
            url: '/synTrayTasks',
            templateUrl: 'app/matching/tasks/trayTasks/index.html',
            controller: 'trayTasksCtrl',
            params: {'taskType':2}
        }).state('app.station', { //工位管理
            url: '/station',
            templateUrl: 'app/setting/station/index.html',
            controller: 'stationCtrl'
        }).state('app.casings', { //套料图管理
            url: '/drawing',
            templateUrl: 'app/drawing/casing/index.html',
            controller: 'casingIndexCtrl',
            params: {'part_model': null, 'structure_model': null}
        }).state('app.casingPartFeatures', { //套料图工件特征点配置
            url: '/sortingMatching/casingPartFeatures',
            templateUrl: 'app/sortingMatching/casingPartFeatures/configureFeaturePoints.html',
            controller: 'configureFeaturePointsCtrl',
        }).state('app.standardPartFeatures', { //标准工件特征点配置
            url: '/standardPartFeatures',
            templateUrl: 'app/sortingMatching/standardPartFeatures/standardPartFeatures.html',
            controller: 'standardPartFeaturesCtrl',
        }).state('app.standardParts', { //标准工件管理
            url: '/standardParts',
            templateUrl: 'app/drawing/standardParts/index.html',
            controller: 'standardPartsCtrl',
            params: {'casing_id': null}
        }).state('app.partSizeType', { //工件尺寸类型管理
            url: '/partSizeType',
            templateUrl: 'app/setting/partSizeType/index.html',
            controller: 'partSizeTypeCtrl'
        }).state('app.polishers', { //磨具配置参数管理
            url: '/polishers',
            templateUrl: 'app/setting/polishers/index.html',
            controller: 'polisherCtrl'
        }).state('app.palletsType', { //工件尺寸类型管理
            url: '/palletsType',
            templateUrl: 'app/setting/palletType/index.html',
            controller: 'palletTypeCtrl'
        }).state('app.stationTemplate', { //工位模板管理
            url: '/stationPartTemplateRealtimes',
            templateUrl: 'app/sorting/stationPartTemplateRealtimes/index.html',
            controller: 'stationTemplateCtrl'
        }).state('app.palletPosition', { //托盘状态预览
            url: '/palletPosition',
            templateUrl: 'app/setting/palletPosition/index.html',
            controller: 'palletPositionCtrl'
        }).state('app.matchingPalletResult', { //配盘结果查询
            url: '/matchingPalletResult',
            templateUrl: 'app/matching/result/matchingPalletResult/index.html',
            controller: 'matchingPalletResultCtr'
        }).state('app.sourcePalletDetail', { //来料托盘详情
            url: '/sourcePalletDetail',
            templateUrl: 'app/matching/sourcePalletDetail/index.html',
            controller: 'sourcePalletCtrl',
            params: {'stationNo3': null}
        }).state('app.targetPalletDetail', { //目标托盘详情
            url: '/targetPalletDetail',
            templateUrl: 'app/matching/targetPalletDetail/index.html',
            controller: 'targetPalletCtrl',
            params: {'stationNo3': null}
        }).state('app.replacedPalletQuery', { //已更换托盘查询宁乡
            url: '/replacedPalletQuery',
            templateUrl: 'app/extension/synxfj/replacedPalletQuery/index.html',
            controller: 'replacedPalletCtrl',
        }).state('app.changedPalletQuery', { //已更换托盘查询主干
            url: '/changedPalletQuery',
            templateUrl: 'app/matching/result/changedPalletQuery/index.html',
            controller: 'changedPalletCtrl',
        }).state('printDocumentZG', { //预览托盘主干
            url: '/matching/result/print.html?palletNo',
            templateUrl: 'app/matching/result/changedPalletQuery/print.html',
            controller: 'lookZGCtrl',
        }).state('printDocument', { //预览托盘宁乡
            url: '/extension/synxfj/print.html?palletNo',
            templateUrl: 'app/extension/synxfj/replacedPalletQuery/print.html',
            controller: 'lookCtrl',
        }).state('app.steelPlateFeeding', { //钢板上料
            url: '/steelPlateFeeding',
            templateUrl: 'app/extension/synxfj/loadedTask/index.html',
            controller: 'steelPlateFeedingCtr'
        }).state('app.sortingResult', {
            url: '/sortingResult',
            templateUrl: 'app/sorting/sortingResult/index.html',
            controller: 'sortingResultCtrl'
        }).state('app.structureParts', { //结构件管理
            url: '/structureParts',
            templateUrl: 'app/matching/structureParts/index.html',
            controller: 'structurePartCtrl'
        }).state('app.stat_steelOutputStat', { //钢板分拣产量统计
            url: '/steelOutputStat',
            templateUrl: 'app/matching/result/steelSorting/index.html',
            controller: 'steelSortingCtrl'
        }).state('app.stat_steelOutputStatByStn', { //钢板分拣产量按工位统计
            url: '/steelOutputStatByStn',
            templateUrl: 'app/matching/result/steelSorting/indexByStation.html',
            controller: 'steelSortingStationCtrl'
        }).state('app.stat_codingResult', { //工件打码结果查询
            url: '/codingResult',
            templateUrl: 'app/matching/result/partCodeResult/index.html',
            controller: 'partCodingCtrl'
        }).state('app.stat_sortingStatByTaskNo', { //工件分拣结果按任务统计
            url: '/sortingStatByTaskNo',
            templateUrl: 'app/matching/result/stationSortingResult/index.html',
            controller: 'stationSortingResult'
        }).state('app.stat_sortingStatByCasing', { //工件分拣结果按套料图统计
            url: '/sortingStatByCasingModel',
            templateUrl: 'app/matching/result/stationSortingResultByCM/index.html',
            controller: 'stationSortingResultByCMCtr'
        }).state('app.stat_sortingOutputStat', { //工件分拣产量统计
            url: '/sortingOutputStat',
            templateUrl: 'app/matching/result/partSortingProduction/index.html',
            controller: 'partSortingCountCtr'
        }).state('app.stat_stackResult', { //工件码盘结果查询
            url: '/stackResult',
            templateUrl: 'app/matching/result/partMatchingResult/index.html',
            controller: 'partMatchingCtrl'
        }).state('app.stat_stackOutputStat', { //工件码盘产量统计
            url: '/stackOutputStat',
            templateUrl: 'app/matching/result/partCodingDiskStatistics/index.html',
            controller: 'partCodingDiskStatisticsCtrl'
        }).state('app.combiningPalletResult', { //合盘结果查询
            url: '/combiningPalletResult',
            templateUrl: 'app/matching/result/combiningPalletResult/index.html',
            controller: 'combiningPalletResultCtrl'
        }).state('app.manufactureResult', { //工件生产结果查询
            url: '/manufactureResult',
            templateUrl: 'app/matching/result/manufactureResult/index.html',
            controller: 'manufactureResultCtrl'
        }).state('app.sortingResultParts', { //工件生产数量统计
            url: '/sortingResultParts',
            templateUrl: 'app/matching/result/sortingResultParts/index.html',
            controller: 'sortingResultPartsCtrl'
        }).state('app.load_plates_statistics', { //上料钢板数统计
            url: '/loadPlatesStatistics',
            templateUrl: 'app/extension/synxfj/loadPlatesStatistics/index.html',
            controller: 'loadPlatesStatisticsCtrl'
        }).state('app.oneKeySetPalletStrategy', { //一键设置托盘规则 -- 宁乡专属
            url: '/oneKeySetPalletStrategy',
            templateUrl: 'app/extension/synxfj/oneKeySetPalletStrategy/index.html',
            controller: 'oneKeySetPalletStrategyCtrl'
        }).state('app.visionParams', { //视觉参数
            url: '/visionParams',
            templateUrl: 'app/setting/param/vision/index.html',
            controller: 'visionParamsCtrl'
        }).state('app.partCategory', { //视觉参数
            url: '/partCategories',
            templateUrl: 'app/drawing/partCategory/index.html',
            controller: 'partCategoryCtrl'
        });
    }]);
