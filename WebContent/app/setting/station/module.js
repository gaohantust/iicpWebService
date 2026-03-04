angular.module('app')
    .controller('stationCtrl', ['$rootScope', '$scope', 'commonService', '$compile', '$timeout', '$rootScope', function ($rootScope, $scope, commonService, $compile, $timeout, $rootScope) {
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '22%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '30',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }

        var is_first_flag = true;
        $scope.stationPalletCount = {};
        $scope.queryPalletCount = function () {
            var url = "stations/getStationPalletCount.do"
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.stationPalletCount = data;
            });
        }
        $scope.stations1 = [];
        $scope.stationNo1 = '';

        $scope.reset = function () {
            $scope.stationNo1 = '';
            $scope.standard_status = '';
        }
        $scope.query = function () {
            $scope.queryPalletCount();
            var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/stations";
            var obj = {
                ignoreLoadedError: true,
                status: ($scope.standard_status == '' || $scope.standard_status == undefined ? -3 : $scope.standard_status * 1),
                stationTypeL2: -1
            };
            console.log("url", obj);
            commonService.post(url, obj).success(function (data, status, headers, config) {
                if (data.code != 0) {
                    commonService.showErrorMes(data.message);
                } else {
                    $scope.stations = [];
                    $scope.old_stations = data.data;
                    $scope.has_pallets_stations = []; //是否拥有实物托盘或虚拟托盘
                    for (var i = 0; i < $scope.old_stations.length; i++) {
                        var stationLevel1 = $scope.old_stations[i].stationLevel;
                        var hasPallets = $scope.old_stations[i].hasPallets;
                        var id1 = $scope.old_stations[i].id;
                        /*   if ($scope.old_stations[i].isVirtualSteel) {
                               $scope.old_stations[i].sortingStrategy = $scope.old_stations[i].sortingStrategyOfStackType;
                           }*/
                        if (stationLevel1 != 1) {
                            continue;
                        }

                        if (hasPallets) {
                            var obj = {};
                            obj.level = 1;
                            obj.no = $scope.old_stations[i].stationNo;
                            obj.name = $scope.old_stations[i].stationName;
                            $scope.has_pallets_stations.push(obj)
                        }
                        $scope.old_stations[i].parentStation = {}; // 手动将上级工位对象记录到当前工位中
                        if (is_first_flag)
                            $scope.stations1.push($scope.old_stations[i]);

                        if ($scope.stationNo1 == '' || $scope.stationNo1 == $scope.old_stations[i].stationNo) {
                            $scope.stations.push($scope.old_stations[i]);
                        }

                        for (var j = 0; j < $scope.old_stations.length; j++) {
                            var stationLevel2 = $scope.old_stations[j].stationLevel;
                            var hasPallets2 = $scope.old_stations[j].hasPallets;
                            var id2 = $scope.old_stations[j].id;
                            var parentId2 = $scope.old_stations[j].parentId;
                            if (stationLevel2 != 2 || parentId2 != id1) {
                                continue;
                            }
                            if (hasPallets2) {
                                var obj = {};
                                obj.level = 2;
                                obj.no = $scope.old_stations[j].stationNo;
                                obj.name = $scope.old_stations[i].stationName + "_" + $scope.old_stations[j].stationName;
                                $scope.has_pallets_stations.push(obj)
                            }
                            $scope.old_stations[j].parentStation = $scope.old_stations[i]; // 手动将上级工位对象记录到当前工位中

                            if ($scope.stationNo1 == '' || $scope.stationNo1 == $scope.old_stations[i].stationNo) {
                                $scope.stations.push($scope.old_stations[j]);
                            }

                            for (var k = 0; k < $scope.old_stations.length; k++) {
                                var stationLevel3 = $scope.old_stations[k].stationLevel;
                                var hasPallets3 = $scope.old_stations[k].hasPallets;
                                var parentId3 = $scope.old_stations[k].parentId;
                                if (stationLevel3 != 3 || parentId3 != id2) {
                                    continue;
                                }
                                if (hasPallets3) {
                                    var obj = {};
                                    obj.level = 3;
                                    obj.no = $scope.old_stations[k].stationNo;
                                    obj.name = $scope.old_stations[i].stationName + "_" + $scope.old_stations[j].stationName + "_" + $scope.old_stations[k].stationName;
                                    $scope.has_pallets_stations.push(obj)
                                }
                                $scope.old_stations[k].parentStation = $scope.old_stations[j]; // 手动将上级工位对象记录到当前工位中
                                if ($scope.stationNo1 == '' || $scope.stationNo1 == $scope.old_stations[i].stationNo) {
                                    $scope.stations.push($scope.old_stations[k]);
                                }
                            }
                        }
                    }
                    for (let key in $scope.stationPalletCount) {
                        for (let i = 0; i < $scope.stations.length; i++) {
                            const stationNo = $scope.stations[i].stationNo;
                            if (key == stationNo) {
                                $scope.stations[i].palletCount = $scope.stationPalletCount[key];

                            } else {
                                if (!$scope.stations[i].palletCount) {
                                    $scope.stations[i].palletCount = 0;
                                }
                            }
                        }
                    }


                    $timeout(function () {
                        //是否第一次创建表格
                        if (is_first_flag) {
                            $('table.datatable').datatable($scope.getOptions());
                            is_first_flag = false;
                        } else {
                            $('table.datatable').datatable('load');
                        }
                        //是否显示滚动条
                        if ($scope.stations.length == 0) {
                            $('.datatable>.scroll-wrapper').css('display', 'none');
                        }
                        //编译按钮,否则删除按钮失效
                        $compile($('.controllbtn'))($scope);
                    }, 50, true);
                }
            });
        };
        var store = window.sessionStorage;

        $scope.getDicData = function (id) {
            var url = "stations/getDicData.do";
            commonService.post(url, id).success(function (data, status, headers, config) {
                $scope.station_type_dic = data.station_type;
                $scope.status_dic = data.status;
                $scope.origin_position_dic = data.origin_position;
                $scope.yes_or_no_dic = data.yes_or_no;
                $scope.sorting_strategy_dic = data.sorting_strategy;
                $scope.virtual_pallet_stop_mode_dic = data.virtual_pallet_stop_mode;
                $scope.query();
            });
        };
        $scope.getDicData();


        $scope.edit = function (state, id, stationLevel, stationTypeL1) {
            var url = 'app/setting/station/edit.html';
            var obj = {};
            obj.state = state; // 1 添加 2 编辑 3添加子记录 4仅查看
            obj.id = id;
            obj.stationLevel = stationLevel;
            obj.stationTypeL1 = stationTypeL1;
            commonService.open(url, obj, 'stationEditCtrl', "xlg", $scope.query);
        };

        $scope.remove = function (id) {
            commonService.showConMes("请确保当前工位安全，如在抓件过程中操作会造成硬件损失，确定要手动删除工位吗？", function () {
                var url = "stations/deleteStation.do";
                commonService.post(url, id).success(function (data, status, headers, config) {
                    // $rootScope.refreshCenterDate();
                    $timeout(function () {
                        commonService.showMes("删除成功！");
                        $scope.query();
                    }, 50);
                });
            });
        };

        $scope.changeStatus = function (id, status, parentStatus) {
            parentStatus = parentStatus == "" ? 1 : parentStatus;
            if (status * 1 === 0 && parentStatus * 1 === 0) {
                commonService.showErrorMes("当前工位的上级工位已禁用，请先启用对应上级工位");
                return;
            }
            commonService.showConMes("确定" + (status * 1 === 1 ? "禁用" : "启用") + "该工位吗？", function () {
                var url = "stations/changeStatus/" + status + ".do";
                commonService.post(url, id).success(function (data, status, headers, config) {
                    // $rootScope.refreshCenterDate();
                    $timeout(function () {
                        commonService.showMes("状态修改成功！");
                        $scope.query();
                    }, 50);

                });
            });
        };

        $scope.configPartSizeSucker = function (stationNo, stationName) {
            var url = 'app/setting/station/partSizeSucker.html';
            commonService.open(url, {
                stationNo: stationNo,
                stationName: stationName
            }, 'partSizeSuckerCtrl', "width:95%", '');
        };

        $scope.configPalletPosition = function (station_id, isMatchingCombiningType) {
            var url = 'app/setting/station/palletPosition.html';
            commonService.open(url, {
                station_id: station_id,
                has_pallets_stations: $scope.has_pallets_stations,
                isMatchingCombiningType: isMatchingCombiningType
            }, 'palletPositionsCtrl', "width:85%;", '');
        };
    }]).controller('stationEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$rootScope', '$timeout', function ($scope, commonService, $modalInstance, data, $rootScope, $timeout) {
    $scope.stationNoValueList = [];
    $scope.stationNoValue = "";
    var nameList = [];
    $scope.state = data.state;// 1 添加主 2 编辑主、子 3 添加子 4 查看
    $scope.stationTypeL1 = data.stationTypeL1;

    if ($scope.stationTypeL1 == '1801' || $scope.stationTypeL1 == '1803') { //配盘、合盘没有二级工位，直接挂到配盘或合盘的一级工位下  分拣前钢板打码没有二级工位
        // $scope.stationLevel = data.stationLevel * 1 + 2;
        $scope.stationLevel = data.stationLevel * 1 + 1;
    } else {
        $scope.stationLevel = data.stationLevel * 1 + 1;
    }
    //获取"上级工位"下拉内容
    $scope.getEditParams = function () {
        var url = "stations/getEditParams.do";
        commonService.post(url, $scope.stationLevel).success(function (data, status, headers, config) {
            $scope.station_type_dic = data.station_type;
            $scope.parent_staion_dic = data.parent_staion;
        });
    }

    $scope.clickSelectedOptions = function (station) {
        console.log("station", station)
        var stationNo = station.stationNoValue
        let number = $scope.stationNoValueList.indexOf(stationNo.toString());
        if (number === -1) {
            $scope.stationNoValueList.push(stationNo.toString());
            nameList.push(station.stationName.toString())
        } else {
            let index = nameList.indexOf(station.stationName.toString());
            $scope.stationNoValueList.splice(number, 1);
            nameList.splice(index, 1);
        }
        $scope.stationNoValue = nameList.toString()
    }

    $scope.queryStationList = function (stationNo) {
        var url = "stations/queryStationNosList.do";
        commonService.post(url, stationNo).success(function (data, status, headers, config) {
            $scope.stationNosList = data
            nameList = []
            $scope.stationNosList.map(function (item) {
                if ($scope.stationNoValueList.includes(item.stationNo)) {
                    item.isCheck = true;
                    nameList.push(item.stationName)
                } else {
                    item.isCheck = false;
                }
            })
            $scope.stationNoValue = nameList.toString();
        });
    }
    $scope.getEditParams();
    $scope.checkAuth = function (type) {
        console.log("type", type)
        if (type == 8) {
            var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/permissions";
            console.log("url", url)
            commonService.post(url).success(function (data, status, headers, config) {
                console.log("checkAuth", data)
                if (!data.data.offsetLoad) {
                    commonService.showErrorMes("您没有考虑托盘偏载的分拣码盘的模块权限，不能使用此分拣策略");
                }
            });
        }

    }


    $scope.loadFlag = function (stationNo) {
        console.log("$scope.station", $scope.station);
        console.log("$scope.station.stationLevel", $scope.station.stationLevel);
        console.log("$scope.stationTypeL1", $scope.stationTypeL1);
        console.log("$scope.station.stationType", $scope.station.stationType);
        console.log("$scope.station.isSortingType", $scope.station.isSortingType);
        //基本信息
        $scope.reachPositionFlag = false;
        if ($scope.station.stationLevel == 3) {
            if ($scope.state == 3) {
                var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/station";
                var obj = {ignoreLoadedError: true, stationNo: $scope.station.parentId};
                commonService.post(url, obj).success(function (data, status, headers, config) {
                    if (data.code != 0) {
                        commonService.showErrorMes(data.message);
                    } else {
                        $scope.parent_station = data.data;
                    }
                });
            }
        }

        $scope.getVisionParams = function() {
            commonService.post("params/getParams/vision.do").success(function(data, status, headers, config) {

                $scope.vision_interface_type =null == data?"": data[0].paramValue;

            });
        };
        $scope.getVisionParams();


        $scope.isOtherShow = true
        if ($scope.station.stationLevel === 1) {//控制新增配盘合盘1级工位显示项
            $scope.isMatchingCombiningType = ($scope.station.stationType === '1801' || $scope.station.stationType === '1804');
        }
        if ($scope.station.stationLevel === 2 || $scope.station.stationLevel === 3) {//控制新增配盘合盘2\3级工位显示项
            $scope.isMatchingCombiningType = ($scope.stationTypeL1 === '1801' || $scope.stationTypeL1 === '1804');
            if ($scope.isMatchingCombiningType && $scope.station.stationLevel === 2) {
                $scope.isOtherShow = false
            }
        }
        if ($scope.station.stationType === '1801' || $scope.station.stationType === '1804') {//若为配盘合盘工位则查询可转运列表
            if (stationNo === undefined) {
                $scope.queryStationList("null")
            } else {
                $scope.queryStationList(stationNo)
            }

        }
        //新增时isSortingType从IICP里面拿不到 所以改为验证一级工位是不是自动分拣工位类型
        var station_type1_scope = ['1101', '1102', '1201', '1202', '1203'];
        var station_type3_scope = ['3301', '3401', '3301', '3302', '3303'];
        $scope.reachPositionFlag = $scope.station.stationLevel == 3 && ($scope.station.isVirtualSteel || $scope.station.isSortingType || (station_type1_scope.includes($scope.stationTypeL1) && !station_type3_scope.includes($scope.station.stationType)));
        /*$scope.station.stationType == '3101' || $scope.station.stationType == '3501'
            || $scope.station.stationType == '3502' || $scope.station.stationType == '3503' || $scope.station.stationType == '3504'
            || $scope.station.stationType == '3505' || $scope.station.stationType == '3506';*/
        $scope.originPositionFlag = $scope.station.stationLevel == 1 && ($scope.station.stationType == '1101'
            || $scope.station.stationType == '1102' || $scope.station.stationType == '1201' || $scope.station.stationType == '1202'
            || $scope.station.stationType == '1203' || $scope.station.stationType == '1401' || $scope.station.stationType == '1501'
            || $scope.station.stationType == '1502' || $scope.station.stationType == '1601' || $scope.station.stationType == '1003' || $scope.station.stationType == '1911');
        $scope.manualSortFlag = $scope.station.stationLevel == 1 && $scope.stationTypeL1 == '1301';
        $scope.statusFlag = $scope.station.stationType != '3504' && $scope.station.stationType != '3505' && $scope.station.stationType != '3506';
        $scope.shortNameFlag = $scope.station.stationLevel == 2 || ($scope.station.stationType == '3101' || $scope.station.stationType == '3501'
            || $scope.station.stationType == '3502' || $scope.station.stationType == '3503' || $scope.station.stationType == '3504'
            || $scope.station.stationType == '3505' || $scope.station.stationType == '3506');
        //其他信息
        $scope.screwToleranceFlag = $scope.station.stationType == '3101' || $scope.station.stationType == '3501'
            || $scope.station.stationType == '3502' || $scope.station.stationType == '3503' || $scope.station.stationType == '3504'
            || $scope.station.stationType == '3505' || $scope.station.stationType == '3506';
        $scope.codingPositionFlag = $scope.station.stationType == '1601' || $scope.station.stationType == '1602' || $scope.station.stationType == '1603';

        $scope.visionShareFolderFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1102' || $scope.station.stationType == '1201' || $scope.station.stationType == '1202'
            || $scope.station.stationType == '1203' || $scope.station.stationType == '1401' || $scope.station.stationType == '1501' || $scope.station.stationType == '1502'
            || $scope.station.stationType == '1601' || $scope.station.stationType == '1602' || $scope.station.stationType == '1603' || $scope.station.stationType == '1801' || $scope.station.stationType == '1803'
            || (($scope.stationTypeL1 == '1101' || $scope.stationTypeL1 == '1102' || $scope.stationTypeL1 == '1201' || $scope.stationTypeL1 == '1202' || $scope.stationTypeL1 == '1203' || $scope.stationTypeL1 == '1401' || $scope.stationTypeL1 == '1501' || $scope.stationTypeL1 == '1502')
                && ($scope.station.stationType == '3101' || $scope.station.stationType == '3501' || $scope.station.stationType == '3502' || $scope.station.stationType == '3503')) || ($scope.station.stationLevel == 3 && $scope.stationTypeL1 == '1801');
        $scope.codeContentShareFolderFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1102'
            || $scope.station.stationType == '1201' || $scope.station.stationType == '1202' || $scope.station.stationType == '1203';

        $scope.visionSenderBeanNameFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1102'
            || $scope.station.stationType == '1201' || $scope.station.stationType == '1202' || $scope.station.stationType == '1203'
            || $scope.station.stationType == '1401' || $scope.station.stationType == '1501' || $scope.station.stationType == '1502'
            || $scope.station.stationType == '1603';

        $scope.visionTemplatesShareFoldersFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1201'
            || $scope.station.stationType == '1202' || $scope.station.stationType == '1301' || $scope.station.stationType == '1002'
            || $scope.station.stationType == '1003' || $scope.station.stationType == '1911' || $scope.station.stationType == '3501';
        $scope.isLastStationFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1102'
            || $scope.station.stationType == '1201' || $scope.station.stationType == '1202' || $scope.station.stationType == '1203'
            || $scope.station.stationType == '1301' || $scope.station.stationType == '1501' || $scope.station.stationType == '1502';
        $scope.sortingStrategyFlag = $scope.station.stationLevel == 1 && ($scope.station.stationType == '1101' || $scope.station.stationType == '1102' || $scope.station.stationType == '1201'
            || $scope.station.stationType == '1202' || $scope.station.stationType == '1203' || $scope.station.stationType == '1501');
        $scope.grabPartDistanceFlag = ($scope.stationTypeL1 == '1401' || $scope.stationTypeL1 == '1501'
            || $scope.stationTypeL1 == '1502') && ($scope.station.stationType == '3101' || $scope.station.stationType == '3501'
            || $scope.station.stationType == '3502' || $scope.station.stationType == '3503' || $scope.station.stationType == '3504'
            || $scope.station.stationType == '3505' || $scope.station.stationType == '3506');
        $scope.virtualPalletStopModeFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1102'
            || $scope.station.stationType == '1201' || $scope.station.stationType == '1202' || $scope.station.stationType == '1203' || $scope.station.stationType == '1603' || $scope.station.stationType == '1501' || $scope.station.stationType == '1502';
        $scope.stackStationNoFlag = (($scope.stationTypeL1 == '1101' || $scope.stationTypeL1 == '1201' || $scope.stationTypeL1 == '1202') && ($scope.station.stationType == '3101' || $scope.station.stationType == '3501'
            || $scope.station.stationType == '3502' || $scope.station.stationType == '3503' || $scope.station.stationType == '3504'
            || $scope.station.stationType == '3505' || $scope.station.stationType == '3506')) || $scope.station.stationType == '1301';
        $scope.findPalletScopeFlag = $scope.station.stationType == '1401' && $scope.station.stationLevel == 1 && $scope.station.sortingStrategyOfSortingType < 50;
        //  $scope.secondStringRobotNumsFlag = $scope.station.stationType == '1401' && $scope.station.stationLevel == 1 ;
        $scope.maximumStopDurationFlag = $scope.station.stationType == '2101';
        $scope.putPartDistanceFlag = ($scope.stationTypeL1 == '1101' || $scope.stationTypeL1 == '1102' || $scope.stationTypeL1 == '1201'
            || $scope.stationTypeL1 == '1202' || $scope.stationTypeL1 == '1203') && ($scope.station.stationType == '3101'
            || $scope.station.stationType == '3501' || $scope.station.stationType == '3502' || $scope.station.stationType == '3503'
            || $scope.station.stationType == '3504' || $scope.station.stationType == '3505' || $scope.station.stationType == '3506'
            || $scope.station.stationType == '3301');
        $scope.carryAwayStrategyFlag = ($scope.station.stationType == '1102' || $scope.station.stationType == '1201'
            || $scope.station.stationType == '1203' || $scope.station.stationType == '1401' || $scope.station.stationType == '1501'
            || $scope.station.stationType == '1502') && (!$scope.station.sortingStrategyOfSortingType || $scope.station.sortingStrategyOfSortingType < 50);
        $scope.returnPartInfoTypeFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1102'
            || $scope.station.stationType == '1201' || $scope.station.stationType == '1202' || $scope.station.stationType == '1203'
            || $scope.station.stationType == '1501' || $scope.station.stationType == '1502';
        $scope.codeContentShareFolderFlag2 = $scope.station.stationLevel == 1;
        $scope.polishWaitStationsFlag = ($scope.station.stationType >= '1901' && $scope.station.stationType <= '1999') && $scope.station.stationLevel == 1;
        $scope.polishExcludeStationsFlag = ($scope.station.stationType >= '1901' && $scope.station.stationType <= '1999') && $scope.station.stationLevel == 1;
        $scope.isImmediatePalletFlag = $scope.station.stationType == '1101' || $scope.station.stationType == '1202' || $scope.station.stationType == '1911';
        $scope.skipPartWhenNoPalletFlag = $scope.station.isSortingOrStackType && $scope.station.stationLevel == 1;
        $scope.otherInformationFlag = $scope.station.stationLevel == 1 && $scope.station.stationType == '1911';
        $scope.station3OtherInformationFlag = $scope.station.stationLevel == 3 && $scope.station.stationType == '3101';
    }

    $scope.originPosition = "";
    $scope.iicpVisionShareFolder = "";
    $scope.station = {};
    $scope.getVisionFolder = function () {
        $scope.file_path = $scope.station.visionShareFolder == '' ? $scope.iicpVisionShareFolder : $scope.station.visionShareFolder
    }

    $scope.debugDeviceType1 = 0;
    $scope.debugDeviceType2 = 0;
    $scope.debugDeviceType3 = 0;
    $scope.debugDeviceType4 = 0;
    $scope.debugDeviceType5 = 0;
    $scope.debugDeviceType6 = 0;
    $scope.load = function (id) {
        var url = "stations/get.do";
        commonService.post(url, id).success(function (data, status, headers, config) {
            console.log("加载数据1", data);
            var version = data.version;
            var visionShareFolder = data.visionShareFolder;
            var visionTemplatesShareFolders = data.visionTemplatesShareFolders;
            var codeContentShareFolder = data.codeContentShareFolder;
            var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/station";
            var obj = {stationNo: id, ignoreLoadedError: true,};
            commonService.post(url, obj).success(function (data, status, headers, config) {
                console.log("加载数据2", data);
                $scope.station = data.data;
                $scope.stationLevel = $scope.station.stationLevel;
                $scope.iicpVisionShareFolder = $scope.station.visionShareFolder;
                if ($scope.stationLevel == 3) {
                    var url1 = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/station";
                    var obj1 = {stationNo: $scope.station.stationNoL1, ignoreLoadedError: true,};
                    commonService.post(url1, obj1).success(function (data, status, headers, config) {
                        $scope.station1 = data.data;
                        $scope.iicpVisionShareFolder = $scope.station1.visionShareFolder;
                    });
                }
                /*if ($scope.station.isVirtualSteel) {
                    $scope.station.sortingStrategy = $scope.station.sortingStrategyOfStackType;
                }*/

                // d.页面选中的说明：从数据库获取值后和选项值做“与”运算，如果得到的值与当前选项值相同，则选中该项。
                $scope.debug_device_type = [];
                var debugDeviceType = $scope.station.debugDeviceType;
                $scope.debugDeviceType1 = debugDeviceType & 1;
                if ($scope.debugDeviceType1 != 0) $scope.debug_device_type.push($scope.debugDeviceType1);
                $scope.debugDeviceType2 = debugDeviceType & 2;
                if ($scope.debugDeviceType2 != 0) $scope.debug_device_type.push($scope.debugDeviceType2);
                $scope.debugDeviceType3 = debugDeviceType & 4;
                if ($scope.debugDeviceType3 != 0) $scope.debug_device_type.push($scope.debugDeviceType3);
                $scope.debugDeviceType4 = debugDeviceType & 8;
                if ($scope.debugDeviceType4 != 0) $scope.debug_device_type.push($scope.debugDeviceType4);
                $scope.debugDeviceType5 = debugDeviceType & 16;
                if ($scope.debugDeviceType5 != 0) $scope.debug_device_type.push($scope.debugDeviceType5);
                $scope.debugDeviceType6 = debugDeviceType & 32;
                if ($scope.debugDeviceType6 != 0) $scope.debug_device_type.push($scope.debugDeviceType6);


                let transportStationNos = $scope.station.transportStationNos;
                if ($scope.station && transportStationNos !== null && transportStationNos !== undefined && transportStationNos !== '') {
                    $scope.stationNoValueList = transportStationNos.split(",");
                } else {
                    $scope.stationNoValueList = [];
                }
                $scope.originPosition = $scope.station.originPosition;
                $scope.isMatchingCombiningType = $scope.station.isMatchingCombiningType;
                $scope.station.version = version;
                $scope.station.visionShareFolder = visionShareFolder;
                $scope.station.visionTemplatesShareFolders = visionTemplatesShareFolders;
                $scope.station.codeContentShareFolder = codeContentShareFolder;
                $scope.station.stationType = $scope.station.stationType + "";
                //“视觉报文共享文件夹根目录”只有一级工位维护时需要必填。
                //修改南通bug:12354 只有工位级别为3级时才校验该项
                $scope.visionShareFolderRequired = $scope.station.stationLevel == 3? true : false;
                $scope.loadFlag(id);
                if (!$scope.stackStationNoFlag) {
                    $scope.station.stackStationNo = null;
                }
                // 在“视觉报文共享文件夹根目录”下面添加描述“使用的“视觉报文共享文件夹根目录”为{{file_path}}”。当三级工位维护“视觉报文共享文件夹根目录”时file_path使用三级工位的，
                // 否则使用一级工位的配置。
                $scope.getVisionFolder();
                //将非二级工位界面维护的项置空处理。
                if ($scope.stationLevel == 2) {
                    $scope.station.visionShareFolder = null;
                    $scope.station.visionTemplatesShareFolders = null;
                    $scope.station.codeContentShareFolder = null;
                    $scope.station.visionSenderBeanName = null;
                    $scope.station.sortingStrategy = null;
                    $scope.station.virtualPalletStopMode = null;
                    $scope.station.carryAwayStrategy = null;
                    $scope.station.returnPartInfoType = null;
                    $scope.station.isLastStation = null;
                }
            });
        });

    };

    $scope.initWay = function () {
        if ($scope.state == 2 || $scope.state == 4) {
            $scope.title = $scope.state == 4 ? "查看工位信息" : "修改工位信息"
            $scope.load(data.id);
        } else {
            $scope.title = "新增工位信息"
            $scope.station = {
                minTargetPalletQty: 1,//默认
                minIdlePalletQty: 0//默认
            };
            //状态默认已启用，码盘工位虚拟托盘停靠方式默认固定距离停，是否完工工位默认否。
            $scope.station.status = 1;
            $scope.station.virtualPalletStopMode = 2;
            $scope.station.isLastStation = 0;
            $scope.station.isImmediatePallet = 0;
            $scope.station.stationLevel = $scope.stationLevel;
            if (data.state == 3) {
                $scope.station.parentId = data.id;
                $timeout(function () {
                    //新增二级子工位时
                    if ($scope.stationLevel == 2) {
                        if ($scope.stationTypeL1 == '1301') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '2201') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        } else if ($scope.stationTypeL1 == '1101' || $scope.stationTypeL1 == '1102' || $scope.stationTypeL1 == '1201' || $scope.stationTypeL1 == '1202'
                            || $scope.stationTypeL1 == '1203' || $scope.stationTypeL1 == '1401' || $scope.stationTypeL1 == '1501' || $scope.stationTypeL1 == '1502'
                            || $scope.stationTypeL1 == '1601' || $scope.stationTypeL1 == '1602' || $scope.stationTypeL1 == '1603') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '2101') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        } else if ($scope.stationTypeL1 == '1801') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '2101') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        } else if ($scope.stationTypeL1 == '1803') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '3101' && $scope.station_type_dic[i].code != '3501' && $scope.station_type_dic[i].code != '3502' && $scope.station_type_dic[i].code != '3503' && $scope.station_type_dic[i].code != '3504' && $scope.station_type_dic[i].code != '3505' && $scope.station_type_dic[i].code != '3506') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        }
                        // else if ($scope.stationTypeL1 == '1601' ) {
                        //     for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                        //         if ($scope.station_type_dic[i].code != '3401' ) {
                        //             $scope.station_type_dic.splice(i, 1);
                        //         }
                        //     }
                        // }
                    } else if ($scope.stationLevel == 3) {
                        if ($scope.stationTypeL1 == '1601' || $scope.stationTypeL1 == '1602' || $scope.stationTypeL1 == '1603') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '3401') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        } else if ($scope.stationTypeL1 == '1801') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '3101') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        } else if ($scope.stationTypeL1 == '1803') {
                            for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                if ($scope.station_type_dic[i].code != '3101' && $scope.station_type_dic[i].code != '3501' && $scope.station_type_dic[i].code != '3502' && $scope.station_type_dic[i].code != '3503' && $scope.station_type_dic[i].code != '3504' && $scope.station_type_dic[i].code != '3505' && $scope.station_type_dic[i].code != '3506') {
                                    $scope.station_type_dic.splice(i, 1);
                                }
                            }
                        } else if ($scope.stationTypeL1 == '1101' || $scope.stationTypeL1 == '1102' || $scope.stationTypeL1 == '1201' || $scope.stationTypeL1 == '1202' || $scope.stationTypeL1 == '1203') {
                            var url = "stations/get.do";
                            commonService.post(url, $scope.station.parentId).success(function (data, status, headers, config) {
                                if (data.stationType == 2201) {
                                    for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                        if ($scope.station_type_dic[i].code != '3101' && $scope.station_type_dic[i].code != '3501' && $scope.station_type_dic[i].code != '3502' && $scope.station_type_dic[i].code != '3503' && $scope.station_type_dic[i].code != '3504' && $scope.station_type_dic[i].code != '3505' && $scope.station_type_dic[i].code != '3506' && $scope.station_type_dic[i].code != '3301') {
                                            $scope.station_type_dic.splice(i, 1);
                                        }
                                    }
                                }
                            });
                        } else if ($scope.stationTypeL1 == '1501' || $scope.stationTypeL1 == '1502') {
                            var url = "stations/get.do";
                            commonService.post(url, $scope.station.parentId).success(function (data, status, headers, config) {
                                if (data.stationType == 2101) {
                                    for (var i = $scope.station_type_dic.length - 1; i >= 0; i--) {
                                        if ($scope.station_type_dic[i].code != '3101' && $scope.station_type_dic[i].code != '3501' && $scope.station_type_dic[i].code != '3502' && $scope.station_type_dic[i].code != '3503' && $scope.station_type_dic[i].code != '3504' && $scope.station_type_dic[i].code != '3505' && $scope.station_type_dic[i].code != '3506') {
                                            $scope.station_type_dic.splice(i, 1);
                                        }
                                    }
                                }
                            });
                        }
                    }

                }, 1000);

            }
        }
    };
    $scope.initWay();

    $scope.debug_device_type = [];
    $scope.sub = function (debug_device_type) {
        if ($scope.debug_device_type.indexOf(debug_device_type) === -1) {
            $scope.debug_device_type.push(debug_device_type);
        } else {
            $scope.debug_device_type.splice($scope.debug_device_type.indexOf(debug_device_type), 1);
        }
    }


    $scope.save = function () {
        commonService.showConMes("请确保当前工位安全，如在抓件过程中操作会造成硬件损失，确定要修改工位信息吗？", function () {
            var url = "stations/saveStation.do";

            var newStr = $scope.debug_device_type.join(",");
            let subNewStr = 0;
            //c.保存数据库时该字段说明：如果都没有勾选，则默认为0（无断点方式执行抓取和码放过程）。如果选中了多个选项，将选中项的值相加后存入数据库。
            for (var i = 0; i < $scope.debug_device_type.length; i++) {
                subNewStr = subNewStr + $scope.debug_device_type[i];
            }
            // console.log("newStr",newStr);
            // console.log("subNewStr",subNewStr);

            if ($scope.station.isSupportSourceToTarget === "1") {
                $scope.station.isSupportSourceToTarget = true
            } else if ($scope.station.isSupportSourceToTarget === "0") {
                $scope.station.isSupportSourceToTarget = false
            }
            $scope.station.transportStationNos = $scope.stationNoValueList.toString()
            $scope.station.min_target_pallet_qty = parseInt($scope.station.minTargetPalletQty, 10);
            $scope.station.min_idle_pallet_qty = parseInt($scope.station.minIdlePalletQty, 10);
            if ($scope.station.findPalletScope != 1) {
                $scope.station.normalStackRobotNums = 0;
            }

            $scope.station.debugDeviceType = subNewStr;
            /*var transportStationNos = "";
            $scope.station.transportStationNos = transportStationNos.substring(0,transportStationNos.length-1);
            console.log("transportStationNos",$scope.station.transportStationNos)*/
            commonService.post(url, $scope.station).success(function (data, status, headers, config) {
                if (data.code == 1) {
                    $scope.initWay();
                    commonService.showErrorMes(data.message);
                } else {
                    $timeout(function () {
                        $modalInstance.close(data);
                        commonService.showMes("保存成功");
                    }, 50);
                }


            });
        });
    };
    //三级工位发送文件路径测试通讯
    $scope.testCommunication = function () {
        commonService.showConMes("确定要测试共享目录通讯吗？", function () {
            var url = "stations/testCommunication.do";
            commonService.post(url, $scope.station).success(function (data, status, headers, config) {
                if (data.code == 1) {
                    commonService.showErrorMes(data.message);
                } else {
                    $timeout(function () {
                        commonService.showMes("测试通讯成功");
                    }, 50);
                }
            });
        });
    }
    //测试模板通讯
    $scope.testTempCommunication = function () {
        commonService.showConMes("确定要测试模板共享目录通讯吗？", function () {
            var url = "stations/testTempCommunication.do";
            commonService.post(url, $scope.station).success(function (data, status, headers, config) {
                if (data.code == 1) {
                    commonService.showErrorMes(data.message);
                } else {
                    $timeout(function () {
                        commonService.showMes("测试通讯成功");
                    }, 50);
                }
            });
        });
    }
    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
}]).controller('partSizeSuckerCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.stationNo = data.stationNo;
    $scope.stationName = data.stationName;
    $scope.sizeType = "";
    $scope.defaultStationNo = data.stationNo;
    $scope.defaultSizeType = "";
    $scope.load = function () {
        var url = "stations/getPartConfigSucker.do";
        $scope.dataR = {};
        $scope.dataR.stationNo = $scope.stationNo;
        $scope.dataR.sizeType = $scope.sizeType;
        commonService.post(url, $scope.dataR).success(function (data, status, headers, config) {
            $scope.partSizeTypes = data.partSizeTypes;
            $scope.stations1 = [];
            for (var i = 0; i < data.stations1.length; i++) {
                var isSuckerConfigurable = data.stations1[i].isSuckerConfigurable;
                if (isSuckerConfigurable == true) {
                    $scope.stations1.push(data.stations1[i]);
                }
            }
            console.log("$scope.stations1<>><><><><><>", $scope.stations1)
            $scope.partSizes = data.partSizes;
            $scope.configs = [];//data.configs
            console.log("data.configs====", data.configs)
            if (data.configs.length > 0) {
                for (var j = 0; j < data.configs.length; j++) {
                    $scope.configs.push(data.configs[j]);
                }
                for (var i = 0; i < data.partSizeTypes.length; i++) {
                    var size_type_no_now = data.partSizeTypes[i].size_type_no;
                    const isIncluded = $scope.configs.some(config => config.size_type_no === size_type_no_now);
                    if (!isIncluded) {
                        $scope.configs.push(data.partSizeTypes[i]);
                    }
                }
                if ($scope.sizeType != '') {
                    $scope.filterConfig = [];
                    for (var i = 0; i < $scope.configs.length; i++) {
                        // $scope.configs=$scope.configs.filter(item => item.size_type_no !== $scope.sizeType);
                        if ($scope.sizeType == $scope.configs[i].size_type_no) {
                            $scope.filterConfig.push($scope.configs[i]);
                        }
                    }
                    $scope.configs = $scope.filterConfig;
                }
                $scope.configs = $scope.configs.sort((a, b) => a.size_type_no - b.size_type_no);
                console.log("$scope.configs====", $scope.configs)
            } else {
                for (var i = 0; i < data.partSizeTypes.length; i++) {
                    var size_type_no_now = data.partSizeTypes[i].size_type_no;
                    if ($scope.sizeType != '') {
                        if ($scope.sizeType == size_type_no_now) {
                            $scope.configs.push(data.partSizeTypes[i]);
                        }
                    } else {
                        $scope.configs.push(data.partSizeTypes[i]);
                    }

                }
            }
            console.log("$scope.configs", $scope.configs)

        });
    };
    $scope.load();
    $scope.reset = function () {
        $scope.stationNo = $scope.defaultStationNo;
        $scope.sizeType = $scope.defaultSizeType;

    };
    $scope.save = function () {
        for (var i = 0; i < $scope.configs.length; i++) {
            /** $scope.configs[i].station_no=$scope.stationNo; **/
            if ($scope.configs[i].max_suction_factor > 0) {
                if ($scope.configs[i].sucker_id && $scope.configs[i].min_suction_factor > $scope.configs[i].max_suction_factor) {
                    commonService.showErrorMes("第" + (i + 1) + "行输入的最小吸力系数应小于最大吸力系数");
                    return;
                }
            }

        }
        if ($scope.stationNo == '') {
            commonService.showErrorMes("请选择工位！");
            return;
        }
        commonService.showConMes("请确保当前工位安全，如在抓件过程中操作会造成硬件损失，确定要修改工位信息吗？", function () {
            var url = "stations/savePartConfigSucker/" + $scope.stationNo + ".do";
            commonService.post(url, $scope.configs).success(function (data, status, headers, config) {
                $modalInstance.close(data);
                commonService.showMes("保存成功");
            });
        });
    };

    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
}]).controller('palletPositionsCtrl', ['$rootScope', '$scope', 'commonService', '$modalInstance', 'data', function ($rootScope, $scope, commonService, $modalInstance, data) {
    $scope.is_standby_station = '0';
    //所属工位下拉框选项
    $scope.has_pallets_stations = data.has_pallets_stations;
    //默认所属工位
    $scope.station_id = data.station_id;
    //当前切换显示的工位
    $scope.own_station = $scope.station_id;
    $scope.isMatchingCombiningType = data.isMatchingCombiningType;
    if ($scope.isMatchingCombiningType === 'true') {
        $scope.tfootCount = 15
    } else {
        $scope.tfootCount = 12
    }

    $scope.isAdmin = false;

    var store = window.sessionStorage;
    $scope.isMatchigRole = store.getItem("isMatchigRole");
    var roles = store.getItem("roles");
    if (roles.indexOf("sortingAdmin") !== -1 || roles.indexOf("matchingSupport") !== -1 || roles.indexOf("codingAdmin") !== -1) {
        $scope.isAdmin = true;
    }

    //获取下拉数据
    $scope.getSelectData = function () {
        var url = "stations/getEditSelectData.do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.palletTypes = data.palletTypes;
        });
    };
    $scope.getSelectData();

    $scope.load = function () {
        $scope.sels = [];
        $scope.selsAllAttr = [];
        var url = "stations/getPalletPositions.do";
        var obj = {};
        obj.station_id = $scope.own_station;
        obj.is_standby_station = $scope.is_standby_station;
        obj.pallet_type = $scope.palletType;
        obj.is_sub_pallet = $scope.is_sub_pallet;
        obj.ready_status = $scope.readyStatus;
        obj.pallet_state = $scope.palletState;
        commonService.post(url, obj).success(function (data, status, headers, config) {
            $scope.palletPositions = data.palletPositions;
            $scope.change_pallet_type = data.change_pallet_type;
        });
    };
    $scope.load();

    $scope.reset = function () {
        $scope.own_station = $scope.station_id;
        $scope.is_standby_station = '0';
        $scope.palletType = null;
        $scope.is_sub_pallet = null;
        $scope.readyStatus = null;
        $scope.palletState = null;
        $scope.load();
    }

    $scope.edit = function (state, palletPosition) {
        if ($scope.own_station == 'all' && state == 1) {
            commonService.showErrorMes("请先选择所属工位，再进行添加托盘。");
            return;
        }
        // if (state == 2 && palletPosition.ready_status !== 0) {
        //     commonService.showErrorMes("当前位置已存在托盘，不能进行修改、删除操作。");
        //     return;
        // }
        //修改逻辑只看禁用
        if (state == 2) {
            if (palletPosition.parent_pallet_state !== 0) {
                commonService.showErrorMes("父托盘位置没有禁用，不能进行修改操作。");
                return;
            } else if (palletPosition.pallet_state !== 0) {
                commonService.showErrorMes("当前托盘位置没有禁用，不能进行修改操作。");
                return;
            } else if (palletPosition.pre_qty > 0) {
                commonService.showErrorMes("当前位置托盘已预码放过工件，不能进行修改操作。");
                return;
            }
        }
        var url = 'app/setting/station/palletPositionEdit.html';
        var obj = {};
        obj.state = state; // 1 添加 2 编辑 3添加子记录 4仅查看
        obj.sortNum = 0;
        obj.isMatchingCombiningType = $scope.isMatchingCombiningType;
        if (palletPosition) {
            obj.id = palletPosition.id;
            obj.parent_position_id = palletPosition.parent_position_id;
            obj.sortNum = palletPosition.sort_number;
            obj.pallet_usage = palletPosition.pallet_usage;
        }
        obj.station_id = state == 1 ? $scope.own_station : palletPosition.station_id;
        commonService.open(url, obj, 'palletPositionEditCtrl', "xlg", $scope.load);
    };

    $scope.batchCallEmptyPallet = function () {
        var pallets = []; // 通过验证的
        var data1 = []; // 非真实托盘
        var data2 = []; // 非已启用
        var data3 = []; // 非未就绪
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            var temp = $scope.selsAllAttr[i].pallet_position_no;
            if (!$scope.selsAllAttr[i].is_virtual == 0) {
                data1.push(temp);
            } else if (!$scope.selsAllAttr[i].pallet_state == 1) {
                data2.push(temp);
            } else if (!$scope.selsAllAttr[i].ready_status == 0) {
                data3.push(temp);
            } else {
                pallets.push(temp);
            }
        }
        if (data1.length > 0) {
            commonService.showErrorMes("托盘位置编号" + data1.join("、") + "不是真实托盘，不可进行一键呼叫空托盘操作。")
            return;
        }
        if (data2.length > 0) {
            commonService.showErrorMes("托盘位置编号" + data2.join("、") + "不是已启用托盘，不可进行一键呼叫空托盘操作。")
            return;
        }
        if (data3.length > 0) {
            commonService.showErrorMes("托盘位置编号" + data3.join("、") + "不是未就绪托盘，不可进行一键呼叫空托盘操作。")
            return;
        }
        if (pallets.length == 0) {
            commonService.showErrorMes("请至少选择一条真实的、已启用的、未就绪的托盘记录。")
            return;
        }
        commonService.showConMes("确定要对选中的托盘进行呼叫空托盘操作吗？", function () {
            commonService.post("stations/callEmptyPallet/pallet_positions.do", pallets.join(",")).success(function (data, status, headers, config) {
                if (data == 1) {
                    commonService.showMes("呼叫空托盘成功！");
                    $scope.load();
                } else {
                    commonService.showMes("呼叫空托盘失败！");
                }
            })
        });
    }

    $scope.callEmptyPallet = function (palletPosition) {
        var url = "stations/callEmptyPallet/pallet_positions.do";
        commonService.showConMes("是否呼叫空托盘？", function () {
            commonService.post(url, palletPosition).success(function (data, status, headers, config) {
                if (data == 1) {
                    commonService.showMes("呼叫空托盘成功！");
                    $scope.load();
                } else {
                    commonService.showMes("呼叫空托盘失败！");
                }
            });
        });
    };

    $scope.sels = [];
    $scope.selsAllAttr = [];
    $scope.isSel = function (d) {
        return commonService.isInArray($scope.sels, d.id);
    };
    $scope.addSel = function (d) {
        var isIn = commonService.isInArray($scope.sels, d.id);
        if (isIn) {
            commonService.removeArrayelement($scope.sels, d.id);
            commonService.removeArrayelement($scope.selsAllAttr, d);
        } else {
            $scope.sels.push(d.id);
            $scope.selsAllAttr.push(d);
        }
    };
    $scope.selAll = function (datas) {
        if ($scope.isSelAll(datas)) {
            $scope.sels = [];
            $scope.selsAllAttr = [];
        } else {
            $scope.sels = [];
            for (var i = 0; i < datas.length; i++) {
                if (datas[i].parent_position_id == '') {//子托盘不进行更换、初始化
                    $scope.sels.push(datas[i].id);
                    $scope.selsAllAttr.push(datas[i]);
                }
            }
        }
    };
    $scope.isSelAll = function (datas) {
        if (datas == undefined)
            return false;
        var totel = 0;
        for (var i = 0; i < datas.length; i++) {
            if (datas[i].parent_position_id == '') //子托盘不进行更换、初始化
                totel++;
        }
        if (datas && datas.length > 0) {
            return totel == $scope.sels.length;
        }
        return false;
    };

    //批量更换托盘
    $scope.batchReplacePallet = function () {
        if ($scope.sels.length == 0) {
            commonService.showErrorMes("请选择需要更换的托盘。")
            return;
        }

        var mes = "确定要批量更换选中的托盘吗？";
        var replacePallets = [];
        var unReplacePallets = [];
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            if ($scope.selsAllAttr[i].ready_status === 0 || $scope.selsAllAttr[i].ready_status === 2 || $scope.selsAllAttr[i].ready_status === 3 || $scope.selsAllAttr[i].ready_status === 6) { //|| $scope.selsAllAttr[i].pre_qty === 0
                unReplacePallets.push($scope.selsAllAttr[i].pallet_position_no);
            } else {
                replacePallets.push($scope.selsAllAttr[i].id);
            }
        }
        // 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        if (unReplacePallets.length > 0) {
            if (replacePallets.length != 0)
                mes += "托盘位置编号" + unReplacePallets.join("、") + "不是“已就绪”、“发送更换报文失败”或“需更换”的就绪状态，本次不会替换托盘。"; // 1 4 5
            else {
                commonService.showErrorMes("当前选择的托盘位置没有“已就绪”、“发送更换报文失败”或“需更换”就绪状态的，本次不会替换托盘。");
                return;
            }
        }

        commonService.showConMes(mes, function () {
            commonService.post("stations/changePallet/2.do", replacePallets.join(",")).success(function (data, status, headers, config) {
                $scope.load();
                commonService.showMes("托盘更换命令已发送到中控系统，更换过程需安花费一定时间，请耐心等待。");
            })
        });

    };
    //批量拉走托盘
    $scope.batchDrawAwayPallet = function () {
        if ($scope.sels.length == 0) {
            commonService.showErrorMes("请选择需要拉走的托盘。")
            return;
        }

        var mes = "确定要批量拉走选中的托盘吗？";
        var replacePallets = [];
        var unReplacePallets = [];
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            if ($scope.selsAllAttr[i].ready_status === 0 || $scope.selsAllAttr[i].ready_status === 2 || $scope.selsAllAttr[i].ready_status === 3 || $scope.selsAllAttr[i].ready_status === 6) { //|| $scope.selsAllAttr[i].pre_qty === 0
                unReplacePallets.push($scope.selsAllAttr[i].pallet_position_no);
            } else {
                replacePallets.push($scope.selsAllAttr[i].id);
            }
        }
        // 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        if (unReplacePallets.length > 0) {
            if (replacePallets.length != 0)
                mes += "托盘位置编号" + unReplacePallets.join("、") + "不是“已就绪”、“发送更换报文失败”或“需更换”的就绪状态，本次不会替换托盘。"; // 1 4 5
            else {
                commonService.showErrorMes("当前选择的托盘位置没有“已就绪”、“发送更换报文失败”或“需更换”就绪状态的，本次不会替换托盘。");
                return;
            }
        }

        commonService.showConMes(mes, function () {
            commonService.post("stations/changePallet/8.do", replacePallets.join(",")).success(function (data, status, headers, config) {
                $scope.load();
                commonService.showMes("托盘更换命令已发送到中控系统，更换过程需安花费一定时间，请耐心等待。");
            })
        });

    };

    //批量初始化托盘
    $scope.batchInitPallet = function () {
        if ($scope.sels.length == 0) {
            commonService.showErrorMes("请选择需要初始化的托盘。")
            return;
        }
        var mes = "确定要批量初始化选中的托盘吗？";
        var replacePallets = [];
        var unReplacePallets = [];
        // 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            if ($scope.selsAllAttr[i].ready_status === 2 || $scope.selsAllAttr[i].ready_status === 3 || $scope.selsAllAttr[i].ready_status === 5) {
                unReplacePallets.push($scope.selsAllAttr[i].pallet_position_no);
            } else {
                replacePallets.push($scope.selsAllAttr[i].id);
            }
        }
        //  0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        if (unReplacePallets.length > 0) {
            if (replacePallets.length != 0)
                mes = "托盘位置编号" + unReplacePallets.join("、") + "不是“未就绪”、“已就绪”、“发送更换报文失败”或“需初始化”的就绪状态，本次不会初始化托盘。" // 0,1,4,6
            else {
                commonService.showErrorMes("当前选择托盘的就绪状态不是“未就绪”、“已就绪”、“发送更换报文失败”或“需初始化”，不能初始化托盘！");
                return;
            }
        }
        commonService.showConMes(mes, function () {
            var url = "stations/clearPallet/2.do";
            commonService.post(url, replacePallets.join(",")).success(function (data, status, headers, config) {
                commonService.showMes("初始化成功");
                $scope.load();
            })
        });
    };


    /*//批量禁用
    $scope.batchDisable = function () {
        if ($scope.sels.length == 0) {
            commonService.showErrorMes("请选择需要禁用的托盘。")
            return;
        }
        var mes = "";
        var replacePallets = [];
        var unReplacePallets = [];
        // 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            replacePallets.push($scope.selsAllAttr[i].id);
        }

        var disablePallets = [];
        var unDisablePallets = [];
        var url = "stations/checkingPallet.do";
        commonService.post(url, replacePallets.join(",")).success(function (data, status, headers, config) {
            $scope.disablePallets = data;
            console.log("$scope.disablePallets ==== ", data);

            console.log("$scope.disablePallets ==== ", $scope.disablePallets);
            for (var i = 0; i < $scope.disablePallets.length; i++) {
                if ($scope.disablePallets[i].isDisable) {
                    disablePallets.push($scope.disablePallets[i].pallet_position_id);
                } else {
                    unDisablePallets.push($scope.disablePallets[i].pallet_position_id);
                }
            }
            console.log("disablePallets ==== ", disablePallets);
            console.log("unDisablePallets ==== ", unDisablePallets);
            if (unDisablePallets.length > 0) {
                if (disablePallets.length != 0)
                    mes = "托盘位置编号" + unDisablePallets.join("、") + "不是空托盘，本次不会禁用托盘。" // 0,1,4,6
                else {
                    commonService.showErrorMes("当前选择的托盘位置已被放过件或者预码放过件，不允许禁用。");
                    return;
                }
            } else {
                mes = "确定要批量禁用选中的托盘吗？";
            }

            commonService.showConMes(mes, function () {
                var url = "stations/batchDisable/1.do";
                commonService.post(url, disablePallets.join(",")).success(function (data, status, headers, config) {
                    commonService.showMes("禁用成功");
                    $scope.load();
                })
            });
        })

    };*/

    //批量禁用
    $scope.batchDisable = function () {
        if ($scope.sels.length == 0) {
            commonService.showErrorMes("请选择需要禁用的托盘。")
            return;
        }
        var disabledPallets = [];
        // 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            if ($scope.selsAllAttr[i].pallet_state == 1)
                disabledPallets.push($scope.selsAllAttr[i].id);
        }
        if (disabledPallets.length > 0) {
            var mes = "确定要批量禁用选中的托盘吗";
            commonService.showConMes(mes, function () {
                var url = "stations/batchDisable/1.do";
                commonService.post(url, disabledPallets.join(",")).success(function (data, status, headers, config) {
                    commonService.showMes("禁用成功");
                    $scope.load();
                })
            });
        } else {
            commonService.showMes("当前选中托盘均为已禁用状态。");
        }
    };

    //批量启用
    $scope.batchEnable = function () {
        if ($scope.sels.length == 0) {
            commonService.showErrorMes("请选择需要启用的托盘。")
            return;
        }
        var enabledPallets = [];
        // 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换，6需初始化
        for (var i = 0; i < $scope.selsAllAttr.length; i++) {
            if ($scope.selsAllAttr[i].pallet_state == 0)
                enabledPallets.push($scope.selsAllAttr[i].id);
        }
        if (enabledPallets.length > 0) {
            var mes = "确定要批量启用选中的托盘吗？";
            commonService.showConMes(mes, function () {
                var url = "stations/batchDisable/2.do";
                commonService.post(url, enabledPallets.join(",")).success(function (data, status, headers, config) {
                    commonService.showMes("启用成功");
                    $scope.load();
                })
            });
        } else {
            commonService.showMes("当前选中托盘均为已启用状态。");
        }
    };


    $scope.sharePallet = function (palletPosition) {
        var url = 'app/setting/station/palletPositionShare.html';
        var data = {};
        data.has_pallets_stations = $scope.has_pallets_stations;
        data.own_station = $scope.station_id;
        data.pallet_position_id = palletPosition.id;
        data.pallet_position_state = palletPosition.pallet_state;
        commonService.open(url, data, 'palletPositionShareCtrl', "width:50%;", $scope.load);
    };

    $scope.remove = function (palletPosition) {
        if (palletPosition.ready_status !== 0) {
            commonService.showErrorMes("当前位置已存在托盘，不能进行修改、删除操作。");
            return;
        }

        if ($scope.palletPositions) {
            for (var i = 0; i < $scope.palletPositions.length; i++) {
                var selectPallet = $scope.palletPositions[i];
                if (selectPallet.parent_position_id && selectPallet.parent_position_id == palletPosition.id) {
                    commonService.showErrorMes("当前托盘下还存在子托盘，不允许删除。");
                    return;
                }
            }
        }
        var url = "stations/getStationPalletRelations.do";
        commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
            var stationPalletRelations = data;
            var jsonObject = {
                id: palletPosition.id,
                is_standby_station: palletPosition.is_standby_station,
                isMatchingCombiningType: $scope.isMatchingCombiningType
            }
            if (stationPalletRelations.length > 1) {
                commonService.showConMes("当前托盘为共用托盘，是否确定删除？", function () {
                    var url = "stations/deletePalletPosition/" + $scope.station_id + ".do";
                    commonService.post(url, jsonObject).success(function (data, status, headers, config) {
                        commonService.showMes("删除成功！");
                        $scope.load();
                    });
                });
            } else {
                commonService.showConMes("请确保当前托盘安全，如在抓件过程中操作会造成硬件损失，确定要手动删除托盘吗？", function () {
                    var url = "stations/deletePalletPosition/" + $scope.station_id + ".do";
                    commonService.post(url, jsonObject).success(function (data, status, headers, config) {
                        commonService.showMes("删除成功！");
                        $scope.load();
                    });
                });
            }
        });


    };

    /* $scope.changeStatus = function (palletPosition, status) {
         /!*if (palletPosition.ready_status !== 0) {
             commonService.showErrorMes("当前托盘已就绪，不能进行" + (status == 1 ? "禁用" : "启用"));
             return;
         }*!/
         // commonService.showConMes("当前托盘已" + (status == 0 ? "禁用，" : "启用，") + "是否进行" + (status == 0 ? "启用" : "禁用") + "操作？", function () {
         var disablePallets = [];
         var unDisablePallets = [];
         var url = "stations/checkingPallet.do";
         commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
             $scope.disablePallets = data;
             console.log("$scope.disablePallets ==== ", data);

             console.log("$scope.disablePallets ==== ", $scope.disablePallets);
             for (var i = 0; i < $scope.disablePallets.length; i++) {
                 if ($scope.disablePallets[i].isDisable) {
                     disablePallets.push($scope.disablePallets[i].pallet_position_id);
                 } else {
                     unDisablePallets.push($scope.disablePallets[i].pallet_position_id);
                 }
             }
             console.log("disablePallets ==== ", disablePallets);
             console.log("unDisablePallets ==== ", unDisablePallets);
             if (unDisablePallets.length > 0) {
                 if (disablePallets.length != 0)
                     mes = "托盘位置编号" + unDisablePallets.join("、") + "不是空托盘，本次不会禁用托盘。" // 0,1,4,6
                 else {
                     commonService.showErrorMes("当前选择的托盘位置已被放过件或者预码放过件，不允许禁用。");
                     return;
                 }
             } else {
                 mes = "确定要批量禁用选中的托盘吗？";
             }
             commonService.showConMes("当前托盘已" + (status == 0 ? "禁用，" : "启用，") + "是否进行" + (status == 0 ? "启用" : "禁用") + "操作？", function () {
                 var url = "stations/changePalletPositionStatus/" + palletPosition.pallet_state + ".do";
                 commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
                     commonService.showMes("状态修改成功！");
                     $scope.load();
                 });
             });
         });
     };*/

    $scope.changeStatus = function (palletPosition, status) {
        commonService.showConMes("当前托盘已" + (status == 0 ? "禁用，" : "启用，") + "是否进行" + (status == 0 ? "启用" : "禁用") + "操作？", function () {
            var url = "stations/changePalletPositionStatus/" + palletPosition.pallet_state + ".do";
            commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
                commonService.showMes("状态修改成功！");
                $scope.load();
            });
        });
    };

    $scope.replacePallet = function (palletPosition) {
        /* if (palletPosition.pre_qty == 0) {
             commonService.showErrorMes("当前托盘未码放工件无需更换托盘。");
             return;
         }*/
        var msg = "确定要进行托盘更换操作吗？";
        if ($scope.change_pallet_type == 1) {
            msg = "请一定要先拉走实物托盘。待拉回空托盘后，再点击确认按钮，人工完成更换托盘。确定要人工完成更换托盘吗?";
        }
        commonService.showConMes(msg, function () {
            //0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换（父托盘有多个子托盘时，某一子托盘需要更换但是其它子托盘还未达到更换条件时，设置该子托盘状态为“5需更换”；如果其它子托盘状态已经为“5需更换”则立即更换，设置父托盘状态为“2待更换”），
            // 6需初始化
            if (palletPosition.ready_status !== 1 && palletPosition.ready_status !== 2 && palletPosition.ready_status !== 4 && palletPosition.ready_status !== 5 && palletPosition.ready_status !== 6) {
                commonService.showErrorMes("当前托盘未就绪，不能进行更换托盘。");
                return;
            }
            var url = "stations/changePallet/1.do";
            commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
                $scope.load();
                if ($scope.change_pallet_type == 1) {
                    commonService.showMes("托盘更换命令已发送，更换过程需安花费一定时间，请耐心等待。");
                } else {
                    commonService.showMes("托盘更换命令已发送到中控系统，更换过程需安花费一定时间，请耐心等待。");
                }
            })
        });
    };
    $scope.drawAwayPallet = function (palletPosition) {
        /* if (palletPosition.pre_qty == 0) {
             commonService.showErrorMes("当前托盘未码放工件无需更换托盘。");
             return;
         }*/
        var msg = "确定要进行托盘拉走操作吗？";
        if ($scope.change_pallet_type == 1) {
            msg = "请一定要先拉走实物托盘。待拉回空托盘后，再点击确认按钮，人工完成更换托盘。确定要人工完成拉走托盘吗?";
        }
        commonService.showConMes(msg, function () {
            //0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换（父托盘有多个子托盘时，某一子托盘需要更换但是其它子托盘还未达到更换条件时，设置该子托盘状态为“5需更换”；如果其它子托盘状态已经为“5需更换”则立即更换，设置父托盘状态为“2待更换”），
            // 6需初始化
            if (palletPosition.ready_status !== 1 && palletPosition.ready_status !== 2 && palletPosition.ready_status !== 4 && palletPosition.ready_status !== 5 && palletPosition.ready_status !== 6) {
                commonService.showErrorMes("当前托盘未就绪，不能进行拉走托盘。");
                return;
            }
            var url = "stations/changePallet/7.do";
            commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
                $scope.load();
                if ($scope.change_pallet_type == 1) {
                    commonService.showMes("托盘拉走命令已发送，更换过程需安花费一定时间，请耐心等待。");
                } else {
                    commonService.showMes("托盘拉走命令已发送到中控系统，更换过程需安花费一定时间，请耐心等待。");
                }
            })
        });
    };

    $scope.initPallet = function (palletPosition) {
        commonService.showConMes("请确保当前工位安全，如在抓件过长中操作会造成硬件损失，确定要手动初始化托盘吗？", function () {
            var url = "stations/clearPallet/1.do";
            commonService.post(url, palletPosition.id).success(function (data, status, headers, config) {
                if (data.status == 0) {
                    commonService.showMes("初始化成功");
                } else {
                    if (data.got_nums == 0) {
                        var param = {};
                        param.pallet_position_no = palletPosition.id;
                        param.palletized_qty = data.palletized_qty;
                        param.pallet_no = data.pallet_no;
                        param.pre_qty = data.pre_qty;
                        var url = "app/setting/palletPosition/confirmPalletBox.html";
                        commonService.open(url, param, 'confirmPalletBoxCtrl', 'width:25%;height:25%;max-width:25%;max-height:25%', $scope.load);
                    } else {
                        var param = {};
                        param.pallet_no = data.pallet_no;
                        param.name = "码盘";
                        var url = "app/setting/palletPosition/confirmPalletResult.html";
                        commonService.open(url, param, 'confirmPalletResultCtrl', 'xlg', $scope.load);
                    }

                }

                $scope.load();
            })
        });
    };

    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };

}]).controller('palletPositionEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    console.log("data................", data)
    $scope.state = data.state;// 1 添加主 2 编辑 3 添加子 4仅查看
    $scope.station_id = data.station_id;
    $scope.sortNum = data.sortNum;
    $scope.isMatchingCombiningType = data.isMatchingCombiningType;
    $scope.isAdmin = false;
    var store = window.sessionStorage;
    var roles = store.getItem("roles");
    if (roles.indexOf("sortingAdmin") !== -1 || roles.indexOf("matchingAdmin") !== -1 || roles.indexOf("codingAdmin") !== -1) {
        $scope.isAdmin = true;
    }
    $scope.changePartType = function (put_part_type) {
        if (put_part_type == 1) {
            $scope.palletPosition.sucker_max_height = 0;
        } else if (put_part_type == 2) {
            $scope.palletPosition.sucker_fixed_height = 0;
        } else {
            $scope.palletPosition.sucker_fixed_height = 0;
            $scope.palletPosition.sucker_max_height = 0;
        }

    }
    //判断是否虚拟托盘
    $scope.changePalletType = function () {
        $scope.palletPosition;
        $scope.palletTypes;
        for (let i = 0; i < $scope.palletTypes.length; i++) {
            if ($scope.palletTypes[i].id == $scope.palletPosition.pallet_type_id) {
                $scope.is_virtual = $scope.palletTypes[i].is_virtual;
                console.log("$scope.is_virtual", $scope.is_virtual);
            }
        }
    };


    $scope.load = function (id) {
        var url = "stations/getPalletPosition/" + $scope.sortNum + ".do";
        commonService.post(url, id).success(function (data, status, headers, config) {
            $scope.palletPosition = data;
        });
    };

    $scope.is_virtual = 0;
    $scope.findIsVirtual = function (id) {
        var url = "stations/findIsVirtual.do";
        commonService.post(url, id).success(function (data, status, headers, config) {
            $scope.is_virtual = data;
        });
    };

    $scope.save = function () {

        var edge_reach_left = parseInt($scope.palletPosition.edge_reach_left);
        var edge_reach_right = parseInt($scope.palletPosition.edge_reach_right);
        var edge_reach_top = parseInt($scope.palletPosition.edge_reach_top);
        var edge_reach_bottom = parseInt($scope.palletPosition.edge_reach_bottom);
        var center_reach_left = parseInt($scope.palletPosition.center_reach_left);
        var center_reach_right = parseInt($scope.palletPosition.center_reach_right);
        var center_reach_top = parseInt($scope.palletPosition.center_reach_top);
        var center_reach_bottom = parseInt($scope.palletPosition.center_reach_bottom);
        var photo_point_x1 = parseInt($scope.palletPosition.photo_point_x1);
        var photo_point_x2 = parseInt($scope.palletPosition.photo_point_x2);
        var photo_point_y1 = parseInt($scope.palletPosition.photo_point_y1);
        var photo_point_y2 = parseInt($scope.palletPosition.photo_point_y2);

        if (edge_reach_left != 0 || edge_reach_right != 0) {
            if (edge_reach_right <= edge_reach_left) {
                commonService.showErrorMes("【端拾器边缘可达左侧x坐标】应小于【端拾器边缘可达右侧x坐标】");
                return;
            }
        }
        if (edge_reach_top != 0 || edge_reach_bottom != 0) {
            if (edge_reach_bottom <= edge_reach_top) {
                commonService.showErrorMes("【端拾器边缘可达上方y坐标】应小于【端拾器边缘可达下方y坐标】");
                return;
            }
        }
        if (center_reach_left != 0 || center_reach_right != 0) {
            if (center_reach_right <= center_reach_left) {
                commonService.showErrorMes("【端拾器中心点可达左侧x坐标】应小于【端拾器中心点可达右侧x坐标】");
                return;
            }
        }
        if (center_reach_top != 0 || center_reach_bottom != 0) {
            if (center_reach_bottom <= center_reach_top) {
                commonService.showErrorMes("【端拾器中心点可达上方y坐标】应小于【端拾器中心点可达下方y坐标】");
                return;
            }
        }

        if ($scope.palletPosition.put_part_type == 1) {
            var height = 0;//托盘边框高度
            for (var i = 0; i < $scope.palletTypes.length; i++) {
                if ($scope.palletTypes[i].id == $scope.palletPosition.pallet_type_id) {
                    height = $scope.palletTypes[i].height;
                }
            }
            if ($scope.palletPosition.sucker_fixed_height <= 0 || $scope.palletPosition.sucker_fixed_height <= height) {
                commonService.showErrorMes("端拾器固定释放高度必须大于0且大于托盘边框高度。");
                return;
            }
        }
        //新增托盘，先校验托盘编号是否重复
        var url = "stations/savePalletPosition/" + $scope.station_id + ".do";

        var cls = ['9', '10', '11', '12', '13', '14', '15', '16']; // 定义选择哪些策略时，是否混码设置为否
        if (cls.includes($scope.palletPosition.pallet_strategy + "")) {
            $scope.palletPosition.is_mixed = 1;
        } else {
            $scope.palletPosition.is_mixed = 0;
        }
        $scope.palletPosition.origin_position = 0;
        var param = $scope.palletPosition;
        var is_virtual;
        for (let i = 0; i < $scope.palletTypes.length; i++) {
            if ($scope.palletTypes[i].id == $scope.palletPosition.pallet_type_id) {
                is_virtual = $scope.palletTypes[i].is_virtual;
            }
        }
        if (is_virtual == 1) {
            if (!$scope.isAdmin) {
                commonService.showErrorMes("当前角色无此权限，请使用管理员账号操作")
                return;
            }

        }
        // 当“码盘策略”为“1按型号码垛”、“2单型号平铺码盘”、“3单型号堆垛码盘”、“4按工件流向码盘”、“5 虚拟托盘码盘”时显示并必填，
        // 否则要求数据库中“查找码放位置方式”保存为0。
        if ($scope.palletPosition.find_position_type == undefined || $scope.palletPosition.find_position_type == 0) {
            $scope.palletPosition.find_position_type = 0;
            $scope.palletPosition.area_rows = 0;
            $scope.palletPosition.area_columns = 0;
        }
        if (param.pallet_strategy != '4' && param.pallet_strategy != '11' && param.pallet_strategy != '12') {
            param.part_flow = "";
        }
        // delete param.sucker_height_radio;
        console.log("param", param);
        commonService.post(url, param).success(function (data, status, headers, config) {
            $modalInstance.close(data);
            commonService.showMes("保存成功");
        });
    };

    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
    //新增或者修改子托盘标记位
    $scope.createAndUpdateSubPallet = false;
    console.log("data+++++++++++++++++++++", data);
    if ($scope.state == 2) {
        $scope.palletPositionEditTitle = "修改托盘位置"
        if (data.parent_position_id) {
            $scope.palletPositionEditTitle = "修改子托盘位置"
            $scope.createAndUpdateSubPallet = true;
        }
        $scope.load(data.id);
        $scope.findIsVirtual(data.id);
    } else if ($scope.state == 3) {
        $scope.palletPositionEditTitle = "新增子托盘位置"
        $scope.createAndUpdateSubPallet = true;
        $scope.palletPosition = {};
        $scope.palletPosition.pallet_state = 1;
        $scope.palletPosition.put_in_air = 0;
        $scope.palletPosition.is_mixed = 0;
        $scope.palletPosition.is_lost = 0;
        $scope.palletPosition.sucker_fixed_height = 0;
        $scope.palletPosition.sucker_max_height = 0;
        $scope.palletPosition.sucker_height_radio = 0;
        if (data.state == 3) {
            $scope.palletPosition.parent_position_id = data.id;
        }
    } else if ($scope.state == 4) {
        $scope.palletPositionEditTitle = "查看托盘位置"
        if (data.parent_position_id) {
            $scope.palletPositionEditTitle = "查看子托盘位置"
            $scope.createAndUpdateSubPallet = true;
        }
        $scope.load(data.id);
        $scope.findIsVirtual(data.id);
    } else {
        $scope.palletPositionEditTitle = "新增托盘位置"
        $scope.palletPosition = {};
        $scope.palletPosition.pallet_state = 1;
        $scope.palletPosition.put_in_air = 0;
        $scope.palletPosition.is_mixed = 0;
        $scope.palletPosition.is_lost = 0;
        $scope.palletPosition.sucker_fixed_height = 0;
        $scope.palletPosition.sucker_max_height = 0;
        $scope.palletPosition.sucker_height_radio = 0;
        if (data.state == 3) {
            $scope.palletPosition.parent_position_id = data.id;
        }
    }

    //获取下拉数据
    $scope.getSelectData = function () {
        var url = "stations/getEditSelectData/" + $scope.createAndUpdateSubPallet + ".do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.palletTypes = data.palletTypes;
            $scope.palletPositions = data.palletPositions;
            $scope.processRouteParams = data.processRouteParams;
        });
    };
    $scope.getSelectData();

    $scope.changeSuckerHeightRadio = function () {
        if ($scope.palletPosition.sucker_height_radio == 1) {
            $scope.palletPosition.sucker_max_height = "";
            $scope.palletPosition.sucker_fixed_height = 0;
        } else if ($scope.palletPosition.sucker_height_radio == 0) {
            $scope.palletPosition.sucker_fixed_height = "";
            $scope.palletPosition.sucker_max_height = 0;
        }
    }


    $scope.changePutInAir = function () {
        if ($scope.palletPosition.put_in_air == 0) {
            $scope.palletPosition.sucker_fixed_height = 0;
            $scope.palletPosition.sucker_max_height = 0;
        } else {
            if ($scope.palletPosition.sucker_max_height > 0) {
                $scope.palletPosition.sucker_height_radio = 1
            } else {
                $scope.palletPosition.sucker_height_radio = 0
                $scope.palletPosition.sucker_fixed_height = "";
            }
        }
    }


}]).controller('palletPositionShareCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {

    //所属工位下拉框选项
    $scope.has_pallets_stations = data.has_pallets_stations;
    for (var i = $scope.has_pallets_stations.length - 1; i >= 0; i--) {
        if ($scope.has_pallets_stations[i].level != 3)
            $scope.has_pallets_stations.splice(i, 1);
    }
    //默认所属工位
    $scope.station_id = data.own_station;
    //要共享的托盘位置
    $scope.pallet_position_id = data.pallet_position_id;
    //托盘位置状态
    $scope.pallet_position_state = data.pallet_position_state;

    $scope.optionList = []; //先定义一个空数组

    $scope.load = function () {
        var url = "stations/getShareData.do";
        commonService.post(url, $scope.pallet_position_id).success(function (data, status, headers, config) { //id,station_id,is_standby_station
            $scope.optionList = data.palletPositions;
            $scope.pallets = data.pallets;
        });
    };
    $scope.load();

    $scope.changeCheckboxs = function (t) {
        if (t.sel == 1) {
            t.sel = 0;
        } else {
            t.sel = 1;
        }
    };

    $scope.isExist = function (equ, index) {
        var flag = false;
        for (var i = 0; i < $scope.optionList.length; i++) {
            if (equ.station_id == $scope.optionList[i].station_id && index !== i) {
                flag = true;
                break;
            }
        }
        if (flag) {
            equ.station_id = '';
            commonService.showErrorMes("所属工位已存在，请重新选择。");
        }
    }

    //添加项
    $scope.addOption = function () {
        $scope.optionList.push({
            type: $scope.config_type,
            station_name: '',
            subList: angular.copy($scope.pallets),
            sel: 0
        });
    }

    // 删除项
    $scope.delOption = function (index, id) {
        if ($scope.optionList.length == 1) {
            commonService.showErrorMes("当前托盘位置仅关联一个三级工位，不能继续删除。")
        } else {
            commonService.showConMes("确定删除吗？", function () {
                $scope.optionList.splice(index, 1);
                $scope.$apply();
                commonService.showMes("删除成功");
            });
        }


    }
    // 上移
    $scope.moveUp = function (index) {
        var tmp = angular.copy($scope.optionList[index - 1]);
        if (index == 0) {
            commonService.showMes('已经到最顶行，不能移动！');
            return;
        }
        $scope.optionList[index - 1] = $scope.optionList[index];
        $scope.optionList[index] = tmp;
    }
    // 下移
    $scope.moveDown = function (index) {
        var tmp = angular.copy($scope.optionList[index + 1]);
        if (index == $scope.optionList.length - 1) {
            commonService.showMes('已经到最底行，不能移动！');
            return;
        }
        $scope.optionList[index + 1] = $scope.optionList[index];
        $scope.optionList[index] = tmp;
    }

    $scope.save = function () {
        var url = "stations/savePalletPositionShare/" + $scope.pallet_position_id + "/" + $scope.pallet_position_state + ".do";
        commonService.post(url, $scope.optionList).success(function (data, status, headers, config) {
            $modalInstance.close(data);
            commonService.showMes("保存成功");
        });
    };

    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
}]).controller('mainPageController', ['$rootScope', '$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', '$state', '$interval', '$filter', '$window', function ($rootScope, $scope, commonService, $timeout, $stateParams, $rootScope, $compile, $state, $interval, $filter, $window) {
    //产线图预览功能
    $scope.prod_line_image_width = 0;
    $scope.prod_line_image_height = 0;
    $scope.changeDivHeight = function () {
        var clientWidth = document.documentElement.clientWidth - 240;//获取页面可见高度
        var clientHeight = document.documentElement.clientHeight - 128;//获取页面可见高度*/
        var rateWidth = clientWidth / $scope.prod_line_image_width;
        var rateHeight = clientHeight / $scope.prod_line_image_height;
        var imageWidth = $scope.prod_line_image_width * rateHeight;
        var imageHeight = $scope.prod_line_image_height * rateWidth;
        $("#prod_line_image").css({
            'max-width': imageWidth > clientWidth ? clientWidth : imageWidth,
            'max-height': imageHeight > clientHeight ? clientHeight : imageHeight
        });
    }

    $scope.showProdLineImage = true;
    $scope.getProdLineImage = function () {
        commonService.post("getProdLineImage.do").success(function (data, status, headers, config) {
            if (data) {
                //产线图预览功能
                $scope.changeDivHeight();
                commonService.showBigPic("prod_line_image", "getProdLineImage.do?" + new Date().getTime());
            } else {
                $scope.showProdLineImage = false;
            }
        })
    }
    //获取停靠位 （机器人码盘和异常件工位暂不显示）
    $scope.refresh = function () {
        commonService.post("getTabData.do").success(function (data, status, headers, config) {
            $scope.prod_line_image_width = data.width;
            $scope.prod_line_image_height = data.height;
            $scope.getProdLineImage();
            let arr = convertKeysToUnderscore(data.secondStations);
            /* console.log("转换前", data);
             console.log("转换后", arr);*/

            for (var i = 0; i < arr.length; i++) {
                var resultElement = arr[i].station_type;
                //首页显示一级工位白名单
                // 机器人分拣：1101、1102、
                // 桁架分拣：1201、1202、1203、
                // 人工分拣：1301、
                // 桁架码盘：1501、
                // 打码：1601、1603、
                // 配盘合盘：1801、1802、1803、
                // 人工配盘合盘：1804、1805、1806、
                // 工件打磨：1901、1902
                let resultElements = [1101, 1102, 1201, 1202, 1203, 1301, 1501, 1601, 1603, 1801, 1802, 1803, 1804, 1805, 1806, 1901, 1902, 1911];
                if (!resultElements.includes(resultElement)) {
                    // 找到要移除的项，从数组中移除
                    arr.splice(i, 1);
                    i--; // 注意这里需要将 i 减一，因为数组长度已经减小了
                }
            }
            $scope.stationL1s = arr;
        });
    }
    $scope.refresh();

    function convertKeysToUnderscore(data) {
        if (typeof data !== 'object' || data === null) {
            return data;
        }

        if (Array.isArray(data)) {
            return data.map(convertKeysToUnderscore);
        }

        var result = {};
        for (var key in data) {
            if (data.hasOwnProperty(key)) {
                var convertedKey = key.replace(/([A-Z])/g, '_$1').toLowerCase();
                result[convertedKey] = convertKeysToUnderscore(data[key]);
            }
        }
        return result;
    }

    $timeout(function () {
        if (!$scope.showProdLineImage) {
            if ($scope.stationL1s.length > 0) {
                $('#tabId li:eq(0) a').click();
            }
        }
    }, 500);

    function addSendcondsToDate(date, sendconds) {
        return new Date(date.getTime() + sendconds * 1000);
    }

    var store = window.sessionStorage;
    var issue_time_old = null;
    $scope.queryLogs = function () {
        var now = new Date();
        var issue_time = "";
        if (issue_time_old == null) {
            issue_time = addSendcondsToDate(now, -600).format("yyyy-MM-dd hh:mm:ss.SSS");
        } else {
            var issue_time_date = new Date(issue_time_old);
            issue_time = addSendcondsToDate(issue_time_date, 1).format("yyyy-MM-dd hh:mm:ss.SSS");
        }
        var end_time = addSendcondsToDate(now, 900).format("yyyy-MM-dd hh:mm:ss.SSS");
        var dataMap = {
            beginTime: issue_time,
            endTime: end_time,
            stationNo: $scope.stationL1.station_no,
            level: 2,
            msgKeyword: '从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】',
            maxRows: null
        };
        $.ajax({
            url: store.getItem("monitor_center_url") + '/iicp/devicePanel/iicplog/getStationLogs',
            data: JSON.stringify(dataMap),
            type: 'post',
            dataType: 'json',
            global: false,
            timeout: 2000,
            success: function (data) {
                var logs = data.data;
                if (logs && logs.length > 0) {
                    var lastLog = logs[logs.length - 1];
                    if (lastLog.msg.indexOf("打磨状态为成功") != -1 || lastLog.msg.indexOf("手动删除任务") != -1) {
                        $scope.error_str = "";
                        $scope.info_str = lastLog.msg;
                    } else {
                        $scope.info_str = "";
                        $scope.error_str = lastLog.msg;
                    }
                    issue_time_old = new Date(lastLog.time).format("yyyy-MM-dd hh:mm:ss.SSS");
                }
            }
        })
    }

    //当前执行中的批次号
    $scope.current_batch_0 = "";
    //当前选中的批次号
    $scope.current_batch = "";

    var isloadTiming = true;
    var intervalPromise2 = "";
    var intervalPromiseTab = null;
    //切换Tab页
    $scope.changeTab = function (stationL1) {
        //   console.log("切换Tab页",stationL1)
        if (stationL1 == undefined) { // 切换到首页
            $scope.stationL1 = {};
            $scope.stationL1.station_type = "shouye"
            return;
        }
        $scope.stationL1 = stationL1;
        //   console.log("$scope.stationL1", $scope.stationL1);
        if ($scope.stationL1.station_type == 1801) {
            $scope.queryStationName(stationL1.station_no)//传入一级工位编号
        }
        $scope.station_no = $scope.stationL1.station_no;//一级工位信息
        $scope.sub_station_list = $scope.stationL1.sub_station_list;
        $scope.stationL2 = {};
        $scope.selectStationNo = {};
        if ($scope.sub_station_list.length > 0) {
            $scope.stationL2 = $scope.sub_station_list[0];
            $scope.selectStationNo.station_no = $scope.stationL2.station_no;
            $scope.changeOption();
        }
        if ($scope.stationL1.station_type >= 1901 && $scope.stationL1.station_type < 1999) {
            issue_time_old = null;
            $scope.polishers = [];
            $scope.polisher_select_value1 = "";
            $scope.polisher_select_value2 = "";
            $scope.polisher_select_obj = {};
            $scope.max_part_templates = 0;
            $scope.warn_str = "";
            $scope.warn_str1 = "";
            $scope.warn_str2 = "";
            $scope.error_str = "";
            $scope.info_str = "";
            commonService.post("polisher/getPolishers/" + ($scope.stationL1.station_type == 1901 ? 1 : 2) + ".do", $scope.station_no).success(function (data, status, headers, config) {
                $scope.polishers = data;
                console.log("$scope.polishers", $scope.polishers);
                console.log("$scope.polisher_select_obj", $scope.polisher_select_obj);
                if ($scope.polishers && $scope.polishers.length > 0) {
                    $scope.polisher_select_obj = $scope.polishers[0];
                    // $scope.polisher_select_value1 = $scope.polisher_select_obj.id;
                    // $scope.polisher_select_value2 = $scope.polisher_select_obj.id;
                    // $scope.warn_str1 = $scope.polisher_select_obj.warn_str;
                    // $scope.warn_str2 = $scope.polisher_select_obj.warn_str;
                    // $scope.warn_str = $scope.warn_str1;
                    $scope.max_part_templates = $scope.polisher_select_obj.max_part_templates;
                } else {
                    $scope.info_str = "没有可用磨具或该工位可用的所有模具都禁用";
                }
            });
            $scope.load();//传入一级工位编号
            if (isloadTiming) {
                intervalPromise2 = $interval($scope.queryLogs, 3000);
                // 当控制器销毁时（如路由切换或视图卸载），取消定时器以防止内存泄漏
                $scope.$on('$destroy', function () {
                    $interval.cancel(intervalPromise2);
                });
            }
            isloadTiming = false;
        } else {
            if (intervalPromiseTab == null) {
                //  console.log("主页定时刷新任务未创建，创建任务!!!")
                intervalPromiseTab = $interval($scope.changeOption, 15000);
                $scope.$on('$destroy', function () {
                    $interval.cancel(intervalPromiseTab);
                });
            } else {
                //  console.log("主页定时刷新任务已创建，删掉重新创建任务!!!")
                $interval.cancel(intervalPromiseTab);
                intervalPromiseTab = $interval($scope.changeOption, 15000);
                $scope.$on('$destroy', function () {
                    $interval.cancel(intervalPromiseTab);
                });
            }
        }
    };

    $scope.warn_str1 = "";
    $scope.warn_str2 = "";
    //切换磨具时调用的方法
    $scope.changePolisher1 = function (id) {
        $scope.warn_str1 = "";

        var value = {};
        value.polisher_select_value1 = $scope.polisher_select_value1;
        value.polisher_select_value2 = $scope.polisher_select_value2;
        value.station_no = $scope.station_no;

        var url = "polisher/saveRedisData.do";
        commonService.post(url, value).success(function (data, status, headers, config) {

        });

        if ($scope.polisher_select_value1 == "" || $scope.polisher_select_value1 == undefined) {
            console.log("111111111111");
            console.log("$scope.warn_str2;", $scope.warn_str2);
            $scope.warn_str = $scope.warn_str2;
        }

        for (var i = 0; i < $scope.polishers.length; i++) {
            if ($scope.polisher_select_value1 == $scope.polishers[i].id) {
                $scope.polisher_select_obj = angular.copy($scope.polishers[i]);

                if (undefined != $scope.warn_str && $scope.warn_str.indexOf($scope.polisher_select_obj.warn_str) != -1) {
                    $scope.warn_str1 = $scope.warn_str2;
                    $scope.warn_str = $scope.warn_str2;
                }
                if (undefined == $scope.warn_str || $scope.warn_str.indexOf($scope.polisher_select_obj.warn_str) == -1) {
                    $scope.warn_str1 = $scope.polisher_select_obj.warn_str == undefined ? "" : $scope.polisher_select_obj.warn_str;
                    $scope.warn_str = $scope.warn_str1 + ($scope.warn_str2 == undefined ? "" : $scope.warn_str2);
                }
                $scope.max_part_templates = $scope.polisher_select_obj.max_part_templates;
                break;
            }
        }
    }
    $scope.changePolisher2 = function (id) {
        $scope.warn_str2 = "";

        var value = {};
        value.polisher_select_value1 = $scope.polisher_select_value1;
        value.polisher_select_value2 = $scope.polisher_select_value2;
        value.station_no = $scope.station_no;
        var url = "polisher/saveRedisData.do";
        commonService.post(url, value).success(function (data, status, headers, config) {

        });
        if ($scope.polisher_select_value2 == "" || $scope.polisher_select_value2 == undefined) {
            console.log("222222222222");
            console.log("$scope.warn_str1;", $scope.warn_str1);
            $scope.warn_str = $scope.warn_str1;
        }
        for (var i = 0; i < $scope.polishers.length; i++) {
            if ($scope.polisher_select_value2 == $scope.polishers[i].id) {
                if (undefined != $scope.warn_str && $scope.warn_str.indexOf($scope.polisher_select_obj.warn_str) != -1) {
                    $scope.warn_str2 = $scope.warn_str1;
                    $scope.warn_str = $scope.warn_str1;
                }
                $scope.polisher_select_obj = angular.copy($scope.polishers[i]);
                if (undefined == $scope.warn_str || $scope.warn_str.indexOf($scope.polisher_select_obj.warn_str) == -1) {
                    $scope.warn_str2 = $scope.polisher_select_obj.warn_str == undefined ? "" : $scope.polisher_select_obj.warn_str;
                    $scope.warn_str = ($scope.warn_str1 == undefined ? "" : $scope.warn_str1) + $scope.warn_str2;
                }
                $scope.max_part_templates = $scope.polisher_select_obj.max_part_templates;
                break;
            }
        }
    }

    //边缘打磨 开始打磨调用的方法
    $scope.startPolish1 = function () {
        if ($scope.polisher_select_value1 == "" && $scope.polisher_select_value2 == "") {
            commonService.showErrorMes("请先选择磨具");
            retrun;
        }
        if ($scope.part_templates.length == 0) {
            commonService.showErrorMes("请先推送模板，再点击开始打磨");
            retrun;
        }
        var lastUpdateTime = $scope.polisher_select_obj.last_update_time;
        var lastPushTime = window.sessionStorage.getItem("lastPushTime" + $scope.station_no);
        var lastPushTimeNew = lastUpdateTime > lastPushTime || lastPushTime == null ? lastUpdateTime : lastPushTime;//上次推送工件模板时间
        var now = $filter('date')(new Date(), 'yyyy-MM-dd');
        /* console.log("lastUpdateTime",lastUpdateTime);
         console.log("lastPushTime",lastPushTime);
         console.log("lastPushTimeNew",lastPushTimeNew);
         console.log("now",now);*/
        commonService.showConMes((lastPushTimeNew != now ? "今天还未更新工件匹配模板。单击“确认”按钮，不更新工件匹配模板，继续打磨工件。 单击“取消”按钮，取消打磨工件。" : "")
            + "您确定继续打磨工件吗？", function () {
            $scope.error_str = "";
            $scope.info_str = "";
            $interval.cancel(intervalPromise2);
            $scope.$apply();
            if ($scope.polisher_select_obj.vision_dir == "") {
                commonService.showErrorMes("该磨具未配置当前工位的视觉工控机报文目录");
                return;
            }
            var param = {};
            param.stationNo1 = $scope.station_no;
            // param.polisher_no = $scope.polisher_select_obj.polisher_no;
            param.polisher_no1 = $scope.polisher_select_value1;
            param.polisher_no2 = $scope.polisher_select_value2;
            param.vision_dir = $scope.polisher_select_obj.vision_dir;
            /*param.polisher_length = $scope.polisher_select_obj.polisher_length;
            param.polisher_width = $scope.polisher_select_obj.polisher_width;*/
            commonService.post("polish/partPolishTemplate/startPolish.do", param).success(function (data, status, headers, config) {
                if (data.code == 0) {
                    $scope.info_str = data.message;
                } else {
                    $scope.error_str = data.message;
                }
                window.sessionStorage.setItem("lastPushTime" + $scope.station_no, now);
                $rootScope.loading = false;
                var timeoutPromise = $timeout(function () {
                    intervalPromise2 = $interval($scope.queryLogs, 3000);
                    $scope.$on('$destroy', function () {
                        $interval.cancel(intervalPromise2);
                    });
                }, 10000);
                $scope.$on('$destroy', function () {
                    $timeout.cancel(timeoutPromise);
                });

            });

        });
    }

    //工件上表面打磨 开始打磨调用的方法
    $scope.startPolish2 = function () {
        if ($scope.polisher_select_value1 == "" && $scope.polisher_select_value2 == "") {
            commonService.showErrorMes("请先选择磨具!");
            return;
        }
        if ($scope.part_thickness == undefined || $scope.part_thickness == "") {
            commonService.showErrorMes("请先填写工件厚度!");
            return;
        }
        if ($scope.part_thickness * 1 > 100 || $scope.part_thickness * 1 < 0) {
            commonService.showErrorMes("工件厚度的数值范围为0到100之间的数字!");
            $scope.part_thickness = "";
            return;
        }
        commonService.showConMes("您确定继续打磨工件吗？", function () {
            $scope.error_str = "";
            $scope.info_str = "";
            $interval.cancel(intervalPromise2);
            $scope.$apply();
            if ($scope.polisher_select_obj.vision_dir == "") {
                commonService.showErrorMes("该磨具未配置当前工位的视觉工控机报文目录");
                return;
            }
            var param = {};
            param.stationNo1 = $scope.station_no;
            param.polisher_no = $scope.polisher_select_obj.polisher_no;
            param.vision_dir = $scope.polisher_select_obj.vision_dir;
            param.part_thickness = $scope.part_thickness;
            param.polisher_length = $scope.polisher_select_obj.polisher_length;
            param.polisher_width = $scope.polisher_select_obj.polisher_width;
            commonService.post("polish/partPolishTemplate/startPolish.do", param).success(function (data, status, headers, config) {
                if (data.code == 0) {
                    $scope.info_str = data.message;
                } else {
                    $scope.error_str = data.message;
                }
                var timeoutPromise = $timeout(function () {
                    intervalPromise2 = $interval($scope.queryLogs, 3000);
                    $scope.$on('$destroy', function () {
                        $interval.cancel(intervalPromise2);
                    });
                }, 10000);
                $scope.$on('$destroy', function () {
                    $timeout.cancel(timeoutPromise);
                });

            });

        });
    }

    $scope.polishPartThicknessBlur = function () {
        if ($scope.part_thickness) {
            var reg = /^[0-9]*$/;
            if (!reg.test($scope.part_thickness)) {
                commonService.showErrorMes("工件厚度不合法，请重新输入");
                $scope.part_thickness = "";
                return;
            } else if ($scope.part_thickness <= 0 || $scope.part_thickness >= 100) {
                commonService.showErrorMes("工件厚度不合法，请重新输入");
                $scope.part_thickness = "";
                return;
            }

            var param = {};
            param.stationNo1 = $scope.station_no;
            param.partThickness = $scope.part_thickness;
            commonService.post("polisher/savePartThickness.do", param).success(function (data, status, headers, config) {
            });
        }
    }
    $scope.polishPartThicknessChange = function () {
        if ($scope.part_thickness) {
            var reg = /^[0-9]*$/;
            if (!reg.test($scope.part_thickness)) {
                commonService.showErrorMes("工件厚度不合法，请重新输入");
                $scope.part_thickness = "";
                return;
            }
            if ($scope.part_thickness <= 0 || $scope.part_thickness >= 100) {
                commonService.showErrorMes("工件厚度不合法，请重新输入");
                $scope.part_thickness = "";
                return;
            }
        }
    }


    /*  工件匹配模版 开始*/
    $scope.part_templates = [];
    //查询
    $scope.partTemplatesQuery1 = function () {
        var url = "stationPartTemplateRealtimes/getPartTemplates.do";
        var param = {};
        param.station_no_l1 = $scope.station_no;
        param.part_model = $scope.part_model1;
        commonService.post(url, param).success(function (data, status, headers, config) {
            $scope.part_templates = data;
            $timeout(function () {
                for (var i = 0; i < $scope.part_templates.length; i++) {
                    // commonService.showBigPic("standard_part_tab" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now());
                    const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now();
                    const safeUrl = url.replace(/#/g, '%23');
                    commonService.showBigPic("standard_part_tab" + i, safeUrl);
                }
            }, 200);
        });
    }
    //1911查询
    $scope.newPartTemplatesQuery1 = function () {
        var url = "stationPartTemplateRealtimes/getPartTemplates.do";
        var param = {};
        param.station_no_l1 = $scope.station_no;
        param.part_model = $scope.part_model1;
        commonService.post(url, param).success(function (data, status, headers, config) {
            $scope.part_templates = data;
            $timeout(function () {
                for (var i = 0; i < $scope.part_templates.length; i++) {
                    // commonService.showBigPic("standard_part_tab1911" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now());
                    const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now();
                    const safeUrl = url.replace(/#/g, '%23');
                    commonService.showBigPic("standard_part_tab1911" + i, safeUrl);
                }
            }, 200);
        });
    }
    //重置
    $scope.partTemplatesReset1 = function () {
        $scope.part_model1 = null;
        $scope.partTemplatesQuery1();
        $scope.newPartTemplatesQuery1();
    }
    //切换全选
    $scope.changeSelected1 = function (n) {
        if ($scope.part_templates[n].selected == -1)
            $scope.part_templates[n].selected = 1;
        else
            $scope.part_templates[n].selected = -1;
    }
    //全选
    $scope.selectAll1 = function () {
        for (var i = 0; i < $scope.part_templates.length; i++) {
            $scope.part_templates[i].selected = 1;
        }
    }
    //全不选
    $scope.unSelectAll1 = function () {
        for (var i = 0; i < $scope.part_templates.length; i++) {
            $scope.part_templates[i].selected = -1;
        }
    }
    //删除模板（单个）
    $scope.removeTemplate = function (part_template) {
        commonService.showConMes("确定要删除工件模板吗？", function () {
            var url = "polish/partPolishTemplate/deletePartTemplate/single.do";
            var templates = [];
            templates.push(part_template.part_model);
            var param = {};
            param.stationNo1 = $scope.station_no;
            param.partModels = templates.join(",");
            param.polisherNo = $scope.polisher_select_obj.polisher_no;
            commonService.post(url, param).success(function (data, status, headers, config) {
                $scope.load();
                commonService.showMes("删除模板成功");
            });
        });
    }
    //批量删除
    $scope.batchRemoveTemplate = function () {
        var templates = [];
        for (var i = 0; i < $scope.part_templates.length; i++) {
            if ($scope.part_templates[i].selected == 1) {
                templates.push($scope.part_templates[i].part_model);
            }
        }
        if (templates.length == 0) {
            commonService.showErrorMes("请选择工件模板");
            return;
        }
        var param = {};
        param.stationNo1 = $scope.station_no;
        param.partModels = templates.join(",");
        param.polisherNo = $scope.polisher_select_obj.polisher_no;
        commonService.showConMes("确定要删除工件模板吗？", function () {
            var url = "polish/partPolishTemplate/deletePartTemplate/batch.do";
            commonService.post(url, param).success(function (data, status, headers, config) {
                $scope.load();
                commonService.showMes("删除模板成功");
            });
        });
    }
    /*  工件匹配模版 结束*/

    /* 未生成模版的工件 开始*/
    $scope.un_part_templates = [];
    //查询
    $scope.partTemplatesQuery2 = function () {
        var url = "stationPartTemplateRealtimes/getUnParts.do";
        var param = {};
        param.station_no_l1 = $scope.station_no;
        param.part_model = $scope.part_model2;
        commonService.post(url, param).success(function (data, status, headers, config) {
            $scope.un_part_templates = data;
            $timeout(function () { //window.sessionStorage.getItem("monitor_center_url")+
                for (var i = 0; i < $scope.un_part_templates.length; i++) {
                    // commonService.showBigPic("un_standard_part_tab" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now());
                    const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now();
                    const safeUrl = url.replace(/#/g, '%23');
                    commonService.showBigPic("un_standard_part_tab" + i, safeUrl);
                }
            }, 200);
        });
    }
    //1911查询
    $scope.newPartTemplatesQuery2 = function () {
        var url = "stationPartTemplateRealtimes/getUnParts.do";
        var param = {};
        param.station_no_l1 = $scope.station_no;
        param.part_model = $scope.part_model2;
        commonService.post(url, param).success(function (data, status, headers, config) {
            $scope.un_part_templates = data;
            $timeout(function () { //window.sessionStorage.getItem("monitor_center_url")+
                for (var i = 0; i < $scope.un_part_templates.length; i++) {
                    // commonService.showBigPic("un_standard_part_tab1911" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now());
                    const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now();
                    const safeUrl = url.replace(/#/g, '%23');
                    commonService.showBigPic("un_standard_part_tab1911" + i, safeUrl);
                }
            }, 200);
        });
    }
    //重置
    $scope.partTemplatesReset2 = function () {
        $scope.part_model2 = null;
        $scope.partTemplatesQuery2();
        $scope.newPartTemplatesQuery2();
    }
    //切换全选
    $scope.changeSelected2 = function (n) {
        if ($scope.un_part_templates[n].selected == -1)
            $scope.un_part_templates[n].selected = 1;
        else
            $scope.un_part_templates[n].selected = -1;
    }
    //全选
    $scope.selectAll2 = function () {
        for (var i = 0; i < $scope.un_part_templates.length; i++) {
            $scope.un_part_templates[i].selected = 1;
        }
    }
    //全不选
    $scope.unSelectAll2 = function () {
        for (var i = 0; i < $scope.un_part_templates.length; i++) {
            $scope.un_part_templates[i].selected = -1;
        }
    }
    //生成模板（单个）
    $scope.createTemplate = function (part_template) {
        console.log("$scope.part_templates.length+1", $scope.part_templates.length + 1);
        console.log("$scope.max_part_templates*1", $scope.max_part_templates * 1);
        if ($scope.max_part_templates != 0 && $scope.part_templates.length + 1 > $scope.max_part_templates * 1) {
            commonService.showErrorMes("已发送工件模板数达到上限，请在工件匹配模板面板中删除旧模板后再生成新模板");
            return;
        }
        commonService.showConMes("确定要生成模板吗？", function () {
            var templates = [];
            templates.push(part_template.id);
            var url = "polish/partPolishTemplate/pushPartTemplate/single.do";
            var param = {};
            param.flag = 1;
            param.polisherNo = $scope.polisher_select_obj.polisher_no;
            param.partModels = templates.join(",");
            param.stationNo1 = $scope.station_no;
            commonService.post(url, param).success(function (data, status, headers, config) {
                $timeout(function () {
                    $scope.load();
                }, 2000);
                commonService.showMes("生成模板指令已下发");
            });
        });
    }
    //新生成模板（单个）
    $scope.newCreateTemplate = function (part_template) {
        console.log("$scope.part_templates.length+1", $scope.part_templates.length + 1);
        console.log("$scope.max_part_templates*1", $scope.max_part_templates * 1);
        if ($scope.max_part_templates != 0 && $scope.part_templates.length + 1 > $scope.max_part_templates * 1) {
            commonService.showErrorMes("已发送工件模板数达到上限，请在工件匹配模板面板中删除旧模板后再生成新模板");
            return;
        }
        commonService.showConMes("确定要生成模板吗？", function () {
            var templates = [];
            templates.push(part_template.id);
            var url = "standardPartTemplate/pushPartTemplate.do";
            var param = {};
            param.flag = 1;
            param.polisherNo = $scope.polisher_select_obj.polisher_no;
            param.partModels = templates.join(",");
            param.stationNo1 = $scope.station_no;
            commonService.post(url, param).success(function (data, status, headers, config) {
                $timeout(function () {
                    $scope.load();
                }, 2000);
                commonService.showMes("生成模板指令已下发");
            });
        });
    }

    //批量生成
    $scope.batchCreateTemplate = function () {
        var templates = [];
        for (var i = 0; i < $scope.un_part_templates.length; i++) {
            if ($scope.un_part_templates[i].selected == 1) {
                templates.push($scope.un_part_templates[i].id);
            }
        }
        if (templates.length == 0) {
            commonService.showErrorMes("请选择需要生成模板的工件");
            return;
        }
        console.log("$scope.part_templates.length+templates.length", $scope.part_templates.length + templates.length);
        console.log("$scope.max_part_templates*1", $scope.max_part_templates * 1);
        if ($scope.max_part_templates != 0 && $scope.part_templates.length + templates.length > $scope.max_part_templates * 1) {
            commonService.showErrorMes("已发送工件模板数达到上限，请在工件匹配模板面板中删除旧模板后再生成新模板");
            return;
        }
        commonService.showConMes("确定要生成模板吗？", function () {
            var url = "polish/partPolishTemplate/pushPartTemplate/batch.do";
            var param = {};
            param.flag = 1;
            param.polisher_no = $scope.polisher_select_obj.polisher_no;
            param.partModels = templates.join(",");
            param.stationNo1 = $scope.station_no;
            commonService.post(url, param).success(function (data, status, headers, config) {
                $timeout(function () {
                    $scope.load();
                }, 2000);
                //  $scope.load();
                commonService.showMes("生成模板指令已下发");
            });
        });
    }

    //新批量生成
    $scope.newBatchCreateTemplate = function () {
        var templates = [];
        for (var i = 0; i < $scope.un_part_templates.length; i++) {
            if ($scope.un_part_templates[i].selected == 1) {
                templates.push($scope.un_part_templates[i].id);
            }
        }
        if (templates.length == 0) {
            commonService.showErrorMes("请选择需要生成模板的工件");
            return;
        }
        console.log("$scope.part_templates.length+templates.length", $scope.part_templates.length + templates.length);
        console.log("$scope.max_part_templates*1", $scope.max_part_templates * 1);
        if ($scope.max_part_templates != 0 && $scope.part_templates.length + templates.length > $scope.max_part_templates * 1) {
            commonService.showErrorMes("已发送工件模板数达到上限，请在工件匹配模板面板中删除旧模板后再生成新模板");
            return;
        }
        commonService.showConMes("确定要生成模板吗？", function () {
            var url = "standardPartTemplate/pushPartTemplate.do";
            var param = {};
            param.flag = 1;
            param.polisher_no = $scope.polisher_select_obj.polisher_no;
            param.partModels = templates.join(",");
            param.stationNo1 = $scope.station_no;
            commonService.post(url, param).success(function (data, status, headers, config) {
                $timeout(function () {
                    $scope.load();
                }, 2000);
                //  $scope.load();
                commonService.showMes("生成模板指令已下发");
            });
        });
    }


    var store = window.sessionStorage;
    $scope.iicp_url = store.getItem("monitor_center_url");
    $scope.currentUser = JSON.parse(store.getItem("currentUser"));
    //重新解析
    $scope.reparsePart = function (part_template, type) {
        var partModels = [];
        partModels.push(part_template.part_model);
        var name = $scope.currentUser.name;
        var obj = {
            "partModels": partModels,
            "operator": name
        }
        var url = $scope.iicp_url + "/iicp/drawing/reparseStandardParts";
        commonService.post(url, obj).success(function (data, status, headers, config) {
            commonService.showMes("重新解析指令已下发");
            $timeout(function () {
                if (type == 1) {
                    $scope.partTemplatesQuery1();
                } else if (type == 2) {
                    $scope.partTemplatesQuery2();
                }
            }, 5000);
        });
    }
    /* 未生成模版的工件 结束*/

    //下拉切换停靠位信息
    $scope.changeOption = function () {
        for (let i = 0; i < $scope.sub_station_list.length; i++) {
            let station2 = $scope.sub_station_list[i];
            if (station2.station_no == $scope.selectStationNo.station_no) {
                console.log("$scope.stationL2", $scope.stationL2);
                $scope.stationL2 = station2;
                //如果当前选定为码盘工位 获取当前执行中的批次号
                if ($scope.stationL1.is_stack_type || $scope.stationL1.is_coding_type) {
                    console.log("$scope.stationL1", $scope.stationL1);
                    if ($scope.stationL1.station_type != 1601) {
                        $scope.current_batch_0 = $scope.stationL2.current_batch_no;
                        $scope.current_batch = $scope.stationL2.current_batch_no;
                    }

                }
            }
        }
        $scope.load();
        $scope.loadingImage();

    }
    $scope.loadingImage = function () {
        if ($scope.stationL1.is_sorting_type || $scope.stationL1.station_type == 1601) {
            //延迟加载排版图的大图预览功能
            $timeout(function () {
                if ($scope.stationL2.identify_steel_plate_type == 1) {
                    console.log("进入这里了", $scope.stationL2.task_group_no);
                    var ORIGINAL_URL = window.sessionStorage.getItem("monitor_center_url") + '/iicp/cloud/image/22/DUMMY' + $scope.stationL2.task_group_no + "?" + Date.now();
                    const safeUrl = ORIGINAL_URL.replace(/#/g, '%23');
                    commonService.showBigPic('iicp_image_sorting', safeUrl);
                } else {
                    console.log("$scope.stationL2.station_no",$scope.stationL2.station_no);
                    commonService.post("stations/getCasingModel.do", $scope.stationL2.station_no).success(function (data, status, headers, config) {
                        console.log("data.casingModel", data.casingModel);
                        if (data.casingModel) {
                            $scope.stationL2.casing_model = data.casingModel;
                            console.log(" $scope.stationL2.casing_model", $scope.stationL2.casing_model);
                            var ORIGINAL_URL = window.sessionStorage.getItem("monitor_center_url") + '/iicp/cloud/image/22/' + data.casingModel + "?" + Date.now();
                            const safeUrl = ORIGINAL_URL.replace(/#/g, '%23');
                            console.log("safeUrl", safeUrl);
                            if ($scope.stationL1.is_coding_type) {
                                commonService.showBigPic('iicp_image_coding', safeUrl);
                            } else {
                                commonService.showBigPic('iicp_image_sorting', safeUrl);

                            }
                        } else {
                            $scope.stationL2.casing_model = '';
                        }
                    });
                }
            }, 200);
        }
    }

    //加载当前tab的内容
    $scope.load = function (flag) { //flag=1为选择批次弹窗界面的回调时调用,flag=0为桁架码盘强制结束的方法
        console.log("$scope.station_no", $scope.station_no);
        console.log("$scope.stationL1", $scope.stationL1);
        var obj = {};
        if ($scope.stationL1.station_type == 1901 || $scope.stationL1.station_type == 1902 || $scope.stationL1.station_type == 1911) {
            obj.station_no_l1 = $scope.station_no;
        } else {
            obj.station_no_l2 = $scope.selectStationNo.station_no;
            obj.current_batch = $scope.current_batch; //初次加载为空，切换批次时会重新赋值
        }
        commonService.post("loadTabData.do", obj).success(function (data, status, headers, config) {
            $scope.tabData = data;
            console.log("$scope.tabData", $scope.tabData);
            //自动分拣工位加载钢板图
            if ($scope.stationL1.is_sorting_type || $scope.stationL1.station_type == 1601) {

            } else if ($scope.stationL1.is_stack_type) {
                //选择批次 查看当前批次 没有数据时 回调显示
                if (flag == 1 && $scope.tabData.length == 0 && ($scope.current_batch_0 != $scope.current_batch || $scope.current_batch_0 != "") && $scope.current_batch_0 == $scope.current_batch) {
                    commonService.showErrorMes("当前没有正在码盘的批次");
                    return;
                }
                if ($scope.tabData.length > 0) {
                    $scope.gotPositionNotReturnResultSize = $scope.tabData[0].gotPositionNotReturnResultSize;
                }
                $timeout(function () {
                    for (var i = 0; i < $scope.tabData.length; i++) {
                        // commonService.showBigPic("current_batch_table" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.tabData[i].part_model + "?" + Date.now());
                        const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.tabData[i].part_model + "?" + Date.now();
                        const safeUrl = url.replace(/#/g, '%23');
                        commonService.showBigPic("current_batch_table" + i, safeUrl);
                    }
                }, 200);
            } else if ($scope.stationL1.is_coding_type) {
                //选择批次 查看当前批次 没有数据时 回调显示
                if (flag == 1 && $scope.tabData.length == 0 && ($scope.current_batch_0 != $scope.current_batch || $scope.current_batch_0 != "") && $scope.current_batch_0 == $scope.current_batch) {
                    commonService.showErrorMes("当前没有正在打码的批次");
                    return;
                }
                if ($scope.tabData.length > 0) {
                    $scope.gotPositionNotReturnResultSize = $scope.tabData[0].gotPositionNotReturnResultSize;
                }
                $timeout(function () {
                    for (var i = 0; i < $scope.tabData.length; i++) {
                        // commonService.showBigPic("current_batch_table" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.tabData[i].part_model + "?" + Date.now());
                        const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.tabData[i].part_model + "?" + Date.now();
                        const safeUrl = url.replace(/#/g, '%23');
                        commonService.showBigPic("current_batch_table" + i, safeUrl);
                    }
                }, 200);
            } else if ($scope.stationL1.station_type == 1901 || $scope.stationL1.station_type == 1902) {
                if ($scope.stationL1.station_type == 1902) {
                    $scope.part_thickness = data.part_thickness;
                } else {
                    $scope.part_templates = data.part_templates;

                    $timeout(function () { //window.sessionStorage.getItem("monitor_center_url")+

                        for (var i = 0; i < $scope.part_templates.length; i++) {
                            console.log("/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now());
                            // commonService.showBigPic("standard_part_tab" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now());
                            const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now();
                            const safeUrl = url.replace(/#/g, '%23');
                            commonService.showBigPic("standard_part_tab" + i, safeUrl);
                        }
                    }, 200);

                    $scope.un_part_templates = data.un_part_templates;
                    $timeout(function () { //window.sessionStorage.getItem("monitor_center_url")+

                        for (var i = 0; i < $scope.un_part_templates.length; i++) {

                            // commonService.showBigPic("un_standard_part_tab" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now());
                            const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now();
                            const safeUrl = url.replace(/#/g, '%23');
                            commonService.showBigPic("un_standard_part_tab" + i, safeUrl);
                        }
                    }, 200);
                }
            } else if ($scope.stationL1.station_type == 1911) {
                $scope.part_templates = data.part_templates;

                $timeout(function () { //window.sessionStorage.getItem("monitor_center_url")+

                    for (var i = 0; i < $scope.part_templates.length; i++) {
                        console.log("/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now());
                        // commonService.showBigPic("standard_part_tab1911" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now());
                        const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.part_templates[i].part_model + "?" + Date.now();
                        const safeUrl = url.replace(/#/g, '%23');
                        commonService.showBigPic("standard_part_tab1911" + i, safeUrl);
                    }
                }, 200);

                $scope.un_part_templates = data.un_part_templates;
                $timeout(function () { //window.sessionStorage.getItem("monitor_center_url")+

                    for (var i = 0; i < $scope.un_part_templates.length; i++) {

                        // commonService.showBigPic("un_standard_part_tab1911" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now());
                        const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.un_part_templates[i].id + "?" + Date.now();
                        const safeUrl = url.replace(/#/g, '%23');
                        commonService.showBigPic("un_standard_part_tab1911" + i, safeUrl);
                    }
                }, 200);
            }
        });
    };


    /*<!--桁架分拣强制结束的方法-->*/
    $scope.stopSortingFJ = function () {
        if ($scope.tabData.task_status != 1) {
            console.log("$scope.tabData++++++++++++++++", $scope.tabData);
            commonService.showErrorMes("当前工位没有进行中的钢板任务。");
            return;
        }
        if ($scope.tabData.pause_status == 1) {
            commonService.showErrorMes("当前任务正在暂停中，不能强制结束。");
            return;
        }

        console.log("$scope.tabData.force_finish_status", $scope.tabData.force_finish_status);

        //如果是已结束时再次点击强制结束任务按钮
        if ($scope.tabData.force_finish_status == 2) {
            var confirmUrl = 'app/setting/station/forceFinishConfirm.html';
            var confirmData = {
                station_no: $scope.selectStationNo.station_no
            };

            console.log("$scope.selectStationNo.station_no", $scope.selectStationNo.station_no);


            commonService.open(confirmUrl, confirmData, 'forceFinishConfirmCtrl', 'width:30%;height:30%', function (result) {
                if (result === 'forceFinishNow') {
                    // 用户选择立即结束，调用强制报工方法
                    $scope.coerceReportWork($scope.selectStationNo.station_no);
                }
                // 如果用户选择继续等待，则直接关闭窗口，不做其他操作
            });

        } else {
            commonService.showConMes("确认要结束分拣当前任务吗?", function () {
                //TODO:调用视觉“发送结束分拣钢板信号”接口方法
                var url = "stations/stopSortingFJ.do";
                commonService.post(url, $scope.selectStationNo.station_no).success(function (data, status, headers, config) {
                    commonService.showMes(data.msg);
                    $scope.refresh();
                    $scope.load();
                    /* var code = data.code;
                     var msg = data.msg;
                     if (code == 1) {
                         commonService.showMes(msg);
                     } else {
                         commonService.showMes(msg);
                     }*/
                });
            });
        }
    }

    /*<!--桁架码盘强制结束的方法-->*/
    $scope.stopSortingMP = function () {
        //分拣码盘
        if ($scope.tabData.length == 0) {
            commonService.showErrorMes("当前没有进行中的钢板任务。");
            return;
        }
        commonService.showConMes("是否确认强制结束钢板分拣?", function () {
            var url = "stations/stopSortingMP/" + $scope.current_batch_0 + ".do";
            commonService.post(url, $scope.selectStationNo.station_no).success(function (data, status, headers, config) {
                var msg = data.msg;
                $scope.current_batch = "";
                $scope.stationL2.current_batch_no = "";
                $scope.load(0)
                commonService.showMes(msg);
            });
        });
    }

    /*<!--强制报工按钮-->*/
    $scope.coerceReportWork = function (station) {

        if ($scope.tabData.task_status != 1) {
            commonService.showErrorMes("当前工位没有进行中的钢板任务。");
            return;
        }
        if ($scope.tabData.pause_status == 1) {
            commonService.showErrorMes("当前任务正在暂停中，不能强制报工。");
            return;
        }
        console.log("$scope.tabData", $scope.tabData);
        var url = "stations/forcedEndOfWorkReporting.do";
        // commonService.showConMes("是否确认强制报工？", function () {
        commonService.post(url, $scope.selectStationNo.station_no).success(function (data, status, headers, config) {
            if (data.status == 0) {
                commonService.showMes(data.message);
                station.casing_model = "";
                $scope.tabData = {};
                $scope.refresh();
                $scope.loadingImage();
                $scope.load();
            } else if (data.status == 1) {
                commonService.showMes(data.message);
            } else {
                commonService.showErrorMes(data.message);
            }
        })
        // });


        // commonService.post(url, $scope.station_no).success(function (data, status, headers, config) {
        //     if (data == 1) {
        //         commonService.showErrorMes("请先点击强制结束钢板分拣按钮。");
        //     } else {
        //         commonService.showConMes("是否确认强制报工?", function () {
        //             //TODO:调用视觉“发送结束分拣钢板信号”接口方法
        //             url = "stations/coerceReportWork.do";
        //             commonService.post(url, $scope.station_no).success(function (data, status, headers, config) {
        //                 // if (data == 1) {
        //                 //     commonService.showErrorMes("请先点击强制结束钢板分拣按钮。");
        //                 // } else {
        //                 station.casing_model = "";
        //                 $scope.tabData = {};
        //                 commonService.showMes("强制报工成功");
        //                 // }
        //             });
        //         });
        //     }
        // });
    }

    /*<!--模拟安全信号-->*/
    $scope.simulationSecuritySign = function (station) {
        console.log("station=======", $scope.selectStationNo.station_no);
        const url = "sortingMatching/ccs/receiveTask/simulationSecuritySign.do";
        commonService.showConMes("是否确认模拟视觉发送安全信号？", function () {
            commonService.post(url, $scope.selectStationNo.station_no).success(function (data, status, headers, config) {
                if (data.status == 0) {
                    commonService.showMes(data.message);
                    $scope.refresh();
                    $scope.load();
                } else {
                    commonService.showErrorMes(data.message);
                }
            })
        });
    }

    // $scope.isDisabledPausedTask=false;//是否禁用暂停任务按钮
    // $scope.isDisabledStopSortingFJ=false;//是否禁用强制结束任务按钮

    /*<!--暂停任务按钮-->*/
    $scope.pauseWork = function (station) {

        if ($scope.tabData.task_status != 1) {
            commonService.showErrorMes("当前工位没有进行中的钢板任务。");
            return;
        }
        //如果是已暂停时再次点击暂停
        if ($scope.tabData.pause_status == 2) {
            var confirmUrl = 'app/setting/station/pauseConfirm.html';
            var confirmData = {
                station: station,
                station_no: $scope.selectStationNo.station_no
            };

            commonService.open(confirmUrl, confirmData, 'pauseConfirmCtrl', 'width:30%;height:30%', function (result) {
                if (result === 'pauseNow') {
                    // 用户选择立即暂停，调用强制报工方法
                    $scope.coerceReportWork(station);
                }
                // 如果用户选择继续等待，则直接关闭窗口，不做其他操作
            });


        } else {//如果是第一次点击暂停任务按钮
            const url = "sortingMatching/ccs/receiveTask/pausedTask.do";
            commonService.showConMes("先暂停分拣当前任务，后续可继续分拣。确认要暂停分拣当前任务吗？", function () {
                commonService.post(url, $scope.selectStationNo.station_no).success(function (data, status, headers, config) {
                    console.log("暂停任务", data)


                    commonService.showMes(data.message);
                    $scope.refresh();
                    $scope.load();
                })
            });
        }
    }

    $scope.coerceReportWorkCode = function (station) {

        if ($scope.tabData.task_status != 1) {
            commonService.showErrorMes("当前工位没有进行中的钢板任务。");
            return;
        }
        var url = "stations/forcedEndOfWorkReportingCode.do";
        commonService.showConMes("是否确认强制报工？", function () {
            commonService.post(url, $scope.selectStationNo.station_no).success(function (data, status, headers, config) {
                if (data.status == 0) {
                    commonService.showMes(data.message);
                    station.casing_model = "";
                    $scope.tabData = {};
                } else if (data.status == 1) {
                    commonService.showMes(data.message);
                } else {
                    commonService.showErrorMes(data.message);
                }
            })
        });
    }

    $scope.confirmPalletResult = function (station) {
        var param = {};
        param.station_no2 = $scope.selectStationNo.station_no;
        console.log("$scope.selectStationNo", $scope.selectStationNo);
        param.name = $scope.stationL1.is_coding_type ? "打码" : $scope.stationL1.is_sorting_type ? "分拣" : "码盘";
        var url = "app/setting/palletPosition/confirmPalletResult.html";
        commonService.open(url, param, 'confirmPalletResultCtrl', 'xlg', $scope.confirmPalletResultCallBack);
    };
    //确认码盘结果回调
    $scope.confirmPalletResultCallBack = function (){
        $scope.loadingImage();
        $scope.load();
    }
    $scope.virtualPallet = function () {
        var url = 'app/setting/station/viewVirtualPalletInfor.html';
        commonService.open(url, $scope.selectStationNo.station_no, 'viewVirtualPalletCtrl', "xlg", '');
    }

    /*<!--桁架码盘停靠位方法-->*/
    $scope.selectItems = [];
    $scope.jsonData = [];
    $scope.isSel = function (data) {
        return commonService.isInArray($scope.selectItems, data.id);
    };
    $scope.addSel = function (data) {
        var isIn = commonService.isInArray($scope.selectItems, data.id);
        if (isIn) {
            commonService.removeArrayelement($scope.selectItems, data.id);
            commonService.removeArrayelement($scope.jsonData, data);
        } else {
            $scope.selectItems.push(data.id);
            $scope.jsonData.push(data);
        }
    };
    $scope.selAll = function () {
        if ($scope.isSelAll()) {
            $scope.selectItems = [];
            $scope.jsonData = [];
        } else {
            $scope.selectItems = [];
            $scope.jsonData = [];
            for (var i = 0; i < $scope.tabData.length; i++) {
                $scope.selectItems.push($scope.tabData[i].id);
                $scope.jsonData.push($scope.tabData[i]);
            }
        }
    };
    $scope.isSelAll = function () {
        if ($scope.tabData && $scope.tabData.length > 0) {
            return $scope.tabData.length == $scope.selectItems.length;
        }
        return false;
    };

    //批量跳过 （非当前批次可用）
    $scope.batchSkip = function () {
        console.log("$scope.jsonData$scope.jsonData", $scope.jsonData)
        console.log("$scope.selectItems$scope.selectItems", $scope.selectItems)
        if ($scope.selectItems.length == 0) {
            commonService.showErrorMes("请选择需要删除的无需" + ($scope.stationL1.is_stack_type ? '码盘' : '打码') + "工件。");
            return;
        }
        var params = {
            jsonData: $scope.jsonData,
            selectItems: $scope.selectItems,
            stationNo2: $scope.selectStationNo.station_no
        }
        commonService.showConMes("确定删除勾选的无需" + ($scope.stationL1.is_stack_type ? '码盘' : '打码') + "工件吗？", function () {
            var url = "batchSkip/" + ($scope.stationL1.is_stack_type ? 'mp' : 'dm') + "/" + $scope.stationL1.station_no_l1 + ".do";
            commonService.post(url, params).success(function (data, status, headers, config) {
                commonService.showMes("操作成功！");
                $scope.current_batch = (data == "" ? $scope.current_batch_0 : data);
                $scope.load();
                $scope.selectItems = [];
                $scope.jsonData = [];
            });
        });
    };

    //跳过当前批次
    $scope.skipCurrent = function () {
        if ($scope.tabData.length === 0 || $scope.tabData.length === undefined) {
            commonService.showErrorMes("当前没有进行中的钢板任务。");
            return;
        }
        commonService.showConMes("是否确认强制结束钢板分拣？", function () {
            var url = "skipCurrent.do";
            commonService.post(url, $scope.station_no).success(function (data, status, headers, config) {
                commonService.showMes("操作成功！");
                $scope.selectItems = [];
                $scope.load();
            });
        });
    };

    //选择批次
    $scope.selectBatch = function () {
        var url = 'app/setting/station/viewSelectBatch.html';
        var obj = {};
        obj.current_batch = $scope.current_batch;
        obj.current_batch_0 = $scope.current_batch_0;
        obj.stationL2 = $scope.stationL2;
        commonService.open(url, obj, 'viewSelectBatchCtrl', "xlg", $scope.viewSelectBatch);
    };

    //选择批次弹窗界面的回调方法
    $scope.viewSelectBatch = function (obj) {
        console.log("obj", obj);
        $scope.current_batch = obj.batch_no;
        $scope.current_batch_0 = obj.current_batch_0;
        $scope.current_batch_selected = obj.current_batch_selected;
        $scope.load(1);
    }
    $scope.viewManualStation = function (station) {
        // var url = 'app/setting/station/viewManualStation.html';
        // commonService.open(url, station, 'viewManualStationCtrl', 'xlg', '');
        var params = new URLSearchParams();
        // params.append('station', station); // URLSearchParams 会自动处理编码
        params.append('is_manual_sorting_type', station.is_manual_sorting_type); // 是否人工分拣
        params.append('is_matching_combining_type', station.is_matching_combining_type); // URLSearchParams 会自动处理编码
        params.append('is_matching_type', station.is_matching_type); //
        params.append('manual_pvc_no_rule', station.manual_pvc_no_rule); // 人工分拣小塑箱编码规则
        params.append('manual_pvc_type', station.manual_pvc_type); // 人工分拣小塑箱方式
        params.append('manual_sort_type', station.manual_sort_type); // 人工分拣方式
        params.append('manual_sort_type_str', station.manual_sort_type_str); // 人工分拣方式名称
        params.append('parent_id', station.parent_id); // 上级工位
        params.append('parent_name', station.parent_name); // 上级工位名称
        params.append('part_size_type_nos', station.part_size_type_nos); // 工件尺寸了些
        params.append('station_name', station.station_name); // 工位名称
        params.append('station_name_l1', station.station_name_l1); //
        params.append('station_no', station.station_no); // 工位编号
        params.append('station_no_l1', station.station_no_l1); //
        params.append('station_type', station.station_type); // 工位类型
        params.append('station_type_l1', station.station_type_l1); //
        params.append('casing_model', station.casing_model); // 套料图型号
        params.append('task_no', station.task_no); // 任务编号
        params.append('task_status', station.task_status);//任务状态
        params.append('manual_std_no_rule', station.manual_std_no_rule); // 人工分拣，标准托盘的规则
        // var url = 'app/setting/station/viewOpenManualStation.html?station='+encodeURIComponent(station);
        var url = 'app/setting/station/viewOpenManualStation.html?' + params.toString();
        window.open(url, '_blank');
    }


    //获取工位信息：工位：一级工位名称_二级工位名称_三级工位名称
    $scope.queryStationName = function (station_no) {
        var url = 'stations/queryStationName.do'
        commonService.post(url, station_no).success(function (data, status, headers, config) {
            if (Object.keys(data).length > 0) {
                $scope.stationNo3s = data
                var firstValue = Object.values($scope.stationNo3s)[0];
                $scope.firstData = {}
                $scope.firstData.stationNo3 = firstValue;
                $scope.stationNo3 = firstValue;
                console.log("firstValue", firstValue);
                $scope.queryInfo($scope.firstData.stationNo3);
                $scope.queryInfo2($scope.firstData.stationNo3);
            } else {
                $scope.stationNo3 = '';
                $scope.stationNo3s = {};
                $scope.sourceInfo = {}
                $scope.sourceInfoBoxs = {}
                $scope.targetInfo = {}
                $scope.targetInfoBoxs = {}
                $scope.firstData = {}
                $scope.firstData.stationNo3 = '';
                $scope.sourceCount = {};
                $scope.targetCount = {};
            }
        })
    };
    $scope.queryInfo = function (stationNo3) {
        $scope.isShowBut = false;
        var url = 'stations/queryInfo.do'
        commonService.post(url, stationNo3).success(function (data, status, headers, config) {
            console.log("来料托盘信息", data);
            if (data !== undefined && data !== null && data.length > 0) {
                $scope.confirmResultButShow(data, stationNo3);
            }
            for (const datum of data) {
                if (datum.source_pallet_status === "1" && datum.isShowData) {
                    //console.log("来料是正在执行的")
                    $scope.sourceInfo = datum//托盘基础信息
                    $scope.sourceInfoBoxs = datum.formDataList//表格数据
                    for (const formDataMapElement of datum.formDataList) {
                        $scope.sourceCount = $scope.sourceCount + formDataMapElement.total//托盘基础信息中的当前工件数量
                    }
                    break;
                } else {
                    //console.log("来料不是正在执行的")
                    $scope.sourceInfo = {}
                    $scope.sourceInfoBoxs = {}
                    $scope.sourceCount = {};
                }
            }
            if (data.toString().length == 0) {
                $scope.sourceInfo = {}
                $scope.sourceInfoBoxs = {}
                $scope.sourceCount = {};
            }

        })
    };
    $scope.isShowBut = false;
    $scope.confirmResultButShow = function (data, stationNo3) {
        var url = "stations/confirmResultButShow.do";
        var condition = {
            station_no3: stationNo3
        }
        commonService.post(url, condition).success(function (data, status, headers, config) {
            console.log("$scope.isShowBut$scope.isShowBut$scope.isShowBut", data)
            if (!$scope.isShowBut) {//解决异步问题，如果第一次为true则第二次时无需再给$scope.isShowBut赋值
                $scope.isShowBut = data;
            }
        })
    }
    $scope.queryInfo2 = function (stationNo3) {
        var url = 'stations/queryInfo2.do'
        commonService.post(url, stationNo3).success(function (data, status, headers, config) {
            if (!$scope.isShowBut) {
                if (data !== undefined && data !== null && data.length > 0) {
                    $scope.confirmResultButShow(data, stationNo3);
                }
            }
            for (const datum of data) {
                if (datum.target_pallet_status === 1) {
                    console.log("目标是正在执行的")
                    $scope.targetInfo = datum//托盘基础信息
                    $scope.targetInfoBoxs = datum.formData//表格数据
                    break;
                } else {
                    console.log("目标不是正在执行的")
                    $scope.targetInfo = {}
                    $scope.targetInfoBoxs = {}
                    $scope.targetCount = {};
                }
            }
            if (data.toString().length == 0) {
                $scope.targetInfo = {}
                $scope.targetInfoBoxs = {}
                $scope.targetCount = {};
            }
        })
    };
    $scope.changeStationNo3 = function (stationNo3) {
        $scope.sourceInfo = {}
        $scope.sourceInfoBoxs = {}
        $scope.targetInfo = {}
        $scope.targetInfoBoxs = {}
        $scope.stationNo3 = stationNo3
        $scope.queryInfo(stationNo3);
        $scope.queryInfo2(stationNo3);
    };
    $scope.confirmResult = function (task_no1, task_no2) {
        if (task_no1 !== "" && task_no1 !== undefined && task_no1 !== null) {
            var params = {
                station_no3: $scope.stationNo3,
                task_no: task_no1
            }
        } else {
            var params = {
                station_no3: $scope.stationNo3,
                task_no: task_no2
            }
        }
        var url = "app/setting/station/confirmResult.html";
        commonService.open(url, params, "confirmResultCtrl", 'display:inline-block;overflow-x: auto;width: fit-content;', '');
    }
    $scope.checkSourcePallet = function (stationNo3) {
        var url = "app/matching/sourcePalletDetail/index.html";
        commonService.open(url, stationNo3, "sourcePalletCtrl", 'width:80%;height:85%;background-color: #f7f7f7', '');
        //$state.go("app.sourcePalletDetail",{stationNo3:stationNo3}); //跳转
    }
    $scope.checkTargetPallet = function (stationNo3) {
        var url = "app/matching/targetPalletDetail/index.html";
        commonService.open(url, stationNo3, "targetPalletCtrl", 'width:80%;height:85%;background-color: #f7f7f7', '');
        // $state.go("app.targetPalletDetail", {stationNo3:stationNo3}); //跳转
    }
    //$scope.queryStationName();
}]).controller('viewManualStationCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', '$compile', '$interval', function ($scope, commonService, $modalInstance, data, $timeout, $compile, $interval) {
    alert(11111111111111111111111)
    $scope.manualStation = data;
    console.log("$scope.manualStation", data);
    $scope.scanContent = "";
    $scope.isOpenPort = true;
    console.log("$scope.isOpenPort", $scope.isOpenPort);
    $scope.stationL1s = null;
    $scope.getOptions = function () {
        return {
            fixedHeader: false,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
            checkable: true,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
            checkByClickRow: false,
            storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
            fixedLeftWidth: '10%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
            fixedRightWidth: '15%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
            minColWidth: '30',  //数字，默认为20 列的最小宽度
            minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
            minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
            minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
        }
    }


    //获取停靠位 （机器人码盘和异常件工位暂不显示）
    $scope.refresh = function () {
        $.ajax({
            url: "getTabData.do",
            type: 'post',
            dataType: 'json',
            global: false,
            timeout: 2000,
            success: function (data) {
                let arr = convertKeysToUnderscore(data.secondStations);
                console.log("arr", arr);
                for (var i = 0; i < arr.length; i++) {
                    var resultElement = arr[i].station_type;
                    if (resultElement === 1701 ||
                        resultElement === 1401 ||
                        resultElement === 1602 ||
                        resultElement === 1701 ||
                        resultElement === 1502 ||
                        resultElement === 1405 ||
                        resultElement === 1999
                    ) {
                        // 找到要移除的项，从数组中移除
                        arr.splice(i, 1);
                        i--; // 注意这里需要将 i 减一，因为数组长度已经减小了
                    }
                }
                $scope.stationL1s = arr;
                console.log("$scope.stationL1s", $scope.stationL1s);

                if ($scope.stationL1s.length > 0) {
                    let foundStation = null;

                    for (let i = 0; i < $scope.stationL1s.length && !foundStation; i++) {
                        let sub_station_list = $scope.stationL1s[i].sub_station_list;

                        if (sub_station_list.length > 0) {
                            foundStation = sub_station_list.find(station => station.id === $scope.manualStation.id);
                        }
                    }

                    if (foundStation) {
                        $scope.manualStation = foundStation;
                    }

                    // 执行后续操作
                    $scope.loadManualData();
                    $scope.loadingImage();
                    $scope.loadScanMessage();
                    $scope.selectButton($scope.selectedButton)
                }
            }
        });
    }


    function convertKeysToUnderscore(data) {
        if (typeof data !== 'object' || data === null) {
            return data;
        }

        if (Array.isArray(data)) {
            return data.map(convertKeysToUnderscore);
        }

        var result = {};
        for (var key in data) {
            if (data.hasOwnProperty(key)) {
                var convertedKey = key.replace(/([A-Z])/g, '_$1').toLowerCase();
                result[convertedKey] = convertKeysToUnderscore(data[key]);
            }
        }
        return result;
    }

    //(一)点击界面任何按钮或空白区域后，
    // 均需将输入焦点重新切换到扫描框中，
    // 并全选扫码框内的文本。
    // 每次扫描处理完成后，均需清空扫描框。
    // 在您的控制器中定义一个事件处理程序的方法
    $scope.handleClickEvent = function (event) {
        // console.log("点击空盘区域1")
        // 获取被点击的元素
        const clickedElement = event.target;
        // 检查点击的元素是否是扫描输入框或其祖先元素
        if (angular.element(clickedElement).closest("#scannerInput").length > 0) {
            // console.log("点击空盘区域2")
            return;
        }
        if (angular.element(clickedElement).closest("#myModal").length > 0) {
            // console.log("点击空盘区域2")
            return;
        }
        // 如果点击的不是扫描输入框，则将焦点切换到输入框并全选
        angular.element("#scannerInput").focus().select();
        // console.log("点击空盘区域3")

    };

    //为扫码框添加监听按下回车键的事件处理。
    $scope.checkEnterKey = function (event) {
        if (event.keyCode === 13) { // 13表示回车键的键码
            //获取并验证扫码内容
            // $scope.scanContent = "";
            $scope.scanMessage = "";
            console.log("回车验证扫码内容！")
            //如果扫码内容符合二级工位实体的
            // “人工分拣标准料箱编码规则”，
            // 则该扫码内容为“标准料箱编号”。
            let prefix = "";
            let suffix = "";
            let index = -1;
            if ($scope.manualStation.manual_pvc_type == 2) {
                // 如果二级工位实体的“人工分拣小塑箱方式”为“2（小塑箱扫描验证编码规则）”，
                // 并且扫码内容符合二级工位实体的“人工分拣小塑箱编码规则”，则该扫码内容为“小塑箱编号”。
                index = $scope.manualStation.manual_pvc_no_rule.indexOf('*');
                if (index != -1) {
                    if (index == 0) {
                        //使用 replace 方法和一个正则表达式来替换字符串中的 charToRemove。通过指定 g 标志，它将从字符串中删除所有匹配项而不仅仅是首次匹配。
                        prefix = scope.manualStation.manual_pvc_no_rule.replaceAll("*", "");
                    } else {
                        suffix = scope.manualStation.manual_pvc_no_rule.replaceAll("*", "");

                    }
                }
                if ($scope.validate($scope.scanContent, prefix, suffix)) {
                    $scope.scanMessage = "小托盘编号";
                    // $scope.$apply();
                }
            } else {
                index = $scope.manualStation.manual_std_no_rule.indexOf('*');
                if (index != -1) {
                    if (index == 0) {
                        //使用 replace 方法和一个正则表达式来替换字符串中的 charToRemove。通过指定 g 标志，它将从字符串中删除所有匹配项而不仅仅是首次匹配。
                        prefix = scope.manualStation.manual_std_no_rule.replace("*", "");
                    } else {
                        suffix = scope.manualStation.manual_std_no_rule.replace("*", "");

                    }
                }
                if ($scope.validate($scope.scanContent, prefix, suffix)) {
                    $scope.scanMessage = "标准托盘编号";
                    // $scope.$apply();
                }
            }
            // $scope.result2 = data.result2;//已分拣工件
            // $scope.result3 = data.result3;//未分拣工件

            // 如果扫码内容为“未分拣工件列表”中的“工件打码内容”，则标记为“未分拣工件扫码内容”。
            var part_info;
            if ($scope.result3) {
                for (let i = 0; i < $scope.result3.length; i++) {
                    var result = $scope.result3[i]
                    var graphCodeContent = result.graph_code_content;
                    var plain_code_content = result.plain_code_content;
                    if (graphCodeContent == $scope.scanContent || $scope.scanContent == plain_code_content) {
                        $scope.scanMessage = "未分拣工件扫码内容"
                        part_info = result;
                        // $scope.$apply();
                        break;
                    }
                }
            }

            // 如果扫码内容为“已分拣工件列表”中的“工件打码内容”则标记为“已分拣工件扫码内容”。
            if ($scope.result2) {
                for (let i = 0; i < $scope.result3.length; i++) {
                    var result = $scope.result3[i]
                    var graphCodeContent = result.graph_code_content;
                    var plain_code_content = result.plain_code_content;
                    if (graphCodeContent == $scope.scanContent || $scope.scanContent == plain_code_content) {
                        $scope.scanMessage = "已分拣工件扫码内容"
                        part_info = result;
                        // $scope.$apply();
                        break;
                    }
                }
            }

            // 如果扫码内容不是以上类型的文本，则标记为“非法扫码内容”。
            if (!$scope.scanMessage) {
                $scope.scanMessage = "非法扫码内容";
                // $scope.$apply();
            }
            $scope.scanDealWith($scope.scanContent, part_info);
            // $scope.$apply();
        }
    }
    //点击回车之后调用扫描后的处理
    $scope.scanDealWith = function (content, partInfo) {
        //如果二级工位实体的“人工分拣小塑箱方式”为“2（小塑箱扫描验证编码规则）”，则执行以下两段逻辑：
        // 如果扫码内容不为“小塑箱编号”，并且还没有为该标准料箱扫描至少一个小塑箱编号，则在界面中间的错误信息框中提示“请先扫描小塑箱！”。
        // 如果扫码内容为“小塑箱编号”，更新小塑箱文本标签值，清空工件的文本标签值。在界面中间的正常信息框中提示“请扫描工件”。
        if ($scope.scanMessage != '非法扫码内容') {


            if ($scope.manualStation.manual_pvc_type == 2) {
                if ($scope.scanMessage != '小托盘编号') {
                    if (!$scope.pvcPallet) {
                        $scope.scanMessage = "请先扫描小托盘";
                        // $scope.$apply();
                    }
                } else {
                    $scope.pvcPallet = content;
                    $scope.partName = "";
                    $scope.scanMessage = "请扫描工件";
                    // $scope.$apply();
                }
            } else {
                //如果扫码内容不为“标准料箱编号”，
                // 并且还没有扫描标准料箱编号，则在界面中间的错误信息框中提示“请先扫描标准料箱！”。
                //如果扫码内容为“标准料箱编号”，
                // 更新标准料箱文本标签值，清空小塑箱、工件的文本标签值。
                // 如果二级工位实体的“人工分拣小塑箱方式”为“1（无小塑箱）”，在界面中间的正常信息框中提示“请扫描工件”，否则提示“请扫描小塑箱”。
                if ($scope.scanMessage != '标准托盘编号') {
                    if (!$scope.stdPallet) {
                        $scope.scanMessage = "请先扫描标准托盘";
                        // $scope.$apply();
                    }
                } else {
                    $scope.stdPallet = content;
                    $scope.pvcPallet = "";
                    $scope.partName = "";
                    if ($scope.manual.manual_pvc_type == 1) {
                        $scope.scanMessage = "请扫描工件";
                        // $scope.$apply();
                    } else {
                        $scope.scanMessage = "请扫描小托盘";
                        // $scope.$apply();
                    }
                }
            }

            $scope.getTrayNo($scope.stdPallet);


            //如果扫码内容为“非法扫码内容”，则在界面中间的错误信息框中提示“请扫描有效二维码！”。
            if ($scope.scanMessage == "非法扫码内容") {
                $scope.scanMessage = "请扫描有效二维码！"
                // $scope.$apply();
            }

            //如果扫码内容为“已分拣工件扫码内容”，则在界面中间的错误信息框中提示“工件xxxx已分拣，无需再次分拣！
            if ($scope.scanMessage == "已分拣工件扫码内容") {
                $scope.scanMessage = "工件" + content + "已分拣，无需再次分拣!"
                // $scope.$apply();
            }

            if ($scope.scanMessage == "未分拣工件扫码内容") {
                //更新工件的文本标签值，
                $scope.partName = content;
                if (true) {
                    // 人工分拣成功执行以下逻辑。
                    // 修改“托盘预分配工件实时表”中“分拣状态”为1已分拣（分拣成功），“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                    // 修改“分拣/码盘结果工件记录表”中“分拣状态”为8（人工分拣（码盘）成功），“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                    // 如果是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                    //中控托盘编号	ccs_pallet_no	varchar(40)
                    // 小塑箱编号	pvc_box_no	varchar(40)
                    if (partInfo) {
                        $scope.sortingSuccessful(partInfo.id)

                    }
                }

                // 最后在界面中间的正常信息框中提示“工件XXXX已分拣成功。请扫描下一个工件”。
                $scope.scanMessage = "工件" + content + "已分拣成功。请扫描下一个工件";
                // $scope.$apply();
            }
        }
    }
    //加载分拣首页数据
    $scope.loadManualData = function () {
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no
        }
        commonService.post("loadManualData.do", obj).success(function (data, status, headers, config) {
            $scope.tabData = data;
            console.log("manualTabData", data);
        })
    }
    $scope.loadManualData();//加载分拣统计信息
    //加载图片信息
    $scope.loadingImage = function () {
        //延迟加载排版图的大图预览功能
        $timeout(function () {
            if ($scope.manualStation.casing_model) {
                var ORIGINAL_URL = window.sessionStorage.getItem("monitor_center_url") + '/iicp/cloud/image/22/' + $scope.manualStation.casing_model + "?" + Date.now();
                const safeUrl = ORIGINAL_URL.replace(/#/g, '%23');
                var id = 'iicp_image' + $scope.manualStation.station_no;
                commonService.showBigPic(id, safeUrl);
            }
        }, 200);
    }
    $scope.loadingImage();//加载图片信息
    //加载分拣工件列表数据信息
    $scope.loadManualStationData = function (index) {
        let pvc_box_no = "";
        if (!!$scope.stdPallet) {
            // 变量存在值
            pvc_box_no = $scope.stdPallet;
        }
        if (!!$scope.pvcPallet) {
            pvc_box_no = $scope.pvcPallet;
        }
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no,
            "pvc_box_no": pvc_box_no,
            "pallet_no": $scope.pallet_no
        };
        commonService.post("loadManualStationData.do", obj).success(function (data, status, headers, config) {
            $scope.result1 = data.result1;//所有需分拣工件
            $scope.result2 = data.result2;//已分拣工件
            $scope.result3 = data.result3;//未分拣工件
            $scope.result4 = data.result4;//当前标准料箱已分拣工件】/【当前小塑箱已分拣工件
            $scope.result5 = data.result4;//当前标准料箱已分拣工件】/【当前小塑箱已分拣工件
            console.log("loadManualStationData", data);
            if (index) {
                $scope.selectedButton = index;
                switch (index) {
                    case 'button1':
                        $scope.result = $scope.result1;
                        break;
                    case 'button2':
                        $scope.result = $scope.result2;
                        break;
                    case 'button3':
                        $scope.result = $scope.result3;
                        break;
                    case 'button4':
                        $scope.result = $scope.result4;
                        break;
                    case 'button5':
                        $scope.result = $scope.result5;
                        break;
                }
                console.log("result", $scope.result);
                $scope.loadPartInfo();
            }


            // $scope.apply();
        });
    }
    $scope.loadManualStationData();
    //加载提示信息
    $scope.loadScanMessage = function () {
        //如果二级工位实体的“人工分拣小塑箱方式”为“1（无小塑箱）”，界面中初始提示“请先扫描标准料箱，再扫描工件”。
        //如果二级工位实体的“人工分拣小塑箱方式”为“2（小塑箱扫描验证编码规则）”，界面中初始提示“请先选择标准料箱，再扫描小塑箱，最后扫描工件”。
        $scope.scanMessage = "";
        if ($scope.manualStation.manual_pvc_type == 1) {
            $scope.scanMessage = "请先扫描标准托盘，再扫描工件";

        }
        if ($scope.manualStation.manual_pvc_type == 2) {
            $scope.scanMessage = "请先选择标准托盘，再扫描小托盘，最后扫描工件";

        }
    }
    $scope.loadScanMessage();
    //工件列表按钮切换
    $scope.selectButton = function (index) {
        $scope.loadManualStationData(index);

        // $scope.$apply();
    }
    var is_first_flag = true;

    $scope.loadPartInfo = function () {

        $timeout(function () {
            //是否第一次创建表格
            if (is_first_flag) {
                $('#manual_part_datatable table.datatable').datatable($scope.getOptions());
                is_first_flag = false;
            } else {
                $('#manual_part_datatable table.datatable').datatable('load');
            }
            //是否显示滚动条
            console.log("$scope.result.length", $scope.result);
            if ($scope.result.length === 0) {
                $('#manual_part_datatable .datatable>.scroll-wrapper').css('display', 'none');
            }

            //编译按钮,否则删除按钮失效
            $compile($('#manual_part_datatable .controllbtn'))($scope);
            var myDatatable = $('table.datatable').data('zui.datatable');
            var checksStatus = myDatatable.checks = null;
            $scope.$apply();
        }, 200, true);
    }
    $timeout(function () {
        $scope.selectButton('button1')
    }, 200, true);

    //强制结束人工分拣
    $scope.stopSortingRGFJ = function () {
        if ($scope.manualStation.task_status != 1) {
            commonService.showErrorMes("当前工位没有进行中的钢板任务。");
            return;
        }
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no
        }
        commonService.showConMes("是否确认强制结束钢板分拣？", function () {
            commonService.post("stopSortingRGFJ.do", obj).success(function (data, status, headers, config) {
                commonService.showMes("人工点击强制分拣成功！")
                $scope.loadData();
            })
        });

    };
    $scope.loadData = function () {
        $scope.refresh();
        // $timeout(function () {
        //     console.log("$scope.stationL1s", $scope.stationL1s);
        //
        //     if ($scope.stationL1s.length > 0) {
        //         let foundStation = null;
        //
        //         for (let i = 0; i < $scope.stationL1s.length && !foundStation; i++) {
        //             let sub_station_list = $scope.stationL1s[i].sub_station_list;
        //
        //             if (sub_station_list.length > 0) {
        //                 foundStation = sub_station_list.find(station => station.id === $scope.manualStation.id);
        //             }
        //         }
        //
        //         if (foundStation) {
        //             $scope.manualStation = foundStation;
        //         }
        //
        //         // 执行后续操作
        //         $scope.loadManualData();
        //         $scope.loadingImage();
        //         $scope.loadScanMessage();
        //         $scope.selectButton($scope.selectedButton)
        //     }
        //
        // }, 500);
    }
    // 启动定时任务，每10秒执行一次query函数
    $scope.loadData2 = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (!(checksStatus == null || checksStatus == undefined || checksStatus.length == 0)) {
            return;
        }
        $scope.loadData()
    }
    $scope.loadData();
    var intervalPromise = $interval($scope.loadData2, 7000);
    // 当控制器销毁时（如路由切换或视图卸载），取消定时器以防止内存泄漏
    $scope.$on('$destroy', function () {
        $interval.cancel(intervalPromise);
    });
    //更换料箱
    $scope.repalcingBox = function () {
        //更换料箱：更换最近的标准料箱。
        // 如果需要更换不是当前使用的料箱，需要先重新扫料箱然后点击更换料箱按钮，
        // 调用“更换料箱接口”，入参需要从“托盘预分配工件实时表”获取数据
        // 组织完成报文调起。更换料箱拉走什么规格料箱，拉回同规格料箱。
        let pvc_box_no = "";
        if (!!$scope.stdPallet) {
            // 变量存在值
            pvc_box_no = $scope.stdPallet;
        }
        if (!!$scope.pvcPallet) {
            pvc_box_no = $scope.pvcPallet;
        }
        if (pvc_box_no) {
            commonService.post("changePallet.do", pvc_box_no).success(function (data, status, headers, config) {
                commonService.showMes("更换托盘成功！")
                $scope.getTrayNo();
            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }

        //TODO
        console.log("更换托盘")
    }
    //拉走料箱
    $scope.pullingAwayBox = function () {
        //拉走料箱：
        // 拉走最近的标准料箱。
        // 如果需要拉走不是当前使用的料箱，
        // 重新扫料箱然后点击更换料箱按钮，调用“更换料箱接口”。此处只拉走，不拉回料箱。
        //TODO
        let pvc_box_no = "";
        if (!!$scope.stdPallet) {
            // 变量存在值
            pvc_box_no = $scope.stdPallet;
        }
        if (!!$scope.pvcPallet) {
            pvc_box_no = $scope.pvcPallet;
        }
        if (pvc_box_no) {
            commonService.post("artificialChangePallet.do", pvc_box_no).success(function (data, status, headers, config) {
                commonService.showMes("拉走托盘成功！")
                $scope.getTrayNo();
            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")

        }

        console.log("拉走托盘")
    }
    //呼叫料箱
    $scope.callingBox = function () {
        //弹出窗体，
        // 选择料箱类型（托盘类型管理中获取）。
        // 点击【保存】按钮，调用“更换料箱接口”，
        // 入参需要从“托盘预分配工件实时表”获取数据，
        // 组织完成报文调起。此处只呼叫空料箱，不拉走任何托盘，只呼叫拉回托盘。
        //TODO
        //获取所有料箱类型
        commonService.post("lodaPalletType.do").success(function (data, status, headers, config) {
            $scope.palletTypeList = data;
            var url = "app/setting/station/callingBox.html";
            var dataMap = {
                "station_no": $scope.manualStation.station_no,
                "palletTypeList": $scope.palletTypeList
            }
            commonService.open(url, dataMap, "callingBoxCtrl", 'width:35%;height:27%', '');
            console.log("呼叫托盘")
        })
    }

    //批量跳过 （非当前批次可用）
    $scope.batchSkip = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
            commonService.showErrorMes("请选择需要删除的无需码盘工件！");
            return;
        }

        commonService.showConMes("确定删除勾选的无需码盘工件吗？", function () {
            var url = "batchSkip.do";
            commonService.post(url, checksStatus).success(function (data, status, headers, config) {
                commonService.showMes("操作成功！");
                $scope.load();
            });
        });
    };

    //批量分拣成功
    $scope.batchSortingSuccessful = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.length == 0) {
            commonService.showErrorMes("请先选择需要分拣成功的工件。");
            return;
        }
        if ($scope.stdPallet || $scope.pallet_no) {
            commonService.showConMes("是否确认分拣成功？", function () {
                //批量分拣成功：如果没有选择工件，则提示“请先选择需要分拣成功的工件”。
                // 可以先选择未分拣的工件，也只能选择未分拣的工件。
                // 点击此按钮，对选择的工件执行以下逻辑：
                // 首先修改“托盘预分配工件实时表”中“分拣状态”为“1已分拣（分拣成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“10（人工分拣（码盘）成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号
                // 最后判断所有的工件都分拣完成，组织数据调起“反馈工位分拣完成”接口
                let mark = true;
                var arr = [];
                for (let i = 0; i < checksStatus.checks.length; i++) {
                    // let sortMark = $scope.sortingSuccessful(checksStatus.checks[i]);
                    // console.log("sortMark",sortMark)
                    // mark = sortMark && mark;
                    let obj = {};
                    obj.id = checksStatus.checks[i];
                    obj.pvc_box_no = $scope.pvcPallet;
                    obj.std_pallet_no = $scope.stdPallet;
                    obj.ccs_pallet_no = $scope.ccs_pallet_no;
                    obj.pallet_no = $scope.pallet_no;
                    obj.station_no = $scope.manualStation.station_no;
                    // 将对象推送到数组中
                    arr.push(obj);
                }
                commonService.post("sortingSuccessfuls.do", arr).success(function (data, status, headers, config) {
                    $timeout(function () {
                        $scope.loadData();
                        if (data) {
                            commonService.showMes("人工批量分拣成功，执行成功。")
                        } else {
                            commonService.showErrorMes("人工批量分拣成功，执行失败。")
                        }
                    }, 500)

                })


            })
            console.log("checksStatus", checksStatus)
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }

    }

    //批量分拣失败
    $scope.batchSortingFailed = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.length == 0) {
            commonService.showErrorMes("请先选择需要分拣失败的工件。");
            return;
        }
        console.log("checksStatus", checksStatus)
        //批量分拣失败：
        // 如果没有选择工件，
        // 则提示“请先选择需要分拣失败的工件”。可以先选择未分拣的工件，也只能选择未分拣的工件。
        // 点击此按钮，对选择的工件执行以下逻辑：
        // 首先修改“托盘预分配工件实时表”中“分拣状态”为“4（分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
        // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“9（人工分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
        // 最后判断所有的工件都分拣完成，调用“反馈工位分拣完成”。
        if ($scope.stdPallet || $scope.pallet_no) {
            commonService.showConMes("是否确认分拣失败？", function () {
                let mark = true;
                var arr = [];
                for (let i = 0; i < checksStatus.checks.length; i++) {
                    // let sortMark = $scope.sortingSuccessful(checksStatus.checks[i]);
                    // console.log("sortMark",sortMark)
                    // mark = sortMark && mark;
                    let obj = {};
                    obj.id = checksStatus.checks[i];
                    obj.pvc_box_no = $scope.pvcPallet;
                    obj.std_pallet_no = $scope.stdPallet;
                    obj.ccs_pallet_no = $scope.ccs_pallet_no;
                    obj.pallet_no = $scope.pallet_no;
                    // 将对象推送到数组中
                    arr.push(obj);
                }
                commonService.post("sortingFaileds.do", arr).success(function (data, status, headers, config) {
                    console.log("boolean", data);
                    $timeout(function () {
                        $scope.loadData();
                        if (data) {
                            commonService.showMes("人工批量分拣失败，执行成功。")
                        } else {
                            commonService.showErrorMes("人工批量分拣失败，执行失败。")
                        }

                        console.log("mark", mark);
                    }, 500)
                })

            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }


    }


    //分拣成功
    $scope.sortingSuccessful = function (partInfo) {
        if ($scope.stdPallet || $scope.pallet_no) {
            commonService.showConMes("是否确认分拣成功？", function () {
                var obj = {};
                obj.id = partInfo;
                obj.pvc_box_no = $scope.pvcPallet;
                obj.std_pallet_no = $scope.stdPallet;
                obj.ccs_pallet_no = $scope.ccs_pallet_no;
                obj.pallet_no = $scope.pallet_no;
                obj.station_no = $scope.manualStation.station_no;

                //TODO
                //首先修改“托盘预分配工件实时表”中“分拣状态”为“1已分拣（分拣成功）”
                // ，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“10（人工分拣（码盘）成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 最后判断是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                var mark = false;
                commonService.post("sortingSuccessful.do", obj).success(function (data, status, headers, config) {
                    console.log("boolean", data);
                    $scope.loadData();
                    $timeout(function () {

                        if (data) {
                            commonService.showMes("人工分拣成功，执行成功。")
                        } else {
                            commonService.showErrorMes("人工分拣成功，执行失败。")
                        }
                    }, 600)
                })
            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }


    }
    //分拣失败
    $scope.sortingFailed = function (partInfo) {
        if ($scope.stdPallet || $scope.pallet_no) {
            commonService.showConMes("是否确认分拣失败？", function () {
                var obj = {};
                obj.id = partInfo;
                obj.std_pallet_no = $scope.stdPallet;
                obj.pvc_box_no = $scope.pvcPallet;
                obj.ccs_pallet_no = $scope.ccs_pallet_no;
                obj.pallet_no = $scope.pallet_no;
                //TODO
                //首先修改“托盘预分配工件实时表”中“分拣状态”为“4（分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“9（人工分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 最后判断是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                commonService.post("sortingFailed.do", obj).success(function (data, status, headers, config) {
                    $timeout(function () {
                        $scope.loadData();
                        if (data) {
                            commonService.showMes("人工分拣失败，执行成功。")
                        } else {
                            commonService.showErrorMes("人工分拣失败，执行失败。")
                        }

                    }, 500)
                })
            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }

    }


    /**
     *
     * @param code 验证内容
     * @param prefix 固定前缀
     * @param suffix 固定后缀
     * @returns {boolean}
     */
    $scope.validate = function (code, prefix, suffix) {
        // 构建正则表达式
        var pattern;

        // 如果同时指定了前缀和后缀
        if (prefix && suffix) {
            pattern = new RegExp('^' + prefix + '.*' + suffix + '$');
        }
        // 只有前缀
        else if (prefix) {
            pattern = new RegExp('^' + prefix + '.*');
        }
        // 只有后缀
        else if (suffix) {
            pattern = new RegExp('.*' + suffix + '$');
        }
        // 没有指定前缀和后缀，则无法进行匹配
        else {
            return false;
        }
        // 进行匹配
        return pattern.test(code);
    }
    // 测试代码
    // console.log($scope.validate('STD123', 'STD', null)); // true
    // console.log($scope.validate('xyzSTD', null, 'STD')); // true
    // console.log($scope.validate('789STD1011', 'STD', '1011')); // false
    // console.log($scope.validate('456STD678STU', 'STD', 'STU')); // false
    // console.log($scope.validate('STU123', 'STD', 'STU')); // false
    // console.log($scope.validate('456DEF', 'STD', 'STU')); // false


    $scope.configConnect = function () {
        var url = '/app/setting/station/manualStationConnectConfig.html'
        commonService.open(url, "", "configConnectCtrl", 'width:25%;height:35%', $scope.callBackData);

    }
    $scope.callBackData = function (data) {
        console.log("configdata", data);
        $scope.connectConfig = data;
        $scope.serial = $scope.connectConfig.serialData;
        var url = $scope.connectConfig.websocket + "/" + $scope.serial.portId;

        // $scope.serial.station = $scope.manualStation.station_no;
        console.log("websocketUrl", url);
        console.log("serial", $scope.serial);
        console.log("$scope.serial.portId", $scope.serial.portId);
        $scope.addsocket(url)
        // $scope.open(serial);

    }

    /**
     * webSocket 相关
     */
    var websocket;

    $scope.addsocket = function (url) {
        var wsaddr = url;
        if (wsaddr == '') {
            commonService.showErrorMes("webSocket连接路径不能为空")
            return false;
        }
        console.log("开始连接websocket！")
        $scope.StartWebSocket(wsaddr);
    }

    $scope.closesocket = function () {
        websocket.close();
        commonService.showMes("关闭连接成功!")

    }

    $scope.StartWebSocket = function (wsUri) {
        websocket = new WebSocket(wsUri);
        websocket.onopen = function (evt) {
            $scope.onOpen(evt)
        };
        websocket.onclose = function (evt) {
            $scope.onClose(evt)
        };
        websocket.onmessage = function (evt) {
            $scope.onMessage(evt)
        };
        websocket.onerror = function (evt) {
            $scope.onError(evt)
        };
    }

    $scope.onOpen = function (evt) {
        commonService.showMes("连接成功!")
    }

    $scope.onClose = function (evt) {
        websocket.close();
        commonService.showMes("连接已经关闭!")
    }

    $scope.onMessage = function (evt) {
        console.log("接收到推送信息：", evt.data);
        $scope.scanContent = evt.data;
        $scope.$apply();
    }

    $scope.onError = function (evt) {
    }
    /**
     * 串口相关
     */
    $scope.openProt = function () {
        if (!$scope.isOpenPort) {
            if ($scope.serial) {
                var url = "serial/232/close/" + $scope.serial.portId + ".do";
                commonService.post(url).success(function (data, status, headers, config) {
                    // commonService.showMes("关闭串口成功")
                    $scope.isOpenPort = true;
                })
            } else {
                // commonService.showErrorMes("请先配置串口连接参数");
            }

        } else {
            var url = "serial/232/open.do"
            if ($scope.serial) {
                commonService.post(url, $scope.serial).success(function (data, status, headers, config) {
                    if (data) {
                        commonService.showMes("打开串口成功")
                        $scope.isOpenPort = false;
                    } else {
                        commonService.showErrorMes("打开串口失败")

                    }
                    return data;
                    ;
                })
            } else {
                commonService.showErrorMes("请先配置串口连接参数");
            }

        }

    }
    $scope.cancel = function () {
        $modalInstance.dismiss('');
        $scope.isOpenPort = false;
        $scope.openProt()
    };
    /**
     * 基础分拣方式相关
     */
    //获取托盘编号
    $scope.getTrayNo = function (stdPallet) {
        var url = "getTrayNo.do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.trayNos = data;
            if (stdPallet) {
                //遍历$scope.trayNos 找到其中 css_pallet_no 和 stdPallet 相同的
                for (var i = 0; i < $scope.trayNos.length; i++) {
                    if ($scope.trayNos[i].css_pallet_no == stdPallet) {
                        $scope.pallet_no = $scope.trayNos[i].pallet_no;
                        $scope.ccs_pallet_no = $scope.trayNos[i].ccs_pallet_no;
                        $scope.stdPallet = $scope.trayNos[i].pallet_position_id;
                        break
                    }
                }
            }
            console.log("trayNos", $scope.trayNos);
            if ($scope.trayNos.length == 0) {
                $scope.changePallet('');
            }
        });
    }
    $scope.getTrayNo();
    $scope.palletPosition = '';
    $scope.changePallet = function (data) {
        // $scope.pallet_no = $scope.pallet.pallet_no;
        if (data) {
            for (var i = 0; i < $scope.trayNos.length; i++) {
                if ($scope.trayNos[i].pallet_position_id == data) {
                    $scope.pallet_no = $scope.trayNos[i].pallet_no;
                    $scope.ccs_pallet_no = $scope.trayNos[i].ccs_pallet_no;
                    $scope.stdPallet = $scope.trayNos[i].pallet_position_id;
                    break
                }
            }
            let jsonObject = JSON.parse($scope.trayNos[i]);
            // let jsonObject = JSON.parse(data);
            $scope.pallet_no = jsonObject.pallet_no;
            $scope.ccs_pallet_no = jsonObject.ccs_pallet_no;
            $scope.stdPallet = jsonObject.pallet_position_id;
            $scope.palletPosition = jsonObject.pallet_position_id;
        } else {
            $scope.pallet_position_id = "";
            $scope.pallet_no = "";
            $scope.ccs_pallet_no = "";
            $scope.stdPallet = "";
            $scope.palletPosition = 'false';
        }
        $scope.loadData();
    }

}]).controller('configConnectCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout) {
    var http = "/serial";
    var httpSerial = "/serial/232";
    $scope.cancel = function () {
        var webSocket = $("#wsaddr").val()
        var bitRate = $("#bitRate").val();
        var dataBit = $("#dataBit").val();
        var stopBit = $("#stopBit").val();
        var checkBit = $("#checkBit").val();
        var format = $("#receiveDataType").val();
        var portId = $("#serialPortList").val();
        $scope.serialData = {
            "portId": portId,
            "bitRate": bitRate,
            "dataBit": dataBit,
            "stopBit": stopBit,
            "checkBit": checkBit,
            "format": format
        };
        var dataMap = {
            "serialData": $scope.serialData,
            "websocket": webSocket
        }
        $modalInstance.close(dataMap);
    };
    /**
     * 获取串口信息
     */
    $scope.getSerialPortList = function () {
        var url = http + "/getSerialPortList.do"
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.serialPortList = data;
            console.log("$scope.serialPortList", $scope.serialPortList);

        })
    }
    $scope.getSerialPortList();


}]).controller('callingBoxCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout) {
    $scope.palletTypeList = data.palletTypeList;
    $scope.station_no = data.station_no;
    console.log("$scope.palletTypeList", $scope.palletTypeList)
    $scope.palletSizeTypeNo = null;
    $scope.cancel = function () {
        $modalInstance.dismiss('');
    };
    $scope.savePalletType = function () {
        $scope.palletSizeTypeNo;
        if ($scope.palletSizeTypeNo == null) {
            commonService.showErrorMes("请选择托盘类型。")
            return;
        }
        var obj = {
            "palletTypeList": $scope.palletTypeList,
            "station_no": $scope.station_no,
            "palletSizeTypeNo": $scope.palletSizeTypeNo,
        }
        console.log("呼叫空托盘", obj)
        commonService.post("xgCallingBox.do", obj).success(function (data, status, headers, config) {
            commonService.showMes("呼叫空托盘成功")
            $modalInstance.dismiss('');
        })
    }
}]).controller('viewVirtualPalletCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout) {
    $scope.station_no = data;
    $scope.load = function () {
        var url = "findPalletInfors.do";
        commonService.post(url, $scope.station_no).success(function (data, status, headers, config) {
            $scope.palletInfors = data;
            $timeout(function () {
                for (var i = 0; i < $scope.palletInfors.length; i++) {
                    // commonService.showBigPic("pallet_infors_table" + i, window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.palletInfors[i].part_model + "?" + Date.now());
                    const url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.palletInfors[i].part_model + "?" + Date.now();
                    const safeUrl = url.replace(/#/g, '%23');
                    commonService.showBigPic("pallet_infors_table" + i, safeUrl);
                }
            }, 200);
        });
    };
    $scope.load();

    $scope.viewPartPic = function (data) {
        var part_model = data.part_model;
        var data = $scope.iicp_url + "/iicp/cloud/image/11/" + part_model + "?" + Date.now();
        var url = "app/drawing/standardParts/standardPartsView.html";
        commonService.open(url, data, 'standardPartsViewCtrl', 'lg', $scope.query);
    }

    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };

}]).controller('viewSelectBatchCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.current_batch_selected = "";
    $scope.current_batch = data.current_batch;
    $scope.current_batch_0 = data.current_batch_0;
    $scope.stationL2 = data.stationL2;

    $scope.batch_no = $scope.current_batch;
    //加载"选择批次"界面内容
    $scope.load = function () {
        var url = "findSelectBatchs/" + ($scope.stationL2.is_coding_type ? 3 : 5) + ".do"; //1分拣进行中，2分拣已完成，3打码进行中，4打码已完成，5码盘进行中
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.palletInfors = data;
        });
    };
    $scope.load();

    //查看选择批次
    $scope.viewSelectBatch = function (row) {
        $scope.batch_no = row.id;
        if (row.status == 5) {
            $scope.current_batch_0 = $scope.batch_no;
        }
        $scope.current_batch_selected = $scope.batch_no;
        $scope.cancel();
    };

    //查看当前批次
    $scope.viewCurrentBatch = function () {
        $scope.batch_no = $scope.current_batch_0;
        $scope.current_batch_selected = "";
        $scope.cancel();
    };

    $scope.cancel = function () {
        var obj = {};
        obj.batch_no = $scope.batch_no;
        obj.current_batch_0 = $scope.current_batch_0;
        obj.current_batch_selected = $scope.current_batch_selected;
        $modalInstance.close(obj);
    };

    //行选操作
    $scope.selectBatchNo = [];
    $scope.isSel = function (data) {
        return commonService.isInArray($scope.selectBatchNo, data.id);
    };
    $scope.addSel = function (data) {
        var isIn = commonService.isInArray($scope.selectBatchNo, data.id);
        if (isIn) {
            commonService.removeArrayelement($scope.selectBatchNo, data.id);
        } else {
            $scope.selectBatchNo.push(data.id);
        }
    };
    $scope.selAll = function () {
        if ($scope.isSelAll()) {
            $scope.selectBatchNo = [];
        } else {
            $scope.selectBatchNo = [];
            for (var i = 0; i < $scope.palletInfors.length; i++) {
                $scope.selectBatchNo.push($scope.palletInfors[i].id);
            }
        }
    };

    $scope.isSelAll = function () {
        if ($scope.palletInfors && $scope.palletInfors.length > 0) {
            return $scope.palletInfors.length == $scope.selectBatchNo.length;
        }
        return false;
    };

    $scope.delBatch = function (data) {
        var msg = "是否确认删除该批次？";
        var needDelBatchNo = [];
        if (data) {
            needDelBatchNo.push(data.id);
        } else {
            msg = "是否确认删除选择的批次？";
            for (var i = 0; i < $scope.selectBatchNo.length; i++) {
                needDelBatchNo.push($scope.selectBatchNo[i]);
            }
        }
        if (needDelBatchNo.length == 0) {
            commonService.showErrorMes("请选择批次");
            return;
        }
        commonService.showConMes(msg, function () {
            var url = "delBatchs/" + $scope.stationL2.id + ".do";
            commonService.post(url, needDelBatchNo).success(function (data, status, headers, config) {
                $scope.load();
                if (data.code == 0) {
                    commonService.showMes(data.msg);
                } else {
                    commonService.showErrorMes(data.msg);
                }
            });
        });
    }

}]).controller('passwordValidationCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.palletPosition = data;
    $scope.validation = function () {
        if ($scope.passwordValidation != "" && $scope.passwordValidation != null) {
            console.log("2");
            var url = "stations/passwordValidation.do";
            $scope.ttt = false;
            commonService.post(url, $scope.passwordValidation).success(function (data, status, headers, config) {
                $scope.ttt = data;
                if (data) {
                    $modalInstance.close($scope.palletPosition);
                } else {
                    commonService.showErrorMes("密码输入错误");
                }
            });
        } else {
            commonService.showErrorMes("密码不能为空！");
        }
    };

    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };

}]).controller('pauseConfirmCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.station = data.station;
    $scope.station_no = data.station_no;

    // 继续等待按钮点击事件
    $scope.continueWait = function () {
        $modalInstance.dismiss('continueWait');
    };

    // 立即暂停按钮点击事件
    $scope.pauseNow = function () {
        // 直接关闭模态框并返回标识，让主控制器执行强制报工
        $modalInstance.close('pauseNow');
    };


    // 取消/关闭窗口
    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
}]).controller('forceFinishConfirmCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.station = data.station;
    $scope.station_no = data.station_no;

    // 继续等待按钮点击事件
    $scope.continueWait = function () {
        $modalInstance.dismiss('continueWait');
    };

    // 立即结束按钮点击事件
    $scope.forceFinishNow = function () {
        // 直接关闭模态框并返回标识，让主控制器执行强制结束任务
        $modalInstance.close('forceFinishNow');
    };

    // 取消/关闭窗口
    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
}]);
