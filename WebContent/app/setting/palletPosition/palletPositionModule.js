angular.module('app')
    .controller('palletPositionCtrl', ['$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', function ($scope, commonService, $timeout, $stateParams, $rootScope, $compile) {
        $scope.stationSelect = 'all';
        $scope.palletSelect = 'all';

        /** 优化光标悬浮高亮显示样式 **/
        $scope.mouseFlag = -1;
        $scope.mouse_over = function (mouse_flag) {
            $scope.mouseFlag = mouse_flag;
        }
        $scope.mouse_out = function () {
            $scope.mouseFlag = -1;
        }

        //查询托盘信息
        // 就绪状态 0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换 ，6需初始化
        $scope.queryPallet = function (pallet_position_no) {
            var url = "palletBasicController/findPalletInformation.do";
            var obj = {
                station_id: $scope.stationSelect,
                pallet_position_no: pallet_position_no
            };
            commonService.post(url, obj).success(function (data, status, headers, config) {
                if (data && data.length > 0) {
                    for (var i = 0; i < data.length; i++) {
                        var pallet_status = data[i].status;
                        if (0 == pallet_status) { //0未就绪
                            data[i].pallet_status_class = "status_orange";
                        } else if ("1" == pallet_status) { //1已就绪
                            data[i].pallet_status_class = "status_green";
                        } else if (2 == pallet_status) { //2待更换（插入待更换表中）
                            data[i].pallet_status_class = "status_blue";
                        } else if (3 == pallet_status) { //3更换中（发送成功）
                            data[i].pallet_status_class = "status_blue";
                        } else if (4 == pallet_status) { //4发送更换报文失败
                            data[i].pallet_status_class = "status_red";
                        } else if (5 == pallet_status) { //5需更换 紫色
                            data[i].pallet_status_class = "status_5";
                        } else if (6 == pallet_status) { //6需初始化 粉色
                            data[i].pallet_status_class = "status_6";
                        } else {
                            data[i].pallet_status_class = "";
                        }
                    }
                }
                $scope.pallets = data;
            });
        };

        $scope.oneKeyCallEmptyPallet = function () {
            var msg = "是否一键呼叫所有工位下的空托盘？";
            if($scope.stationSelect != undefined && $scope.stationSelect !=='' && $scope.stationSelect !=='all' ){
                msg = "是否一键呼叫指定工位下的空托盘？";
            }
            commonService.showConMes(msg, function () {
                var url = "stations/callEmptyPallet/station.do";
                commonService.post(url,  $scope.stationSelect).success(function (data, status, headers, config) {
                    if (data == 1) {
                        commonService.showMes("呼叫空托盘成功！");
                        $scope.query();
                    } else {
                        commonService.showMes("呼叫空托盘失败！");
                    }
                });
            });
        };

        $scope.query = function () {
            $scope.has_pallets_stations = [];
            $scope.old_stations = [];
            var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/stations";
            var obj = {status: ($scope.standard_status == '' || $scope.standard_status == undefined ? -3 : $scope.standard_status * 1)};
            commonService.post(url, obj).success(function (data, status, headers, config) {
                if (data.code != 0) {
                    commonService.showErrorMes(data.message);
                } else {
                    $scope.old_stations = data.data;
                    for (var i = 0; i < $scope.old_stations.length; i++) {
                        var stationLevel1 = $scope.old_stations[i].stationLevel;
                        var hasPallets = $scope.old_stations[i].hasPallets;
                        var id1 = $scope.old_stations[i].id;
                        if (stationLevel1 != 1) {
                            continue;
                        }
                        if (hasPallets) {
                            var obj = {};
                            obj.level = 1;
                            obj.no = $scope.old_stations[i].stationNo;
                            obj.name = $scope.old_stations[i].stationName+'('+$scope.old_stations[i].stationNo+')';
                            $scope.has_pallets_stations.push(obj)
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
                                //obj.name = $scope.old_stations[i].stationName + "_" + $scope.old_stations[j].stationName;
                                obj.name = $scope.old_stations[j].stationName+'('+$scope.old_stations[j].stationNo+')';
                                $scope.has_pallets_stations.push(obj)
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
                                    //obj.name = $scope.old_stations[i].stationName + "_" + $scope.old_stations[j].stationName + "_" + $scope.old_stations[k].stationName;
                                    obj.name = $scope.old_stations[k].stationName+'('+$scope.old_stations[k].stationNo+')';
                                    $scope.has_pallets_stations.push(obj)
                                }
                            }
                        }
                    }
                }
            });
            $scope.queryPallet('all');
        };
        $scope.query();
        /* //查询码盘工位
         $scope.query = function () {
             var url = "palletBasicController/findStation.do";
             commonService.post(url).success(function (data, status, headers, config) {

             });
         };*/


        //初始化托盘
        $scope.initPallet = function (pallet_position_no) {
            var url = "palletBasicController/initPallet.do";
            commonService.showConMes("请确保当前工位安全，如在抓件工程中操作会造成硬件损失，确定要手动更换虚拟托盘吗？", function () {
                commonService.post(url, pallet_position_no).success(function (data, status, headers, config) {
                    $scope.query();
                    commonService.showMes("托盘初始化命令已发送到中控系统，初始化过程需要花费一定时间，请耐心等待。");
                });
            });
        };

        //更换托盘
        $scope.replacePallet = function (pre_qty,pallet_position_no) {
            /*if (pre_qty == 0) {
                commonService.showErrorMes("当前托盘未码放工件无需更换托盘。");
                return;
            }*/
            commonService.showConMes("确定要更换托盘吗？", function () {
                commonService.post("stations/changePallet/1.do", pallet_position_no).success(function (data, status, headers, config) {
                    $scope.query();
                    commonService.showMes("托盘更换命令已发送到中控系统，更换过程需安花费一定时间，请耐心等待。");
                })
            });
        };
        //拉走托盘
        $scope.drawAwayPallet = function (pre_qty,pallet_position_no) {
            commonService.showConMes("确定要拉走托盘吗？", function () {
                commonService.post("stations/changePallet/7.do", pallet_position_no).success(function (data, status, headers, config) {
                    $scope.query();
                    commonService.showMes("托盘拉走命令已发送到中控系统，拉走过程需安花费一定时间，请耐心等待。");
                })
            });
        };

        $scope.confirmPalletResult = function (pallet_no,is_not_return,pre_qty,palletized_qty,pallet_position_no) {
            var param = {};
            param.pallet_no = pallet_no;
            param.name = "码盘";
            if (is_not_return == 1){
                console.log("is_not_return",is_not_return)
                var url1 = "app/setting/palletPosition/confirmPalletResult.html";
                commonService.open(url1, param, 'confirmPalletResultCtrl', 'xlg', $scope.query);
           // } else if (pre_qty != palletized_qty){
            } else {
                param.pallet_position_no = pallet_position_no;
                param.palletized_qty = palletized_qty;
                param.pre_qty = pre_qty;
                console.log("pre_qty,palletized_qty",pre_qty+"----------"+palletized_qty)
                var url2 = "app/setting/palletPosition/confirmPalletBox.html";
                commonService.open(url2, param, 'confirmPalletBoxCtrl', 'width:25%;height:25%;max-width:25%;max-height:25%',$scope.query);
            }
        };

        $scope.palletVisualization = function (pallet_no) {
            window.open(window.sessionStorage.getItem("monitor_center_url")+'/pallet/palletVisualization?palletPositionNo='+pallet_no, 'palletVisualization');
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
    }]);
