angular.module('app')
    .controller('confirmPalletResultCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout', '$stateParams', '$rootScope', '$compile', function ($scope, commonService, $modalInstance,data, $timeout, $stateParams, $rootScope, $compile) {
        $scope.selectResults = [];
        $scope.pallet_no = data.pallet_no;
        $scope.station_no2 = data.station_no2;
        $scope.name = data.name;
        $scope.isSel = function (data) {
            return commonService.isInArray($scope.selectResults, data.id);
        };
        $scope.addSel = function (data) {
            var isIn = commonService.isInArray($scope.selectResults, data.id);
            if (isIn) {
                commonService.removeArrayelement($scope.selectResults, data.id);
            } else {
                $scope.selectResults.push(data.id);
            }
        };
        $scope.selAll = function () {
            if ($scope.isSelAll()) {
                $scope.selectResults = [];
            } else {
                $scope.selectResults = [];
                for (var i = 0; i < $scope.pages.rows.length; i++) {
                    $scope.selectResults.push($scope.pages.rows[i].id);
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
            var url = "gotPositionNotReturnResultController/query.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            if($scope.pallet_no){
                condition.filters.push({
                    "property": "pallet_no",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.pallet_no
                });
            }
            if($scope.station_no2){
                condition.filters.push({
                    "property": "station_no2",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.station_no2
                });
            }
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                $timeout(function(){
                    for (var i = 0; i < $scope.pages.rows.length; i++) {
                        commonService.showBigPic("confirm_pallet_result_table"+i,window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.pages.rows[i].part_model+"?"+Date.now());
                    }
                },200);
            });

        };
        $scope.query();

        $scope.palletConfirm = function(param){
            if($scope.selectResults.length == 0){
                commonService.showErrorMes("请选择需要人工"+$scope.name+"的工件。");
                return;
            }
            var confirmMsg = "是否确认"+$scope.name+"成功？";
            if(param == 2){
                confirmMsg = "是否确认"+$scope.name+"失败？";
            }
            var params={};
            params.type = param;
            params.ids = $scope.selectResults;
            params.name = $scope.name == "打码"?"dm":"mp";
            commonService.showConMes(confirmMsg, function () {
                var url = "gotPositionNotReturnResultController/palletConfirm.do";
                commonService.post(url, params).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功");
                    $scope.query();
                });
            });
        };

    }]);
