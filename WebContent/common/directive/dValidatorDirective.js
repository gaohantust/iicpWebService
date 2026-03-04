/**
 * 验证指令
 * AT:2016-11-22 17:19:40
 * BY:TONGLZ
 */

angular.module("directiveModule")
	.directive("dForm", function() {
		return {
			restrict: 'A',
			controller: ['$scope', function($scope) {
				$scope.$form_valid=true;
				this.map = new Map();
				this.submitElement = [];
				this.addCtrl = function(key, ctrl) {
					var ctrls = this.map.get(key);
					if(ctrls == null)
						ctrls = [];
					ctrls.push(ctrl);
					this.map.put(key, ctrls);
				};
				this.removeCtrl = function(key) {
					this.map.remove(key);
					this.setSubmitElementStyle();
				};
				this.isFormValid = function() {
					var keys = this.map.keys;
					var ctrls;
					var ctrl;
					for(var i = 0; i < keys.length; i++) {
						ctrls = this.map.get(keys[i]);
						for(var c = 0; c < ctrls.length; c++) {
							ctrl = ctrls[c];
							if(!ctrl.valid) {
								ctrl.showMes();
								ctrl.element.focus();
								return false;
							}
						}
					}
					return true;
				};
				this.showElementMes = function(key) {
					var ctrls = this.map.get(key);
					for(var c = 0; c < ctrls.length; c++) {
						ctrl = ctrls[c];
						ctrl.showMes();
						if(!ctrl.valid) {
							return;
						}
					}
				};
				this.setSubmitElementStyle = function() {
					var isValid = true;
					var keys = this.map.keys;
					var ctrls;
					var ctrl;
					for(var i = 0; i < keys.length; i++) {
						ctrls = this.map.get(keys[i]);
						for(var c = 0; c < ctrls.length; c++) {
							ctrl = ctrls[c];
							if(!ctrl.valid) {
								isValid = false;
								break;
							}
						}
					}
					if(isValid) {
						angular.forEach(this.submitElement, function(ele) {
							ele.removeClass("btn-danger").addClass("btn-default");
						});
					} else {
						angular.forEach(this.submitElement, function(ele) {
							var classList =  ele[0].classList;
							if(classList[0]=='icon'){
								
							}else{
								ele.removeClass("btn-default").addClass("btn-danger");
							}
						});
					}
				};
				this.submit = function(fn) {
					var valid = this.isFormValid();
					if(valid && angular.isFunction(fn)) {
						$scope.$apply(function() {
							fn($scope);
						});
					}
				};
			}],
			link: function(scope, form, attr, ctrl) {
				form.addClass("d-form");
			}
		};
	}).directive('dSubmit', ['$parse', function($parse) {
		return {
			require: "^dForm",
			link: function(scope, elem, attr, ctrl) {
				var fn = $parse(attr.dSubmit);
				ctrl.submitElement.push(elem);
				elem.bind("click", function() {
					ctrl.submit(fn);
				});
			}
		};
	}]).directive('dRequire', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dRequire', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = false;
				this.element = $element;
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						dvalidateService.showError($element, "该项不能为空");
					} 
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				var require = scope[attr.dRequire];
				if(require == false){
					return;
				}
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					thisCtrl.valid = !ngModelCtrl.$isEmpty(newValue);
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
				elem.bind("blur", function() {
					formCtrl.showElementMes(key);
				});
			}
		};
	}]).directive('dMin', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dMin', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.minValue = 0;
				this.element = $element;
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						dvalidateService.showError($element, "该项的值不能小于" + this.minValue);
					} 
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				var minValue = attr.dMin;
				if(isNaN(minValue))
				 minValue = parseFloat(scope[minValue]);
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				thisCtrl.minValue = minValue;
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
					} else {
						thisCtrl.valid = parseFloat(newValue) >= minValue;
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dMax', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dMax', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.maxValue = 0;
				this.element = $element;
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						dvalidateService.showError($element, "该项的值不能大于" + this.maxValue);
					} 
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				var maxValue = attr.dMax;
				if(isNaN(maxValue))
					maxValue = parseFloat(scope[maxValue]);
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				thisCtrl.maxValue = maxValue;
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
					} else {
						thisCtrl.valid = parseFloat(newValue) <= maxValue;
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dMaxlength', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dMaxlength', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.maxValue = 0;
				this.element = $element;
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						dvalidateService.showError($element, "该项不能超过"+ + this.maxValue+"个字符");
					} 
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				var maxValue = parseFloat(attr.dMaxlength);
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				thisCtrl.maxValue = maxValue;
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue,oldValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
					} else {
						thisCtrl.valid = newValue.length <= maxValue;
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dMinlength', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dMinlength', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.minLength = 0;
				this.element = $element;
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						dvalidateService.showError($element, "该项不能少于"+ this.minLength+"个字符" );
					} 
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				var minLength = parseFloat(attr.dMinlength);
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				thisCtrl.minLength = minLength;
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
					} else {
						thisCtrl.valid = newValue.length >= minLength;
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dPattern', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dPattern', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.element = $element;
				var mes = $element.attr("d-mes");
				if(!mes){
					mes="填写格式错误";
				}
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						dvalidateService.showError($element,mes);
					} 
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				var pattern = attr.dPattern;
				var patt = new RegExp(pattern);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
					} else {
						thisCtrl.valid = patt.test(newValue);
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dPatternInt', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dPatternInt', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.valid2 = false;
				this.element = $element;
				var mes = $element.attr("d-message");
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						if(mes){
							dvalidateService.showError($element,mes);
						}else{
							if(this.valid2) {
								dvalidateService.showError($element,"该项的值不能大于2147483647");
							}else{
								dvalidateService.showError($element,"该项必须是正整数");
							}
						}

					}
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				var reg ="^[0-9]+$"; // 匹配非负整数
				var pattern = elem.attr("d-pattern-int");
				if(pattern == 1){
					reg = "^-?[0-9]\\d*$"; // 匹配整数
				}
				var patt = new RegExp(reg);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
						thisCtrl.valid2 = false;
					} else {
						thisCtrl.valid = patt.test(newValue) &&  parseFloat(newValue) <= 2147483647 ;
						thisCtrl.valid2 = patt.test(newValue) && parseFloat(newValue) > 2147483647;
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dPatternLong', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dPatternLong', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.valid2 = true;
				this.element = $element;
				var mes = $element.attr("d-message");
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						if(mes){
							dvalidateService.showError($element,mes);
						}else{
							if(this.valid2) {
								dvalidateService.showError($element,"该项的值不能大于99999999999999999999");
							}else{
								dvalidateService.showError($element,"该项必须是正长整数");
							}
						}
					}
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				var patt = new RegExp("^\\+?[1-9][0-9]*$");
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
						thisCtrl.valid2 = false;
					} else {
						thisCtrl.valid = patt.test(newValue) &&  parseFloat(newValue) <= 99999999999999999999 ;
						thisCtrl.valid2 = patt.test(newValue) && parseFloat(newValue) > 99999999999999999999;
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).directive('dPatternDouble', ['dvalidateService', function(dvalidateService) {
		return {
			require: ["^dForm", 'dPatternDouble', '?ngModel'],
			controller: function($scope, $element) {
				this.valid = true;
				this.valid2 = true;
				this.element = $element;
				var mes = $element.attr("d-mes");
				this.showMes = function() {
					dvalidateService.removeError($element);
					if(!this.valid) {
						if(mes){
							dvalidateService.showError($element,mes);
						}else{
							if(this.valid2) {
								dvalidateService.showError($element,"该项的值不能大于9999999999.99");
							}else{
								dvalidateService.showError($element,"该项必须是合法的小数");
							}
						}
					}
				};
			},
			link: function(scope, elem, attr, ctrls) {
				var ngModelCtrl = ctrls[2];
				if(!ngModelCtrl)
					return;
				elem = angular.element(elem);
				var formCtrl = ctrls[0];
				var thisCtrl = ctrls[1];
				var key = dvalidateService.getKey(elem);
				formCtrl.addCtrl(key, thisCtrl);
				// var patt = new RegExp("^\\d+(\\.{0,1}\\d+){0,1}$");
				var reg ="^\\d+(\\.{0,1}\\d+){0,1}$"; // 匹配非负double
				var pattern = elem.attr("d-pattern-double");
				if(pattern == -1){
					reg = "^[-\\+]?\\d+(\\.{0,1}\\d+){0,1}$"; //匹配正负double
				}
				var patt = new RegExp(reg);
				//监听ngModel
				scope.$watch(attr.ngModel, function(newValue,oldValue) {
					if(ngModelCtrl.$isEmpty(newValue)) {
						thisCtrl.valid = true;
						thisCtrl.valid2 = true;
					} else {
						thisCtrl.valid = patt.test(newValue)  &&  parseFloat(newValue) <= 9999999999.99 ;
						thisCtrl.valid2 = patt.test(newValue) && parseFloat(newValue) > 9999999999.99;
						if(thisCtrl.valid){
							//TODO:四舍五入保留两位小数
							/*scope.Sapply(function(){
								scope[attr.ngModel];
							});*/
						}
					}
					formCtrl.setSubmitElementStyle();
					if(!ngModelCtrl.$pristine)
						formCtrl.showElementMes(key);
				});
				//销毁监听
				elem.on("$destroy", function() {
					formCtrl.removeCtrl(key);
				});
			}
		};
	}]).factory('dvalidateService', [function() {
		return {
			getKey: function(elem) {
				var key = elem.attr("id");
				if(typeof(key) == "undefined") {
					key = this.uuid();
					elem.attr("id", key);
				}
				return key;
			},
			showError: function(elem, mes) {
				var $elem = angular.element(elem);
				var parent = $elem.parent();
				$elem.removeClass("valid").addClass("error");
				var id = $elem.attr("id");
				var select2 = $("#s2id_" + id);
				var toolElem=$elem;
				if(select2 && select2.length > 0) {
					var select2A = select2.find("a");
					select2A.removeClass("valid").addClass("select2error");
					select2.find("a").css({ border: '1px solid #b94a48' });
					select2.find("a").attr("style", "border:1px solid #b94a48;");
					toolElem=select2;
				}
				if(!parent.is('div') && !parent.is('td'))
					return;
				var toolOption={};
				toolOption.placement='right';
				toolOption.trigger='click、hover、focus、manual';
				toolOption.title=mes;
				toolOption.tipClass='pd_tooltip tooltip-danger';
				toolElem.tooltip(toolOption);
			},
			removeError: function(elem) {
				var $elem = angular.element(elem);
				$elem.removeClass("error").addClass("");
				var id = $elem.attr("id");
				var select2 = $("#s2id_" + id);
				var toolElem=$elem;
				if(select2 && select2.length > 0) {
					var select2A = select2.find("a");
					select2A.removeClass("valid").addClass("select2error");
					select2.find("a").removeAttr("style");
					toolElem=select2;
				}
				var parent = $elem.parent();
				parent.find(".dnoopClass").remove();
				toolElem.tooltip('destroy');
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
			}
		};
	}]);