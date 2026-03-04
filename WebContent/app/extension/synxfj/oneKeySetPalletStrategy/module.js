angular.module('app')
    .controller('oneKeySetPalletStrategyCtrl', ['$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', function ($scope, commonService, $timeout, $stateParams, $rootScope, $compile) {
        $scope.strategyValue = '';
        $scope.isShow = true;
        $scope.station3List = []

        $scope.confirmReplacement = function (stationNo3List) {
            console.log("$scope.pallet_strategy", $scope.pallet_strategy)
            if ($scope.strategyValue === $scope.pallet_strategy_code) {
                commonService.showErrorMes("打码策略相同，无需更改。")
            }else {
                if ($scope.strategyValue === '') {
                    commonService.showErrorMes("请选择需要更换的码盘策略。")
                } else {
                    var text = $('#strategy option:selected').text();//选中的文本
                    var confirmMsg = "确定要将码盘策略更改为'" + text + " '吗？";
                    commonService.showConMes(confirmMsg, function () {
                        var params = {
                            station3List: $scope.station3List,
                            pallet_strategy: $scope.strategyValue,
                            pallet_strategy_old: $scope.pallet_strategy_code
                        }
                        var url = "extension/synxfj/steelPlateFeeding/confirmReplacement.do";
                        commonService.post(url, params).success(function (data, status, headers, config) {
                            var code = data.code
                            var mes = data.mes
                            if (code === 0) {
                                commonService.showErrorMes(mes)
                            } else if (code === 1) {
                                $scope.query()
                                commonService.showMes("操作成功");
                            } else {
                                commonService.showErrorMes("修改失败")
                            }
                        });

                    });
                }
            }
        };
        $scope.query = function () {
            var url = "extension/synxfj/steelPlateFeeding/queryMes.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.station3List = data.station3List
                $scope.pallet_strategy = data.pallet_strategy
                $scope.pallet_strategy_code = data.pallet_strategy_code
                if ($scope.station3List.length === 0){
                    $scope.isShow = false;
                }
            });
        }
        $scope.query()
    }]);
