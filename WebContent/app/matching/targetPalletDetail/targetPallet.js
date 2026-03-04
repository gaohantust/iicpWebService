angular.module('app')
    .controller('targetPalletCtrl', ['$scope', 'commonService', '$stateParams','$window','data','$modalInstance', function ($scope, commonService, $stateParams,$window,data,$modalInstance) {
        // var stationNo3 = $stateParams.stationNo3;
        $scope.query = function () {
            var stationNo3 = data;
            if (stationNo3 !== null && stationNo3 !== "" && stationNo3 !== undefined){
                var url = 'stations/queryInfo2.do'
                commonService.post(url, stationNo3).success(function (data, status, headers, config) {
                    $scope.targetInfos=data
                    console.log("$scope.targetInfos",$scope.targetInfos)
                    console.log(",$scope.targetInfos[0].formData",$scope.targetInfos[0].formData)
                })
            }
        };
        $scope.goBack = function (){
            $window.history.back();
        }
        $scope.query();
        $scope.cancel = function () {
            $modalInstance.dismiss('cancel');
        };
    }]);
