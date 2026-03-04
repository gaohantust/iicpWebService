angular.module('app')
    .controller('confirmResultCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout', '$stateParams', '$rootScope', '$compile', function ($scope, commonService, $modalInstance,data, $timeout, $stateParams, $rootScope, $compile) {
        $scope.selectResults = [];
        $scope.pagesData = [];
        $scope.pallet_no = data.pallet_no;
        $scope.station_no2 = data.station_no2;
        $scope.isSel = function (data) {
            return commonService.isInArray($scope.selectResults, data.id);
        };
        $scope.addSel = function (data) {
            var isIn = commonService.isInArray($scope.selectResults, data.id);
            if (isIn) {
                commonService.removeArrayelement($scope.selectResults, data.id);
                commonService.removeArrayelement($scope.pagesData, data);
            } else {
                $scope.selectResults.push(data.id);
                $scope.pagesData.push(data);
            }
        };
        $scope.selAll = function () {
            if ($scope.isSelAll()) {
                $scope.selectResults = [];
                $scope.pagesData = [];
            } else {
                $scope.selectResults = [];
                $scope.pagesData = [];
                for (var i = 0; i < $scope.pages.rows.length; i++) {
                    $scope.selectResults.push($scope.pages.rows[i].id);
                    $scope.pagesData.push($scope.pages.rows[i]);
                }
            }
        };
        $scope.isSelAll = function () {
            if ($scope.pages && $scope.pages.rows.length > 0) {
                return $scope.pages.rows.length == $scope.selectResults.length;
            }
            return false;
        };
        //关闭
        $scope.cancel = function() {
            $modalInstance.close();
        };
        $scope.query = function(){
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.filters.push({
                "property": "task_no",
                "operator": "eq",
                "type": 'String',
                "value": data.task_no
            });
            condition.filters.push({
                "property": "station_no3",
                "operator": "eq",
                "type": 'String',
                "value": data.station_no3
            });
            var url = "stations/queryCodingPart.do";
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                $scope.isShowArrange = false;
                if (data.rows[0].structure_model != null &&data.rows[0].structure_model  !=""){
                    $scope.isShowArrange=true;
                }
                $timeout(function(){
                    for (var i = 0; i < $scope.pages.rows.length; i++) {
                        commonService.showBigPic("confirm_result_table"+i,window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.pages.rows[i].part_model+"?"+Date.now());}
                },200);
            });

        };
        $scope.query();

        $scope.palletConfirm = function(param){
            if($scope.selectResults.length == 0){
                commonService.showErrorMes("请先选择需要人工确认码盘结果的工件。");
                return;
            }
            var confirmMsg = "是否确认码盘成功？";
            if(param == 2){
                confirmMsg = "是否确认码盘失败？";
            }
            var params={};
            params.type = param;
            params.data = $scope.pagesData;
            commonService.showConMes(confirmMsg, function () {
                var url = "stations/codingDisk.do";
                commonService.post(url, params).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功");
                    $timeout(function(){
                        $scope.query();
                    },1000);


                });
            });
        };

    }]);
