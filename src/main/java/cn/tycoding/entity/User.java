package cn.tycoding.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * @auther TyCoding
 * @date 2018/9/28
 */
public class User implements Serializable {

    private Long id; //编号
    private String username; //用户名
    private String password; //密码
    private Integer role; //角色：1-管理员，2-生产班组长，3-运维人员，4-一线操作工
    private String realName; //真实姓名
    private String department; //部门
    private String phone; //联系电话
    private Integer status; //状态：1-启用，0-禁用
    private Date createTime; //创建时间
    private Date updateTime; //更新时间

    public User() {
    }

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
