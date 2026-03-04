angular.module('app')
	.controller('loginCtrl', ['$rootScope', '$scope', '$http', '$state', 'commonService','$timeout','$window','$stateParams', function($rootScope, $scope, $http, $state, commonService,$timeout,$window,$stateParams) {
		$scope.not_verify_code = $stateParams.user;
		var store = window.sessionStorage;
		if(store.getItem("not_verify_code") && store.getItem("not_verify_code")!=='' ){
			$scope.not_verify_code = store.getItem("not_verify_code");
		}
		$scope.login = function(type) {//debugger
			var key = "TJPDSOFT";
			var user = {};
			user.code = type !== 1?commonService.eds($scope.user.code, key):$scope.not_verify_code;
			if(type !== 1){
				user.password = commonService.eds($scope.user.password, key);
			}
			$http({
				method: type != 1?'post':'get',
				url:  type !== 1?"user/login.do":"loginNotVerify.do",
				params: user
			}).success(function(data, status, headers, config) {
				$rootScope.cur_user = data.user;
				$rootScope.auths = data.auths;
				$rootScope.roles = data.roles;
				$rootScope.sys_code = data.sys_code;
				commonService.comparisonUrl(data.monitor_center_url);
				store.setItem("currentUser", JSON.stringify($rootScope.cur_user)); //用户信息存入
				store.setItem("authorityList", $rootScope.auths);
				store.setItem("roles", JSON.stringify($rootScope.roles));
				store.setItem("sys_code",$rootScope.sys_code);
				store.setItem("not_verify_code",type !== 1?"":$scope.not_verify_code);
				$state.go("app.index");
				$rootScope.login_mes = "";
				store.setItem("isMatchigRole", false);
				store.setItem("isSysAdmin", -1); // 是否具备管理员权限 1：具备 -1：不要具备
				for(var i=0;i<data.roles.length;i++){
					if(data.roles[i].includes('matching')){
						$rootScope.isMatchigRole = true;
						store.setItem("isMatchigRole", true);
					}
					if(data.roles[i].includes('Admin') || data.roles[i].includes('admin')){
						$rootScope.isSysAdmin = 1;
						store.setItem("isSysAdmin", 1);
					}
				}
			});
		};
		if($scope.not_verify_code && $scope.not_verify_code!=='' ){
			$scope.login(1);
		}
		$scope.retrievePassword=function(){
			$state.go("retrievePassword");
		}
	}]).controller('menuController', ['$rootScope', '$scope', '$state', '$http','authService','$timeout','commonService', function($rootScope, $scope, $state, $http,authService,$timeout,commonService) {
		var store = window.sessionStorage;
		authService.loadData();
		$scope.logout = function() {
			window.sessionStorage.clear();
			var href = window.location.href;
			href = href.substring(0, href.indexOf("#"));
			$http.post("logout.do").success(function(data, status, headers, config) {
				window.location.href = href;
				$timeout(function(){
					window.location.reload();
				},50,false);
			});
		};
		// 是否具备管理员权限 1：具备 -1：不要具备
		$rootScope.isSysAdmin = store.getItem("isSysAdmin");
		$scope.refreshCach = function () {
			commonService.post("stations/refreshCach.do").success(function (data, status, headers, config) {
				commonService.showMes("成功刷新！");
				$timeout(function(){
					window.location.reload();
				},50,false);
			});
		}
		//新窗口打开监控中心
		$scope.openMonitoringCenter = function() {
			window.open(store.getItem("monitor_center_url"),'iicpHome');
		};
		$scope.changeTheme = function(theme) {
			store.setItem("theme", theme);
			$rootScope.theme = theme;
		};
		$scope.loadMenu=function(){
			$http.post("getMenuData.do").success(function(data, status, headers, config) {
				$scope.menus=data;
				$timeout(function(){
					$("#left_menu").tree({
						'animate' : false
					});
					
				},100,false);
			});
			
		}
		$scope.loadMenu();

		//通知中控重新加载“参数表（PARAMS）”、“工件尺寸类型表（PART_SIZE_TYPES）”和“工位表（STATIONS）”
		$rootScope.refreshCenterDate = function (){
			$http.post("notifyConfigTableDataChanged.do").success(function(data, status, headers, config) {});
		}

		//通知中控重新加载“托盘类型配置表（PALLET_TYPES）”、“托盘位置配置表（PALLET_POSITIONS）”或“工位托盘关系表（STATION_PALLET_RELATIONS）”
		$rootScope.notifyPalletTableDataChanged = function (){
			$http.post("notifyPalletTableDataChanged.do").success(function(data, status, headers, config) {});
			/*commonService.post(window.sessionStorage.getItem("monitor_center_url")+"/iicp/drawing/legacy/notifyPalletTableDataChanged").success(function(data, status, headers, config) {
				console.log("通知托盘配置表数据更新",data)
			});*/
		}

		$rootScope.saveDoubleDecimal = function(name){
			var val = 0;
			var split = name.split(".");
			if(split.length>1)
				val = this[split[0]][split[1]];
			else
				val = this[name];
			if(!isFinite(val) || (val).indexOf(".")==-1)
				return;
			val = val*1;
			if(split.length>1)
				this[split[0]][split[1]] = Math.round(val * 100) / 100;
			else
				this[name] = Math.round(val * 100) / 100;
		}

		/**
		 * 查看缩略图
		 * @param data
		 */
		$rootScope.viewPic = function (dataUrl) {
			//let dataUrl = $scope.iicp_url + "/iicp/cloud/image/22/" + casing_model + "?" + Date.now()
			dataUrl += "?" + Date.now();
			let url = "app/drawing/standardParts/standardPartsView.html";
			commonService.open(url, dataUrl, 'standardPartsViewCtrl', 'lg', $scope.query);
		}
	}]).factory('httpInterceptor', ["$q", "$location", "$rootScope", "messageboxService", function($q, $location, $rootScope, messageboxService) {
		var interceptor = {
			'request': function(config) {
				return config;
			},
			'response': function(response) {
				return response;
			},
			'requestError': function(rejection) {
				$rootScope.loading = false;
				return $q.reject(rejection);
			},
			'responseError': function(rejection) {
				$rootScope.loading = false;
				if(rejection.status == 400 || rejection.status == 415) {
					messageboxService.showWarnMes("请求错误->参数绑定错误");
				} else if(rejection.status == 404) {
					messageboxService.showWarnMes("您所访问的页面异常");
				}
				//业务异常
				else if(rejection.status == 450) {
					messageboxService.showErrorMes(rejection.data.message);
				} else if(rejection.status == 460) {
					$rootScope.login_mes = rejection.data.message;
				} else if(rejection.status == 461) {
					messageboxService.showErrorMes("用户没有操作权限！");
				} else if(rejection.status == 462) {
					//messageboxService.showErrorMes("session失效,请重新登录！");
					//$location.path("/login");
					var href=window.location.href;
					href=href.substring(0,href.indexOf("#"));
					window.location.href=href;
				} else if(rejection.status == 463) {
					messageboxService.showErrorMes("当前用户已经登录,不允许登录");
				} else if(rejection.status == 464) {
					messageboxService.showWarnMes("当前记录已被其他用户更新，请重新加载后再试。");
				} else if(rejection.status == 465) {
					messageboxService.showErrorMes("当前数据已经使用，不允许删除");
				} else if(rejection.status == 500) {
					messageboxService.showErrorMes("内部服务器错误,请联系管理员！");
				}else if(rejection.status == 469) {
					messageboxService.showErrorMes("安全认证失败,请联系管理员！");
				}
				return $q.reject(rejection);
			}
		};
		return interceptor;
	}]).factory('loadingInterceptor', ["$rootScope", function($rootScope) {
		var loadingInterceptor = {
				request: function(config) {
					var isShow = true;
					var url = config.url;
					if(isShow&&url.indexOf("no_loading")<0) {
						$rootScope.loading = true;
					}
					config.requestTimestamp = new Date().getTime();
					return config;
				},
				response: function(response) {
					$rootScope.loading = false;
					response.config.responseTimestamp = new Date().getTime();
					return response;
				}
			};
			return loadingInterceptor;
		}]);