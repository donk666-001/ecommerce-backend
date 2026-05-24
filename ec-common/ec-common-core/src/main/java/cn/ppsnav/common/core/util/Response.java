package cn.ppsnav.common.core.util;

import lombok.Data;

import java.util.HashMap;
import java.util.Objects;

public class Response<T> {
    // ==================== 静态快捷方法 ====================

    /**
     * 成功响应
     */
    public static <T> Stream<T> success() {
        return new Stream<>(200, "成功");
    }

    public static <T> Stream<T> success(T data) {
        return new Stream<>(200, "成功", data);
    }

    /**
     * 失败响应
     */
    public static <T> Stream<T> error() {
        return new Stream<>(500, "失败");
    }

    public static <T> Stream<T> error(String message) {
        return new Stream<>(500, message);
    }

    /**
     * 参数错误
     */
    public static <T> Stream<T> paramError(String message) {
        return new Stream<>(400, message);
    }

    /**
     * 未授权
     */
    public static <T> Stream<T> unauthorized(String message) {
        return new Stream<>(401, message);
    }

    /**
     * 禁止访问
     */
    public static <T> Stream<T> forbidden(String message) {
        return new Stream<>(403, message);
    }

    /**
     * 资源未找到
     */
    public static <T> Stream<T> notFound(String message) {
        return new Stream<>(404, message);
    }

    // ==================== 流式构建器 ====================

    /**
     * 流式构建器
     */
    @Data
    public static class Stream<T> {
        public int code;
        public String message;
        public T data;

        /*
          初始化实例属性
         */ {
            code = 200;
            message = "";
            data = (T) new HashMap<>();
        }

        public Stream() {
        }

        public Stream(int code, String message, T data) {
            this.code = code;
            this.message = message;
            this.data = data;
        }

        public Stream(int code, String message) {
            this.code = code;
            this.message = message;
        }

        public Stream(int code) {
            this.code = code;
        }

        public Stream<T> setCode(int code) {
            this.code = code;
            return this;
        }

        public Stream<T> setMessage(String message) {
            this.message = message;
            return this;
        }

        public Stream<T> setData(T data) {
            this.data = data;
            return this;
        }

        /**
         * 成功响应
         */
        public Stream<T> success() {
            return setCode(200).setMessage("成功");
        }

        public Stream<T> success(T data) {
            return success().setData(data);
        }

        public boolean checkSuccess() {
            return Objects.equals(code, 200);
        }

        /**
         * 失败响应
         */
        public Stream<T> error() {
            return setCode(500).setMessage("失败");
        }

        public Stream<T> error(String message) {
            return error().setMessage(message);
        }

        public boolean checkError() {
            return Objects.equals(code, 500);
        }

        /**
         * 参数错误
         */
        public Stream<T> paramError(String message) {
            return error().setCode(400).setMessage(message);
        }

        public boolean checkParamError() {
            return Objects.equals(code, 400);
        }

        /**
         * 未授权
         */
        public Stream<T> unauthorized(String message) {
            return error().setCode(401).setMessage(message);
        }

        public boolean checkUnauthorized() {
            return Objects.equals(code, 401);
        }

        /**
         * 禁止访问
         */
        public Stream<T> forbidden(String message) {
            return error().setCode(403).setMessage(message);
        }

        public boolean checkForbidden() {
            return Objects.equals(code, 403);
        }

        /**
         * 资源未找到
         */
        public Stream<T> notFound(String message) {
            return error().setCode(404).setMessage(message);
        }

        public boolean checkNotFound() {
            return Objects.equals(code, 404);
        }

        /**
         * 验证 Data 是否为空对象
         */
        public boolean checkEmptyData() {
            return Objects.equals(data, new HashMap<>());
        }
    }
}
