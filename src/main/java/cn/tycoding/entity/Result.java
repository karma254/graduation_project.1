package cn.tycoding.entity;

import java.io.Serializable;

/**
 * @auther TyCoding
 * @date 2018/9/28
 */
public class Result implements Serializable {

    //判断结果
    private boolean success;
    //返回信息
    private String message;
    //状态码
    private int code;
    //返回数据
    private Object data;

    public Result() {
    }

    public Result(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    // 为了保持兼容性，添加setMsg方法作为setMessage的别名
    public void setMsg(String msg) {
        this.message = msg;
    }

    // 为了保持兼容性，添加getMsg方法作为getMessage的别名
    public String getMsg() {
        return this.message;
    }
}
