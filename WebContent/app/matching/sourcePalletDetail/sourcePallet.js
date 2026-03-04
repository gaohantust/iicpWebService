angular.module('app')
    .controller('sourcePalletCtrl', ['$scope', 'commonService', '$stateParams', '$window', 'data', '$modalInstance', function ($scope, commonService, $stateParams, $window, data, $modalInstance) {
        //var stationNo3 = $stateParams.stationNo3;
        $scope.query = function () {
            var stationNo3 = data
            if (stationNo3 !== null && stationNo3 !== "" && stationNo3 !== undefined) {
                var url = 'stations/queryInfo.do'
                commonService.post(url, stationNo3).success(function (data, status, headers, config) {
                    $scope.sourceInfos = data
                })
            }
        };
        $scope.takenAway = function (source_pallet_no) {
            commonService.showConMes("确认拉走该托盘吗？", function () {
                var url = 'stations/takenAway.do'
                commonService.post(url, source_pallet_no).success(function (data, status, headers, config) {
                    console.log("data",data);
                    if (!data){
                        console.log("data222",data);
                        commonService.showErrorMes("托盘使用中，不能拉走托盘。")
                    }else {
                        commonService.showMes("操作成功。")
                    }
                    $scope.query();
                })
            });
        }
        $scope.goBack = function () {
            $window.history.back();
        }
        $scope.query();
        $scope.cancel = function () {
            $modalInstance.dismiss('cancel');
        };
    }]);
