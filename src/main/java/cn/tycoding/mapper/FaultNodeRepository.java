package cn.tycoding.mapper;

import cn.tycoding.entity.FaultNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FaultNodeRepository extends Neo4jRepository<FaultNode, Long> {
    FaultNode findByFaultId(String faultId);
}