//设置全局表单提交格式
Vue.http.options.emulateJSON = true;

function resolveLoginRole(user, username) {
    if (user && user.role !== undefined && user.role !== null && user.role !== '') {
        var role = String(user.role);
        return ['1', '2', '3', '4'].indexOf(role) === -1 ? '4' : role;
    }
    var name = String((user && user.username) || username || '').trim().toLowerCase();
    if (name === 'admin' || name === 'administrator') return '1';
    if (name === 'leader') return '2';
    if (name === 'maintenance' || name === 'maintainer') return '3';
    return '4';
}

// Vue实例
new Vue({
    el: '#app',
    data() {
        return {
            checked: false,
            login: {
                username: '',
                password: '',
                remember: ''
            },
            flag: true,
            loading: {}, //loading动画
        };
    },
    methods: {
        /**
         * loading加载动画
         */
        loadings(){
            this.loading = this.$loading({
                lock: true,
                text: '拼命加载中',
                spinner: 'el-icon-loading',
            });
            setTimeout(() => {
                this.loading.close();
            }, 2000);
        },

        submitForm(login) {
            this.$refs[login].validate((valid) => {
                if (valid) {
                    this.loadings(); //加载动画
                    //提交表单
                    CodexCsrf.getToken().then(token => this.$http.post('/login', {
                        username: this.login.username,
                        password: this.login.password,
                    }, { headers: { 'X-CSRF-Token': token } })).then(result => {
                        // 判断用户是否登录成功，后端返回JSON格式数据，不然娶不到数据
                        if (result.body.success) {
                            // sessionStorage.setItem("name", this.login.name);
                            // sessionStorage.setItem("token", this.login);
                            // console.log(this.$store);
                            // this.$store.dispatch("token", this.login);

                            var user = result.body.data || {};
                            var role = resolveLoginRole(user, this.login.username);
                            sessionStorage.setItem('isLoggedIn', 'true');
                            sessionStorage.setItem('username', user.username || this.login.username);
                            sessionStorage.setItem('role', role);
                            window.location.href = "/index.html#/workbench";
                            this.loading.close(); //关闭动画加载
                        } else {
                            // 弹出错误信息框
                            this.$emit(
                                'submit-form',
                                this.$message({
                                    message: '用户名或密码错误！',
                                    type: 'warning',
                                    duration: 6000
                                }),
                            );
                            // 清空表单状态
                            this.$refs[login].resetFields();
                        }
                    });
                } else {
                    this.$emit(
                        'submit-form',
                        this.$message({
                            message: '输入信息有误！',
                            type: 'warning',
                            duration: 6000
                        }),
                    );
                    return false;
                }
            });
        },
        loginEnter(login){
            this.submitForm(login);
        },

    }
});
