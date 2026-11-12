package cn.tycoding.mapper;

import cn.tycoding.entity.DeviceNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DeviceNodeRepository extends Neo4jRepository<DeviceNode, Long> {
    List<DeviceNode> findByDeviceId(String deviceId);
}