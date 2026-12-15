package com.smartcv.skill.discovery;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "smartcv.skill-discovery")
public class SkillDiscoveryProperties {

    private boolean enabled = false;

    private long minAnalysisId = 0;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getMinAnalysisId() {
        return minAnalysisId;
    }

    public void setMinAnalysisId(long minAnalysisId) {
        this.minAnalysisId = minAnalysisId;
    }
}