angular.module('app')
	.controller('userListCtrl', ['$scope', 'commonService', function($scope, commonService) {
		$scope.query = function() {
			var condition = $scope.queryCondition;
			var url = "user/query.do";
			commonService.post(url, condition).success(function(data, status, headers, config) {
				$scope.users = data;
			});
		};
		$scope.edit = function(id) {
			var url = 'app/system/user/edit.html';
			commonService.open(url, id, 'userEditCtrl', '', $scope.query);
		};
		$scope.remove = function(id,valid) {
//			if(valid=='Y'){
//				commonService.showErrorMes("当前用户为启用状态，请先禁用后删除！");
//				return;
//			}
			commonService.post("user/getUserAuthority.do", id).success(function(data, status, headers, config) {
				if(data>0){
					commonService.showErrorMes("当前用户已分配角色，不允许删除！");
					return;
				}else{
					commonService.showConMes("你确定删除吗？", function() {
						var url = "user/delete.do";
						commonService.post(url, id).success(function(data, status, headers, config) {
							$scope.query();
							commonService.showMes("删除成功！");
						});
					});
				}
			});
		};
		$scope.startUser = function(user) {
			var data = {};
			data.id = user.id;
			data.state = true;
			commonService.post("user/changeValidate.do", data).success(function(data, status, headers, config) {
				$scope.query();
			});
		};
		$scope.stopUser = function(user) {
			var data = {};
			data.id = user.id;
			data.state = false;
			commonService.post("user/changeValidate.do", data).success(function(data, status, headers, config) {
				$scope.query();
			});
		};
		$scope.role = function(id) {
			var url = 'app/system/role/assRole.html';
			commonService.open(url, id, 'assRoleCtrl', '');
		};
		$scope.resetPasword = function(id) {
			commonService.showConMes("您确定将密码重置为123456吗？", function() {
				var url = "user/resetpassword.do";
				commonService.post(url, id).success(function(data, status, headers, config) {
					commonService.showMes("重置成功！");
				});
			});
		};
		$scope.query();
	}]).controller('userEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		$scope.title="新增用户";
		if(data!=undefined){
			$scope.title="修改用户";
		}
		$scope.load = function(id) {
			var url = "user/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.user = data;
			});
		};
		$scope.save = function() {
			var url = "user/save.do";
			commonService.post(url, $scope.user).success(function(data, status, headers, config) {
				$modalInstance.close(data);
				commonService.showMes("保存成功");
			});
		};
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		if(data) {
			$scope.load(data);
		}
	}]).controller('userPwdCtrl', ['$scope', 'commonService', '$state', function($scope, commonService, $state) {
		$scope.save = function() {
			if($scope.npwd1 != $scope.npwd2) {
				commonService.showErrorMes("两次密码不一致，不能修改密码！");
				return;
			}
			var url = "user/pwd.do";
			var data = {};
			var key = "TJPDSOFT";
			data.pwd = commonService.eds($scope.opwd, key);
			data.new_pwd = commonService.eds($scope.npwd1, key);
			commonService.post(url, data).success(function(data, status, headers, config) {
				commonService.showMes("密码修改成功，请重新登录");
				commonService.post("logout.do");
				$state.go("login");
			});
		};
	}]).controller('userInfoCtrl', ['$scope', 'commonService', '$state', function($scope, commonService, $state) {
		commonService.post("user/getInfo.do").success(function(data, status, headers, config) {
			$scope.user = data.user;
			$scope.loadfile = data.files;
		});
		$scope.uploadConfig = {};
		$scope.uploadConfig.mime_types = [{ title: '图片', extensions: 'jpg,gif,png' }];
		$scope.uploadConfig.max_file_size = '1mb';
		$scope.save = function() {
			var url = "user/updateInfo.do";
			var data = {};
			data.user = $scope.user;
			data.files = $scope.files;
			commonService.post(url, data).success(function(data, status, headers, config) {
				$scope.user = data.user;
				$scope.loadfile = data.files;
				commonService.showMes("修改成功");
			});
		};

	}]).controller('retrievePasswordCtrl', ['$scope', 'commonService', '$state', function($scope, commonService, $state) {
		$scope.goLogin=function(){
			$state.go("login");
		}
		$scope.save = function() {
			var url="user/retrievepassword.do";
			commonService.post(url, $scope.user).success(function(data, status, headers, config) {
				if(data.suc){
					commonService.showMes(data.mes);
					$state.go("login");
				}else{
					commonService.showErrorMes(data.mes);
				}
			});
		};
	}]);