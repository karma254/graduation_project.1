package cn.tycoding.entity;

import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.HashSet;
import java.util.Set;

@Node(labels = "Fault")
public class FaultNode {
    @Id
    @GeneratedValue
    private Long id;
    
    private String faultId;
    private String faultName;
    private String severity; // 严重程度：低、中、高
    private String description;
    
    // 故障与原因的关系
    @Relationship(type = "CAUSED_BY", direction = Relationship.Direction.OUTGOING)
    private Set<CauseNode> causes = new HashSet<>();
    
    // 故障与解决方案的关系
    @Relationship(type = "HAS_SOLUTION", direction = Relationship.Direction.OUTGOING)
    private Set<SolutionNode> solutions = new HashSet<>();
    
    // 故障与症状的关系
    @Relationship(type = "MANIFESTS_AS", direction = Relationship.Direction.OUTGOING)
    private Set<SymptomNode> symptoms = new HashSet<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFaultId() {
        return faultId;
    }

    public void setFaultId(String faultId) {
        this.faultId = faultId;
    }

    public String getFaultName() {
        return faultName;
    }

    public void setFaultName(String faultName) {
        this.faultName = faultName;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<CauseNode> getCauses() {
        return causes;
    }

    public void setCauses(Set<CauseNode> causes) {
        this.causes = causes;
    }

    public void addCause(CauseNode cause) {
        this.causes.add(cause);
    }

    public Set<SolutionNode> getSolutions() {
        return solutions;
    }

    public void setSolutions(Set<SolutionNode> solutions) {
        this.solutions = solutions;
    }

    public void addSolution(SolutionNode solution) {
        this.solutions.add(solution);
    }

    public Set<SymptomNode> getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(Set<SymptomNode> symptoms) {
        this.symptoms = symptoms;
    }

    public void addSymptom(SymptomNode symptom) {
        this.symptoms.add(symptom);
    }
}