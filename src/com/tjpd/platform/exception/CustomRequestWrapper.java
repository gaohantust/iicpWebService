package com.tjpd.platform.exception;

import com.tjpd.platform.core.IicpRequestBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;

public class CustomRequestWrapper  extends HttpServletRequestWrapper {
    private final IicpRequestBody customBody;

    public CustomRequestWrapper(HttpServletRequest request, IicpRequestBody customBody) {
        super(request);
        this.customBody = customBody;
    }

    public IicpRequestBody getCustomBody() {
        return customBody;
    }
}
