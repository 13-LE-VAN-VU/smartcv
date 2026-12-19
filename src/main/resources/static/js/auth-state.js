
(function () {
    "use strict";

    const API = {
        CURRENT_USER: "/api/users/me",
        LOGOUT: "/api/auth/logout"
    };

    const STATUS = Object.freeze({
        CHECKING: "checking",
        AUTHENTICATED: "authenticated",
        UNAUTHENTICATED: "unauthenticated",
        ERROR: "error"
    });

    let state = {
        status: STATUS.CHECKING,
        user: null,
        error: null
    };

    let sessionCheckPromise = null;
    let logoutPromise = null;

    const listeners = new Set();

    /**
     * Trả về bản sao trạng thái hiện tại.
     */
    function getState() {
        return {
            status: state.status,
            user: state.user ? { ...state.user } : null,
            error: state.error ? { ...state.error } : null
        };
    }

    /**
     * Thông báo khi trạng thái xác thực thay đổi.
     */
    function notify() {
        const currentState = getState();

        listeners.forEach(function (listener) {
            try {
                listener(currentState);
            } catch (error) {
                console.error(
                    "AuthState listener error:",
                    error
                );
            }
        });
    }

    /**
     * Cập nhật trạng thái xác thực.
     */
    function setState(status, user = null, error = null) {
        state = {
            status: status,
            user: user,
            error: error
        };

        notify();
    }

    /**
     * Đồng bộ thông tin người dùng sau khi Backend cập nhật hồ sơ.
     * Chỉ chấp nhận cập nhật khi phiên hiện tại đã xác thực.
     */
    function updateUser(updatedUser) {
        if (state.status !== STATUS.AUTHENTICATED || !state.user || !updatedUser) {
            return false;
        }

        if (Number(updatedUser.id) !== Number(state.user.id)) {
            return false;
        }

        setState(STATUS.AUTHENTICATED, {
            ...state.user,
            ...updatedUser
        });
        return true;
    }

    /**
     * Chuẩn hóa lỗi để lưu vào trạng thái.
     */
    function normalizeError(error) {
        return {
            status: Number.isInteger(error?.status)
                ? error.status
                : 0,

            message: error?.message
                || "Không thể xác định trạng thái đăng nhập."
        };
    }

    /**
     * Đăng ký nhận thông báo trạng thái.
     *
     * @param {Function} listener
     * @returns {Function} Hàm hủy đăng ký
     */
    function subscribe(listener) {
        if (typeof listener !== "function") {
            throw new TypeError(
                "AuthState.subscribe yêu cầu một function."
            );
        }

        listeners.add(listener);

        // Cung cấp trạng thái hiện tại ngay khi đăng ký.
        listener(getState());

        return function unsubscribe() {
            listeners.delete(listener);
        };
    }

    /**
     * Kiểm tra HTTP Session thông qua Backend.
     *
     * 200: authenticated
     * 401: unauthenticated
     * Lỗi khác: error
     *
     * Chống nhiều request kiểm tra session đồng thời.
     */
    async function checkSession() {
        if (sessionCheckPromise) {
            return sessionCheckPromise;
        }

        if (typeof window.AuthCommon === "undefined") {
            const error = {
                status: 0,
                message: "AuthCommon chưa được tải."
            };

            setState(STATUS.ERROR, null, error);
            return getState();
        }

        setState(STATUS.CHECKING);

        sessionCheckPromise = (async function () {
            try {
                const user = await window.AuthCommon.request(
                    API.CURRENT_USER,
                    {
                        method: "GET"
                    }
                );

                if (!user || !user.id || !user.role) {
                    throw new Error(
                        "Dữ liệu người dùng từ Backend không hợp lệ."
                    );
                }

                setState(
                    STATUS.AUTHENTICATED,
                    user
                );

            } catch (error) {
                if (error.status === 401) {
                    setState(STATUS.UNAUTHENTICATED);
                } else {
                    setState(
                        STATUS.ERROR,
                        null,
                        normalizeError(error)
                    );
                }
            }

            return getState();
        })();

        try {
            return await sessionCheckPromise;
        } finally {
            sessionCheckPromise = null;
        }
    }

    /**
     * Đăng xuất thông qua Backend.
     *
     * Backend chịu trách nhiệm hủy HTTP Session
     * và xóa CSRF cookie.
     */
    async function logout() {
        if (logoutPromise) {
            return logoutPromise;
        }

        if (typeof window.AuthCommon === "undefined") {
            throw new Error("AuthCommon chưa được tải.");
        }

        logoutPromise = (async function () {
            try {
                await window.AuthCommon.request(
                    API.LOGOUT,
                    {
                        method: "POST"
                    }
                );

                setState(STATUS.UNAUTHENTICATED);

                return getState();

            } catch (error) {
                setState(
                    STATUS.ERROR,
                    state.user,
                    normalizeError(error)
                );

                throw error;
            }
        })();

        try {
            return await logoutPromise;
        } finally {
            logoutPromise = null;
        }
    }

    // Công khai API cho các trang Frontend.
    window.AuthState = Object.freeze({
        STATUS,
        getState,
        subscribe,
        checkSession,
        updateUser,
        logout
    });

})();
