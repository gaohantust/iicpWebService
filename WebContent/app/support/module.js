angular.module('app')
    .controller('supportListCtrl', ['$scope', 'commonService', '$interval', '$rootScope', '$timeout', '$state', function ($scope, commonService, $interval, $rootScope, $timeout, $state) {

        //从工位表中取级别为1，状态为启用，并且工位类型不为人工分拣，按照顺序号排序。
        $scope.getSteelStations = function () {
            var url = "supportController/findLevelOneStation.do";
            // 读取页面所使用的参数
            commonService.post(url, "").success(function (data, status, headers, config) {
                $scope.loadEnableStations = data;
                $scope.changeStation($scope.loadEnableStations[0]);
            });
        }
        $scope.getSteelStations();
        $scope.checkStation = "";
        //更换工位
        $scope.changeStation = function (station) {
            $scope.currentStation = station;
            var stationNo = station.stationNo;
            var url = "supportController/findLevelTwoStations.do"
            commonService.post(url, stationNo).success(function (data, status, headers, config) {
                $scope.realStationInfo = data;
                if ($scope.realStationInfo.length>0){
                    $scope.checkStation = $scope.realStationInfo[0].stationNo;
                }else {
                    $scope.checkStation = "";
                }

            });
        }

        /**********************************************桁架码盘***************************************/
        //开始码盘
        $scope.HJMPStartPallet = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "trussPalletController/startPallet.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //完成码盘
        $scope.HJMPFinishPallet = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "trussPalletController/palletComplete.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //批次跳过
        $scope.HJMPBatchJump = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "trussPalletController/skipPallet.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //任务重置
        $scope.HJMPResetMission = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "trussPalletController/resetMission.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        /******************************************桁架分拣**********************************************/
        //开始分拣
        $scope.HJFJStartSorting = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "TrussSortingController/startSorting.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //完成分拣
        $scope.HJFJSortingComplete = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "TrussSortingController/sortingComplete.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //强制结束
        $scope.HJFJForceFinishSorting = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "TrussSortingController/forceFinishSorting.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //任务重置
        $scope.HJFJResetMission = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "TrussSortingController/resetMission.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        /******************************************机器人分拣**********************************************/
        //开始分拣
        $scope.JQRFJStartSorting = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "RobotSortingController/startSorting.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //完成分拣
        $scope.JQRFJSortingComplete = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "RobotSortingController/sortingComplete.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //强制结束
        $scope.JQRFJForceFinishSorting = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "RobotSortingController/forceFinishSorting.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        //任务重置
        $scope.JQRFJResetMission = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "RobotSortingController/resetMission.do"
                commonService.post(url, $scope.checkStation).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }


        /*************************************************机器人码盘**************************************/
        //开始码盘
        $scope.JQRMPStartPallet = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "robotPalletController/startPallet.do"
                commonService.post(url, "").success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        /******************************************桁架打码**********************************************/
        $scope.HJDMStartCoding = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "bigPartCodingController/startCoding.do"
                commonService.post(url, "").success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
        $scope.HJDMBatchJump = function () {
            commonService.showConMesLeftRight("请选择要跳过左侧还是右侧的打码批次？", function() {
                var url = "bigPartCodingController/skipCoding.do"
                commonService.post(url,$rootScope.leftRight).success(function (data, status, headers, config) {
                    commonService.showMes("成功跳过"+($rootScope.leftRight==1?"左":"右")+"侧打码批次")
                });
            });
        }
        /*************************************************机器人打码**************************************/
        //开始打码
        $scope.JQRDMStartCoding = function () {
            commonService.showConMes("确定执行该操作吗？", function() {
                var url = "smallPartCodingController/startCoding.do"
                commonService.post(url, "").success(function (data, status, headers, config) {
                    commonService.showMes("操作成功")
                });
            });
        }
    }]);