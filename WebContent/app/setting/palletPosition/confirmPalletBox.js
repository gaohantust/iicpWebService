angular.module('app')
    .controller('confirmPalletBoxCtrl', ['$scope', 'commonService','$modalInstance', 'data','$timeout', function ($scope, commonService,$modalInstance,data,$timeout) {
        console.log("data---------------",data);
        $scope.palletized_qty=data.palletized_qty
        $scope.pre_qty=data.pre_qty
        $scope.setUp = function(param){
            var confirmMsg = "是否确认将该托盘的已码放数量设置为预码放数量吗？";
            if(param == 2){
                confirmMsg = "是否确认将该托盘的预码放数量设置为已码放数量吗？";
            }
            var jsonObject = {
                pallet_no:data.pallet_no,
                pallet_position_no:data.pallet_position_no,
                type:param //1将该托盘的已码放数量设置为预码放数量  2将该托盘的预码放数量设置为已码放数量
            }
            commonService.showConMes(confirmMsg, function () {
                var url = "gotPositionNotReturnResultController/setUpResult.do";
                commonService.post(url, jsonObject).success(function (data, status, headers, config) {
                    commonService.showMes("操作成功");
                    $timeout(function(){
                        $modalInstance.close();
                    },2000);
                });
            });
        };
        $scope.cancel = function() {
            $modalInstance.close();
        };
    }]);
