 angular.module('app')
	.controller('suckerParamsCtrl', ['$scope', 'commonService','$rootScope', function($scope, commonService, $rootScope) {
		$scope.query = function() {
			commonService.post("params/getParams/sucker.do").success(function(data, status, headers, config) {
				$scope.paperPages = data;
			});
		};

		/**
		 * 将系统参数保存到参数表
		 */
		$scope.save = function() {
			commonService.post("params/saveSucker.do", $scope.paperPages).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$scope.query();
				$rootScope.refreshCenterDate();
			});
		};
		$scope.query();
	}]);