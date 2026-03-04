function DragScale (bar, ele, params,imageId) {
    this.bar = bar
    this.ele = ele
    this.imageId=imageId;
    this.params = params || {
		zoomVal: 1, // 初始缩放比例
		minZoomVal: 0.5, // 最小缩放比例
		left: 0, // 初始左边距
		top: 0, // 初始上边距
		currentX: 0, // 鼠标X坐标
		currentY: 0, // 鼠标Y坐标
		moveVal: 50, // 上下左右移动距离
		wheelVal: 100, // 放大缩小的值
		flag: false
	}
	// console.log("this.bar",this.bar)
    this.maxWidth =(this.bar.parent().parent().width())*0.8;
    this.maxHeight=(this.bar.parent().parent().height())*0.8;
}
DragScale.prototype.scale = function(mark,customWheelVal,callback) {
    var wheelVal = [event.wheelDelta, this.params.wheelVal, -this.params.wheelVal][mark]
    // console.log("this.params.zoomVal1",this.params.zoomVal)
    // console.log("customWheelVal",customWheelVal)
    if(mark==0){
		this.params.zoomVal += Math.round((wheelVal/1200) * 100) / 100; 
	}else if(mark==1){
		this.params.zoomVal +=  Math.round((customWheelVal/100) * 100) / 100; 
	}else if(mark==3){
		this.params.zoomVal =  1;
	}else if(mark==2){
		this.params.zoomVal -=  Math.round((customWheelVal/100) * 100) / 100; 
	}
    
    // console.log("this.params.zoomVal2",this.params.zoomVal)
    if (this.params.zoomVal < this.params.minZoomVal){
    	this.params.zoomVal = this.params.minZoomVal
        // console.log("this.params.minZoomVal",this.params.minZoomVal)
    }
    this.ele.css("transform", "scale(" + this.params.zoomVal + ")")
    window.zoomVal=this.params.zoomVal;
   
    if (typeof callback == "function") {
    	callback(this.params.zoomVal);
    }
    return;
    
}
DragScale.prototype.getCss = function(key) {
    return this.ele.css(key);
}
DragScale.prototype.drag = function(callback) {
    var _that = this
    if (this.getCss("left") !== "auto") {
        this.params.left = this.getCss("left")
    }
    if (this.getCss("top") !== "auto") {
        this.params.top = this.getCss("top")
    }
    // o是移动对象
    this.bar.on("mousedown", function (event) {
    	
    	_that.params.left=this.offsetLeft;
        _that.params.flag = true;
        if (!event) {
            event = window.event;
            //防止IE文字选中
            _that.bar.onselectstart = function () {
                return false;
            }
        }
        var e = event;
        _that.params.currentX = e.clientX;
        _that.params.currentY = e.clientY;
    });
    document.onmouseup = function () {
        console.log("2222",_that.params.flag)
        _that.params.flag = false;
        if (_that.getCss("left") !== "auto") {
            _that.params.left = _that.getCss("left");
        }
        if (_that.getCss("top") !== "auto") {
            _that.params.top = _that.getCss("top");
        }
    };
    document.onmousemove = function (event) {
        var e = event ? event : window.event;
        var nowX = e.clientX;
        var nowY = e.clientY;
        var disX = nowX - _that.params.currentX;
        var disY = nowY - _that.params.currentY;
        var moveX = parseInt(_that.params.left) +parseInt(disX);
        var moveY = parseInt(_that.params.top) + parseInt(disY);
        //console.log(moveY)
        // console.log("_that.params.top",_that.params.top);
        // console.log("disY", disY);
        // console.log("_that.maxHeight", _that.maxHeight);
        if(moveX> _that.maxWidth||moveY> _that.maxHeight){
            _that.params.flag = false;
            if (_that.getCss("left") !== "auto") {
                 _that.params.left = _that.getCss("left");
             }
            if (_that.getCss("top") !== "auto") {
                 _that.params.top = _that.getCss("top");
             }
        }else if (_that.params.flag) {
            _that.ele.css("left", parseInt(_that.params.left) + disX + "px");
            _that.ele.css("top", parseInt(_that.params.top) + disY + "px");
            if (typeof callback == "function") {
                callback((parseInt(_that.params.left) || 0) + disX, (parseInt(_that.params.top) || 0) + disY,disX,disY);
            }
        }
        if (event.preventDefault) {
        	event.preventDefault();
        }
        return false;
    }
}
DragScale.prototype.moveUp = function() {
    this.ele.css("top", parseInt(this.params.top) - this.params.moveVal + "px");
    this.params.top = parseInt(this.params.top) - this.params.moveVal
}
DragScale.prototype.moveDown = function() {
    this.ele.css("top", parseInt(this.params.top) + this.params.moveVal + "px");
    this.params.top = parseInt(this.params.top) + this.params.moveVal
}
DragScale.prototype.moveLeft = function() {
    this.ele.css("left", parseInt(this.params.left) - this.params.moveVal + "px");
    this.params.left = parseInt(this.params.left) - this.params.moveVal
}
DragScale.prototype.moveRight = function() {
    this.ele.css("left", parseInt(this.params.left) + this.params.moveVal + "px");
    this.params.left = parseInt(this.params.left) + this.params.moveVal
}
DragScale.prototype.reset = function(callback) {
//	console.log(this.params.initLeft);
//    this.ele.css("left", this.params.initLeft);
//	this.ele.css("top", "0px");
	this.ele.css("transform", "scale(1)");
//    this.params.left = parseInt(this.params.initLeft);
//	this.params.top = parseInt(this.params.top);
	this.params.zoomVal = 1;
}
DragScale.prototype.resetScale = function(callback) {
	this.ele.css("transform", "scale(1)");
	this.params.zoomVal = 1;
	if (typeof callback == "function") {
    	callback(this.params.zoomVal);
    }
	
}