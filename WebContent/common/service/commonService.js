/**
 * 常用服务
 * AT:2015-10-28 09:41:50
 * BY:TONGLZ
 */
angular.module("serviceModule").factory('commonService', ['messageboxService', '$http', '$modal','$timeout', function(messageboxService, $http, $modal,$timeout) {
	return {
		messageboxService: messageboxService,
		$http: $http,
		$modal: $modal,
		post: $http.post,
		isInArray: function(arr, ele) {
			var exp = String.fromCharCode(2);
			var reg = new RegExp(exp + ele + exp);
			return(reg.test(exp + arr.join(exp) + exp));
		},
		removeArrayelement: function(arr, ele) {
			var length = arr.length;
			for(var i = length - 1; i >= 0; i--) {
				if(arr[i] == ele) {
					arr.splice(i, 1);
					return i;
				}
			}
		},
		getDate: function() {
			return new Date();
		},
		getDateyyyyMMdd: function() {
			var date = new Date();
			var dt = new Date(date.getFullYear(), date.getMonth(), date.getDate());
			return dt;
		},
		addDay: function(date, day) {
			var temp = new Date(date);
			temp = temp.valueOf();
			temp = temp + day * 24 * 60 * 60 * 1000;
			return new Date(temp);
		},
		getMinDate: function(date) {
			return new Date(date.getFullYear(), date.getMonth(), date.getDate());
		},
		getMaxDate: function(date) {
			var minDate = this.getMinDate(date);
			minDate = minDate.valueOf();
			minDate += 23 * 60 * 60 * 1000;
			minDate += 59 * 60 * 1000;
			minDate += 59 * 1000;
			return new Date(minDate);
		},
		open: function(url, param, ctrl, size, callback,keyboard) {
			var options = {
				templateUrl: url,
				size: size,
				backdrop: false,
				controller: ctrl,
				resolve: {
					data: function() {
						return param;
					}
				}
			};
			if(keyboard != undefined){
				options.keyboard=keyboard;
			}
			var modalInstance = $modal.open(options);
			modalInstance.result.then(function(data) {
				if(data){
					callback(data);
				}else{
					callback();
				}
			}, function() {});
		},
		comparisonUrl : function(monitor_center_url){
			if(monitor_center_url){
				var store = window.sessionStorage;
				//后台缓存IP前缀
				var session_url_ip = monitor_center_url.substring(0, monitor_center_url.lastIndexOf(":"));
				//监控中心网址前缀默认值
				var monitor_center_url_ip = "http://127.0.0.1";
				var monitor_center_url_port = "9999";
				//当前访问IP前缀
				var cur_href = window.location.href;
				var cur_href_ip = cur_href.substring(0, cur_href.indexOf("/#"));
				if(session_url_ip == monitor_center_url_ip && session_url_ip != cur_href_ip){ //如果后台缓存监控中心网址前缀为默认值并且不为当前浏览器访问IP，需要进行替换
					monitor_center_url = cur_href_ip + ":" + monitor_center_url_port;
				}
				store.setItem("monitor_center_url",monitor_center_url);
			}
		},
		//大图预览功能
		showBigPic: function(ID,ORIGINAL_URL,HD_URL) {
			if(HD_URL == undefined || HD_URL.length == 0){
				HD_URL = [];
				HD_URL.push(ORIGINAL_URL);
			}
			if(document.querySelector('#'+ID)!=null){
				var vm = document.querySelector('#'+ID).__vue__;
				if(vm ){
				//	if(vm.url==undefined){
						vm.url = ORIGINAL_URL;
						vm.srcList = HD_URL;
						vm.$mount('#'+ID);
				//	}
				}else{
					new Vue({
						data: {
							url: ORIGINAL_URL, //初始图
							srcList: HD_URL //高清图数组
						}
					}).$mount('#' + ID);
				}
			}
		},
		showMes: function(mes) { messageboxService.showMes(mes); },
		showErrorMes: function(mes) { messageboxService.showErrorMes(mes); },
		showConMes: function(mes, callback) { messageboxService.showConMes(mes, callback); },
		showConMesLeftRight: function(mes, callback) { messageboxService.showConMesLeftRight(mes, callback); },
		eds: function(message, key) {
			var keyHex = CryptoJS.enc.Utf8.parse(key);
			var encrypted = CryptoJS.DES.encrypt(message, keyHex, {
				mode: CryptoJS.mode.ECB,
				padding: CryptoJS.pad.Pkcs7
			});
			return encrypted.toString();
		},
		uuid: function() {
			var s = [];
			var hexDigits = "0123456789abcdef";
			for(var i = 0; i < 36; i++) {
				s[i] = hexDigits.substr(Math.floor(Math.random() * 0x10), 1);
			}
			s[14] = "4";
			s[19] = hexDigits.substr((s[19] & 0x3) | 0x8, 1);
			s[8] = s[13] = s[18] = s[23] = "-";
			var uuid = s.join("");
			return uuid;
		},
		/**
		 * 获取图片网络地址
		 * url 绝对地址
		 * imgType 图片的类型 img\bmp
		 */
		conversionAddress: function(url, imgType) {
			//产生图片
			var now_href = window.location.href;
			var pre_href = now_href.substring(7, now_href.indexOf('#'));// IP:端口号
			var image_path = url.replace(/\\/g,"!!").replace(/\//g,"!!")+"."+imgType;
			var imgUrl="http://"+pre_href+"file/"+image_path+"/showImg.do";
			return imgUrl;
		},
		/**
		 * 获取图片网络地址(标准工件)
		 * url 绝对地址
		 * imgType 图片的类型 img\bmp
		 */
		conversionAddress3: function(url, imgType) {
			//产生图片
			var now_href = window.location.href;
			var pre_href = now_href.substring(7, now_href.indexOf('#'));// IP:端口号
			var image_path = url.replace(/\\/g,"!!").replace(/\//g,"!!")+"."+imgType;
			var imgUrl="http://"+pre_href+"file/"+image_path+"/showImg3.do";
			return imgUrl;
		},
        /**
         * 获取图片网络地址
         * url 绝对地址
         * imgType 图片的类型 img\bmp
         */
        conversionAddress2: function(url, imgType) {
            //产生图片
            var now_href = window.location.href;
            var pre_href = now_href.substring(7, now_href.indexOf('#'));// IP:端口号
            var image_path = url.replace(/\\/g,"!!").replace(/\//g,"!!")+"."+imgType;
            // var imgUrl=image_path+"/showImg.do";
            var imgUrl="http://"+pre_href+"file/"+image_path+"/showImg.do";
            return imgUrl;
        },
	};
}]);