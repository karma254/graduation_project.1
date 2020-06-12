package cn.tycoding.entity;

import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.HashSet;
import java.util.Set;

@Node(labels = "Device")
public class DeviceNode {
    @Id
    @GeneratedValue
    private Long id;
    
    private String deviceId;
    private String deviceName;
    private String deviceType;
    private String model;
    private String workshop;
    private Integer status; // 0-离线，1-在线，2-故障
    private String description;
    
    // 设备与故障的关系
    @Relationship(type = "HAS_FAULT", direction = Relationship.Direction.OUTGOING)
    private Set<FaultNode> faults = new HashSet<>();
    
    // 设备与维护建议的关系
    @Relationship(type = "REQUIRES_MAINTENANCE", direction = Relationship.Direction.OUTGOING)
    private Set<MaintenanceNode> maintenances = new HashSet<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getWorkshop() {
        return workshop;
    }

    public void setWorkshop(String workshop) {
        this.workshop = workshop;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<FaultNode> getFaults() {
        return faults;
    }

    public void setFaults(Set<FaultNode> faults) {
        this.faults = faults;
    }

    public void addFault(FaultNode fault) {
        this.faults.add(fault);
    }

    public Set<MaintenanceNode> getMaintenances() {
        return maintenances;
    }

    public void setMaintenances(Set<MaintenanceNode> maintenances) {
        this.maintenances = maintenances;
    }

    public void addMaintenance(MaintenanceNode maintenance) {
        this.maintenances.add(maintenance);
    }
}