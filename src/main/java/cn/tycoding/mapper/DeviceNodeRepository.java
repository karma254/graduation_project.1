package cn.tycoding.mapper;

import cn.tycoding.entity.DeviceNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DeviceNodeRepository extends Neo4jRepository<DeviceNode, Long> {
    DeviceNode findByDeviceId(String deviceId);
}