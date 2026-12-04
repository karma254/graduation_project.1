(function () {
    let pendingToken = null;
    let expiresAt = 0;

    window.CodexCsrf = {
        getToken() {
            if (!pendingToken || Date.now() >= expiresAt) {
                expiresAt = Date.now() + 5 * 60 * 1000;
                pendingToken = fetch('/api/auth/csrf', { credentials: 'same-origin' })
                    .then(response => {
                        if (!response.ok) throw new Error('无法获取安全令牌');
                        return response.json();
                    })
                    .then(result => {
                        if (!result.success || !result.data) throw new Error('安全令牌无效');
                        return result.data;
                    })
                    .catch(error => {
                        pendingToken = null;
                        expiresAt = 0;
                        throw error;
                    });
            }
            return pendingToken;
        },
        clear() {
            pendingToken = null;
            expiresAt = 0;
        }
    };
})();
