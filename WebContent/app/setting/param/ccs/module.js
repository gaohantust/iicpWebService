 angular.module('app')
	.controller('ccsParamsCtrl', ['$scope', 'commonService','$rootScope', function($scope, commonService,$rootScope) {
		$scope.query = function() {
			commonService.post("params/getParams/ccs.do").success(function(data, status, headers, config) {
				$scope.paperPages = data;
			});
		};
		$scope.save = function() {
			commonService.post("params/saveCcsParam.do", $scope.paperPages).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$scope.query();
				$rootScope.refreshCenterDate();
			});
		};
		$scope.query();
	}]);