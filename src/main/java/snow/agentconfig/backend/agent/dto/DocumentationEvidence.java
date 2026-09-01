package snow.agentconfig.backend.agent.dto;

public class DocumentationEvidence {
    private String sourceType;
    private String source;
    private String title;
    private String finding;
    private String confidence;

    public DocumentationEvidence() {}

    public DocumentationEvidence(String sourceType, String source, String title, String finding, String confidence) {
        this.sourceType = sourceType;
        this.source = source;
        this.title = title;
        this.finding = finding;
        this.confidence = confidence;
    }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getFinding() { return finding; }
    public void setFinding(String finding) { this.finding = finding; }

    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }
}
