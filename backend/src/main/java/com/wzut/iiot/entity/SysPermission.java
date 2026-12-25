package com.wzut.iiot.entity;

public class SysPermission {
    private Long id;
    private String permCode;
    private String permName;
    private String module;
    private String apiPattern;
    private String createdAt;
    private String updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPermCode() { return permCode; }
    public void setPermCode(String permCode) { this.permCode = permCode; }
    public String getPermName() { return permName; }
    public void setPermName(String permName) { this.permName = permName; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getApiPattern() { return apiPattern; }
    public void setApiPattern(String apiPattern) { this.apiPattern = apiPattern; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
